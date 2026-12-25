package com.example.data

import androidx.annotation.Keep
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val V5_DATABASE_ID = "ai-studio-android-4f8b1d73-5a5b-4295-8d21-daf92dd18345"

@Keep
@IgnoreExtraProperties
data class FsExerciseTimer(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val priceKgs: Long = 0L,
    val scheduleMode: String = "DAILY",
    val stepsJson: String = "[]",
    val coverThumbBase64: String = "",
    @get:PropertyName("isPermanent")
    @set:PropertyName("isPermanent")
    var isPermanent: Boolean = false,
    val language: String = "KY",
    @get:PropertyName("isAdultContent")
    @set:PropertyName("isAdultContent")
    var isAdultContent: Boolean = false,
    val sortOrder: Long = 0L,
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsExerciseLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val exerciseTitle: String = "",
    val dateKey: String = "",
    val durationSec: Long = 0L,
    val stepsCompleted: Long = 0L,
    @ServerTimestamp val completedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCourseModule(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val itemType: String = "ARTICLE",
    val linkedItemId: String = "",
    val bodyText: String = "",
    val imageThumbBase64: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Firestore repository for V7 features:
 * - Admin-managed Exercise Timers (/exerciseTimers/{timerId})
 * - User Exercise Timer completion history (/users/{uid}/exerciseLogs/{logId})
 * - Modular ordered Training Course items (/sharedCourses/{courseId}/modules/{moduleId})
 */
class CloudV5Repository {
    private val db by lazy { Firebase.firestore(V5_DATABASE_ID) }
    private val auth by lazy { Firebase.auth }

    private fun safeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").take(120)

    // ---------------- Exercise Timers ----------------

    fun observeExerciseTimers(): Flow<List<ExerciseTimerItem>> = flow {
        emitAll(
            db.collection("exerciseTimers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsExerciseTimer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            val (parsedConfig, parsedSteps) = ExerciseScheduleHelper.parseExercisePayload(dto.stepsJson)
                            ExerciseTimerItem(
                                id = dto.id,
                                title = dto.title,
                                description = dto.description,
                                priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                                scheduleMode = ExerciseScheduleMode.fromWire(dto.scheduleMode),
                                steps = parsedSteps,
                                config = parsedConfig,
                                coverThumbBase64 = dto.coverThumbBase64,
                                isPermanent = dto.isPermanent,
                                language = runCatching { AppLanguage.valueOf(dto.language) }.getOrDefault(AppLanguage.KY),
                                isAdultContent = dto.isAdultContent,
                                sortOrder = dto.sortOrder.toInt(),
                                uploadedByUid = dto.uploadedByUid,
                                createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L,
                                updatedAtMillis = dto.updatedAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedWith(compareBy<ExerciseTimerItem> { it.sortOrder }.thenByDescending { it.createdAtMillis })
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun saveExerciseTimer(
        existingId: String?,
        title: String,
        description: String,
        priceKgs: Int,
        scheduleMode: ExerciseScheduleMode,
        steps: List<TimerStepSpec>,
        coverThumbBase64: String,
        isPermanent: Boolean,
        language: AppLanguage,
        isAdultContent: Boolean,
        sortOrder: Int,
        config: ExerciseTimerConfig = ExerciseTimerConfig()
    ): Result<String> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val id = if (!existingId.isNullOrBlank()) safeId(existingId) else "ext_${UUID.randomUUID().toString().take(12)}"
        val stepsJson = ExerciseScheduleHelper.serializeExerciseSteps(steps, config)
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { "Көнүгүү" }.take(120),
            "description" to description.trim().take(5000),
            "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
            "scheduleMode" to scheduleMode.wireValue,
            "stepsJson" to stepsJson,
            "isPermanent" to isPermanent,
            "language" to language.name,
            "isAdultContent" to isAdultContent,
            "sortOrder" to sortOrder.coerceIn(0, 1000).toLong(),
            "uploadedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) {
            payload["coverThumbBase64"] = coverThumbBase64
        }
        db.collection("exerciseTimers").document(id).set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
        id
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteExerciseTimer(timerId: String): Result<Unit> = runCatching {
        db.collection("exerciseTimers").document(safeId(timerId)).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- User Exercise History Logs ----------------

    fun observeMyExerciseLogs(): Flow<List<ExerciseLogItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("users").document(uid).collection("exerciseLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsExerciseLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            ExerciseLogItem(
                                id = dto.id,
                                userId = dto.userId,
                                exerciseId = dto.exerciseId,
                                exerciseTitle = dto.exerciseTitle,
                                dateKey = dto.dateKey,
                                durationSec = dto.durationSec.toInt().coerceAtLeast(0),
                                stepsCompleted = dto.stepsCompleted.toInt().coerceAtLeast(0),
                                completedAtMillis = dto.completedAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedByDescending { it.completedAtMillis }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun logExerciseCompletion(
        exerciseId: String,
        exerciseTitle: String,
        dateKey: String,
        durationSec: Int,
        stepsCompleted: Int
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val logId = "log_${UUID.randomUUID().toString().take(12)}"
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "exerciseId" to safeId(exerciseId).ifBlank { "exercise" },
            "exerciseTitle" to exerciseTitle.trim().ifBlank { "Көнүгүү" }.take(120),
            "dateKey" to dateKey.trim().take(10),
            "durationSec" to durationSec.coerceIn(0, 86_400).toLong(),
            "stepsCompleted" to stepsCompleted.coerceIn(0, 200).toLong(),
            "completedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("exerciseLogs").document(logId).set(payload).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteExerciseLog(logId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        db.collection("users").document(uid).collection("exerciseLogs").document(safeId(logId)).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    // ---------------- Modular Training Course Items ----------------

    fun observeCourseModules(courseId: String): Flow<List<CourseModuleItem>> = flow {
        val cid = safeId(courseId)
        if (cid.isBlank()) {
            emit(emptyList()); return@flow
        }
        emitAll(
            db.collection("sharedCourses").document(cid).collection("modules")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsCourseModule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            CourseModuleItem(
                                id = dto.id,
                                courseId = cid,
                                title = dto.title,
                                description = dto.description,
                                itemType = dto.itemType.uppercase(),
                                linkedItemId = dto.linkedItemId,
                                bodyText = dto.bodyText,
                                imageThumbBase64 = dto.imageThumbBase64,
                                sortOrder = dto.sortOrder.toInt(),
                                createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedWith(compareBy<CourseModuleItem> { it.sortOrder }.thenBy { it.createdAtMillis })
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
        )
    }

    suspend fun saveCourseModule(
        courseId: String,
        existingModuleId: String?,
        title: String,
        description: String,
        itemType: String,
        linkedItemId: String,
        bodyText: String,
        imageThumbBase64: String,
        sortOrder: Int
    ): Result<Unit> = runCatching {
        val cid = safeId(courseId)
        val mid = if (!existingModuleId.isNullOrBlank()) safeId(existingModuleId) else "mod_${UUID.randomUUID().toString().take(12)}"
        val safeType = itemType.uppercase().takeIf {
            it in setOf("ARTICLE", "PDF", "VIDEO", "AUDIO", "RECIPE", "EXERCISE")
        } ?: "ARTICLE"
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().ifBlank { safeType }.take(140),
            "itemType" to safeType,
            "sortOrder" to sortOrder.coerceIn(0, 1000).toLong(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingModuleId.isNullOrBlank()) payload["createdAt"] = FieldValue.serverTimestamp()
        if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
        if (linkedItemId.isNotBlank()) payload["linkedItemId"] = linkedItemId.trim().take(128)
        if (bodyText.isNotBlank()) payload["bodyText"] = bodyText.trim().take(8000)
        if (imageThumbBase64.isNotBlank() && imageThumbBase64.length <= 60_000) {
            payload["imageThumbBase64"] = imageThumbBase64
        }
        db.collection("sharedCourses").document(cid).collection("modules").document(mid)
            .set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun reorderCourseModules(courseId: String, orderedModules: List<CourseModuleItem>): Result<Unit> = runCatching {
        val cid = safeId(courseId)
        val batch = db.batch()
        orderedModules.forEachIndexed { idx, mod ->
            val ref = db.collection("sharedCourses").document(cid).collection("modules").document(safeId(mod.id))
            batch.update(ref, mapOf("sortOrder" to idx.toLong(), "updatedAt" to FieldValue.serverTimestamp()))
        }
        batch.commit().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }

    suspend fun deleteCourseModule(courseId: String, moduleId: String): Result<Unit> = runCatching {
        db.collection("sharedCourses").document(safeId(courseId))
            .collection("modules").document(safeId(moduleId)).delete().await()
        Unit
    }.also { if (it.exceptionOrNull() is CancellationException) throw it.exceptionOrNull()!! }
}
