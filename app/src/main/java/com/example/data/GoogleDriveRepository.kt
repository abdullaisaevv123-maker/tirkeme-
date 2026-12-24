package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

const val GOOGLE_DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

data class DriveFileSummary(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val webViewLink: String
)

/**
 * Multi-Admin Google Drive storage helper:
 * - Parses Drive file/folder IDs from any share link
 * - Creates or reuses an admin-chosen Drive folder via Drive API v3
 * - Performs resumable chunked uploads (handles 1-hour videos, PDFs, Audio)
 * - Grants public reader permission so app users can view/stream directly
 * - Downloads Drive files robustly (including large-file confirm token handling)
 */
class GoogleDriveRepository(
    private val context: Context
) {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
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
            val detail = errObj?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason").orEmpty()
            listOf(detail, msg).filter { it.isNotBlank() }.joinToString(": ")
        }.getOrDefault(body.take(140))
        return when (code) {
            401 -> "Google Drive токени эскирген (401). Кайра туташтырыңыз."
            403 -> "Google Drive 403 (${reason.ifBlank { "уруксат жок" }}). Drive API күйгүзүлгөнүн жана аккаунт туташтырылганын текшериңиз."
            else -> "Google Drive ($code): ${reason.take(140)}"
        }
    }

    /**
     * Uploads using the saved folder ID when possible. If that folder belongs to another account,
     * was deleted, or returns 403/404 under `drive.file`, automatically creates/uses the current
     * account's own folder (or Drive root as last resort) so uploads never stall with folder 403.
     */
    suspend fun uploadWithFolderRecovery(
        accessToken: String,
        file: File,
        mimeType: String,
        displayName: String,
        savedFolderId: String?,
        fallbackFolderName: String = "ChempionMen",
        onFolderRecovered: (DriveFileSummary) -> Unit = {},
        onTokenRefresh: (suspend () -> String?)? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        val cleanSaved = savedFolderId?.trim()?.takeIf { it.isNotBlank() }
        // First attempt with saved folder (or auto-create folder if none saved)
        val initialFolderId = if (cleanSaved != null) {
            cleanSaved
        } else {
            val ensured = ensureFolder(accessToken, fallbackFolderName).getOrNull()
            if (ensured != null) {
                onFolderRecovered(ensured)
                ensured.id
            } else null
        }

        val firstAttempt = uploadFileResumable(
            accessToken = accessToken,
            file = file,
            mimeType = mimeType,
            displayName = displayName,
            folderId = initialFolderId,
            onTokenRefresh = onTokenRefresh,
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
        val recoveredFolder = ensureFolder(accessToken, fallbackFolderName).getOrNull()
        if (recoveredFolder != null && recoveredFolder.id != initialFolderId) {
            onFolderRecovered(recoveredFolder)
            val retryInNewFolder = uploadFileResumable(
                accessToken = accessToken,
                file = file,
                mimeType = mimeType,
                displayName = displayName,
                folderId = recoveredFolder.id,
                onTokenRefresh = onTokenRefresh,
                onProgress = onProgress
            )
            if (retryInNewFolder.isSuccess) return@withContext retryInNewFolder
        }

        // Last resort: upload directly to current account's Drive root (no parents restriction)
        uploadFileResumable(
            accessToken = accessToken,
            file = file,
            mimeType = mimeType,
            displayName = displayName,
            folderId = null,
            onTokenRefresh = onTokenRefresh,
            onProgress = onProgress
        )
    }

    /**
     * Parses `Range: bytes=0-8388607` from a Google Drive 308 Resume Incomplete response.
     */
    private fun parseRangeNextByte(rangeHeader: String?): Long? {
        if (rangeHeader.isNullOrBlank()) return null
        val m = Regex("""bytes=0-(\d+)""").find(rangeHeader) ?: return null
        return m.groupValues[1].toLongOrNull()?.plus(1L)
    }

    /**
     * Queries Google Drive for the current committed byte offset of an interrupted resumable upload.
     * Returns pair(nextByteOffset, finalizedJsonIfDone).
     */
    private fun probeResumableOffset(
        uploadUrl: String,
        token: String,
        totalSize: Long
    ): Pair<Long?, JSONObject?> {
        return runCatching {
            val probeReq = Request.Builder()
                .url(uploadUrl)
                .header("Authorization", "Bearer $token")
                .header("Content-Range", "bytes */$totalSize")
                .put(ByteArray(0).toRequestBody(null))
                .build()
            client.newCall(probeReq).execute().use { resp ->
                when (resp.code) {
                    308 -> parseRangeNextByte(resp.header("Range")) to null
                    200, 201 -> totalSize to JSONObject(resp.body?.string().orEmpty())
                    else -> null to null
                }
            }
        }.getOrDefault(null to null)
    }

    /**
     * Resumable chunked upload to Google Drive using 8 MB chunks (matching the proven web uploader).
     * Sends Authorization & Content-Type on every chunk PUT, probes offset on retry, refreshes expired
     * tokens if [onTokenRefresh] is supplied, and shares the uploaded file as anyone/reader.
     */
    suspend fun uploadFileResumable(
        accessToken: String,
        file: File,
        mimeType: String,
        displayName: String,
        folderId: String?,
        onTokenRefresh: (suspend () -> String?)? = null,
        onProgress: (Float) -> Unit = {}
    ): Result<DriveFileSummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists() && file.length() > 0L) { "Файл бош же окулган жок." }
            val safeMime = mimeType.trim().ifBlank { "application/octet-stream" }
            val totalSize = file.length()
            var activeToken = accessToken
            var refreshedOnInit = false

            val meta = JSONObject().apply {
                put("name", displayName.trim().ifBlank { file.name }.take(120))
                put("mimeType", safeMime)
                if (!folderId.isNullOrBlank() && !folderId.trim().equals("root", ignoreCase = true)) {
                    put("parents", JSONArray().put(folderId.trim()))
                }
                put(
                    "appProperties",
                    JSONObject().apply {
                        put("app", "ChempionMen")
                        put("mediaType", safeMime.substringBefore('/'))
                    }
                )
            }

            suspend fun startSession(): String {
                val initReq = Request.Builder()
                    .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,mimeType,size,webViewLink,webContentLink,createdTime,parents")
                    .header("Authorization", "Bearer $activeToken")
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("X-Upload-Content-Type", safeMime)
                    .header("X-Upload-Content-Length", totalSize.toString())
                    .post(meta.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .build()
                return client.newCall(initReq).execute().use { resp ->
                    if ((resp.code == 401 || resp.code == 403) && !refreshedOnInit && onTokenRefresh != null) {
                        val nextTok = onTokenRefresh()
                        if (!nextTok.isNullOrBlank()) {
                            refreshedOnInit = true
                            activeToken = nextTok
                            return@use ""
                        }
                    }
                    if (!resp.isSuccessful) {
                        val err = resp.body?.string().orEmpty()
                        throw IOException(formatDriveHttpError(resp.code, err))
                    }
                    resp.header("Location") ?: throw IOException("Drive missing resumable Location header")
                }
            }

            var uploadUrl = startSession()
            if (uploadUrl.isBlank()) {
                uploadUrl = startSession()
            }
            if (uploadUrl.isBlank()) {
                throw IOException("Drive missing resumable Location header")
            }

            // Upload in 8 MB chunks (exact multiple of 256 KB as required by Google Drive API)
            val chunkSize = 8 * 1024 * 1024
            var offset = 0L
            var createdJson: JSONObject? = null
            var refreshedOnChunk = false
            RandomAccessFile(file, "r").use { raf ->
                val buffer = ByteArray(chunkSize)
                while (offset < totalSize) {
                    val toRead = minOf(chunkSize.toLong(), totalSize - offset).toInt()
                    raf.seek(offset)
                    val read = raf.read(buffer, 0, toRead)
                    if (read <= 0) break
                    val endByte = offset + read - 1L
                    val chunkBytes = if (read == buffer.size) buffer else buffer.copyOf(read)

                    var attempt = 0
                    var chunkDone = false
                    var lastErr: IOException? = null
                    while (attempt < 4 && !chunkDone) {
                        attempt += 1
                        val putReq = Request.Builder()
                            .url(uploadUrl)
                            .header("Authorization", "Bearer $activeToken")
                            .header("Content-Type", safeMime)
                            .header("Content-Range", "bytes $offset-$endByte/$totalSize")
                            .put(chunkBytes.toRequestBody(safeMime.toMediaType()))
                            .build()
                        try {
                            client.newCall(putReq).execute().use { resp ->
                                when (resp.code) {
                                    308 -> {
                                        val nextFromHeader = parseRangeNextByte(resp.header("Range"))
                                        offset = if (nextFromHeader != null) {
                                            maxOf(nextFromHeader, endByte + 1L)
                                        } else {
                                            endByte + 1L
                                        }
                                        onProgress((offset.toFloat() / totalSize.toFloat()).coerceIn(0f, 0.99f))
                                        chunkDone = true
                                    }
                                    200, 201 -> {
                                        offset = totalSize
                                        createdJson = JSONObject(resp.body?.string().orEmpty())
                                        onProgress(1f)
                                        chunkDone = true
                                    }
                                    401, 403 -> {
                                        val errBody = resp.body?.string().orEmpty()
                                        if (!refreshedOnChunk && onTokenRefresh != null) {
                                            val nextTok = onTokenRefresh()
                                            if (!nextTok.isNullOrBlank()) {
                                                refreshedOnChunk = true
                                                activeToken = nextTok
                                                lastErr = IOException(formatDriveHttpError(resp.code, errBody))
                                                // Continue loop with refreshed token
                                                return@use
                                            }
                                        }
                                        throw IOException(formatDriveHttpError(resp.code, errBody))
                                    }
                                    500, 502, 503, 504 -> {
                                        val errBody = resp.body?.string().orEmpty()
                                        lastErr = IOException(formatDriveHttpError(resp.code, errBody))
                                        if (attempt < 4) {
                                            val (probedOffset, doneJson) = probeResumableOffset(uploadUrl, activeToken, totalSize)
                                            if (doneJson != null) {
                                                offset = totalSize
                                                createdJson = doneJson
                                                onProgress(1f)
                                                chunkDone = true
                                            } else if (probedOffset != null && probedOffset > offset) {
                                                offset = probedOffset
                                                onProgress((offset.toFloat() / totalSize.toFloat()).coerceIn(0f, 0.99f))
                                                chunkDone = true
                                            } else {
                                                Thread.sleep(1000L * attempt)
                                            }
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
                            if (attempt < 4 && !msg.contains("401") && !msg.contains("403") && !msg.contains("404")) {
                                val (probedOffset, doneJson) = probeResumableOffset(uploadUrl, activeToken, totalSize)
                                if (doneJson != null) {
                                    offset = totalSize
                                    createdJson = doneJson
                                    onProgress(1f)
                                    chunkDone = true
                                } else if (probedOffset != null && probedOffset > offset) {
                                    offset = probedOffset
                                    onProgress((offset.toFloat() / totalSize.toFloat()).coerceIn(0f, 0.99f))
                                    chunkDone = true
                                } else {
                                    Thread.sleep(1200L * attempt)
                                }
                            } else {
                                throw io
                            }
                        }
                    }
                    if (!chunkDone) {
                        throw (lastErr ?: IOException("Drive upload failed"))
                    }
                }
            }

            val obj = createdJson ?: throw IOException("Drive upload did not finalize")
            val fileId = obj.getString("id")

            // Share file as anyone-with-link reader so app users can view/stream without notification emails
            makeFilePublicReadable(activeToken, fileId)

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
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&spaces=drive&fields=files(id,name,mimeType,size,webViewLink)&pageSize=50&orderBy=modifiedTime%20desc")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IOException(formatDriveHttpError(resp.code, body))
                    val arr = JSONObject(body).optJSONArray("files") ?: JSONArray()
                    val list = mutableListOf<DriveFileSummary>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        list.add(
                            DriveFileSummary(
                                id = obj.getString("id"),
                                name = obj.optString("name", "File"),
                                mimeType = obj.optString("mimeType", ""),
                                sizeBytes = obj.optLong("size", 0L),
                                webViewLink = obj.optString("webViewLink", "")
                            )
                        )
                    }
                    list
                }
            }
        }
}
