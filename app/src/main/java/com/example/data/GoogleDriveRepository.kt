package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit

const val GOOGLE_DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive"
const val GOOGLE_DRIVE_APP_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

enum class DriveFolderTarget(val key: String, val defaultFolderName: String, val mediaTypeTag: String) {
    VIDEO("video", "ChempionMen Videos", "video"),
    PDF("pdf", "ChempionMen PDFs", "pdf"),
    AUDIO("audio", "ChempionMen Audio", "audio")
}

data class DriveFileSummary(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val webViewLink: String
)

/**
 * Multi-Admin Google Drive storage helper (Takrir-style pure resumable engine):
 * - Parses Drive file/folder IDs from any share link
 * - Supports separate saved folders per media type (Videos, PDFs, Audio)
 * - Performs pure `uploadType=resumable` chunked uploads directly from Android Uri/File (no multipart!)
 * - Uses safe 4 MB chunks (1 MB / 512 KB OOM fallback), HTTP/1.1 upload client, live MB/s speed, Range 308 probe/resume & 401/403 token refresh
 * - Tags uploaded files with `appProperties` for 1000-item Drive listing/sync
 * - Grants public reader permission so app users can view/stream directly
 */
class GoogleDriveRepository(
    private val context: Context
) {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Dedicated streaming upload client: disables automatic body replay (`retryOnConnectionFailure(false)`)
     * and extends timeouts so huge files (up to 10 GB) never stall or double-stream a one-shot body.
     */
    private val uploadClient: OkHttpClient by lazy {
        client.newBuilder()
            .retryOnConnectionFailure(false)
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .writeTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    companion object {
        private val FILE_ID_PATTERNS = listOf(
            Regex("""/file/d/([a-zA-Z0-9_-]{10,})"""),
            Regex("""/folders/([a-zA-Z0-9_-]{10,})"""),
            Regex("""[?&]id=([a-zA-Z0-9_-]{10,})"""),
            Regex("""^([a-zA-Z0-9_-]{18,64})$""")
        )

        fun extractDriveId(input: String): String {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return ""
            for (pattern in FILE_ID_PATTERNS) {
                val match = pattern.find(trimmed)
                if (match != null) return match.groupValues[1]
            }
            return ""
        }

        fun buildDownloadUrl(fileId: String): String =
            "https://drive.google.com/uc?export=download&confirm=t&id=${fileId.trim()}"

        fun buildStreamUrl(fileId: String): String =
            "https://drive.usercontent.google.com/download?id=${fileId.trim()}&export=download&confirm=t"

        fun buildPreviewUrl(fileId: String): String =
            "https://drive.google.com/file/d/${fileId.trim()}/view"

        fun isDriveUrl(url: String): Boolean {
            val u = url.trim().lowercase()
            return u.startsWith("https://drive.google.com/") ||
                u.startsWith("https://www.googleapis.com/drive/") ||
                u.startsWith("https://lh3.googleusercontent.com/")
        }
    }

    /**
     * Downloads a public Google Drive file into [destFile], handling Drive's HTML
     * virus-scan warning page for larger files (e.g., big PDFs, long videos, audio).
     */
    suspend fun downloadDriveFile(
        fileIdOrUrl: String,
        destFile: File,
        validatePdfHeader: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val fileId = extractDriveId(fileIdOrUrl)
            val primaryUrl = if (fileId.isNotBlank()) buildDownloadUrl(fileId) else fileIdOrUrl.trim()
            require(primaryUrl.startsWith("https://")) { "Invalid Google Drive URL" }

            destFile.parentFile?.mkdirs()
            val tempFile = File(destFile.parentFile, "${destFile.name}.drv.part")

            fun executeToTemp(url: String, cookieHeader: String? = null): Pair<Boolean, String?> {
                val reqBuilder = Request.Builder().url(url).get()
                if (!cookieHeader.isNullOrBlank()) reqBuilder.header("Cookie", cookieHeader)
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("Drive HTTP ${resp.code}")
                    val body = resp.body ?: throw IOException("Empty Drive response")
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    val cookies = resp.headers("Set-Cookie").joinToString("; ") { it.substringBefore(';') }

                    if (contentType.contains("text/html")) {
                        val html = body.string()
                        // Parse confirmation token if Google shows the large-file warning page
                        val uuidMatch = Regex("""name="uuid"\s+value="([^"]+)"""").find(html)
                        val confirmMatch = Regex("""confirm=([0-9A-Za-z_-]+)""").find(html)
                        val nextUrl = when {
                            fileId.isNotBlank() && uuidMatch != null ->
                                "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t&uuid=${uuidMatch.groupValues[1]}"
                            fileId.isNotBlank() && confirmMatch != null ->
                                "https://drive.google.com/uc?export=download&confirm=${confirmMatch.groupValues[1]}&id=$fileId"
                            else -> null
                        }
                        return false to (if (nextUrl != null) "$nextUrl||$cookies" else null)
                    }

                    val contentLength = body.contentLength()
                    var totalRead = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                                totalRead += read
                                if (contentLength > 0L) {
                                    onProgress((totalRead.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                            output.flush()
                        }
                    }
                    return true to null
                }
            }

            var (ok, redirectData) = executeToTemp(primaryUrl)
            if (!ok && redirectData != null) {
                val (nextUrl, cookies) = redirectData.split("||", limit = 2).let {
                    it[0] to it.getOrNull(1)
                }
                ok = executeToTemp(nextUrl, cookies).first
            }
            if (!ok && fileId.isNotBlank()) {
                // Fallback directly to drive.usercontent.google.com endpoint
                ok = executeToTemp("https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t").first
            }
            check(ok && tempFile.exists() && tempFile.length() > 0L) {
                "Google Drive файлын жүктөп болгон жок. Шилтеме 'баарына ачык' экенин текшериңиз."
            }
            if (validatePdfHeader) {
                val header = ByteArray(5)
                tempFile.inputStream().use { it.read(header) }
                val sig = String(header, Charsets.US_ASCII)
                if (!sig.startsWith("%PDF-")) {
                    tempFile.delete()
                    throw IOException("Бул файл PDF эмес же Google Дискте жабык.")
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
     * Finds or creates a folder in the connected Google Drive account.
     * Throws clear 401/403 errors if the token expired or Drive API is not enabled/permitted.
     */
    suspend fun ensureFolder(accessToken: String, folderName: String): Result<DriveFileSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanName = folderName.trim().ifBlank { "ChempionMen" }.take(80)
                val escaped = cleanName.replace("'", "\\'")
                val query = URLEncoder.encode(
                    "mimeType='application/vnd.google-apps.folder' and name='$escaped' and trashed=false",
                    "UTF-8"
                )
                val searchReq = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$query&spaces=drive&fields=files(id,name,mimeType,webViewLink)&pageSize=5")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(searchReq).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (resp.code == 401) {
                        throw IOException("Google Drive токени эскирген (401). Кайра туташтырыңыз.")
                    }
                    if (resp.code == 403) {
                        throw IOException(formatDriveHttpError(403, text))
                    }
                    if (resp.isSuccessful) {
                        val json = JSONObject(text)
                        val files = json.optJSONArray("files") ?: JSONArray()
                        if (files.length() > 0) {
                            val obj = files.getJSONObject(0)
                            return@runCatching DriveFileSummary(
                                id = obj.getString("id"),
                                name = obj.optString("name", cleanName),
                                mimeType = obj.optString("mimeType", "application/vnd.google-apps.folder"),
                                sizeBytes = 0L,
                                webViewLink = obj.optString("webViewLink", "")
                            )
                        }
                    }
                }

                createFolder(accessToken, cleanName, parentFolderId = null).getOrThrow()
            }
        }

    /**
     * Lists child folders inside [parentFolderId] (or My Drive root when null/blank/"root").
     */
    suspend fun listSubfolders(
        accessToken: String,
        parentFolderId: String?
    ): Result<List<DriveFileSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val parent = parentFolderId?.trim()?.takeIf { it.isNotBlank() } ?: "root"
            val rawQ = "mimeType='application/vnd.google-apps.folder' and trashed=false and '$parent' in parents"
            val encodedQ = URLEncoder.encode(rawQ, "UTF-8")

            fun executeList(orderBy: String): Pair<Int, String> {
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&spaces=drive&pageSize=1000&orderBy=$orderBy&fields=files(id,name,mimeType,webViewLink)")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                return client.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }

            var (code, body) = executeList("name_natural")
            if (code == 400) {
                val fallback = executeList("name")
                code = fallback.first
                body = fallback.second
            }
            if (code !in 200..299) {
                throw IOException(formatDriveHttpError(code, body))
            }
            val arr = JSONObject(body).optJSONArray("files") ?: JSONArray()
            val list = mutableListOf<DriveFileSummary>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    DriveFileSummary(
                        id = obj.getString("id"),
                        name = obj.optString("name", "Folder"),
                        mimeType = obj.optString("mimeType", "application/vnd.google-apps.folder"),
                        sizeBytes = 0L,
                        webViewLink = obj.optString("webViewLink", "https://drive.google.com/drive/folders/${obj.getString("id")}")
                    )
                )
            }
            list
        }
    }

    /**
     * Creates a new Google Drive folder inside [parentFolderId] (or My Drive root when null/blank/"root").
     */
    suspend fun createFolder(
        accessToken: String,
        folderName: String,
        parentFolderId: String?
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = folderName.trim().ifBlank { "ChempionMen" }.take(80)
            val parent = parentFolderId?.trim()?.takeIf { it.isNotBlank() && !it.equals("root", ignoreCase = true) }
            val meta = JSONObject().apply {
                put("name", cleanName)
                put("mimeType", "application/vnd.google-apps.folder")
                if (parent != null) {
                    put("parents", JSONArray().put(parent))
                }
            }
            val createReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files?fields=id,name,mimeType,webViewLink")
                .header("Authorization", "Bearer $accessToken")
                .header("Content-Type", "application/json; charset=UTF-8")
                .post(meta.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .build()
            client.newCall(createReq).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException(formatDriveHttpError(resp.code, text))
                }
                val obj = JSONObject(text)
                val id = obj.getString("id")
                DriveFileSummary(
                    id = id,
                    name = obj.optString("name", cleanName),
                    mimeType = obj.optString("mimeType", "application/vnd.google-apps.folder"),
                    sizeBytes = 0L,
                    webViewLink = obj.optString("webViewLink", "https://drive.google.com/drive/folders/$id")
                )
            }
        }
    }

    private fun formatDriveHttpError(code: Int, body: String): String {
        val reason = runCatching {
            val errObj = JSONObject(body).optJSONObject("error")
            val msg = errObj?.optString("message").orEmpty()
            val status = errObj?.optString("status").orEmpty()
            val detail = errObj?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason").orEmpty()
            listOf(status, detail, msg).filter { it.isNotBlank() }.distinct().joinToString(": ")
        }.getOrDefault(body.replace(Regex("[\r\n]+"), " ").trim().take(180))
        return when (code) {
            401 -> "Google Drive токени эскирген (401). Кайра туташтырыңыз."
            403 -> "Google Drive 403 (${reason.ifBlank { "уруксат жок" }}). Drive API күйгүзүлгөнүн жана аккаунт туташтырылганын текшериңиз."
            else -> "Google Drive ($code): ${reason.take(180)}"
        }
    }

    /**
     * Uploads using the saved folder ID when possible. If that folder belongs to another account,
     * was deleted, or returns 403/404 under `drive.file`, automatically creates/uses the current
     * account's own folder (or Drive root as last resort) so uploads never stall with folder 403.
     */
    private fun normalizeMimeType(raw: String, displayName: String = "", mediaTypeTag: String = ""): String {
        val base = raw.substringBefore(';').trim().lowercase()
        if (base.contains('/') && base.length in 3..120 && base != "application/octet-stream") {
            return base
        }
        val lowerName = displayName.lowercase()
        return when {
            lowerName.endsWith(".webm") -> "video/webm"
            lowerName.endsWith(".mov") -> "video/quicktime"
            lowerName.endsWith(".mkv") -> "video/x-matroska"
            lowerName.endsWith(".mp4") || lowerName.endsWith(".m4v") -> "video/mp4"
            lowerName.endsWith(".pdf") -> "application/pdf"
            lowerName.endsWith(".mp3") -> "audio/mpeg"
            lowerName.endsWith(".m4a") -> "audio/mp4"
            lowerName.endsWith(".wav") -> "audio/wav"
            lowerName.endsWith(".ogg") -> "audio/ogg"
            mediaTypeTag == "video" -> "video/mp4"
            mediaTypeTag == "pdf" -> "application/pdf"
            mediaTypeTag == "audio" -> "audio/mpeg"
            base.contains('/') && base.length in 3..120 -> base
            else -> "application/octet-stream"
        }
    }

    private fun truncateUtf8(raw: String, maxBytes: Int): String {
        if (maxBytes <= 0 || raw.isEmpty()) return ""
        val sb = StringBuilder()
        var used = 0
        var i = 0
        while (i < raw.length) {
            val cp = raw.codePointAt(i)
            val charCount = Character.charCount(cp)
            val byteLen = when {
                cp <= 0x7F -> 1
                cp <= 0x7FF -> 2
                cp <= 0xFFFF -> 3
                else -> 4
            }
            if (used + byteLen > maxBytes) break
            sb.appendCodePoint(cp)
            used += byteLen
            i += charCount
        }
        return sb.toString()
    }

    private fun buildDriveMetadataJson(
        displayName: String,
        safeMime: String,
        folderId: String?,
        mediaTypeTag: String = "video"
    ): JSONObject {
        val sanitized = displayName
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace('/', '_')
            .replace('\\', '_')
            .trim()
        val cleanName = sanitized.ifBlank { "media" }.take(120)
        return JSONObject().apply {
            put("name", cleanName)
            if (!folderId.isNullOrBlank() && !folderId.trim().equals("root", ignoreCase = true)) {
                put("parents", JSONArray().put(folderId.trim()))
            }
            if (safeMime.isNotBlank()) {
                put("mimeType", safeMime)
            }
            put("appProperties", JSONObject().apply {
                put("chempionmen", "1")
                put("mediaType", truncateUtf8(mediaTypeTag.trim(), 24))
                put("title", truncateUtf8(cleanName, 100))
            })
        }
    }

    suspend fun uploadWithFolderRecovery(
        accessToken: String,
        file: File,
        mimeType: String,
        displayName: String,
        savedFolderId: String?,
        fallbackFolderName: String = "ChempionMen",
        mediaTypeTag: String = "pdf",
        onFolderRecovered: (DriveFileSummary) -> Unit = {},
        onTokenRefresh: (suspend () -> String?)? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        var activeToken = accessToken
        val cleanSaved = savedFolderId?.trim()?.takeIf { it.isNotBlank() }
        // First attempt with saved folder (or auto-create folder if none saved)
        val initialFolderId = if (cleanSaved != null) {
            cleanSaved
        } else {
            val ensured = ensureFolder(activeToken, fallbackFolderName).getOrNull()
            if (ensured != null) {
                onFolderRecovered(ensured)
                ensured.id
            } else null
        }

        val firstAttempt = uploadFileResumable(
            accessToken = activeToken,
            file = file,
            mimeType = mimeType,
            displayName = displayName,
            folderId = initialFolderId,
            mediaTypeTag = mediaTypeTag,
            onTokenRefresh = {
                onTokenRefresh?.invoke()?.also { activeToken = it }
            },
            onProgress = onProgress
        )
        if (firstAttempt.isSuccess) return@withContext firstAttempt

        val errMsg = firstAttempt.exceptionOrNull()?.message.orEmpty()
        val isFolderIssue = initialFolderId != null && (
            errMsg.contains("403") ||
                errMsg.contains("404") ||
                errMsg.contains("insufficientFilePermissions", ignoreCase = true) ||
                errMsg.contains("notFound", ignoreCase = true) ||
                errMsg.contains("appNotAuthorizedToFile", ignoreCase = true)
            )
        if (!isFolderIssue) return@withContext firstAttempt

        // Create a fresh folder owned by this app & current account and retry
        val recoveredFolder = ensureFolder(activeToken, fallbackFolderName).getOrNull()
        if (recoveredFolder != null && recoveredFolder.id != initialFolderId) {
            onFolderRecovered(recoveredFolder)
            val retryInNewFolder = uploadFileResumable(
                accessToken = activeToken,
                file = file,
                mimeType = mimeType,
                displayName = displayName,
                folderId = recoveredFolder.id,
                mediaTypeTag = mediaTypeTag,
                onTokenRefresh = {
                    onTokenRefresh?.invoke()?.also { activeToken = it }
                },
                onProgress = onProgress
            )
            if (retryInNewFolder.isSuccess) return@withContext retryInNewFolder
        }

        // Last resort: upload directly to current account's Drive root (no parents restriction)
        uploadFileResumable(
            accessToken = activeToken,
            file = file,
            mimeType = mimeType,
            displayName = displayName,
            folderId = null,
            mediaTypeTag = mediaTypeTag,
            onTokenRefresh = {
                onTokenRefresh?.invoke()?.also { activeToken = it }
            },
            onProgress = onProgress
        )
    }

    /**
     * Pure Takrir-style resumable upload directly from an Android content [uri] (PDFs, Videos up to 10 GB, Audio).
     * Automatically refreshes expired tokens and recovers if the saved folder returns 403/404.
     */
    suspend fun uploadUriWithFolderRecovery(
        accessToken: String,
        uri: Uri,
        knownSizeBytes: Long,
        mimeType: String,
        displayName: String,
        savedFolderId: String?,
        fallbackFolderName: String = "ChempionMen",
        mediaTypeTag: String = "video",
        onFolderRecovered: (DriveFileSummary) -> Unit = {},
        onTokenRefresh: (suspend () -> String?)? = null,
        onStats: (progress: Float, bytesSent: Long, totalBytes: Long, speedBytesPerSec: Double) -> Unit = { _, _, _, _ -> }
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        var activeToken = accessToken
        val cleanSaved = savedFolderId?.trim()?.takeIf { it.isNotBlank() }
        val initialFolderId = if (cleanSaved != null) {
            cleanSaved
        } else {
            val ensured = ensureFolder(activeToken, fallbackFolderName).getOrNull()
            if (ensured != null) {
                onFolderRecovered(ensured)
                ensured.id
            } else null
        }

        val firstAttempt = uploadUriResumable(
            accessToken = activeToken,
            uri = uri,
            knownSizeBytes = knownSizeBytes,
            mimeType = mimeType,
            displayName = displayName,
            folderId = initialFolderId,
            mediaTypeTag = mediaTypeTag,
            onTokenRefresh = {
                onTokenRefresh?.invoke()?.also { activeToken = it }
            },
            onStats = onStats
        )
        if (firstAttempt.isSuccess) return@withContext firstAttempt

        val errMsg = firstAttempt.exceptionOrNull()?.message.orEmpty()
        val isFolderIssue = initialFolderId != null && (
            errMsg.contains("403") ||
                errMsg.contains("404") ||
                errMsg.contains("insufficientFilePermissions", ignoreCase = true) ||
                errMsg.contains("notFound", ignoreCase = true) ||
                errMsg.contains("appNotAuthorizedToFile", ignoreCase = true)
            )
        if (!isFolderIssue) return@withContext firstAttempt

        val recoveredFolder = ensureFolder(activeToken, fallbackFolderName).getOrNull()
        if (recoveredFolder != null && recoveredFolder.id != initialFolderId) {
            onFolderRecovered(recoveredFolder)
            val retryInNewFolder = uploadUriResumable(
                accessToken = activeToken,
                uri = uri,
                knownSizeBytes = knownSizeBytes,
                mimeType = mimeType,
                displayName = displayName,
                folderId = recoveredFolder.id,
                mediaTypeTag = mediaTypeTag,
                onTokenRefresh = {
                    onTokenRefresh?.invoke()?.also { activeToken = it }
                },
                onStats = onStats
            )
            if (retryInNewFolder.isSuccess) return@withContext retryInNewFolder
        }

        uploadUriResumable(
            accessToken = activeToken,
            uri = uri,
            knownSizeBytes = knownSizeBytes,
            mimeType = mimeType,
            displayName = displayName,
            folderId = null,
            mediaTypeTag = mediaTypeTag,
            onTokenRefresh = {
                onTokenRefresh?.invoke()?.also { activeToken = it }
            },
            onStats = onStats
        )
    }

    /**
     * Parses `Range: bytes=0-8388607` from a Google Drive 308 Resume Incomplete response.
     */
    private fun parseRangeNextByte(rangeHeader: String?): Long? {
        if (rangeHeader.isNullOrBlank()) return null
        val m = Regex("""bytes=0-(\d+)""", RegexOption.IGNORE_CASE).find(rangeHeader) ?: return null
        return m.groupValues[1].toLongOrNull()?.plus(1L)
    }

    /**
     * Queries Google Drive for the current committed byte offset of an interrupted resumable upload.
     */
    private fun probeResumableOffset(
        uploadUrl: String,
        token: String,
        totalSize: Long
    ): Pair<Long?, JSONObject?> {
        return runCatching {
            val rangeTotal = if (totalSize > 0L) totalSize.toString() else "*"
            val probeReq = Request.Builder()
                .url(uploadUrl)
                .header("Authorization", "Bearer $token")
                .header("Content-Range", "bytes */$rangeTotal")
                .put(ByteArray(0).toRequestBody(null))
                .build()
            uploadClient.newCall(probeReq).execute().use { resp ->
                when (resp.code) {
                    308 -> parseRangeNextByte(resp.header("Range")) to null
                    200, 201 -> maxOf(totalSize, 0L) to JSONObject(resp.body?.string().orEmpty())
                    else -> null to null
                }
            }
        }.getOrDefault(null to null)
    }

    private fun sliceRequestBody(
        buffer: ByteArray,
        length: Int,
        mediaType: MediaType,
        onBytesWritten: (Int) -> Unit = {}
    ): RequestBody = object : RequestBody() {
        override fun contentType(): MediaType = mediaType
        override fun contentLength(): Long = length.toLong()
        override fun isOneShot(): Boolean = true
        override fun writeTo(sink: BufferedSink) {
            val step = 64 * 1024
            var pos = 0
            var lastEmitMs = 0L
            while (pos < length) {
                val writeLen = minOf(step, length - pos)
                sink.write(buffer, pos, writeLen)
                pos += writeLen
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastEmitMs >= 150L || pos >= length) {
                    lastEmitMs = nowMs
                    onBytesWritten(pos)
                }
            }
        }
    }

    private fun resolveUriLength(uri: Uri, hint: Long): Long {
        if (hint > 0L) return hint
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length > 0L) return afd.length
            }
        }
        return -1L
    }

    private suspend fun initiateResumableSession(
        accessToken: String,
        displayName: String,
        safeMime: String,
        totalSize: Long,
        folderId: String?,
        mediaTypeTag: String = "video",
        onTokenRefresh: (suspend () -> String?)?
    ): Pair<String, String> {
        var activeToken = accessToken
        var refreshed = false
        val meta = buildDriveMetadataJson(displayName, safeMime, folderId, mediaTypeTag)
        repeat(2) {
            val initReq = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,mimeType,size,webViewLink,webContentLink,createdTime,parents")
                .header("Authorization", "Bearer $activeToken")
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("X-Upload-Content-Type", safeMime)
                .apply {
                    if (totalSize > 0L) header("X-Upload-Content-Length", totalSize.toString())
                }
                .post(meta.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .build()
            val location = uploadClient.newCall(initReq).execute().use { resp ->
                if ((resp.code == 401 || resp.code == 403) && !refreshed && onTokenRefresh != null) {
                    val nextTok = onTokenRefresh()
                    if (!nextTok.isNullOrBlank()) {
                        refreshed = true
                        activeToken = nextTok
                        return@use null
                    }
                }
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    throw IOException(formatDriveHttpError(resp.code, err))
                }
                resp.header("Location") ?: throw IOException("Drive missing resumable Location header")
            }
            if (location != null) return activeToken to location
        }
        throw IOException("Drive missing resumable Location header")
    }

    private suspend fun sendResumableChunked(
        initialToken: String,
        uploadUrl: String,
        safeMime: String,
        totalSize: Long,
        readChunkAt: (offset: Long, buffer: ByteArray, maxLen: Int) -> Int,
        onTokenRefresh: (suspend () -> String?)?,
        onStats: (progress: Float, bytesSent: Long, totalBytes: Long, speedBytesPerSec: Double) -> Unit
    ): Pair<String, JSONObject> {
        // Optimal Android streaming chunks (4 MB = 16 x 256 KB) with automatic OOM fallback: 4 MB -> 2 MB -> 1 MB -> 512 KB.
        val (chunkSize, buffer) = listOf(4 * 1024 * 1024, 2 * 1024 * 1024, 1024 * 1024, 512 * 1024)
            .firstNotNullOfOrNull { sz ->
                try {
                    sz to ByteArray(sz)
                } catch (_: OutOfMemoryError) {
                    null
                }
            } ?: (512 * 1024).let { it to ByteArray(it) }
        val normalizedMime = normalizeMimeType(safeMime)
        val mediaType = runCatching { normalizedMime.toMediaType() }
            .getOrDefault("application/octet-stream".toMediaType())
        var activeToken = initialToken
        var offset = 0L
        var createdJson: JSONObject? = null
        var refreshedOnChunk = false
        val startedAtNanos = System.nanoTime()

        fun emitStats(sent: Long) {
            val elapsedSec = ((System.nanoTime() - startedAtNanos).coerceAtLeast(1L)) / 1_000_000_000.0
            val speed = sent.toDouble() / elapsedSec
            val prog = if (totalSize > 0L) (sent.toFloat() / totalSize.toFloat()).coerceIn(0f, 0.99f) else 0f
            onStats(prog, sent, totalSize, speed)
        }

        while (totalSize <= 0L || offset < totalSize) {
            val toRead = if (totalSize > 0L) minOf(chunkSize.toLong(), totalSize - offset).toInt() else chunkSize
            val read = readChunkAt(offset, buffer, toRead)
            if (read <= 0) {
                if (offset > 0L && totalSize <= 0L && createdJson == null) {
                    val (_, doneJson) = probeResumableOffset(uploadUrl, activeToken, offset)
                    if (doneJson != null) {
                        createdJson = doneJson
                        val elapsedSec = ((System.nanoTime() - startedAtNanos).coerceAtLeast(1L)) / 1_000_000_000.0
                        onStats(1f, offset, offset, offset.toDouble() / elapsedSec)
                    }
                }
                break
            }
            val endByte = offset + read - 1L
            val isFinalUnknownChunk = totalSize <= 0L && read < toRead
            val effectiveTotal = when {
                totalSize > 0L -> totalSize
                isFinalUnknownChunk -> offset + read
                else -> -1L
            }
            val contentRangeTotal = if (effectiveTotal > 0L) effectiveTotal.toString() else "*"

            var attempt = 0
            var chunkDone = false
            var omitAuthHeader = false
            var lastErr: IOException? = null
            while (attempt < 8 && !chunkDone) {
                attempt += 1
                val reqBody = sliceRequestBody(buffer, read, mediaType) { written ->
                    val maxProg = if (effectiveTotal > 0L) (effectiveTotal - 1L).coerceAtLeast(0L) else offset + written.toLong()
                    emitStats(minOf(offset + written.toLong(), maxProg))
                }
                val putReq = Request.Builder()
                    .url(uploadUrl)
                    .apply {
                        if (!omitAuthHeader && activeToken.isNotBlank()) {
                            header("Authorization", "Bearer $activeToken")
                        }
                    }
                    .header("Content-Type", normalizedMime)
                    .header("Content-Range", "bytes $offset-$endByte/$contentRangeTotal")
                    .put(reqBody)
                    .build()
                try {
                    uploadClient.newCall(putReq).execute().use { resp ->
                        when (resp.code) {
                            308 -> {
                                // Drive may acknowledge only part of a chunk. Never jump to
                                // endByte + 1 unless Range or a status probe confirms those bytes.
                                val rawRange = resp.header("Range")
                                val acknowledgedNext = parseRangeNextByte(rawRange)
                                if (acknowledgedNext != null && acknowledgedNext > offset) {
                                    offset = if (totalSize > 0L) minOf(acknowledgedNext, totalSize) else acknowledgedNext
                                    emitStats(offset)
                                    chunkDone = true
                                } else {
                                    val probeTotal = if (totalSize > 0L) totalSize else if (effectiveTotal > 0L) effectiveTotal else -1L
                                    if (probeTotal > 0L) {
                                        val (probedOffset, doneJson) = probeResumableOffset(uploadUrl, activeToken, probeTotal)
                                        if (doneJson != null) {
                                            offset = probeTotal
                                            createdJson = doneJson
                                            val elapsedSec = ((System.nanoTime() - startedAtNanos).coerceAtLeast(1L)) / 1_000_000_000.0
                                            onStats(1f, offset, maxOf(probeTotal, offset), offset.toDouble() / elapsedSec)
                                            chunkDone = true
                                            return@use
                                        } else if (probedOffset != null && probedOffset > offset) {
                                            offset = if (totalSize > 0L) minOf(probedOffset, totalSize) else probedOffset
                                            emitStats(offset)
                                            chunkDone = true
                                            return@use
                                        }
                                    }
                                    lastErr = IOException("Google Drive upload жасалган байттарды ырастаган жок (308, Range=${rawRange ?: "none"}, offset=$offset).")
                                    if (attempt < 8) Thread.sleep(minOf(8000L, 1000L * attempt))
                                }
                            }
                            200, 201 -> {
                                offset = endByte + 1L
                                createdJson = JSONObject(resp.body?.string().orEmpty())
                                val elapsedSec = ((System.nanoTime() - startedAtNanos).coerceAtLeast(1L)) / 1_000_000_000.0
                                onStats(1f, offset, maxOf(totalSize, offset), offset.toDouble() / elapsedSec)
                                chunkDone = true
                            }
                            401, 403 -> {
                                val errBody = resp.body?.string().orEmpty()
                                if (!refreshedOnChunk && onTokenRefresh != null) {
                                    val nextTok = onTokenRefresh()
                                    if (!nextTok.isNullOrBlank()) {
                                        refreshedOnChunk = true
                                        activeToken = nextTok
                                        omitAuthHeader = false
                                        lastErr = IOException(formatDriveHttpError(resp.code, errBody))
                                        return@use
                                    }
                                }
                                if (!omitAuthHeader) {
                                    // Pre-authenticated resumable session URLs remain valid even if the bearer token expired mid-upload.
                                    omitAuthHeader = true
                                    lastErr = IOException(formatDriveHttpError(resp.code, errBody))
                                    return@use
                                }
                                throw IOException(formatDriveHttpError(resp.code, errBody))
                            }
                            500, 502, 503, 504 -> {
                                val errBody = resp.body?.string().orEmpty()
                                lastErr = IOException(formatDriveHttpError(resp.code, errBody))
                                if (attempt < 8 && totalSize > 0L) {
                                    val (probedOffset, doneJson) = probeResumableOffset(uploadUrl, activeToken, totalSize)
                                    if (doneJson != null) {
                                        offset = totalSize
                                        createdJson = doneJson
                                        val elapsedSec = ((System.nanoTime() - startedAtNanos).coerceAtLeast(1L)) / 1_000_000_000.0
                                        onStats(1f, totalSize, totalSize, totalSize.toDouble() / elapsedSec)
                                        chunkDone = true
                                    } else if (probedOffset != null && probedOffset > offset) {
                                        offset = minOf(probedOffset, totalSize)
                                        emitStats(offset)
                                        chunkDone = true
                                    } else {
                                        Thread.sleep(minOf(6000L, 900L * attempt))
                                    }
                                } else if (attempt < 8) {
                                    Thread.sleep(minOf(6000L, 900L * attempt))
                                }
                            }
                            else -> {
                                val err = resp.body?.string().orEmpty()
                                throw IOException(formatDriveHttpError(resp.code, err))
                            }
                        }
                    }
                } catch (io: IOException) {
                    lastErr = io
                    val msg = io.message.orEmpty()
                    if (attempt < 8 && !msg.contains("401") && !msg.contains("403") && !msg.contains("404")) {
                        if (totalSize > 0L) {
                            val (probedOffset, doneJson) = probeResumableOffset(uploadUrl, activeToken, totalSize)
                            if (doneJson != null) {
                                offset = totalSize
                                createdJson = doneJson
                                val elapsedSec = ((System.nanoTime() - startedAtNanos).coerceAtLeast(1L)) / 1_000_000_000.0
                                onStats(1f, totalSize, totalSize, totalSize.toDouble() / elapsedSec)
                                chunkDone = true
                                continue
                            } else if (probedOffset != null && probedOffset > offset) {
                                offset = minOf(probedOffset, totalSize)
                                emitStats(offset)
                                chunkDone = true
                                continue
                            }
                        }
                        Thread.sleep(minOf(6000L, 1000L * attempt))
                    } else {
                        throw io
                    }
                }
            }
            if (!chunkDone) throw (lastErr ?: IOException("Drive upload failed"))
        }

        val obj = createdJson ?: throw IOException("Drive upload did not finalize")
        return activeToken to obj
    }

    /**
     * Zero-copy direct [Uri] resumable upload (uses FileChannel seek when available, skips temp file copy!).
     */
    suspend fun uploadUriResumable(
        accessToken: String,
        uri: Uri,
        knownSizeBytes: Long,
        mimeType: String,
        displayName: String,
        folderId: String?,
        mediaTypeTag: String = "video",
        onTokenRefresh: (suspend () -> String?)? = null,
        onStats: (progress: Float, bytesSent: Long, totalBytes: Long, speedBytesPerSec: Double) -> Unit = { _, _, _, _ -> }
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val safeMime = normalizeMimeType(mimeType, displayName, mediaTypeTag)
            val totalSize = resolveUriLength(uri, knownSizeBytes)
            val (activeTokenInit, uploadUrl) = initiateResumableSession(
                accessToken = accessToken,
                displayName = displayName,
                safeMime = safeMime,
                totalSize = totalSize,
                folderId = folderId,
                mediaTypeTag = mediaTypeTag,
                onTokenRefresh = onTokenRefresh
            )

            // Try fast seekable FileDescriptor + FileChannel first
            val afd = runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r") }.getOrNull()
            val (finalToken, obj) = if (afd != null) {
                afd.use { descriptor ->
                    val realTotal = if (totalSize > 0L) totalSize else descriptor.length
                    val startOffset = descriptor.startOffset
                    FileInputStream(descriptor.fileDescriptor).use { fis ->
                        val channel = fis.channel
                        val isSeekable = runCatching {
                            channel.position(startOffset)
                            true
                        }.getOrDefault(false)

                        if (isSeekable && realTotal > 0L) {
                            var fallbackStream: java.io.InputStream? = null
                            var fallbackPos = 0L
                            var useFallback = false
                            try {
                                sendResumableChunked(
                                    initialToken = activeTokenInit,
                                    uploadUrl = uploadUrl,
                                    safeMime = safeMime,
                                    totalSize = realTotal,
                                    readChunkAt = { off, buf, maxLen ->
                                        var channelRead: Int? = null
                                        if (!useFallback) {
                                            try {
                                                channel.position(startOffset + off)
                                                var filled = 0
                                                while (filled < maxLen) {
                                                    val bb = ByteBuffer.wrap(buf, filled, maxLen - filled)
                                                    val r = channel.read(bb)
                                                    if (r <= 0) break
                                                    filled += r
                                                }
                                                channelRead = filled
                                            } catch (_: IOException) {
                                                useFallback = true
                                            }
                                        }
                                        if (channelRead != null) {
                                            channelRead
                                        } else {
                                            var cur = fallbackStream
                                            if (cur == null || off < fallbackPos) {
                                                runCatching { cur?.close() }
                                                cur = context.contentResolver.openInputStream(uri)
                                                    ?: throw IOException("Файлды окуп болгон жок.")
                                                fallbackStream = cur
                                                fallbackPos = 0L
                                            }
                                            while (fallbackPos < off) {
                                                val skipped = cur.skip(off - fallbackPos)
                                                if (skipped <= 0L) {
                                                    if (cur.read() == -1) break
                                                    fallbackPos += 1L
                                                } else {
                                                    fallbackPos += skipped
                                                }
                                            }
                                            var filled = 0
                                            while (filled < maxLen) {
                                                val r = cur.read(buf, filled, maxLen - filled)
                                                if (r <= 0) break
                                                filled += r
                                            }
                                            fallbackPos += filled
                                            filled
                                        }
                                    },
                                    onTokenRefresh = onTokenRefresh,
                                    onStats = onStats
                                )
                            } finally {
                                runCatching { fallbackStream?.close() }
                            }
                        } else {
                            // Sequential stream reader fallback (re-opens stream only if offset moves backwards)
                            var streamPos = 0L
                            var curStream = context.contentResolver.openInputStream(uri)
                                ?: throw IOException("Файлды окуп болгон жок.")
                            try {
                                sendResumableChunked(
                                    initialToken = activeTokenInit,
                                    uploadUrl = uploadUrl,
                                    safeMime = safeMime,
                                    totalSize = realTotal,
                                    readChunkAt = { off, buf, maxLen ->
                                        if (off < streamPos) {
                                            curStream.close()
                                            curStream = context.contentResolver.openInputStream(uri)
                                                ?: throw IOException("Файлды кайра ачып болгон жок.")
                                            streamPos = 0L
                                        }
                                        while (streamPos < off) {
                                            val skipped = curStream.skip(off - streamPos)
                                            if (skipped <= 0L) {
                                                if (curStream.read() == -1) break
                                                streamPos += 1L
                                            } else {
                                                streamPos += skipped
                                            }
                                        }
                                        var filled = 0
                                        while (filled < maxLen) {
                                            val r = curStream.read(buf, filled, maxLen - filled)
                                            if (r <= 0) break
                                            filled += r
                                        }
                                        streamPos += filled
                                        filled
                                    },
                                    onTokenRefresh = onTokenRefresh,
                                    onStats = onStats
                                )
                            } finally {
                                runCatching { curStream.close() }
                            }
                        }
                    }
                }
            } else {
                var streamPos = 0L
                var curStream = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Файлды окуп болгон жок.")
                try {
                    sendResumableChunked(
                        initialToken = activeTokenInit,
                        uploadUrl = uploadUrl,
                        safeMime = safeMime,
                        totalSize = totalSize,
                        readChunkAt = { off, buf, maxLen ->
                            if (off < streamPos) {
                                curStream.close()
                                curStream = context.contentResolver.openInputStream(uri)
                                    ?: throw IOException("Файлды кайра ачып болгон жок.")
                                streamPos = 0L
                            }
                            while (streamPos < off) {
                                val skipped = curStream.skip(off - streamPos)
                                if (skipped <= 0L) {
                                    if (curStream.read() == -1) break
                                    streamPos += 1L
                                } else {
                                    streamPos += skipped
                                }
                            }
                            var filled = 0
                            while (filled < maxLen) {
                                val r = curStream.read(buf, filled, maxLen - filled)
                                if (r <= 0) break
                                filled += r
                            }
                            streamPos += filled
                            filled
                        },
                        onTokenRefresh = onTokenRefresh,
                        onStats = onStats
                    )
                } finally {
                    runCatching { curStream.close() }
                }
            }

            val fileId = obj.getString("id")
            makeFilePublicReadable(finalToken, fileId)
            DriveFileSummary(
                id = fileId,
                name = obj.optString("name", displayName),
                mimeType = obj.optString("mimeType", safeMime),
                sizeBytes = obj.optLong("size", maxOf(totalSize, 0L)),
                webViewLink = obj.optString("webViewLink", buildPreviewUrl(fileId))
            )
        }
    }

    /**
     * Resumable chunked upload to Google Drive from a local [File] using safe 2 MB chunks.
     */
    suspend fun uploadFileResumable(
        accessToken: String,
        file: File,
        mimeType: String,
        displayName: String,
        folderId: String?,
        mediaTypeTag: String = "pdf",
        onTokenRefresh: (suspend () -> String?)? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists() && file.length() > 0L) { "Файл бош же окулган жок." }
            val safeMime = normalizeMimeType(mimeType, displayName.ifBlank { file.name }, mediaTypeTag)
            val totalSize = file.length()
            val (activeTokenInit, uploadUrl) = initiateResumableSession(
                accessToken = accessToken,
                displayName = displayName.ifBlank { file.name },
                safeMime = safeMime,
                totalSize = totalSize,
                folderId = folderId,
                mediaTypeTag = mediaTypeTag,
                onTokenRefresh = onTokenRefresh
            )

            val (finalToken, obj) = RandomAccessFile(file, "r").use { raf ->
                sendResumableChunked(
                    initialToken = activeTokenInit,
                    uploadUrl = uploadUrl,
                    safeMime = safeMime,
                    totalSize = totalSize,
                    readChunkAt = { off, buf, maxLen ->
                        raf.seek(off)
                        var filled = 0
                        while (filled < maxLen) {
                            val r = raf.read(buf, filled, maxLen - filled)
                            if (r <= 0) break
                            filled += r
                        }
                        filled
                    },
                    onTokenRefresh = onTokenRefresh,
                    onStats = { prog, _, _, _ -> onProgress(prog) }
                )
            }

            val fileId = obj.getString("id")
            makeFilePublicReadable(finalToken, fileId)
            DriveFileSummary(
                id = fileId,
                name = obj.optString("name", displayName),
                mimeType = obj.optString("mimeType", safeMime),
                sizeBytes = obj.optLong("size", totalSize),
                webViewLink = obj.optString("webViewLink", buildPreviewUrl(fileId))
            )
        }
    }

    suspend fun makeFilePublicReadable(accessToken: String, fileId: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val perm = JSONObject().apply {
                    put("role", "reader")
                    put("type", "anyone")
                }
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files/$fileId/permissions?sendNotificationEmail=false")
                    .header("Authorization", "Bearer $accessToken")
                    .post(perm.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    suspend fun listFilesInFolder(accessToken: String, folderId: String): Result<List<DriveFileSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanFolder = folderId.trim()
                val rawQ = if (cleanFolder.isNotBlank()) "'$cleanFolder' in parents and trashed=false"
                else "trashed=false and mimeType!='application/vnd.google-apps.folder'"
                val encodedQ = URLEncoder.encode(rawQ, "UTF-8")

                fun runQuery(orderBy: String): Pair<Int, String> {
                    val req = Request.Builder()
                        .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&spaces=drive&fields=files(id,name,mimeType,size,webViewLink,createdTime)&pageSize=1000&orderBy=$orderBy")
                        .header("Authorization", "Bearer $accessToken")
                        .get()
                        .build()
                    return client.newCall(req).execute().use { resp ->
                        resp.code to resp.body?.string().orEmpty()
                    }
                }

                var (code, body) = runQuery("createdTime%20desc")
                if (code == 400) {
                    val fallback = runQuery("modifiedTime%20desc")
                    code = fallback.first
                    body = fallback.second
                }
                if (code !in 200..299) throw IOException(formatDriveHttpError(code, body))
                parseDriveFileList(body)
            }
        }

    /**
     * Lists up to 1000 files uploaded by ChempionMen (tagged via `appProperties`), matching Takrir HTML's sync.
     */
    suspend fun listAllAppFiles(
        accessToken: String,
        mediaTypeTag: String? = null
    ): Result<List<DriveFileSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseQ = if (!mediaTypeTag.isNullOrBlank()) {
                "trashed=false and appProperties has { key='chempionmen' and value='1' } and appProperties has { key='mediaType' and value='${mediaTypeTag.trim()}' }"
            } else {
                "trashed=false and appProperties has { key='chempionmen' and value='1' }"
            }
            val encodedQ = URLEncoder.encode(baseQ, "UTF-8")
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&spaces=drive&pageSize=1000&orderBy=createdTime%20desc&fields=files(id,name,mimeType,size,webViewLink,createdTime,appProperties)")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException(formatDriveHttpError(resp.code, body))
                parseDriveFileList(body)
            }
        }
    }

    private fun parseDriveFileList(body: String): List<DriveFileSummary> {
        val arr = JSONObject(body).optJSONArray("files") ?: JSONArray()
        val list = mutableListOf<DriveFileSummary>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getString("id")
            list.add(
                DriveFileSummary(
                    id = id,
                    name = obj.optString("name", "File"),
                    mimeType = obj.optString("mimeType", ""),
                    sizeBytes = obj.optLong("size", 0L),
                    webViewLink = obj.optString("webViewLink", "https://drive.google.com/file/d/$id/view?usp=sharing")
                )
            )
        }
        return list
    }
}
