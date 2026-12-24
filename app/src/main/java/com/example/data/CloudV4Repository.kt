package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.snapshots
import androidx.annotation.Keep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val V4_DATABASE_ID = "ai-studio-android-4f8b1d73-5a5b-4295-8d21-daf92dd18345"

@Keep
@IgnoreExtraProperties
data class FsSharedAudio(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Long = 0L,
    val audioUrl: String = "",
    val driveFileId: String = "",
    val driveOwnerEmail: String = "",
    val durationSec: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val language: String = "KY",
    @get:PropertyName("isAdultContent")
    @set:PropertyName("isAdultContent")
    var isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsAdminRole(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val addedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDriveConnection(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val folderId: String = "",
    val folderName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Firestore repository for V4 features:
 * - Shared Audio lessons (Google Drive or Cloudinary)
 * - Owner-managed Co-Admin Roles (/adminRoles/{email})
 * - Multi-Admin Google Drive Connections (/driveConnections/{email})
 * - Drive-linked PDF & Video publishing helpers
 */
class CloudV4Repository {
    private val db by lazy { Firebase.firestore(V4_DATABASE_ID) }
    private val auth by lazy { Firebase.auth }

    private fun safeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").take(120)

    private fun normalizeEmail(raw: String): String =
        raw.trim().lowercase()

    // ---------------- Shared Audio ----------------

    fun observeSharedAudios(): Flow<List<SharedAudioItem>> = flow {
        emitAll(
            db.collection("sharedAudios")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSharedAudio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            SharedAudioItem(
                                id = dto.id,
                                title = dto.title,
                                description = dto.description,
                                previewText = dto.previewText,
                                priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                                audioUrl = dto.audioUrl,
                                driveFileId = dto.driveFileId,
                                driveOwnerEmail = dto.driveOwnerEmail,
                                durationSec = dto.durationSec.toInt().coerceAtLeast(0),
                                fileSizeBytes = dto.fileSizeBytes.coerceAtLeast(0L),
                                coverImageUrl = dto.coverImageUrl,
                                coverThumbBase64 = dto.coverThumbBase64,
                                language = runCatching { AppLanguage.valueOf(dto.language) }.getOrDefault(AppLanguage.KY),
                                isAdultContent = dto.isAdultContent,
                                uploadedByUid = dto.uploadedByUid,
                                uploadedByName = dto.uploadedByName,
                                createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedByDescending { it.createdAtMillis }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun publishSharedAudio(
        audioId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        audioUrl: String,
        driveFileId: String,
        driveOwnerEmail: String,
        durationSec: Int,
        fileSizeBytes: Long,
        coverImageUrl: String,
        coverThumbBase64: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val id = safeId(audioId)
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Аудио" }.take(120),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "audioUrl" to audioUrl.trim().take(500),
            "durationSec" to durationSec.coerceIn(0, 18000).toLong(),
            "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "uploadedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
        if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
        if (driveFileId.isNotBlank()) payload["driveFileId"] = driveFileId.trim().take(128)
        if (driveOwnerEmail.isNotBlank()) payload["driveOwnerEmail"] = normalizeEmail(driveOwnerEmail).take(120)
        if (coverImageUrl.isNotBlank()) payload["coverImageUrl"] = coverImageUrl.trim().take(500)
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) payload["coverThumbBase64"] = coverThumbBase64
        if (uploadedByName.isNotBlank()) payload["uploadedByName"] = uploadedByName.trim().take(80)
        db.collection("sharedAudios").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteSharedAudio(audioId: String): Result<Unit> = runCatching {
        val id = safeId(audioId)
        db.collection("sharedAudios").document(id).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Drive-Linked PDF & Video ----------------

    suspend fun publishDrivePdf(
        pdfId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        freePreviewPages: Int,
        driveFileId: String,
        driveOwnerEmail: String,
        pageCount: Int,
        fileSizeBytes: Long,
        coverThumbBase64: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val id = safeId(pdfId)
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "PDF" }.take(120),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "freePreviewPages" to freePreviewPages.coerceIn(0, 500).toLong(),
            "isPagedMode" to false,
            "secureUrl" to GoogleDriveRepository.buildDownloadUrl(driveFileId),
            "publicId" to "drive_$driveFileId".take(256),
            "driveFileId" to driveFileId.trim().take(128),
            "driveOwnerEmail" to normalizeEmail(driveOwnerEmail).take(120),
            "pageCount" to pageCount.coerceIn(1, 5000).toLong(),
            "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "uploadedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
        if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) payload["coverThumbBase64"] = coverThumbBase64
        if (uploadedByName.isNotBlank()) payload["uploadedByName"] = uploadedByName.trim().take(80)
        db.collection("sharedPdfs").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun publishDriveVideo(
        videoId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        driveFileId: String,
        driveOwnerEmail: String,
        fileSizeBytes: Long,
        durationSec: Int,
        coverThumbBase64: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        videoFormat: String,
        uploadedByName: String
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val id = safeId(videoId)
        val safeFmt = if (videoFormat.equals("LONG", ignoreCase = true)) "LONG" else "SHORTS"
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Видео" }.take(120),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "videoUrl" to GoogleDriveRepository.buildDownloadUrl(driveFileId),
            "videoPublicId" to "drive_$driveFileId".take(256),
            "driveFileId" to driveFileId.trim().take(128),
            "driveOwnerEmail" to normalizeEmail(driveOwnerEmail).take(120),
            "chunkCount" to 0L,
            "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
            "durationSec" to durationSec.coerceIn(0, 7200).toLong(),
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "videoFormat" to safeFmt,
            "uploadedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
        if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) payload["coverThumbBase64"] = coverThumbBase64
        if (uploadedByName.isNotBlank()) payload["uploadedByName"] = uploadedByName.trim().take(80)
        db.collection("sharedVideos").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Owner & Co-Admin Roles ----------------

    fun observeMyAdminRole(email: String): Flow<Boolean> = flow {
        val norm = normalizeEmail(email)
        if (norm.isBlank()) {
            emit(false); return@flow
        }
        if (norm == ADMIN_EMAIL.lowercase() || norm in BUILT_IN_CO_ADMIN_EMAILS) {
            emit(true); return@flow
        }
        emitAll(
            db.collection("adminRoles").document(norm)
                .snapshots()
                .map { snap -> snap.exists() }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(false)
                }
        )
    }

    fun observeAdminRoles(): Flow<List<AdminRoleItem>> = flow {
        emitAll(
            db.collection("adminRoles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsAdminRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            AdminRoleItem(
                                email = normalizeEmail(dto.email.ifBlank { dto.id }),
                                displayName = dto.displayName,
                                addedBy = dto.addedBy,
                                updatedAtMillis = dto.updatedAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedBy { it.email }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun grantCoAdmin(targetEmail: String, displayName: String, ownerEmail: String): Result<Unit> = runCatching {
        val norm = normalizeEmail(targetEmail)
        require(norm.contains("@") && norm.length in 3..120) { "Туура email жазыңыз" }
        require(norm != ADMIN_EMAIL.lowercase()) { "Владелец аккаунтун өзгөртүүгө болбойт" }
        val payload = mutableMapOf<String, Any>(
            "email" to norm,
            "addedBy" to normalizeEmail(ownerEmail),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (displayName.isNotBlank()) payload["displayName"] = displayName.trim().take(80)
        db.collection("adminRoles").document(norm).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun revokeCoAdmin(targetEmail: String): Result<Unit> = runCatching {
        val norm = normalizeEmail(targetEmail)
        require(norm != ADMIN_EMAIL.lowercase()) { "Владелец аккаунтун өчүрүүгө болбойт" }
        db.collection("adminRoles").document(norm).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Multi-Admin Google Drive Connections ----------------

    fun observeDriveConnections(): Flow<List<DriveConnectionItem>> = flow {
        emitAll(
            db.collection("driveConnections")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsDriveConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            DriveConnectionItem(
                                email = normalizeEmail(dto.email.ifBlank { dto.id }),
                                displayName = dto.displayName,
                                folderId = dto.folderId,
                                folderName = dto.folderName,
                                updatedAtMillis = dto.updatedAt?.toDate()?.time ?: 0L
                            )
                        }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun saveDriveConnection(
        email: String,
        displayName: String,
        folderId: String,
        folderName: String
    ): Result<Unit> = runCatching {
        val norm = normalizeEmail(email)
        require(norm.contains("@") && folderId.isNotBlank())
        val payload = mutableMapOf<String, Any>(
            "email" to norm,
            "folderId" to folderId.trim().take(128),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (displayName.isNotBlank()) payload["displayName"] = displayName.trim().take(80)
        if (folderName.isNotBlank()) payload["folderName"] = folderName.trim().take(120)
        db.collection("driveConnections").document(norm).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }
}
