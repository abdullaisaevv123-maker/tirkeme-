package com.example.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

private const val V2_DATABASE_ID = "ai-studio-android-4f8b1d73-5a5b-4295-8d21-daf92dd18345"

data class FsPdfPage(
    @DocumentId val id: String = "",
    val index: Long = 0L,
    val imageUrl: String = ""
)

data class FsVideoChunk(
    @DocumentId val id: String = "",
    val index: Long = 0L,
    val chunkUrl: String = ""
)

data class FsVideoComment(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Date? = null
)

data class FsRecipe(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val ingredients: String = "",
    val instructions: String = "",
    val prepMinutes: Long = 15L,
    val priceKgs: Long = 0L,
    val imageUrl: String = "",
    val imageThumbBase64: String = "",
    val language: String = "KY",
    @get:PropertyName("isAdultContent") @set:PropertyName("isAdultContent")
    var isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Date? = null
)

data class FsArticle(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val linkedType: String = "",
    val linkedItemId: String = "",
    val linkedItemTitle: String = "",
    val language: String = "ALL",
    @get:PropertyName("isPinned") @set:PropertyName("isPinned")
    var isPinned: Boolean = false,
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Date? = null
)

data class FsPaymentBank(
    @DocumentId val id: String = "",
    val name: String = "",
    val accountNumber: String = "",
    val recipientName: String = "",
    val qrImageUrl: String = "",
    val qrThumbBase64: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Date? = null
)

/**
 * Clean modular Firestore repository for V2 features:
 * - Page-by-page PDF books (subcollection sharedPdfs/{id}/pages)
 * - Chunked long videos (subcollection sharedVideos/{id}/chunks)
 * - Video Likes & Comments
 * - Recipes catalog
 * - Home Articles (with optional linked Book/Video/Course/Recipe)
 * - Dynamic Payment Banks with QR codes
 * - Receipt approval with Admin-entered exact amount
 */
class CloudV2Repository(context: Context) {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), V2_DATABASE_ID)
    }

    private fun uid(): String = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")

    private fun safeId(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)

    // ---------------- Paged PDF Books ----------------

    suspend fun publishPagedPdf(
        pdfId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        freePreviewPages: Int,
        pageUrls: List<String>,
        fileSizeBytes: Long,
        coverThumbBase64: String,
        coverImageUrl: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> = runCatching {
        val myUid = uid()
        val id = safeId(pdfId)
        require(id.isNotBlank() && pageUrls.isNotEmpty())
        val docRef = db.collection("sharedPdfs").document(id)
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "PDF" }.take(120),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "freePreviewPages" to freePreviewPages.coerceIn(0, pageUrls.size).toLong(),
            "isPagedMode" to true,
            "secureUrl" to "",
            "publicId" to "paged_$id",
            "pageCount" to pageUrls.size.toLong(),
            "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "uploadedByUid" to myUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
        if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) {
            payload["coverThumbBase64"] = coverThumbBase64
        }
        if (coverImageUrl.isNotBlank()) payload["coverImageUrl"] = coverImageUrl.take(500)
        if (uploadedByName.isNotBlank()) payload["uploadedByName"] = uploadedByName.trim().take(80)

        docRef.set(payload).await()

        // Write page docs in batches of 400 to handle even 500+ page books safely
        pageUrls.chunked(400).forEachIndexed { batchIdx, chunk ->
            val batch = db.batch()
            chunk.forEachIndexed { offset, url ->
                val idx = batchIdx * 400 + offset
                val pageRef = docRef.collection("pages").document("p_$idx")
                batch.set(pageRef, mapOf("index" to idx.toLong(), "imageUrl" to url))
            }
            batch.commit().await()
        }
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    fun observePdfPages(pdfId: String): Flow<List<PdfPageItem>> = flow {
        val id = safeId(pdfId)
        emit(emptyList())
        if (id.isBlank()) return@flow
        emitAll(
            db.collection("sharedPdfs").document(id).collection("pages")
                .orderBy("index", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsPdfPage::class.java).map {
                        PdfPageItem(index = it.index.toInt(), imageUrl = it.imageUrl, pdfId = id)
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    // ---------------- Chunked Videos + Likes + Comments ----------------

    suspend fun publishChunkedVideo(
        videoId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        singleVideoUrl: String,
        singlePublicId: String,
        chunkUrls: List<String>,
        fileSizeBytes: Long,
        durationSec: Int,
        coverImageUrl: String,
        coverThumbBase64: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        videoFormat: String = "SHORTS",
        uploadedByName: String
    ): Result<Unit> = runCatching {
        val myUid = uid()
        val id = safeId(videoId)
        require(id.isNotBlank())
        val isChunked = chunkUrls.isNotEmpty()
        val safeFormat = if (videoFormat.equals("LONG", ignoreCase = true)) "LONG" else "SHORTS"
        val docRef = db.collection("sharedVideos").document(id)
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Видео" }.take(120),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "videoUrl" to if (isChunked) "" else singleVideoUrl,
            "videoPublicId" to if (isChunked) "chunked_$id" else singlePublicId,
            "chunkCount" to chunkUrls.size.toLong(),
            "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
            "durationSec" to durationSec.coerceIn(0, 7200).toLong(),
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "videoFormat" to safeFormat,
            "uploadedByUid" to myUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
        if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
        if (coverImageUrl.isNotBlank()) payload["coverImageUrl"] = coverImageUrl.take(500)
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) {
            payload["coverThumbBase64"] = coverThumbBase64
        }
        if (uploadedByName.isNotBlank()) payload["uploadedByName"] = uploadedByName.trim().take(80)
        docRef.set(payload).await()

        if (isChunked) {
            val batch = db.batch()
            chunkUrls.forEachIndexed { idx, url ->
                batch.set(
                    docRef.collection("chunks").document("c_$idx"),
                    mapOf("index" to idx.toLong(), "chunkUrl" to url)
                )
            }
            batch.commit().await()
        }
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun getVideoChunkUrls(videoId: String): List<String> = runCatching {
        val id = safeId(videoId)
        db.collection("sharedVideos").document(id).collection("chunks")
            .orderBy("index", Query.Direction.ASCENDING)
            .get().await()
            .toObjects(FsVideoChunk::class.java)
            .map { it.chunkUrl }
    }.getOrDefault(emptyList())

    fun observeVideoLikes(videoId: String): Flow<Set<String>> = flow {
        val id = safeId(videoId)
        if (id.isBlank()) {
            emit(emptySet()); return@flow
        }
        emitAll(
            db.collection("sharedVideos").document(id).collection("likes")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptySet())
                }
        )
    }

    suspend fun toggleVideoLike(videoId: String, currentlyLiked: Boolean): Result<Unit> = runCatching {
        val myUid = uid()
        val ref = db.collection("sharedVideos").document(safeId(videoId)).collection("likes").document(myUid)
        if (currentlyLiked) {
            ref.delete().await()
        } else {
            ref.set(mapOf("userId" to myUid, "createdAt" to FieldValue.serverTimestamp())).await()
        }
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    fun observeVideoComments(videoId: String): Flow<List<VideoCommentItem>> = flow {
        val id = safeId(videoId)
        if (id.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("sharedVideos").document(id).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsVideoComment::class.java).map { dto ->
                        VideoCommentItem(
                            id = dto.id,
                            authorUid = dto.authorUid,
                            authorName = dto.authorName,
                            text = dto.text,
                            createdAtMillis = dto.createdAt?.time ?: 0L
                        )
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun addVideoComment(videoId: String, authorName: String, text: String): Result<Unit> = runCatching {
        val myUid = uid()
        val clean = text.trim().take(600)
        require(clean.isNotEmpty())
        val cid = "cm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("sharedVideos").document(safeId(videoId)).collection("comments").document(cid)
            .set(
                mapOf(
                    "authorUid" to myUid,
                    "authorName" to authorName.trim().ifBlank { "Колдонуучу" }.take(80),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteVideoComment(videoId: String, commentId: String): Result<Unit> = runCatching {
        db.collection("sharedVideos").document(safeId(videoId))
            .collection("comments").document(safeId(commentId))
            .delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Article Social (Likes & Comments) ----------------

    fun observeArticleLikes(articleId: String): Flow<Set<String>> = flow {
        val id = safeId(articleId)
        if (id.isBlank()) {
            emit(emptySet()); return@flow
        }
        emitAll(
            db.collection("articles").document(id).collection("likes")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptySet())
                }
        )
    }

    suspend fun toggleArticleLike(articleId: String, currentlyLiked: Boolean): Result<Unit> = runCatching {
        val myUid = uid()
        val ref = db.collection("articles").document(safeId(articleId)).collection("likes").document(myUid)
        if (currentlyLiked) {
            ref.delete().await()
        } else {
            ref.set(mapOf("userId" to myUid, "createdAt" to FieldValue.serverTimestamp())).await()
        }
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    fun observeArticleComments(articleId: String): Flow<List<VideoCommentItem>> = flow {
        val id = safeId(articleId)
        if (id.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("articles").document(id).collection("comments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsVideoComment::class.java).map { dto ->
                        VideoCommentItem(
                            id = dto.id,
                            authorUid = dto.authorUid,
                            authorName = dto.authorName,
                            text = dto.text,
                            createdAtMillis = dto.createdAt?.time ?: 0L
                        )
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun addArticleComment(articleId: String, authorName: String, text: String): Result<Unit> = runCatching {
        val myUid = uid()
        val clean = text.trim().take(600)
        require(clean.isNotEmpty())
        val cid = "acm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("articles").document(safeId(articleId)).collection("comments").document(cid)
            .set(
                mapOf(
                    "authorUid" to myUid,
                    "authorName" to authorName.trim().ifBlank { "Колдонуучу" }.take(80),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteArticleComment(articleId: String, commentId: String): Result<Unit> = runCatching {
        db.collection("articles").document(safeId(articleId))
            .collection("comments").document(safeId(commentId))
            .delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    /**
     * Checks which items from [itemIds] inside [collectionName] ("sharedVideos" or "articles")
     * have a like document owned by the current user. Uses direct doc gets so no extra
     * Firestore collectionGroup index or rule change is required.
     */
    suspend fun fetchMyLikedIds(collectionName: String, itemIds: List<String>): Set<String> {
        val myUid = runCatching { uid() }.getOrNull().orEmpty()
        if (myUid.isBlank() || itemIds.isEmpty()) return emptySet()
        val safeCol = if (collectionName == "articles") "articles" else "sharedVideos"
        val cleanIds = itemIds.map { safeId(it) }.filter { it.isNotBlank() }.distinct().take(60)
        if (cleanIds.isEmpty()) return emptySet()
        return coroutineScope {
            cleanIds.map { id ->
                async {
                    try {
                        val snap = db.collection(safeCol).document(id)
                            .collection("likes").document(myUid)
                            .get().await()
                        if (snap.exists()) id else null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
            }.awaitAll().filterNotNull().toSet()
        }
    }

    // ---------------- Recipes ----------------

    fun observeRecipes(): Flow<List<RecipeItem>> = flow {
        emitAll(
            db.collection("recipes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsRecipe::class.java).map { dto ->
                        RecipeItem(
                            id = dto.id,
                            title = dto.title,
                            summary = dto.summary,
                            ingredients = dto.ingredients,
                            instructions = dto.instructions,
                            prepMinutes = dto.prepMinutes.toInt().coerceAtLeast(1),
                            priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                            imageUrl = dto.imageUrl,
                            imageThumbBase64 = dto.imageThumbBase64,
                            language = enumValues<AppLanguage>().firstOrNull { it.name == dto.language } ?: AppLanguage.KY,
                            isAdultContent = dto.isAdultContent,
                            uploadedByUid = dto.uploadedByUid,
                            uploadedByName = dto.uploadedByName,
                            createdAtMillis = dto.createdAt?.time ?: 0L
                        )
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun publishRecipe(
        title: String,
        summary: String,
        ingredients: String,
        instructions: String,
        prepMinutes: Int,
        priceKgs: Int,
        imageUrl: String,
        imageThumbBase64: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> = runCatching {
        val myUid = uid()
        val id = "rc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().take(120),
            "summary" to summary.trim().ifBlank { title.trim() }.take(600),
            "prepMinutes" to prepMinutes.coerceIn(1, 600).toLong(),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "uploadedByUid" to myUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (ingredients.isNotBlank()) payload["ingredients"] = ingredients.trim().take(3000)
        if (instructions.isNotBlank()) payload["instructions"] = instructions.trim().take(5000)
        if (imageUrl.isNotBlank()) payload["imageUrl"] = imageUrl.take(500)
        if (imageThumbBase64.isNotBlank() && imageThumbBase64.length <= 60_000) {
            payload["imageThumbBase64"] = imageThumbBase64
        }
        if (uploadedByName.isNotBlank()) payload["uploadedByName"] = uploadedByName.trim().take(80)
        db.collection("recipes").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteRecipe(recipeId: String): Result<Unit> = runCatching {
        db.collection("recipes").document(safeId(recipeId)).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Articles (linked to content) ----------------

    fun observeArticles(): Flow<List<ArticleItem>> = flow {
        emitAll(
            db.collection("articles")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsArticle::class.java).map { dto ->
                        ArticleItem(
                            id = dto.id,
                            title = dto.title,
                            subtitle = dto.subtitle,
                            body = dto.body,
                            coverImageUrl = dto.coverImageUrl,
                            coverThumbBase64 = dto.coverThumbBase64,
                            linkedType = dto.linkedType,
                            linkedItemId = dto.linkedItemId,
                            linkedItemTitle = dto.linkedItemTitle,
                            language = dto.language.ifBlank { "ALL" },
                            isPinned = dto.isPinned,
                            authorUid = dto.authorUid,
                            authorName = dto.authorName,
                            createdAtMillis = dto.createdAt?.time ?: 0L
                        )
                    }.sortedWith(compareByDescending<ArticleItem> { it.isPinned }.thenByDescending { it.createdAtMillis })
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun publishArticle(
        title: String,
        subtitle: String,
        body: String,
        coverImageUrl: String,
        coverThumbBase64: String,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String,
        language: String,
        isPinned: Boolean,
        authorName: String,
        explicitId: String = ""
    ): Result<Unit> = runCatching {
        val myUid = uid()
        val id = explicitId.trim().takeIf { it.isNotBlank() }?.let { safeId(it) }
            ?: "ar_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val safeLang = if (language in setOf("ALL", "KY", "RU", "UZ")) language else "ALL"
        val safeType = if (linkedType in setOf("", "PDF", "VIDEO", "COURSE", "RECIPE", "AUDIO", "EXERCISE")) linkedType else ""
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().take(140),
            "body" to body.trim().ifBlank { title.trim() }.take(6000),
            "language" to safeLang,
            "isPinned" to isPinned,
            "authorUid" to myUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (subtitle.isNotBlank()) payload["subtitle"] = subtitle.trim().take(300)
        if (coverImageUrl.isNotBlank()) payload["coverImageUrl"] = coverImageUrl.take(500)
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) {
            payload["coverThumbBase64"] = coverThumbBase64
        }
        if (safeType.isNotBlank() && linkedItemId.isNotBlank()) {
            payload["linkedType"] = safeType
            payload["linkedItemId"] = safeId(linkedItemId)
            payload["linkedItemTitle"] = linkedItemTitle.trim().take(140)
        }
        if (authorName.isNotBlank()) payload["authorName"] = authorName.trim().take(80)
        db.collection("articles").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteArticle(articleId: String): Result<Unit> = runCatching {
        db.collection("articles").document(safeId(articleId)).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Dynamic Payment Banks + QR ----------------

    fun observePaymentBanks(): Flow<List<PaymentBankItem>> = flow {
        emitAll(
            db.collection("paymentBanks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsPaymentBank::class.java).map { dto ->
                        PaymentBankItem(
                            id = dto.id,
                            name = dto.name,
                            accountNumber = dto.accountNumber,
                            recipientName = dto.recipientName,
                            qrImageUrl = dto.qrImageUrl,
                            qrThumbBase64 = dto.qrThumbBase64,
                            sortOrder = dto.sortOrder.toInt()
                        )
                    }.sortedWith(compareBy<PaymentBankItem> { it.sortOrder }.thenBy { it.name })
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun savePaymentBank(
        bankId: String?,
        name: String,
        accountNumber: String,
        recipientName: String,
        qrImageUrl: String,
        qrThumbBase64: String,
        sortOrder: Int = 0
    ): Result<Unit> = runCatching {
        val id = bankId?.takeIf { it.isNotBlank() }?.let(::safeId)
            ?: "bk_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val payload = mutableMapOf<String, Any>(
            "name" to name.trim().take(80),
            "sortOrder" to sortOrder.coerceIn(0, 1000).toLong(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (accountNumber.isNotBlank()) payload["accountNumber"] = accountNumber.trim().take(60)
        if (recipientName.isNotBlank()) payload["recipientName"] = recipientName.trim().take(80)
        if (qrImageUrl.isNotBlank()) payload["qrImageUrl"] = qrImageUrl.take(500)
        if (qrThumbBase64.isNotBlank() && qrThumbBase64.length <= 60_000) {
            payload["qrThumbBase64"] = qrThumbBase64
        }
        db.collection("paymentBanks").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deletePaymentBank(bankId: String): Result<Unit> = runCatching {
        db.collection("paymentBanks").document(safeId(bankId)).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Dynamic Receipt Submit & Admin Exact-Amount Approval ----------------

    suspend fun submitDynamicTopUpRequest(
        userName: String,
        userEmail: String,
        bankItem: PaymentBankItem?,
        amountKgs: Int,
        senderPhone: String,
        receiptUrl: String,
        receiptThumbBase64: String,
        note: String
    ): Result<Unit> = runCatching {
        val myUid = uid()
        val id = "req_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val payload = mutableMapOf<String, Any>(
            "userId" to myUid,
            "bank" to "CUSTOM",
            "amountKgs" to amountKgs.coerceIn(0, 1_000_000).toLong(),
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (bankItem != null) {
            payload["bankId"] = safeId(bankItem.id)
            payload["bankName"] = bankItem.name.take(80)
        }
        if (userName.isNotBlank()) payload["userName"] = userName.trim().take(80)
        if (userEmail.isNotBlank()) payload["userEmail"] = userEmail.trim().take(120)
        if (senderPhone.isNotBlank()) payload["senderPhone"] = senderPhone.trim().take(40)
        if (receiptUrl.isNotBlank()) payload["receiptUrl"] = receiptUrl.take(500)
        if (receiptThumbBase64.isNotBlank() && receiptThumbBase64.length <= 60_000) {
            payload["receiptThumbBase64"] = receiptThumbBase64
        }
        if (note.isNotBlank()) payload["note"] = note.trim().take(300)
        db.collection("topUpRequests").document(id).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun approveTopUpWithExactAmount(request: TopUpRequestItem, exactAmountKgs: Int): Result<Unit> = runCatching {
        require(exactAmountKgs in 1..1_000_000) { "Amount must be positive" }
        val reqRef = db.collection("topUpRequests").document(safeId(request.id))
        val walletRef = db.collection("users").document(safeId(request.userId)).collection("wallet").document("account")
        val existingWallet = walletRef.get().await()
        val currentBal = if (existingWallet.exists()) (existingWallet.getLong("balanceKgs") ?: 0L) else 0L
        val newBal = (currentBal + exactAmountKgs.toLong()).coerceAtMost(100_000_000L)

        val batch = db.batch()
        batch.update(
            reqRef,
            mapOf(
                "status" to "APPROVED",
                "approvedAmountKgs" to exactAmountKgs.toLong(),
                "processedAt" to FieldValue.serverTimestamp()
            )
        )
        if (existingWallet.exists()) {
            batch.update(walletRef, mapOf("balanceKgs" to newBal, "updatedAt" to FieldValue.serverTimestamp()))
        } else {
            batch.set(
                walletRef,
                mapOf(
                    "userId" to request.userId,
                    "balanceKgs" to newBal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }
}
