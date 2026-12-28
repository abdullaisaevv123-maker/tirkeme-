package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

data class CloudinaryUploadResult(
    val secureUrl: String,
    val publicId: String,
    val bytes: Long
)

data class SelectedMediaInfo(
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val extension: String
)

class CloudinaryConfigurationException(message: String) : IllegalStateException(message)

/**
 * Handles minimal-space Cloudinary RAW uploads and cached downloads for ALL media types:
 * PDFs, Shorts videos (MP4/WebM/MOV), and cover/exercise images (JPEG/PNG/WebP).
 *
 * Every asset is uploaded once to /raw/upload with zero transformations so exact bytes are preserved
 * and Cloudinary quota usage stays minimal. Downloaded media is cached locally on device.
 */
class CloudinaryPdfRepository(
    private val context: Context? = null
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .writeTimeout(240, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var runtimeSettings: CloudinarySettings = CloudinarySettings()

    fun updateRuntimeSettings(settings: CloudinarySettings) {
        runtimeSettings = settings
    }

    val effectiveCloudName: String
        get() {
            val fromCloud = runtimeSettings.cloudName.trim()
            if (fromCloud.isNotBlank() && CLOUD_NAME_REGEX.matches(fromCloud)) return fromCloud
            return runCatching { BuildConfig.CLOUDINARY_CLOUD_NAME.trim() }.getOrDefault("")
        }

    val effectiveUploadPreset: String
        get() {
            val fromCloud = runtimeSettings.uploadPreset.trim()
            if (fromCloud.isNotBlank()) return fromCloud
            return runCatching { BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim() }.getOrDefault("")
        }

    private val cloudName: String
        get() = effectiveCloudName

    private val uploadPreset: String
        get() = effectiveUploadPreset

    val isConfigured: Boolean
        get() = runCatching {
            cloudName.isNotBlank() &&
                !cloudName.startsWith("MY_") &&
                CLOUD_NAME_REGEX.matches(cloudName) &&
                uploadPreset.isNotBlank() &&
                !uploadPreset.startsWith("MY_")
        }.getOrDefault(false)

    suspend fun testConnection(settings: CloudinarySettings? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetCloud = (settings?.cloudName ?: effectiveCloudName).trim()
                val targetPreset = (settings?.uploadPreset ?: effectiveUploadPreset).trim()
                require(targetCloud.isNotBlank() && CLOUD_NAME_REGEX.matches(targetCloud)) {
                    "Invalid Cloud Name"
                }
                require(targetPreset.isNotBlank() && !targetPreset.startsWith("MY_")) {
                    "Invalid Upload Preset"
                }
                val endpoint = "https://api.cloudinary.com/v1_1/$targetCloud/raw/upload"
                val probeBytes = "mashyguu-check".toByteArray(Charsets.UTF_8)
                val probeBody = probeBytes.toRequestBody("text/plain".toMediaType())
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("upload_preset", targetPreset)
                    .addFormDataPart("folder", "mashyguu_checks")
                    .addFormDataPart("file", "ping.txt", probeBody)
                    .build()
                val request = Request.Builder().url(endpoint).post(multipart).build()
                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errMsg = runCatching {
                            JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
                        }.getOrDefault("")
                        throw IOException(errMsg.ifBlank { "HTTP ${response.code}" })
                    }
                    val json = JSONObject(rawBody)
                    val secureUrl = json.optString("secure_url")
                    if (!isAllowedCloudinaryRawUrl(secureUrl)) {
                        throw IOException("Unexpected response URL")
                    }
                }
            }
        }

    fun isAllowedCloudinaryRawUrl(urlString: String): Boolean {
        val url = urlString.toHttpUrlOrNull() ?: return false
        if (url.scheme != "https") return false
        if (url.host != "res.cloudinary.com") return false
        val path = url.encodedPath
        val allowedType = path.contains("/raw/upload/") ||
            path.contains("/image/upload/") ||
            path.contains("/video/upload/")
        return allowedType && !path.contains("..")
    }

    suspend fun uploadRawPdf(
        file: File,
        onProgress: (Float) -> Unit = {}
    ): Result<CloudinaryUploadResult> = uploadRawFile(
        file = file,
        mimeType = "application/pdf",
        folder = "mashyguu_pdfs",
        validatePdfHeader = true,
        onProgress = onProgress
    )

    suspend fun uploadRawFile(
        file: File,
        mimeType: String,
        folder: String,
        validatePdfHeader: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured) {
                throw CloudinaryConfigurationException("CLOUDINARY_NOT_CONFIGURED")
            }
            require(file.exists() && file.length() > 0L) { "File is empty" }
            if (validatePdfHeader) {
                require(hasPdfMagicHeader(file)) { "Selected file is not a valid PDF" }
            }
            require(file.length() <= MAX_UPLOAD_BYTES) { "MEDIA_TOO_LARGE" }

            val safeFolder = folder.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                .ifBlank { "mashyguu_media" }
            val endpoint = "https://api.cloudinary.com/v1_1/$cloudName/raw/upload"
            val totalBytes = file.length()
            val safeMime = mimeType.ifBlank { "application/octet-stream" }
            val fileBody = ProgressFileRequestBody(
                file = file,
                contentType = safeMime.toMediaType(),
                onProgress = { written ->
                    onProgress((written.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
            )

            // Upload as 'raw' so Cloudinary stores the exact file once with zero extra derivations.
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", uploadPreset)
                .addFormDataPart("folder", safeFolder)
                .addFormDataPart("file", file.name.ifBlank { "media.bin" }, fileBody)
                .build()

            val request = Request.Builder()
                .url(endpoint)
                .post(multipart)
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
                    }.getOrDefault("")
                    if (errMsg.contains("File size too large", ignoreCase = true) || response.code == 413) {
                        throw IOException("PDF_TOO_LARGE")
                    }
                    throw IOException(errMsg.ifBlank { "Cloudinary upload failed (HTTP ${response.code})" })
                }

                val json = JSONObject(rawBody)
                val secureUrl = json.optString("secure_url")
                val publicId = json.optString("public_id")
                val bytes = json.optLong("bytes", totalBytes).coerceAtLeast(1L)

                if (!isAllowedCloudinaryRawUrl(secureUrl) || publicId.isBlank()) {
                    throw IOException("Invalid Cloudinary response")
                }
                CloudinaryUploadResult(
                    secureUrl = secureUrl,
                    publicId = publicId,
                    bytes = bytes
                )
            }
        }
    }

    suspend fun inspectMediaUri(uri: Uri): Result<SelectedMediaInfo> = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext Result.failure(IllegalStateException("Context required"))
        runCatching {
            var name = "media"
            var size = 0L
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0 && !c.isNull(nIdx)) name = c.getString(nIdx)
                    if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
                }
            }
            val mime = ctx.contentResolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
            val ext = name.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }.ifBlank {
                when {
                    mime.contains("mp4") -> "mp4"
                    mime.contains("webm") -> "webm"
                    mime.contains("quicktime") || mime.contains("mov") -> "mov"
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    mime.contains("pdf") -> "pdf"
                    mime.startsWith("image/") -> "jpg"
                    mime.startsWith("video/") -> "mp4"
                    else -> "bin"
                }
            }
            SelectedMediaInfo(
                displayName = name.substringBeforeLast('.').ifBlank { name },
                sizeBytes = size,
                mimeType = mime,
                extension = ext
            )
        }
    }

    suspend fun copyUriToTempFile(uri: Uri, prefix: String, extension: String): Result<File> =
        withContext(Dispatchers.IO) {
            val ctx = context ?: return@withContext Result.failure(IllegalStateException("Context required"))
            runCatching {
                val dir = File(ctx.cacheDir, "upload_tmp").apply { mkdirs() }
                val safeExt = extension.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "bin" }
                val safePrefix = prefix.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "media" }
                val target = File(dir, "${safePrefix}_${System.currentTimeMillis()}.$safeExt")
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output, bufferSize = 256 * 1024)
                        output.flush()
                    }
                } ?: error("Cannot read selected file")
                require(target.length() > 0L) { "Empty file" }
                target
            }
        }

    suspend fun createTinyImageThumbBase64(
        uri: Uri,
        maxWidthPx: Int = 520,
        quality: Int = 84,
        maxBase64Chars: Int = 58_000
    ): String =
        withContext(Dispatchers.IO) {
            val ctx = context ?: return@withContext ""
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching ""
                var sample = 1
                while (bounds.outWidth / sample > maxWidthPx * 2) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val source = ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching ""

                val widthSteps = listOf(maxWidthPx, 460, 400, 340, 280, 220)
                    .map { it.coerceAtMost(source.width).coerceAtLeast(1) }
                    .distinct()
                val qualitySteps = listOf(quality, 78, 70, 62, 52, 42, 32)
                    .map { it.coerceIn(18, 92) }
                    .distinct()

                try {
                    for (targetW in widthSteps) {
                        val ratio = source.height.toFloat() / source.width.toFloat().coerceAtLeast(1f)
                        val targetH = (targetW * ratio).toInt().coerceAtLeast(1)
                        val scaled = if (targetW < source.width) {
                            Bitmap.createScaledBitmap(source, targetW, targetH, true)
                        } else source
                        try {
                            for (q in qualitySteps) {
                                val baos = ByteArrayOutputStream()
                                scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
                                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                                if (encoded.length <= maxBase64Chars) {
                                    return@runCatching encoded
                                }
                            }
                        } finally {
                            if (scaled !== source) scaled.recycle()
                        }
                    }
                    ""
                } finally {
                    source.recycle()
                }
            }.getOrDefault("")
        }

    suspend fun createCompressedImageFile(uri: Uri, maxSidePx: Int = 1080, quality: Int = 78): Result<File> =
        withContext(Dispatchers.IO) {
            val ctx = context ?: return@withContext Result.failure(IllegalStateException("Context required"))
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Invalid image")
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSidePx * 2) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: error("Cannot decode image")
                val maxSide = maxOf(decoded.width, decoded.height).toFloat().coerceAtLeast(1f)
                val scale = (maxSidePx.toFloat() / maxSide).coerceAtMost(1f)
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else decoded
                val dir = File(ctx.cacheDir, "upload_tmp").apply { mkdirs() }
                val target = File(dir, "img_${System.currentTimeMillis()}.jpg")
                FileOutputStream(target).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    out.flush()
                }
                scaled.recycle()
                target
            }
        }

    fun getMediaCacheFile(cacheKey: String, extension: String): File {
        val ctx = checkNotNull(context) { "Context required for media cache" }
        val baseDir = File(ctx.filesDir, "media_cache").apply { mkdirs() }
        val safeKey = cacheKey.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(80).ifBlank { "media" }
        val safeExt = extension.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "bin" }
        val candidate = File(baseDir, "${safeKey}.$safeExt")
        val baseCanonical = baseDir.canonicalPath + File.separator
        require(candidate.canonicalPath.startsWith(baseCanonical)) { "Invalid cache path" }
        return candidate
    }

    fun hasMediaCache(cacheKey: String, extension: String): Boolean {
        if (context == null) return false
        val f = runCatching { getMediaCacheFile(cacheKey, extension) }.getOrNull() ?: return false
        return f.exists() && f.length() > 0L
    }

    fun removeMediaCache(cacheKey: String, extension: String) {
        if (context == null) return
        runCatching {
            val f = getMediaCacheFile(cacheKey, extension)
            if (f.exists()) f.delete()
        }
    }

    suspend fun downloadPdfToFile(
        secureUrl: String,
        destFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = downloadRawMediaToFile(
        secureUrl = secureUrl,
        destFile = destFile,
        validatePdfHeader = true,
        onProgress = onProgress
    )

    suspend fun downloadRawMediaToFile(
        secureUrl: String,
        destFile: File,
        validatePdfHeader: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(isAllowedCloudinaryRawUrl(secureUrl)) { "Blocked non-Cloudinary media URL" }
            destFile.parentFile?.mkdirs()
            val tempFile = File(destFile.parentFile, "${destFile.name}.part")

            val request = Request.Builder()
                .url(secureUrl)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("Empty media response")
                val contentLength = body.contentLength()
                var totalRead = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            totalRead += read
                            if (contentLength > 0L) {
                                onProgress((totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (tempFile.length() <= 0L) {
                tempFile.delete()
                throw IOException("Downloaded file is empty")
            }
            if (validatePdfHeader && !hasPdfMagicHeader(tempFile)) {
                tempFile.delete()
                throw IOException("Downloaded file is not a valid PDF")
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            destFile
        }
    }

    /**
     * Option 1: Renders EVERY page of a local PDF into crisp compressed JPEGs (~80–150 KB each)
     * and uploads each page individually to Cloudinary `raw/upload`.
     * Completely bypasses Cloudinary's 10 MB per-file limit, even for huge illustrated books!
     */
    suspend fun renderAndUploadPdfPages(
        pdfFile: File,
        folder: String = "mashyguu_book_pages",
        targetWidthPx: Int = 1080,
        jpegQuality: Int = 78,
        uniquePrefix: String = "",
        onPageProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured) throw CloudinaryConfigurationException("CLOUDINARY_NOT_CONFIGURED")
            val ctx = context ?: throw IllegalStateException("Context required")
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val urls = mutableListOf<String>()
            val safePrefix = uniquePrefix.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(24)
                .ifBlank { "b${System.currentTimeMillis().toString(36)}" }
            val runTag = java.util.UUID.randomUUID().toString().replace("-", "").take(6)
            val tempDir = File(ctx.cacheDir, "pdf_pages_up_${safePrefix}_$runTag").apply { mkdirs() }
            try {
                PdfRenderer(pfd).use { renderer ->
                    val total = renderer.pageCount
                    require(total > 0) { "PDF has 0 pages" }
                    for (idx in 0 until total) {
                        val pageFile = File(tempDir, "${safePrefix}_p${idx}_${runTag}.jpg")
                        renderer.openPage(idx).use { page ->
                            val scale = targetWidthPx.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val w = targetWidthPx.coerceIn(480, 1440)
                            val h = (page.height * scale).toInt().coerceIn(480, 2600)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            try {
                                val canvas = Canvas(bmp)
                                canvas.drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                FileOutputStream(pageFile).use { out ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                                }
                            } finally {
                                bmp.recycle()
                            }
                        }
                        var uploadedUrl: String? = null
                        var lastErr: Throwable? = null
                        repeat(2) {
                            if (uploadedUrl == null) {
                                val res = uploadRawFile(pageFile, "image/jpeg", folder)
                                if (res.isSuccess) uploadedUrl = res.getOrThrow().secureUrl
                                else lastErr = res.exceptionOrNull()
                            }
                        }
                        pageFile.delete()
                        val finalUrl = uploadedUrl ?: throw (lastErr ?: IOException("Page $idx upload failed"))
                        urls.add(finalUrl)
                        onPageProgress(idx + 1, total)
                    }
                }
            } finally {
                runCatching { pfd.close() }
                runCatching { tempDir.deleteRecursively() }
            }
            urls
        }
    }

    /**
     * Splits a large video (> 7 MB) into <= 7 MB binary segments and uploads each to Cloudinary
     * `raw/upload` with retry, bypassing Cloudinary's 10 MB single-file free limit.
     */
    suspend fun uploadChunkedFile(
        file: File,
        folder: String = "mashyguu_video_chunks",
        chunkSizeBytes: Int = CHUNK_SIZE_BYTES,
        uniquePrefix: String = "",
        onChunkProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured) throw CloudinaryConfigurationException("CLOUDINARY_NOT_CONFIGURED")
            val ctx = context ?: throw IllegalStateException("Context required")
            val totalLen = file.length()
            require(totalLen > 0L) { "Empty file" }
            val totalChunks = ((totalLen + chunkSizeBytes - 1L) / chunkSizeBytes).toInt().coerceAtLeast(1)
            val safePrefix = uniquePrefix.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(24)
                .ifBlank { "v${System.currentTimeMillis().toString(36)}" }
            val runTag = java.util.UUID.randomUUID().toString().replace("-", "").take(6)
            val tempDir = File(ctx.cacheDir, "vid_chunks_${safePrefix}_$runTag").apply { mkdirs() }
            val urls = mutableListOf<String>()
            try {
                val buf = ByteArray(64 * 1024)
                FileInputStream(file).use { input ->
                    for (idx in 0 until totalChunks) {
                        val partFile = File(tempDir, "${safePrefix}_c${idx}_${runTag}.bin")
                        var remaining = chunkSizeBytes.toLong()
                        FileOutputStream(partFile).use { out ->
                            while (remaining > 0L) {
                                val toRead = minOf(remaining, buf.size.toLong()).toInt()
                                val read = input.read(buf, 0, toRead)
                                if (read == -1) break
                                out.write(buf, 0, read)
                                remaining -= read
                            }
                        }
                        var uploadedUrl: String? = null
                        var lastErr: Throwable? = null
                        repeat(2) {
                            if (uploadedUrl == null) {
                                val res = uploadRawFile(partFile, "application/octet-stream", folder)
                                if (res.isSuccess) uploadedUrl = res.getOrThrow().secureUrl
                                else lastErr = res.exceptionOrNull()
                            }
                        }
                        partFile.delete()
                        urls.add(uploadedUrl ?: throw (lastErr ?: IOException("Chunk $idx upload failed")))
                        onChunkProgress(idx + 1, totalChunks)
                    }
                }
            } finally {
                runCatching { tempDir.deleteRecursively() }
            }
            urls
        }
    }

    /**
     * Downloads all ordered chunk URLs and merges them seamlessly into a single cached MP4 file.
     */
    suspend fun downloadAndAssembleChunks(
        chunkUrls: List<String>,
        destFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(chunkUrls.isNotEmpty()) { "No chunks" }
            destFile.parentFile?.mkdirs()
            val tempFile = File(destFile.parentFile, "${destFile.name}.assembling")
            if (tempFile.exists()) tempFile.delete()
            FileOutputStream(tempFile).use { merged ->
                val buf = ByteArray(32 * 1024)
                chunkUrls.forEachIndexed { idx, url ->
                    require(isAllowedCloudinaryRawUrl(url)) { "Blocked non-Cloudinary chunk URL" }
                    val req = Request.Builder().url(url).get().build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IOException("Chunk download HTTP ${resp.code}")
                        val body = resp.body ?: throw IOException("Empty chunk body")
                        body.byteStream().use { input ->
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                merged.write(buf, 0, read)
                            }
                        }
                    }
                    onProgress((idx + 1).toFloat() / chunkUrls.size.toFloat())
                }
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            destFile
        }
    }

    /**
     * High-clarity QR code Base64 thumbnail guaranteed to fit Firestore's 60,000 char rule.
     */
    suspend fun createQrThumbBase64(uri: Uri): String = withContext(Dispatchers.IO) {
        val qualities = listOf(82, 70, 58, 45)
        val widths = listOf(420, 360, 300)
        for (w in widths) {
            for (q in qualities) {
                val b64 = createTinyImageThumbBase64(uri, maxWidthPx = w, quality = q)
                if (b64.isNotBlank() && b64.length <= 58_000) return@withContext b64
            }
        }
        createTinyImageThumbBase64(uri, maxWidthPx = 240, quality = 40)
    }

    private fun hasPdfMagicHeader(file: File): Boolean {
        return runCatching {
            val header = ByteArray(5)
            FileInputStream(file).use { input ->
                if (input.read(header) < 4) return false
            }
            String(header, 0, 4, Charsets.US_ASCII) == "%PDF"
        }.getOrDefault(false)
    }

    private class ProgressFileRequestBody(
        private val file: File,
        private val contentType: MediaType,
        private val onProgress: (Long) -> Unit
    ) : RequestBody() {
        override fun contentType(): MediaType = contentType
        override fun contentLength(): Long = file.length()
        override fun writeTo(sink: BufferedSink) {
            val buffer = ByteArray(32 * 1024)
            var uploaded = 0L
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    sink.write(buffer, 0, read)
                    uploaded += read
                    onProgress(uploaded)
                }
            }
        }
    }

    companion object {
        private val CLOUD_NAME_REGEX = Regex("^[a-zA-Z0-9_-]{2,64}$")
        const val FREE_TIER_MAX_BYTES = 10L * 1024L * 1024L // 10 MB Cloudinary free raw upload limit
        const val CHUNK_SIZE_BYTES = 7 * 1024 * 1024 // 7 MB safe segment size
        const val MAX_UPLOAD_BYTES = 2048L * 1024L * 1024L // 2 GB max for long videos / Drive fallback
    }
}
