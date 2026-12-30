package com.example.data

import com.example.ui.theme.ThemeMode

/**
 * Primary administrator account allowed to publish/remove shared PDFs, Shorts videos,
 * and custom exercises/courses. Enforced server-side in firestore.rules via verified email.
 */
const val ADMIN_EMAIL = "abdullaisaevv123@gmail.com"
val BUILT_IN_CO_ADMIN_EMAILS = setOf("kitepsatuu@gmail.com")

enum class AppLanguage(val code: String, val nativeLabel: String, val shortCode: String) {
    KY("KY", "Кыргызча", "KY"),
    RU("RU", "Русский", "RU"),
    UZ("UZ", "O'zbekcha", "UZ")
}

/**
 * 5-tab navigation for regular users, plus a 6th ADMIN tab for the primary admin account:
 * 1. HOME (Башкы)
 * 2. BOOK (Китеп)
 * 3. VIDEO (Видео — Shorts feed)
 * 4. CHAT (Чат)
 * 5. PROFILE (Профиль)
 */
enum class AppTab(val label: String) {
    HOME("Башкы"),
    LIBRARY("Китеп"),
    SHORTS("Шортс"),
    CHAT("Чат"),
    PROFILE("Профиль"),
    ADMIN("Админ")
}

enum class LibrarySubTab {
    BOOKS,
    TRAINING,
    RECIPES,
    VIDEOS,
    AUDIO,
    EXERCISES
}

enum class VideoFormat(val wireValue: String) {
    SHORTS("SHORTS"),
    LONG("LONG");

    companion object {
        fun fromWire(value: String?): VideoFormat =
            if (value.equals("LONG", ignoreCase = true)) LONG else SHORTS
    }
}

enum class UploadContentType {
    PDF,
    VIDEO,
    COURSE,
    RECIPE,
    ARTICLE,
    AUDIO,
    EXERCISE
}

enum class PurchasedFilter {
    BOOK,
    VIDEO,
    TRAINING,
    RECIPE,
    AUDIO,
    EXERCISE
}

enum class GuideTopicId {
    IDEA, LEVEL, SAFETY
}

enum class ExerciseId(val stepIndex: Int) {
    WARMUP(0),
    STRETCH(1),
    JELQ(2),
    KEGEL(3)
}

enum class ReaderThemeMode(val label: String) {
    LIGHT("Жарык"),
    SEPIA("Сепия"),
    DARK("Түнкү")
}

enum class ReaderLineSpacing(val label: String, val multiplier: Float) {
    COMPACT("Тыгыз", 1.45f),
    COMFORT("Ыңгайлуу", 1.68f),
    WIDE("Кенен", 1.92f)
}

data class MeasurementItem(
    val id: String,
    val recordedAtMillis: Long,
    val lengthCm: Float,
    val girthCm: Float,
    val note: String = ""
)

data class ReadingProgressItem(
    val chapterId: String,
    val lastBlockIndex: Int,
    val totalBlocks: Int
)

data class PdfPageItem(
    val index: Int = 0,
    val imageUrl: String = "",
    val pdfId: String = ""
)

data class SharedPdfItem(
    val id: String,
    val title: String,
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val secureUrl: String = "",
    val publicId: String = "",
    val pageCount: Int,
    val fileSizeBytes: Long = 0L,
    val freePreviewPages: Int = 3,
    val isPagedMode: Boolean = false,
    val coverThumbBase64: String = "",
    val coverImageUrl: String = "",
    val driveFileId: String = "",
    val driveOwnerEmail: String = "",
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String,
    val uploadedByName: String,
    val createdAtMillis: Long
)

data class SharedVideoItem(
    val id: String,
    val title: String,
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val videoUrl: String = "",
    val videoPublicId: String = "",
    val chunkCount: Int = 0,
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val fileSizeBytes: Long = 0L,
    val durationSec: Int = 0,
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val videoFormat: String = "SHORTS",
    val driveFileId: String = "",
    val driveOwnerEmail: String = "",
    val uploadedByUid: String,
    val uploadedByName: String,
    val createdAtMillis: Long
) {
    val isLongVideo: Boolean
        get() = videoFormat.equals("LONG", ignoreCase = true)
}

data class SharedAudioItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val audioUrl: String = "",
    val driveFileId: String = "",
    val driveOwnerEmail: String = "",
    val durationSec: Int = 0,
    val fileSizeBytes: Long = 0L,
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    val createdAtMillis: Long = 0L
)

data class AdminRoleItem(
    val email: String = "",
    val displayName: String = "",
    val addedBy: String = "",
    val updatedAtMillis: Long = 0L
)

data class DriveConnectionItem(
    val email: String = "",
    val displayName: String = "",
    val folderId: String = "",
    val folderName: String = "",
    val updatedAtMillis: Long = 0L
)

data class VideoCommentItem(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    val createdAtMillis: Long = 0L
)

data class SharedCourseItem(
    val id: String,
    val title: String,
    val summary: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val instructions: String = "",
    val durationMinutes: Int = 10,
    val category: String = "",
    val imageUrl: String = "",
    val imagePublicId: String = "",
    val imageThumbBase64: String = "",
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String,
    val uploadedByName: String,
    val createdAtMillis: Long
)

data class RecipeItem(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val ingredients: String = "",
    val instructions: String = "",
    val prepMinutes: Int = 15,
    val priceKgs: Int = 0,
    val imageUrl: String = "",
    val imageThumbBase64: String = "",
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    val createdAtMillis: Long = 0L
)

data class ArticleItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val linkedType: String = "", // "", "PDF", "VIDEO", "COURSE", "RECIPE", "AUDIO", "EXERCISE"
    val linkedItemId: String = "",
    val linkedItemTitle: String = "",
    val language: String = "ALL", // "ALL", "KY", "RU", "UZ"
    val isPinned: Boolean = false,
    val authorUid: String = "",
    val authorName: String = "",
    val createdAtMillis: Long = 0L
) {
    val isStory: Boolean
        get() = id.startsWith("story_")
}

enum class ExerciseScheduleMode(val wireValue: String) {
    DAILY("DAILY"),
    PROGRESSIVE_REST("PROGRESSIVE_1_2_THEN_1_1");

    companion object {
        fun fromWire(raw: String?): ExerciseScheduleMode =
            if (raw.equals(PROGRESSIVE_REST.wireValue, ignoreCase = true)) PROGRESSIVE_REST else DAILY
    }
}

enum class ExerciseTimerKind(val wireValue: String) {
    STEPS("STEPS"),
    SETS("SETS"),
    BREATHING("BREATHING");

    companion object {
        fun fromWire(raw: String?): ExerciseTimerKind = when {
            raw.equals(SETS.wireValue, ignoreCase = true) -> SETS
            raw.equals(BREATHING.wireValue, ignoreCase = true) -> BREATHING
            else -> STEPS
        }
    }
}

data class ExerciseTimerConfig(
    val timerKind: ExerciseTimerKind = ExerciseTimerKind.STEPS,
    val setsCount: Int = 0,
    val workSec: Int = 0,
    val restSec: Int = 0,
    val breathTotalMin: Int = 0,
    val inhaleSec: Int = 0,
    val holdSec: Int = 0,
    val exhaleSec: Int = 0
)

data class TimerStepSpec(
    val name: String = "",
    val durationSec: Int = 60,
    val note: String = ""
)

data class ExerciseTimerItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val priceKgs: Int = 0,
    val scheduleMode: ExerciseScheduleMode = ExerciseScheduleMode.DAILY,
    val steps: List<TimerStepSpec> = emptyList(),
    val config: ExerciseTimerConfig = ExerciseTimerConfig(),
    val coverThumbBase64: String = "",
    val isPermanent: Boolean = false,
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val sortOrder: Int = 0,
    val uploadedByUid: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val timerKind: ExerciseTimerKind
        get() = config.timerKind

    val totalDurationSec: Int
        get() = when (config.timerKind) {
            ExerciseTimerKind.BREATHING -> {
                if (config.breathTotalMin > 0) config.breathTotalMin * 60
                else steps.sumOf { it.durationSec.coerceAtLeast(0) }
            }
            ExerciseTimerKind.SETS -> {
                if (config.setsCount > 0 && config.workSec > 0) {
                    config.setsCount * config.workSec + (config.setsCount - 1).coerceAtLeast(0) * config.restSec.coerceAtLeast(0)
                } else steps.sumOf { it.durationSec.coerceAtLeast(0) }
            }
            ExerciseTimerKind.STEPS -> steps.sumOf { it.durationSec.coerceAtLeast(0) }
        }
}

data class ExerciseLogItem(
    val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val exerciseTitle: String = "",
    val dateKey: String = "", // YYYY-MM-DD
    val durationSec: Int = 0,
    val stepsCompleted: Int = 0,
    val completedAtMillis: Long = 0L
)

data class CourseModuleItem(
    val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val description: String = "",
    val itemType: String = "ARTICLE", // "ARTICLE", "PDF", "VIDEO", "AUDIO", "RECIPE", "EXERCISE"
    val linkedItemId: String = "",
    val bodyText: String = "",
    val imageThumbBase64: String = "",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = 0L
)

data class PaymentBankItem(
    val id: String = "",
    val name: String = "",
    val accountNumber: String = "",
    val recipientName: String = "",
    val qrImageUrl: String = "",
    val qrThumbBase64: String = "",
    val sortOrder: Int = 0
)

enum class TopUpBank(val label: String) {
    MBANK("MBank"),
    OBANK("O!Bank")
}

enum class TopUpStatus {
    PENDING,
    APPROVED,
    REJECTED
}

data class WalletAccount(
    val userId: String = "",
    val balanceKgs: Long = 0L,
    val lastPurchaseId: String = ""
)

data class PurchaseItem(
    val id: String,
    val itemType: UploadContentType,
    val itemId: String,
    val title: String,
    val priceKgs: Int,
    val purchasedAtMillis: Long
) {
    companion object {
        fun keyFor(type: UploadContentType, itemId: String): String =
            "${type.name.lowercase()}_${itemId}"
    }
}

data class TopUpRequestItem(
    val id: String,
    val userId: String,
    val userName: String = "",
    val userEmail: String = "",
    val bank: TopUpBank = TopUpBank.MBANK,
    val bankId: String = "",
    val bankName: String = "",
    val amountKgs: Int = 0,
    val approvedAmountKgs: Int = 0,
    val senderPhone: String = "",
    val receiptUrl: String = "",
    val receiptThumbBase64: String = "",
    val note: String = "",
    val status: TopUpStatus = TopUpStatus.PENDING,
    val createdAtMillis: Long = 0L
)

data class PaymentSettings(
    val mbankNumber: String = "",
    val mbankName: String = "",
    val obankNumber: String = "",
    val obankName: String = "",
    val note: String = ""
) {
    val isConfigured: Boolean
        get() = mbankNumber.isNotBlank() || obankNumber.isNotBlank()
}

/**
 * Non-secret public Cloudinary unsigned upload settings configurable by Admin directly
 * inside the app (never stores api_secret).
 */
data class CloudinarySettings(
    val cloudName: String = "",
    val uploadPreset: String = ""
) {
    val isConfigured: Boolean
        get() = cloudName.isNotBlank() &&
            !cloudName.startsWith("MY_") &&
            uploadPreset.isNotBlank() &&
            !uploadPreset.startsWith("MY_")
}

enum class SupportMessageRole {
    USER,
    ADMIN,
    SYSTEM
}

data class SupportThreadItem(
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val lastMessage: String = "",
    val awaitingAdminReply: Boolean = false,
    val hasUnreadForAdmin: Boolean = false,
    val hasUnreadForUser: Boolean = false,
    val unreadCountForAdmin: Int = 0,
    val unreadCountForUser: Int = 0,
    val lastTopUpAmountKgs: Int = 0,
    val lastTopUpBank: String = "",
    val updatedAtMillis: Long = 0L
)

data class SupportMessageItem(
    val id: String = "",
    val senderUid: String = "",
    val senderRole: SupportMessageRole = SupportMessageRole.USER,
    val text: String = "",
    val receiptThumbBase64: String = "",
    val mediaType: String = "", // "", "IMAGE", "AUDIO"
    val mediaUrl: String = "",
    val audioBase64: String = "",
    val audioDurationSec: Int = 0,
    val readByAdmin: Boolean = false,
    val readByUser: Boolean = false,
    val createdAtMillis: Long = 0L
)

data class UserDirectoryItem(
    val userId: String = "",
    val displayName: String = "",
    val age: Int = 0,
    val gender: String = "", // "", "MALE", "FEMALE"
    val email: String = "",
    val country: String = "",
    val region: String = "",
    val city: String = "",
    val address: String = "",
    val language: String = "KY",
    val updatedAtMillis: Long = 0L
) {
    val locationSummary: String
        get() = listOf(country, region, city, address)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
}

data class NewsItem(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val category: String = "ANNOUNCEMENT",
    val language: String = "ALL", // "ALL", "KY", "RU", "UZ"
    val isPinned: Boolean = false,
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val createdAtMillis: Long = 0L
)

data class PaywallTarget(
    val itemType: UploadContentType,
    val itemId: String,
    val title: String,
    val previewText: String,
    val priceKgs: Int,
    val coverThumbBase64: String,
    val language: AppLanguage,
    val isAdultContent: Boolean
)

data class ExerciseInfo(
    val id: ExerciseId,
    val title: String,
    val shortTitle: String,
    val durationMinutes: Int,
    val levelRange: String,
    val summary: String,
    val steps: List<String>,
    val tip: String,
    val isOptional: Boolean = false
)

data class GuideItem(
    val id: GuideTopicId,
    val title: String,
    val subtitle: String,
    val badge: String,
    val bullets: List<String>,
    val warningText: String? = null
)

data class WeekSchedule(
    val weekNumber: Int,
    val title: String,
    val jelqRange: String,
    val guidance: String,
    val workoutDayIndices: Set<Int> = setOf(0, 2, 4) // Mon, Wed, Fri
)

sealed class BookBlock {
    data class Heading(val text: String) : BookBlock()
    data class Page(val label: String) : BookBlock()
    data class Paragraph(val text: String) : BookBlock()
}

data class BookChapter(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val pageRange: String,
    val readMinutes: Int,
    val blocks: List<BookBlock>
)

data class ChapterSearchResult(
    val chapter: BookChapter,
    val matchCount: Int,
    val snippet: String
)

data class UserPrefs(
    val language: AppLanguage = AppLanguage.KY,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val readerFontSizeSp: Float = 16f,
    val readerTheme: ReaderThemeMode = ReaderThemeMode.LIGHT,
    val readerUseSerif: Boolean = true,
    val readerLineSpacing: ReaderLineSpacing = ReaderLineSpacing.COMFORT,
    val lastReadChapterId: String = "intro",
    val disclaimerAccepted: Boolean = false,
    // Onboarding & Profile fields
    val onboardingCompleted: Boolean = false,
    val languageSelected: Boolean = false,
    val displayName: String = "",
    val age: Int = 0,
    val gender: String = "", // "", "MALE", "FEMALE"
    val country: String = "",
    val region: String = "",
    val city: String = "",
    val address: String = ""
) {
    val isAdult: Boolean
        get() = age >= 18

    val locationSummary: String
        get() = listOf(country, region, city)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
}

data class TimerState(
    val activeStepIndex: Int = 0,
    val secondsLeft: Int = 10 * 60,
    val totalSeconds: Int = 10 * 60,
    val isRunning: Boolean = false,
    val autoChain: Boolean = true,
    val sessionCompleted: Boolean = false,
    val isBreathingMode: Boolean = false,
    val breathingPhase: BreathingPhase = BreathingPhase.INHALE,
    val breathingSecondsLeft: Int = 4,
    val breathingCycleCount: Int = 0
)

enum class BreathingPhase(val label: String, val hint: String, val durationSec: Int) {
    INHALE("Дем алыңыз", "Мурдуңуз менен жай", 4),
    HOLD("Кармап туруңуз", "Тынч бошоңдоп", 7),
    EXHALE("Чыгарыңыз", "Оозуңуз менен акырын", 8)
}
