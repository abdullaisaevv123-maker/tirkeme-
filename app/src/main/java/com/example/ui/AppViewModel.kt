package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.BUILT_IN_CO_ADMIN_EMAILS
import com.example.data.AdminRoleItem
import com.example.data.AppDatabase
import com.example.data.AppLanguage
import com.example.data.AppTab
import com.example.data.ArticleItem
import com.example.data.BookChapter
import com.example.data.BookRepository
import com.example.data.BreathingPhase
import com.example.data.ChapterSearchResult
import com.example.data.CloudSyncRepository
import com.example.data.CloudV2Repository
import com.example.data.CloudV4Repository
import com.example.data.CloudV5Repository
import com.example.data.CloudinaryConfigurationException
import com.example.data.CloudinaryPdfRepository
import com.example.data.CloudinarySettings
import com.example.data.CourseModuleItem
import com.example.data.DriveConnectionItem
import com.example.data.DriveFileSummary
import com.example.data.DriveFolderTarget
import com.example.data.ExerciseLogItem
import com.example.data.ExerciseScheduleHelper
import com.example.data.ExerciseScheduleMode
import com.example.data.ExerciseTimerItem
import com.example.data.GOOGLE_DRIVE_APP_FILE_SCOPE
import com.example.data.GOOGLE_DRIVE_FILE_SCOPE
import com.example.data.GoogleDriveRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import com.example.data.GuideTopicId
import com.example.data.LibrarySubTab
import com.example.data.LocalizedContent
import com.example.data.MeasurementItem
import com.example.data.NewsItem
import com.example.data.PaymentBankItem
import com.example.data.PaymentSettings
import com.example.data.PaywallTarget
import com.example.data.PdfLibraryRepository
import com.example.data.PdfPageItem
import com.example.data.PreferencesRepository
import com.example.data.ProgramContent
import com.example.data.PurchaseItem
import com.example.data.PurchasedFilter
import com.example.data.ReaderLineSpacing
import com.example.data.ReaderThemeMode
import com.example.data.ReadingProgressItem
import com.example.data.RecipeItem
import com.example.data.SelectedMediaInfo
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.SupportMessageItem
import com.example.data.SupportThreadItem
import com.example.data.TimerState
import com.example.data.TimerStepSpec
import com.example.data.TopUpBank
import com.example.data.TopUpRequestItem
import com.example.data.TopUpStatus
import com.example.data.UploadContentType
import com.example.data.UserDirectoryItem
import com.example.data.UserPdfEntity
import com.example.data.UserPrefs
import com.example.data.VideoCommentItem
import com.example.data.VideoFormat
import com.example.data.WalletAccount
import com.example.data.extendedStringsFor
import com.example.data.newsStringsFor
import com.example.data.stringsFor
import com.example.data.supportStringsFor
import com.example.data.v2StringsFor
import com.example.data.v4StringsFor
import com.example.data.walletStringsFor
import com.example.ui.theme.ThemeMode
import com.example.util.AppNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

data class MainUiState(
    val userId: String = "",
    val activeTab: AppTab = AppTab.HOME,
    val librarySubTab: LibrarySubTab = LibrarySubTab.BOOKS,
    val prefs: UserPrefs = UserPrefs(),
    val cloudPrefsLoaded: Boolean = false,
    val completedDayKeys: Set<String> = emptySet(),
    val measurements: List<MeasurementItem> = emptyList(),
    val bookmarkedChapterIds: Set<String> = emptySet(),
    val readingProgress: Map<String, ReadingProgressItem> = emptyMap(),
    val userPdfs: List<UserPdfEntity> = emptyList(),
    val sharedPdfs: List<SharedPdfItem> = emptyList(),
    val sharedVideos: List<SharedVideoItem> = emptyList(),
    val sharedCourses: List<SharedCourseItem> = emptyList(),
    val recipes: List<RecipeItem> = emptyList(),
    val articles: List<ArticleItem> = emptyList(),
    val paymentBanks: List<PaymentBankItem> = emptyList(),
    val paymentSettings: PaymentSettings = PaymentSettings(),
    val wallet: WalletAccount = WalletAccount(),
    val purchases: List<PurchaseItem> = emptyList(),
    val topUpRequests: List<TopUpRequestItem> = emptyList(),
    val cloudinarySettings: CloudinarySettings = CloudinarySettings(),
    val isCloudinaryConfigured: Boolean = false,
    val isTestingCloudinary: Boolean = false,
    val supportThreads: List<SupportThreadItem> = emptyList(),
    val userSupportThread: SupportThreadItem? = null,
    val activeAdminSupportThreadId: String? = null,
    val activeSupportMessages: List<SupportMessageItem> = emptyList(),
    val isSupportChatOpen: Boolean = false,
    val newsItems: List<NewsItem> = emptyList(),
    val isNewsScreenOpen: Boolean = false,
    val isPublishingNews: Boolean = false,
    val lastSeenNewsMillis: Long = 0L,
    val isImportingPdf: Boolean = false,
    val isUploadingMedia: Boolean = false,
    val mediaUploadProgress: Float? = null,
    val mediaUploadStatusText: String? = null,
    val isSubmittingTopUp: Boolean = false,
    val isPurchasing: Boolean = false,
    val downloadingSharedPdfId: String? = null,
    val pdfDownloadProgress: Float = 0f,
    val openPdfId: String? = null,
    val openPagedPdfId: String? = null,
    val activePagedPdfPages: List<PdfPageItem> = emptyList(),
    val videoLikesMap: Map<String, Set<String>> = emptyMap(),
    val activeVideoComments: List<VideoCommentItem> = emptyList(),
    val articleLikesMap: Map<String, Set<String>> = emptyMap(),
    val activeArticleComments: List<VideoCommentItem> = emptyList(),
    val purchasedFilter: PurchasedFilter? = null,
    val chapters: List<BookChapter> = emptyList(),
    val isLoadingBook: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<ChapterSearchResult> = emptyList(),
    val showBookmarksOnly: Boolean = false,
    val openReaderChapterId: String? = null,
    val isTimerOpen: Boolean = false,
    val activeGuideModal: GuideTopicId? = null,
    val isAdminStudioOpen: Boolean = false,
    val adminStudioInitialType: UploadContentType = UploadContentType.PDF,
    val adminStudioInitialSection: Int = -1,
    val isWalletSheetOpen: Boolean = false,
    val paywallTarget: PaywallTarget? = null,
    val pendingTrainingCourse: SharedCourseItem? = null,
    val pendingRecipe: RecipeItem? = null,
    val pendingLongVideo: SharedVideoItem? = null,
    val userDirectory: List<UserDirectoryItem> = emptyList(),
    val isOwnerAdmin: Boolean = false,
    val isCoAdmin: Boolean = false,
    val sharedAudios: List<SharedAudioItem> = emptyList(),
    val adminRoles: List<AdminRoleItem> = emptyList(),
    val driveConnections: List<DriveConnectionItem> = emptyList(),
    val driveAccessToken: String? = null,
    val driveTypedFolders: Map<DriveFolderTarget, Pair<String, String>> = emptyMap(),
    val adminOpenedFromChatHub: Boolean = false,
    val toastMessage: String? = null
) {
    val isEffectiveAdmin: Boolean
        get() = isOwnerAdmin || isCoAdmin

    val purchasedKeys: Set<String>
        get() = purchases.map { it.id }.toSet()
}

class AppViewModel(
    private val app: Application,
    private val currentUserId: String,
    private val userEmail: String,
    private val prefsRepo: PreferencesRepository,
    private val bookRepo: BookRepository,
    private val cloudRepo: CloudSyncRepository,
    private val cloudV2Repo: CloudV2Repository,
    private val pdfRepo: PdfLibraryRepository,
    private val cloudinaryRepo: CloudinaryPdfRepository
) : ViewModel() {

    private val isOwnerAdmin: Boolean = userEmail.equals(ADMIN_EMAIL, ignoreCase = true)
    private val isBuiltInCoAdmin: Boolean = userEmail.trim().lowercase() in BUILT_IN_CO_ADMIN_EMAILS
    private val cloudV4Repo = CloudV4Repository()
    private val cloudV5Repo = CloudV5Repository()
    private val driveRepo = GoogleDriveRepository(app)
    private val _isCoAdmin = MutableStateFlow(isBuiltInCoAdmin)
    private val isAdmin: Boolean
        get() = isOwnerAdmin || _isCoAdmin.value
    private val _isEffectiveAdminFlow = _isCoAdmin.map { co -> isOwnerAdmin || co }
        .stateIn(viewModelScope, SharingStarted.Eagerly, isOwnerAdmin || isBuiltInCoAdmin)

    private val _activeCourseIdForModules = MutableStateFlow<String?>(null)
    private val _pendingExerciseTimer = MutableStateFlow<ExerciseTimerItem?>(null)
    val pendingExerciseTimer: StateFlow<ExerciseTimerItem?> = _pendingExerciseTimer.asStateFlow()

    val exerciseTimers: StateFlow<List<ExerciseTimerItem>> = cloudV5Repo.observeExerciseTimers()
        .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exerciseLogs: StateFlow<List<ExerciseLogItem>> = cloudV5Repo.observeMyExerciseLogs()
        .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCourseModules: StateFlow<List<CourseModuleItem>> = _activeCourseIdForModules
        .flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else cloudV5Repo.observeCourseModules(cid)
                .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chapters = MutableStateFlow<List<BookChapter>>(emptyList())
    private val _isLoadingBook = MutableStateFlow(true)
    private val _cloudPrefsLoaded = MutableStateFlow(false)
    private val _activeTab = MutableStateFlow(AppTab.HOME)
    private val _librarySubTab = MutableStateFlow(LibrarySubTab.BOOKS)
    private val _searchQuery = MutableStateFlow("")
    private val _showBookmarksOnly = MutableStateFlow(false)
    private val _openReaderChapterId = MutableStateFlow<String?>(null)
    private val _openPdfId = MutableStateFlow<String?>(null)
    private val _isImportingPdf = MutableStateFlow(false)
    private val _isUploadingMedia = MutableStateFlow(false)
    private val _mediaUploadProgress = MutableStateFlow<Float?>(null)
    private val _mediaUploadStatusText = MutableStateFlow<String?>(null)
    private val _mediaUploadError = MutableStateFlow<String?>(null)
    val mediaUploadError: StateFlow<String?> = _mediaUploadError.asStateFlow()
    private val _isSubmittingTopUp = MutableStateFlow(false)
    private val _isPurchasing = MutableStateFlow(false)
    private val _downloadingSharedPdfId = MutableStateFlow<String?>(null)
    private val _pdfDownloadProgress = MutableStateFlow(0f)
    private val _openPagedPdfId = MutableStateFlow<String?>(null)
    private val _activeSocialVideoId = MutableStateFlow<String?>(null)
    private val _videoLikesMap = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val _activeSocialArticleId = MutableStateFlow<String?>(null)
    private val _articleLikesMap = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val _purchasedFilter = MutableStateFlow<PurchasedFilter?>(null)
    private val _isTimerOpen = MutableStateFlow(false)
    private val _activeGuideModal = MutableStateFlow<GuideTopicId?>(null)
    private val _isAdminStudioOpen = MutableStateFlow(false)
    private val _adminStudioInitialType = MutableStateFlow(UploadContentType.PDF)
    private val _adminStudioInitialSection = MutableStateFlow(-1)
    private val _adminStudioInitialVideoFormat = MutableStateFlow(VideoFormat.SHORTS.wireValue)
    val adminStudioInitialVideoFormat: StateFlow<String> = _adminStudioInitialVideoFormat.asStateFlow()
    private val _adminOpenedFromChatHub = MutableStateFlow(false)
    private val _driveAccessToken = MutableStateFlow<String?>(null)
    private val drivePrefs = app.getSharedPreferences("mashyguu_drive_prefs", Context.MODE_PRIVATE)
    private val _localDriveFolder = MutableStateFlow<Pair<String, String>?>(
        run {
            val key = userEmail.trim().lowercase()
            val id = drivePrefs.getString("folder_id_$key", "").orEmpty()
            val name = drivePrefs.getString("folder_name_$key", "").orEmpty()
            if (id.isNotBlank()) id to name.ifBlank { "ChempionMen" } else null
        }
    )
    private val _driveTypedFolders = MutableStateFlow<Map<DriveFolderTarget, Pair<String, String>>>(
        run {
            val key = userEmail.trim().lowercase()
            buildMap {
                DriveFolderTarget.entries.forEach { target ->
                    val id = drivePrefs.getString("folder_id_${target.key}_$key", "").orEmpty()
                    val name = drivePrefs.getString("folder_name_${target.key}_$key", "").orEmpty()
                    if (id.isNotBlank()) {
                        put(target, id to name.ifBlank { target.defaultFolderName })
                    }
                }
            }
        }
    )
    private val _isTestingCloudinary = MutableStateFlow(false)
    private val _isSupportChatOpen = MutableStateFlow(false)
    private val _activeAdminSupportThreadId = MutableStateFlow<String?>(null)
    private val newsPrefs = app.getSharedPreferences("mashyguu_news", Context.MODE_PRIVATE)
    private val newsLastSeenKey = "last_seen_$currentUserId"
    private val _isNewsScreenOpen = MutableStateFlow(false)
    private val _isPublishingNews = MutableStateFlow(false)
    private val _lastSeenNewsMillis = MutableStateFlow(newsPrefs.getLong(newsLastSeenKey, 0L))
    private val _isWalletSheetOpen = MutableStateFlow(false)
    private val _paywallTarget = MutableStateFlow<PaywallTarget?>(null)
    private val _pendingTrainingCourse = MutableStateFlow<SharedCourseItem?>(null)
    private val _pendingRecipe = MutableStateFlow<RecipeItem?>(null)
    private val _pendingLongVideo = MutableStateFlow<SharedVideoItem?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null
    private var lastSavedProgress: Pair<String, Int>? = null

    // Notification guards so loud alerts fire only on genuine new/changed events (never on initial snapshot)
    private var topUpAlertsInitialized = false
    private val seenTopUpStatuses = mutableMapOf<String, TopUpStatus>()
    private val seenAdminPendingIds = mutableSetOf<String>()
    private var userSupportAlertInitialized = false
    private var lastSeenUserSupportReplyTs = 0L
    private var adminSupportAlertsInitialized = false
    private val seenAdminSupportTimestamps = mutableMapOf<String, Long>()
    private var newsAlertsInitialized = false
    private val seenNewsIds = mutableSetOf<String>()

    private fun isPureCancellation(error: Throwable): Boolean {
        return error is CancellationException &&
            generateSequence<Throwable>(error) { it.cause }
                .none { it is com.google.firebase.firestore.FirebaseFirestoreException }
    }

    private fun parseLang(raw: String): AppLanguage =
        enumValues<AppLanguage>().firstOrNull { it.name == raw } ?: AppLanguage.KY

    private val safeCloudPrefs = cloudRepo.observePrefs(currentUserId)
        .onEach { _cloudPrefsLoaded.value = true }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            _cloudPrefsLoaded.value = true
            emit(null)
        }

    private val safeCompletedDays = cloudRepo.observeCompletedDays(currentUserId)
        .map { list -> list.map { it.id }.toSet() }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptySet())
        }

    private val safeMeasurements = cloudRepo.observeMeasurements(currentUserId)
        .map { list ->
            list.map { dto ->
                MeasurementItem(
                    id = dto.id,
                    recordedAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    lengthCm = dto.lengthCm.toFloat(),
                    girthCm = dto.girthCm.toFloat(),
                    note = dto.note
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeBookmarks = cloudRepo.observeBookmarks(currentUserId)
        .map { list -> list.map { it.id }.toSet() }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptySet())
        }

    private val safeProgress = cloudRepo.observeReadingProgress(currentUserId)
        .map { list ->
            list.associate { dto ->
                dto.id to ReadingProgressItem(
                    chapterId = dto.id,
                    lastBlockIndex = dto.lastBlockIndex.toInt(),
                    totalBlocks = dto.totalBlocks.toInt().coerceAtLeast(1)
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyMap())
        }

    private val safeSharedPdfs = cloudRepo.observeSharedPdfs(currentUserId)
        .map { list ->
            list.map { dto ->
                SharedPdfItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    previewText = dto.previewText,
                    priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                    freePreviewPages = dto.freePreviewPages.toInt().coerceAtLeast(0),
                    isPagedMode = dto.isPagedMode,
                    secureUrl = dto.secureUrl,
                    publicId = dto.publicId,
                    pageCount = dto.pageCount.toInt().coerceAtLeast(1),
                    fileSizeBytes = dto.fileSizeBytes,
                    coverThumbBase64 = dto.coverThumbBase64,
                    coverImageUrl = dto.coverImageUrl,
                    driveFileId = dto.driveFileId,
                    driveOwnerEmail = dto.driveOwnerEmail,
                    language = parseLang(dto.language),
                    isAdultContent = dto.isAdultContent,
                    uploadedByUid = dto.uploadedByUid,
                    uploadedByName = dto.uploadedByName,
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeSharedVideos = cloudRepo.observeSharedVideos(currentUserId)
        .map { list ->
            list.map { dto ->
                SharedVideoItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    previewText = dto.previewText,
                    priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                    videoUrl = dto.videoUrl,
                    videoPublicId = dto.videoPublicId,
                    chunkCount = dto.chunkCount.toInt().coerceAtLeast(0),
                    coverImageUrl = dto.coverImageUrl,
                    coverThumbBase64 = dto.coverThumbBase64,
                    fileSizeBytes = dto.fileSizeBytes,
                    durationSec = dto.durationSec.toInt(),
                    language = parseLang(dto.language),
                    isAdultContent = dto.isAdultContent,
                    videoFormat = dto.videoFormat.ifBlank { VideoFormat.SHORTS.wireValue },
                    driveFileId = dto.driveFileId,
                    driveOwnerEmail = dto.driveOwnerEmail,
                    uploadedByUid = dto.uploadedByUid,
                    uploadedByName = dto.uploadedByName,
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeSharedCourses = cloudRepo.observeSharedCourses(currentUserId)
        .map { list ->
            list.map { dto ->
                SharedCourseItem(
                    id = dto.id,
                    title = dto.title,
                    summary = dto.summary,
                    previewText = dto.previewText,
                    priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                    instructions = dto.instructions,
                    durationMinutes = dto.durationMinutes.toInt().coerceAtLeast(1),
                    category = dto.category,
                    imageUrl = dto.imageUrl,
                    imagePublicId = dto.imagePublicId,
                    imageThumbBase64 = dto.imageThumbBase64,
                    language = parseLang(dto.language),
                    isAdultContent = dto.isAdultContent,
                    uploadedByUid = dto.uploadedByUid,
                    uploadedByName = dto.uploadedByName,
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safePaymentSettings = cloudRepo.observePaymentSettings(currentUserId)
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(PaymentSettings())
        }

    private val safeWallet = cloudRepo.observeWallet(currentUserId)
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(WalletAccount(userId = currentUserId, balanceKgs = 0L))
        }

    private val safePurchases = cloudRepo.observePurchases(currentUserId)
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeTopUpRequests = _isEffectiveAdminFlow.flatMapLatest { effAdmin ->
        if (effAdmin) cloudRepo.observeAllTopUpRequests(currentUserId)
        else cloudRepo.observeUserTopUpRequests(currentUserId)
    }
        .onEach { list -> handleTopUpNotifications(list) }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeCloudinarySettings = cloudRepo.observeCloudinarySettings(currentUserId)
        .onEach { cfg -> cloudinaryRepo.updateRuntimeSettings(cfg) }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(CloudinarySettings())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeUserSupportThread = _isEffectiveAdminFlow.flatMapLatest { effAdmin ->
        if (effAdmin) flowOf(null)
        else cloudRepo.observeUserSupportThread(currentUserId)
            .onEach { thread -> handleUserSupportNotification(thread) }
    }.catch { e ->
        if (isPureCancellation(e)) throw e
        emit(null)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeAllSupportThreads = _isEffectiveAdminFlow.flatMapLatest { effAdmin ->
        if (effAdmin) cloudRepo.observeAllSupportThreads(currentUserId)
            .onEach { list -> handleAdminSupportNotifications(list) }
        else flowOf(emptyList())
    }.catch { e ->
        if (isPureCancellation(e)) throw e
        emit(emptyList())
    }

    private val safeNews = cloudRepo.observeNews(currentUserId)
        .onEach { list -> handleNewsNotifications(list) }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeActiveSupportMessages = combine(
        _isSupportChatOpen,
        _activeAdminSupportThreadId,
        _isAdminStudioOpen,
        _activeTab,
        _isEffectiveAdminFlow
    ) { chatOpen, adminThreadId, studioOpen, tab, effAdmin ->
        Pair(Triple(chatOpen, adminThreadId, studioOpen || tab == AppTab.ADMIN), effAdmin)
    }.flatMapLatest { (triple, effAdmin) ->
        val (chatOpen, adminThreadId, adminVisible) = triple
        val targetId = when {
            effAdmin && adminVisible && !adminThreadId.isNullOrBlank() -> adminThreadId
            !effAdmin && chatOpen -> currentUserId
            else -> null
        }
        if (targetId == null) flowOf(emptyList())
        else cloudRepo.observeSupportMessages(targetId, currentUserId)
            .onEach { list ->
                if (list.isNotEmpty()) {
                    if (effAdmin && adminVisible && !adminThreadId.isNullOrBlank()) {
                        val hasUnread = list.any { it.senderRole != com.example.data.SupportMessageRole.ADMIN && !it.readByAdmin }
                        if (hasUnread) viewModelScope.launch { cloudRepo.markSupportThreadReadByAdmin(adminThreadId) }
                    } else if (!effAdmin && chatOpen) {
                        val hasUnread = list.any { it.senderRole == com.example.data.SupportMessageRole.ADMIN && !it.readByUser }
                        if (hasUnread) viewModelScope.launch { cloudRepo.markSupportThreadReadByUser() }
                    }
                }
            }
            .catch { e ->
                if (isPureCancellation(e)) throw e
                emit(emptyList())
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeUserDirectory = _isEffectiveAdminFlow.flatMapLatest { effAdmin ->
        if (effAdmin) cloudRepo.observeUserDirectory(currentUserId)
        else flowOf(emptyList())
    }.catch { e ->
        if (isPureCancellation(e)) throw e
        emit(emptyList())
    }

    private val safeSharedAudios = cloudV4Repo.observeSharedAudios()
        .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeAdminRoles = _isEffectiveAdminFlow.flatMapLatest { effAdmin ->
        if (effAdmin) cloudV4Repo.observeAdminRoles()
        else flowOf(emptyList())
    }.catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeDriveConnections = combine(
        _isEffectiveAdminFlow.flatMapLatest { effAdmin ->
            if (effAdmin) cloudV4Repo.observeDriveConnections()
            else flowOf(emptyList())
        }.catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        },
        _localDriveFolder
    ) { remote, localPair ->
        val hasMine = remote.any { it.email.equals(userEmail, ignoreCase = true) && it.folderId.isNotBlank() }
        if (hasMine || localPair == null || userEmail.isBlank()) {
            val mine = remote.find { it.email.equals(userEmail, ignoreCase = true) && it.folderId.isNotBlank() }
            if (mine != null) {
                val key = userEmail.trim().lowercase()
                drivePrefs.edit()
                    .putString("folder_id_$key", mine.folderId)
                    .putString("folder_name_$key", mine.folderName.ifBlank { "ChempionMen" })
                    .apply()
            }
            remote
        } else {
            remote + DriveConnectionItem(
                email = userEmail.trim().lowercase(),
                displayName = userEmail.substringBefore("@"),
                folderId = localPair.first,
                folderName = localPair.second
            )
        }
    }

    private val safeRecipes = cloudV2Repo.observeRecipes()
        .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }

    private val safeArticles = cloudV2Repo.observeArticles()
        .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }

    private val safePaymentBanks = cloudV2Repo.observePaymentBanks()
        .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeActivePagedPdfPages = _openPagedPdfId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList())
        else cloudV2Repo.observePdfPages(id)
            .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeActiveVideoComments = _activeSocialVideoId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList())
        else cloudV2Repo.observeVideoComments(id)
            .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeActiveVideoLikes = _activeSocialVideoId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyMap())
        else cloudV2Repo.observeVideoLikes(id)
            .onEach { likesSet -> _videoLikesMap.update { it + (id to likesSet) } }
            .map { _videoLikesMap.value }
            .catch { e -> if (isPureCancellation(e)) throw e; emit(_videoLikesMap.value) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeActiveArticleComments = _activeSocialArticleId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList())
        else cloudV2Repo.observeArticleComments(id)
            .catch { e -> if (isPureCancellation(e)) throw e; emit(emptyList()) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val safeActiveArticleLikes = _activeSocialArticleId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyMap())
        else cloudV2Repo.observeArticleLikes(id)
            .onEach { likesSet -> _articleLikesMap.update { it + (id to likesSet) } }
            .map { _articleLikesMap.value }
            .catch { e -> if (isPureCancellation(e)) throw e; emit(_articleLikesMap.value) }
    }

    private val mergedPrefsFlow = combine(
        prefsRepo.prefsFlow,
        safeCloudPrefs
    ) { local, cloud ->
        cloud ?: local
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val searchResultsFlow: StateFlow<List<ChapterSearchResult>> = combine(
        _chapters,
        _searchQuery
    ) { chapters, query -> chapters to query }
        .debounce { (_, query) -> if (query.isBlank()) 0L else 180L }
        .mapLatest { (chapters, query) ->
            if (query.isBlank() || chapters.isEmpty()) emptyList()
            else bookRepo.searchChapters(chapters, query)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val cloudBundle = combine(
        mergedPrefsFlow,
        _cloudPrefsLoaded,
        safeCompletedDays,
        safeMeasurements,
        combine(safeBookmarks, safeProgress) { bm, pr -> bm to pr }
    ) { prefs, cloudLoaded, days, meas, bmPr ->
        CloudBundle(prefs, cloudLoaded, days, meas, bmPr.first, bmPr.second)
    }

    private val mediaBundle = combine(
        safeSharedPdfs,
        safeSharedVideos,
        safeSharedCourses,
        _downloadingSharedPdfId,
        _pdfDownloadProgress
    ) { pdfs, videos, courses, dlId, dlProg ->
        MediaBundle(pdfs, videos, courses, dlId, dlProg)
    }

    private val walletBundle = combine(
        safePaymentSettings,
        safeWallet,
        safePurchases,
        safeTopUpRequests,
        combine(_isSubmittingTopUp, _isPurchasing, _isWalletSheetOpen, _paywallTarget) { sub, pur, open, target ->
            WalletOverlay(sub, pur, open, target)
        }
    ) { payCfg, wallet, purchases, reqs, wOverlay ->
        WalletBundle(payCfg, wallet, purchases, reqs, wOverlay)
    }

    private val bookAndPdfBundle = combine(
        combine(_activeTab, _chapters, _isLoadingBook, _searchQuery, _showBookmarksOnly) { tab, ch, load, q, bmOnly ->
            BookUiCore(tab, ch, load, q, bmOnly)
        },
        searchResultsFlow,
        combine(_openReaderChapterId, _openPdfId, _isImportingPdf, _isUploadingMedia, _mediaUploadProgress) { chId, pdfId, imp, up, prog ->
            PdfUiCore(chId, pdfId, imp, up, prog)
        },
        pdfRepo.pdfsFlow
    ) { uiCore, results, pdfCore, localPdfs ->
        BookPdfBundle(uiCore, results, pdfCore, localPdfs)
    }

    private val overlayBundle = combine(
        _isTimerOpen,
        _activeGuideModal,
        combine(_isAdminStudioOpen, _adminStudioInitialType, _adminStudioInitialSection) { open, type, sec ->
            Triple(open, type, sec)
        },
        _pendingTrainingCourse,
        _toastMessage
    ) { timerOpen, guideId, studio, pendingCourse, toast ->
        OverlayBundle(timerOpen, guideId, studio.first, studio.second, studio.third, pendingCourse, toast)
    }

    private val newsBundle = combine(
        safeNews,
        _isNewsScreenOpen,
        _isPublishingNews,
        _lastSeenNewsMillis
    ) { items, open, pub, lastSeen ->
        NewsBundle(items, open, pub, lastSeen)
    }

    private val supportBundle = combine(
        safeCloudinarySettings,
        _isTestingCloudinary,
        safeUserSupportThread,
        safeAllSupportThreads,
        combine(_isSupportChatOpen, _activeAdminSupportThreadId, safeActiveSupportMessages) { open, activeId, msgs ->
            Triple(open, activeId, msgs)
        }
    ) { cfg, testing, userThread, allThreads, chat ->
        SupportBundle(cfg, testing, userThread, allThreads, chat.first, chat.second, chat.third)
    }

    private val articleSocialBundle = combine(
        safeActiveArticleLikes,
        _articleLikesMap,
        safeActiveArticleComments
    ) { _, mapVal, cm -> mapVal to cm }

    private val v2Bundle = combine(
        combine(safeRecipes, safeArticles, safePaymentBanks) { rc, ar, bk -> Triple(rc, ar, bk) },
        combine(_openPagedPdfId, safeActivePagedPdfPages) { id, pgs -> id to pgs },
        combine(
            combine(safeActiveVideoLikes, _videoLikesMap, safeActiveVideoComments) { _, mapVal, cm -> mapVal to cm },
            articleSocialBundle
        ) { vidSoc, artSoc -> vidSoc to artSoc },
        combine(_purchasedFilter, _pendingRecipe, _mediaUploadStatusText) { pf, pr, st -> Triple(pf, pr, st) },
        combine(_librarySubTab, _pendingLongVideo, safeUserDirectory) { lst, plv, ud -> Triple(lst, plv, ud) }
    ) { content, paged, social, misc, v3 ->
        V2Bundle(
            recipes = content.first,
            articles = content.second,
            paymentBanks = content.third,
            openPagedPdfId = paged.first,
            activePagedPdfPages = paged.second,
            videoLikesMap = social.first.first,
            activeVideoComments = social.first.second,
            articleLikesMap = social.second.first,
            activeArticleComments = social.second.second,
            purchasedFilter = misc.first,
            pendingRecipe = misc.second,
            uploadStatusText = misc.third,
            librarySubTab = v3.first,
            pendingLongVideo = v3.second,
            userDirectory = v3.third
        )
    }

    private val v4Bundle = combine(
        _isCoAdmin,
        safeSharedAudios,
        safeAdminRoles,
        safeDriveConnections,
        combine(_driveAccessToken, _adminOpenedFromChatHub, _driveTypedFolders) { tok, fromChat, typed ->
            Triple(tok, fromChat, typed)
        }
    ) { coAdmin, audios, roles, conns, misc ->
        V4Bundle(coAdmin, audios, roles, conns, misc.first, misc.second, misc.third)
    }

    val uiState: StateFlow<MainUiState> = combine(
        cloudBundle,
        mediaBundle,
        walletBundle,
        bookAndPdfBundle,
        combine(overlayBundle, supportBundle, newsBundle, v2Bundle, v4Bundle) { ov, sp, nw, v2, v4 ->
            V2CombinedTail(ov, sp, nw, v2, v4)
        }
    ) { cloud, media, wallet, bp, tail ->
        val overlay = tail.overlay
        val support = tail.support
        val news = tail.news
        val v2 = tail.v2
        cloudinaryRepo.updateRuntimeSettings(support.cloudinarySettings)
        MainUiState(
            userId = currentUserId,
            activeTab = bp.uiCore.tab,
            librarySubTab = v2.librarySubTab,
            prefs = cloud.prefs,
            cloudPrefsLoaded = cloud.cloudLoaded,
            completedDayKeys = cloud.dayKeys,
            measurements = cloud.measurements,
            bookmarkedChapterIds = cloud.bookmarkIds,
            readingProgress = cloud.progressMap,
            userPdfs = bp.localPdfs,
            sharedPdfs = media.pdfs,
            sharedVideos = media.videos,
            sharedCourses = media.courses,
            recipes = v2.recipes,
            articles = v2.articles,
            paymentBanks = v2.paymentBanks,
            paymentSettings = wallet.payCfg,
            wallet = wallet.wallet,
            purchases = wallet.purchases,
            topUpRequests = wallet.topUpRequests,
            cloudinarySettings = support.cloudinarySettings,
            isCloudinaryConfigured = cloudinaryRepo.isConfigured,
            isTestingCloudinary = support.isTestingCloudinary,
            supportThreads = support.allThreads,
            userSupportThread = support.userThread,
            activeAdminSupportThreadId = support.activeAdminThreadId,
            activeSupportMessages = support.activeMessages,
            isSupportChatOpen = support.isChatOpen,
            newsItems = news.items,
            isNewsScreenOpen = news.isOpen,
            isPublishingNews = news.isPublishing,
            lastSeenNewsMillis = news.lastSeenMillis,
            isImportingPdf = bp.pdfCore.importing,
            isUploadingMedia = bp.pdfCore.uploading,
            mediaUploadProgress = bp.pdfCore.uploadProgress,
            mediaUploadStatusText = v2.uploadStatusText,
            isSubmittingTopUp = wallet.overlay.submitting,
            isPurchasing = wallet.overlay.purchasing,
            downloadingSharedPdfId = media.downloadingId,
            pdfDownloadProgress = media.downloadProgress,
            openPdfId = bp.pdfCore.openPdfId,
            openPagedPdfId = v2.openPagedPdfId,
            activePagedPdfPages = v2.activePagedPdfPages,
            videoLikesMap = v2.videoLikesMap,
            activeVideoComments = v2.activeVideoComments,
            articleLikesMap = v2.articleLikesMap,
            activeArticleComments = v2.activeArticleComments,
            purchasedFilter = v2.purchasedFilter,
            chapters = bp.uiCore.chapters,
            isLoadingBook = bp.uiCore.loading,
            searchQuery = bp.uiCore.query,
            searchResults = if (bp.uiCore.query.isBlank()) emptyList() else bp.results,
            showBookmarksOnly = bp.uiCore.bookmarksOnly,
            openReaderChapterId = bp.pdfCore.openChapterId,
            isTimerOpen = overlay.timerOpen,
            activeGuideModal = overlay.guideId,
            isAdminStudioOpen = overlay.studioOpen,
            adminStudioInitialType = overlay.studioType,
            adminStudioInitialSection = overlay.studioSection,
            isWalletSheetOpen = wallet.overlay.walletOpen,
            paywallTarget = wallet.overlay.paywallTarget,
            pendingTrainingCourse = overlay.pendingCourse,
            pendingRecipe = v2.pendingRecipe,
            pendingLongVideo = v2.pendingLongVideo,
            userDirectory = v2.userDirectory,
            isOwnerAdmin = isOwnerAdmin,
            isCoAdmin = tail.v4.isCoAdmin,
            sharedAudios = tail.v4.sharedAudios,
            adminRoles = tail.v4.adminRoles,
            driveConnections = tail.v4.driveConnections,
            driveAccessToken = tail.v4.driveAccessToken,
            driveTypedFolders = tail.v4.driveTypedFolders,
            adminOpenedFromChatHub = tail.v4.adminOpenedFromChatHub,
            toastMessage = overlay.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            userId = currentUserId,
            isOwnerAdmin = isOwnerAdmin,
            isCloudinaryConfigured = cloudinaryRepo.isConfigured,
            lastSeenNewsMillis = newsPrefs.getLong(newsLastSeenKey, 0L)
        )
    )

    init {
        viewModelScope.launch {
            _chapters.value = bookRepo.loadChapters()
            _isLoadingBook.value = false
        }
        viewModelScope.launch {
            cloudRepo.saveFullPrefsIfMissing(uiState.value.prefs)
        }
        viewModelScope.launch {
            cloudRepo.ensureWalletInitialized()
        }
        if (isAdmin) {
            viewModelScope.launch {
                runCatching { ensureDriveToken(forceRefresh = false) }
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000L)
            if (!_cloudPrefsLoaded.value) {
                _cloudPrefsLoaded.value = true
            }
        }
        if (!isOwnerAdmin && userEmail.isNotBlank()) {
            viewModelScope.launch {
                cloudV4Repo.observeMyAdminRole(userEmail).collect { co ->
                    _isCoAdmin.value = co
                }
            }
        }
    }

    private fun currentStrings() = stringsFor(uiState.value.prefs.language)
    private fun currentExtended() = extendedStringsFor(uiState.value.prefs.language)
    private fun currentWalletStrings() = walletStringsFor(uiState.value.prefs.language)
    private fun currentSupport() = supportStringsFor(uiState.value.prefs.language)
    private fun currentNewsStrings() = newsStringsFor(uiState.value.prefs.language)
    private fun currentV2() = v2StringsFor(uiState.value.prefs.language)

    private fun fireLoudAlert(notificationId: Int, title: String, body: String) {
        val sp = currentSupport()
        AppNotificationHelper.showLoudAlert(
            context = app,
            channelName = sp.notifChannelName,
            channelDesc = sp.notifChannelDesc,
            notificationId = notificationId,
            title = title,
            body = body
        )
    }

    private fun handleTopUpNotifications(list: List<TopUpRequestItem>) {
        if (!topUpAlertsInitialized) {
            list.forEach {
                seenTopUpStatuses[it.id] = it.status
                if (it.status == TopUpStatus.PENDING) seenAdminPendingIds.add(it.id)
            }
            topUpAlertsInitialized = true
            return
        }
        val sp = currentSupport()
        if (isAdmin) {
            list.filter { it.status == TopUpStatus.PENDING && it.id !in seenAdminPendingIds }.forEach { req ->
                seenAdminPendingIds.add(req.id)
                val who = req.userName.ifBlank { req.userEmail.substringBefore("@") }
                fireLoudAlert(
                    notificationId = req.id.hashCode(),
                    title = sp.notifAdminNewReceiptTitle,
                    body = sp.notifAdminNewReceiptBody(who, req.amountKgs)
                )
            }
            list.forEach { seenTopUpStatuses[it.id] = it.status }
        } else {
            list.forEach { req ->
                val prev = seenTopUpStatuses[req.id]
                seenTopUpStatuses[req.id] = req.status
                if (prev != null && prev != req.status) {
                    when (req.status) {
                        TopUpStatus.APPROVED -> fireLoudAlert(
                            notificationId = req.id.hashCode(),
                            title = sp.notifTopUpApprovedTitle,
                            body = sp.notifTopUpApprovedBody(req.amountKgs)
                        )
                        TopUpStatus.REJECTED -> fireLoudAlert(
                            notificationId = req.id.hashCode(),
                            title = sp.notifTopUpRejectedTitle,
                            body = sp.notifTopUpRejectedBody
                        )
                        TopUpStatus.PENDING -> Unit
                    }
                }
            }
        }
    }

    private fun handleUserSupportNotification(thread: SupportThreadItem?) {
        if (!userSupportAlertInitialized) {
            lastSeenUserSupportReplyTs = thread?.updatedAtMillis ?: 0L
            userSupportAlertInitialized = true
            return
        }
        if (thread != null && thread.hasUnreadForUser && thread.updatedAtMillis > lastSeenUserSupportReplyTs) {
            lastSeenUserSupportReplyTs = thread.updatedAtMillis
            val sp = currentSupport()
            fireLoudAlert(
                notificationId = ("sup_user_${thread.updatedAtMillis}").hashCode(),
                title = sp.notifSupportReplyTitle,
                body = sp.notifSupportReplyBody(thread.lastMessage.take(120))
            )
        }
    }

    private fun handleAdminSupportNotifications(list: List<SupportThreadItem>) {
        // Keep admin loud alerts strictly for payment receipts (handleTopUpNotifications).
        // Regular non-receipt chat messages stay silently reflected by the unread badge in Chat Hub.
        list.forEach { seenAdminSupportTimestamps[it.userId] = it.updatedAtMillis }
        adminSupportAlertsInitialized = true
    }

    private fun handleNewsNotifications(list: List<NewsItem>) {
        if (!newsAlertsInitialized) {
            list.forEach { seenNewsIds.add(it.id) }
            newsAlertsInitialized = true
            return
        }
        val lang = uiState.value.prefs.language.name
        val ns = currentNewsStrings()
        list.forEach { item ->
            if (item.id !in seenNewsIds) {
                seenNewsIds.add(item.id)
                val matchesLang = item.language == "ALL" || item.language == lang
                val fromOther = item.authorUid != currentUserId
                if (matchesLang && fromOther) {
                    fireLoudAlert(
                        notificationId = ("news_${item.id}").hashCode(),
                        title = ns.notifTitle,
                        body = ns.notifBody(item.title)
                    )
                }
            }
        }
    }

    fun openNewsScreen() {
        _isNewsScreenOpen.value = true
        val latestTs = maxOf(
            uiState.value.newsItems.maxOfOrNull { it.createdAtMillis } ?: 0L,
            System.currentTimeMillis()
        )
        _lastSeenNewsMillis.value = latestTs
        newsPrefs.edit().putLong(newsLastSeenKey, latestTs).apply()
    }

    fun closeNewsScreen() {
        _isNewsScreenOpen.value = false
    }

    fun publishAdminNews(
        title: String,
        summary: String,
        body: String,
        category: String,
        language: String,
        isPinned: Boolean,
        imageUri: Uri?
    ) {
        if (!isAdmin || _isPublishingNews.value) return
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isBlank() || cleanBody.isBlank()) return
        viewModelScope.launch {
            _isPublishingNews.value = true
            var coverUrl = ""
            var coverThumb = ""
            if (imageUri != null) {
                coverThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 480, quality = 65)
            }
            val authorName = uiState.value.prefs.displayName.ifBlank { currentNewsStrings().authorAdmin }
            val newsId = "n_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val res = cloudRepo.publishNews(
                newsId = newsId,
                title = cleanTitle,
                summary = summary.trim(),
                body = cleanBody,
                category = category,
                language = language,
                isPinned = isPinned,
                coverImageUrl = coverUrl,
                coverThumbBase64 = coverThumb,
                authorName = authorName
            )
            _isPublishingNews.value = false
            if (res.isSuccess) {
                _toastMessage.value = currentNewsStrings().adminPublishedToast
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun deleteAdminNews(item: NewsItem) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = cloudRepo.deleteNews(item.id)
            if (res.isSuccess) {
                _toastMessage.value = currentNewsStrings().adminDeletedToast
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    private fun formatUploadError(err: Throwable, fileSizeBytes: Long = 0L): String {
        val rawMsg = err.message.orEmpty()
            .replace(Regex("[\r\n]+"), " ")
            .trim()
        val causeMsg = err.cause?.message.orEmpty()
            .replace(Regex("[\r\n]+"), " ")
            .trim()
        val clean = rawMsg
            .ifBlank { causeMsg }
            .ifBlank { err.javaClass.simpleName }
            .take(240)
        return if (clean.isNotBlank()) "${currentExtended().studioUploadFailed} ($clean)" else currentExtended().studioUploadFailed
    }

    fun clearMediaUploadError() {
        _mediaUploadError.value = null
    }

    private fun reportUploadError(msg: String) {
        _mediaUploadError.value = msg
        _toastMessage.value = msg
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectLibrarySubTab(subTab: LibrarySubTab) {
        _librarySubTab.value = subTab
    }

    fun openGuide(topicId: GuideTopicId) {
        _activeGuideModal.value = topicId
    }

    fun closeGuide() {
        _activeGuideModal.value = null
    }

    fun openAdminStudio(
        initialType: UploadContentType = UploadContentType.PDF,
        initialSection: Int = -1,
        fromChatHub: Boolean = false,
        initialVideoFormat: String = VideoFormat.SHORTS.wireValue
    ) {
        if (!isAdmin) return
        _adminStudioInitialType.value = initialType
        _adminStudioInitialSection.value = initialSection
        _adminStudioInitialVideoFormat.value = VideoFormat.fromWire(initialVideoFormat).wireValue
        _adminOpenedFromChatHub.value = fromChatHub
        _isAdminStudioOpen.value = true
    }

    fun closeAdminStudio() {
        _isAdminStudioOpen.value = false
        _adminOpenedFromChatHub.value = false
    }

    fun openSupportChat() {
        _isSupportChatOpen.value = true
        if (!isAdmin) {
            viewModelScope.launch { cloudRepo.markSupportThreadReadByUser() }
        }
    }

    fun closeSupportChat() {
        _isSupportChatOpen.value = false
    }

    fun sendUserSupportMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (uiState.value.userSupportThread?.awaitingAdminReply == true) {
            _toastMessage.value = currentSupport().supportWaitToast
            return
        }
        viewModelScope.launch {
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            val res = cloudRepo.sendUserSupportMessage(displayName, userEmail, clean)
            if (res.isFailure) {
                val msg = res.exceptionOrNull()?.message.orEmpty()
                _toastMessage.value = if (msg.contains("AWAITING_ADMIN_REPLY")) {
                    currentSupport().supportWaitToast
                } else {
                    currentExtended().studioUploadFailed
                }
            }
        }
    }

    fun selectAdminSupportThread(thread: SupportThreadItem?) {
        _activeAdminSupportThreadId.value = thread?.userId
        if (thread != null && isAdmin) {
            viewModelScope.launch { cloudRepo.markSupportThreadReadByAdmin(thread.userId) }
        }
    }

    fun sendAdminSupportReply(thread: SupportThreadItem, text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || !isAdmin) return
        viewModelScope.launch {
            val res = cloudRepo.sendAdminSupportReply(
                targetUserId = thread.userId,
                targetUserName = thread.userName,
                targetUserEmail = thread.userEmail,
                text = clean
            )
            if (res.isFailure) {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun sendUserSupportPhoto(uri: Uri) {
        if (uiState.value.userSupportThread?.awaitingAdminReply == true) {
            _toastMessage.value = currentSupport().supportWaitToast
            return
        }
        viewModelScope.launch {
            val thumb = cloudinaryRepo.createTinyImageThumbBase64(uri, maxWidthPx = 560, quality = 65, maxBase64Chars = 72_000)
            if (thumb.isBlank()) {
                _toastMessage.value = currentExtended().studioUploadFailed
                return@launch
            }
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            val res = cloudRepo.sendUserSupportMessage(
                userName = displayName,
                userEmail = userEmail,
                text = "",
                mediaType = "IMAGE",
                imageBase64 = thumb
            )
            if (res.isFailure) _toastMessage.value = currentExtended().studioUploadFailed
        }
    }

    fun sendUserSupportVoice(audioBase64: String, durationSec: Int) {
        if (audioBase64.isBlank()) return
        if (uiState.value.userSupportThread?.awaitingAdminReply == true) {
            _toastMessage.value = currentSupport().supportWaitToast
            return
        }
        viewModelScope.launch {
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            val res = cloudRepo.sendUserSupportMessage(
                userName = displayName,
                userEmail = userEmail,
                text = "",
                mediaType = "AUDIO",
                audioBase64 = audioBase64,
                audioDurationSec = durationSec
            )
            if (res.isFailure) _toastMessage.value = currentExtended().studioUploadFailed
        }
    }

    fun sendAdminSupportPhoto(thread: SupportThreadItem, uri: Uri) {
        if (!isAdmin) return
        viewModelScope.launch {
            val thumb = cloudinaryRepo.createTinyImageThumbBase64(uri, maxWidthPx = 560, quality = 65, maxBase64Chars = 72_000)
            if (thumb.isBlank()) {
                _toastMessage.value = currentExtended().studioUploadFailed
                return@launch
            }
            val res = cloudRepo.sendAdminSupportReply(
                targetUserId = thread.userId,
                targetUserName = thread.userName,
                targetUserEmail = thread.userEmail,
                text = "",
                mediaType = "IMAGE",
                imageBase64 = thumb
            )
            if (res.isFailure) _toastMessage.value = currentExtended().studioUploadFailed
        }
    }

    fun sendAdminSupportVoice(thread: SupportThreadItem, audioBase64: String, durationSec: Int) {
        if (!isAdmin || audioBase64.isBlank()) return
        viewModelScope.launch {
            val res = cloudRepo.sendAdminSupportReply(
                targetUserId = thread.userId,
                targetUserName = thread.userName,
                targetUserEmail = thread.userEmail,
                text = "",
                mediaType = "AUDIO",
                audioBase64 = audioBase64,
                audioDurationSec = durationSec
            )
            if (res.isFailure) _toastMessage.value = currentExtended().studioUploadFailed
        }
    }

    // Multi-Admin Google Drive & Role Management
    fun setDriveAccessToken(token: String) {
        _driveAccessToken.value = token.takeIf { it.isNotBlank() }
    }

    fun disconnectDriveAccount() {
        _driveAccessToken.value = null
    }

    /**
     * Silently fetches or refreshes the Google Drive access token via Play Services AuthorizationClient.
     * Returns null if interactive user consent is required (no Activity resolution available here).
     */
    private suspend fun requestSilentTokenForScope(scope: String): String? =
        suspendCancellableCoroutine { cont ->
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(scope)))
                .build()
            Identity.getAuthorizationClient(app)
                .authorize(req)
                .addOnSuccessListener { res ->
                    val token = if (!res.hasResolution()) res.accessToken?.takeIf { it.isNotBlank() } else null
                    if (cont.isActive) cont.resume(token)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    suspend fun ensureDriveToken(forceRefresh: Boolean = false): String? {
        val current = _driveAccessToken.value
        if (!forceRefresh && !current.isNullOrBlank()) return current
        val primary = requestSilentTokenForScope(GOOGLE_DRIVE_APP_FILE_SCOPE)
        val token = primary ?: requestSilentTokenForScope(GOOGLE_DRIVE_FILE_SCOPE)
        if (token != null) {
            _driveAccessToken.value = token
        } else if (forceRefresh) {
            _driveAccessToken.value = null
        }
        return token
    }

    suspend fun ensureDriveFolder(accessToken: String, folderName: String): Result<DriveFileSummary> =
        driveRepo.ensureFolder(accessToken, folderName)

    suspend fun listDriveFolderFiles(accessToken: String, folderId: String): Result<List<DriveFileSummary>> =
        driveRepo.listFilesInFolder(accessToken, folderId)

    suspend fun listAllDriveAppFiles(accessToken: String, mediaTypeTag: String? = null): Result<List<DriveFileSummary>> =
        driveRepo.listAllAppFiles(accessToken, mediaTypeTag)

    suspend fun listDriveSubfolders(accessToken: String, parentFolderId: String?): Result<List<DriveFileSummary>> =
        driveRepo.listSubfolders(accessToken, parentFolderId)

    suspend fun createDriveSubfolder(accessToken: String, folderName: String, parentFolderId: String?): Result<DriveFileSummary> =
        driveRepo.createFolder(accessToken, folderName, parentFolderId)

    private fun formatUploadProgressText(
        progress: Float,
        totalBytes: Long,
        speedBytesPerSec: Double = 0.0
    ): String {
        val clamped = progress.coerceIn(0f, 1f)
        val pct = (clamped * 100f).toInt()
        if (totalBytes <= 0L) return "$pct%"
        val totalGb = totalBytes / 1_073_741_824.0
        val base = if (totalGb >= 1.0) {
            val doneGb = (totalBytes * clamped) / 1_073_741_824.0
            "$pct% • ${"%.2f".format(Locale.US, doneGb)} / ${"%.2f".format(Locale.US, totalGb)} GB"
        } else {
            val totalMb = totalBytes / 1_048_576.0
            val doneMb = (totalBytes * clamped) / 1_048_576.0
            if (totalMb >= 10.0) {
                "$pct% • ${doneMb.toInt()} / ${totalMb.toInt()} MB"
            } else {
                "$pct% • ${"%.1f".format(Locale.US, doneMb)} / ${"%.1f".format(Locale.US, totalMb)} MB"
            }
        }
        val speedMb = speedBytesPerSec / 1_048_576.0
        return if (speedMb >= 0.1) "$base • ${"%.1f".format(Locale.US, speedMb)} MB/s" else base
    }

    private fun resolvedDriveFolderId(target: DriveFolderTarget? = null): String? {
        if (target != null) {
            val typed = _driveTypedFolders.value[target]?.first?.takeIf { it.isNotBlank() }
            if (typed != null) return typed
        }
        val fromCloud = uiState.value.driveConnections
            .find { it.email.equals(userEmail, ignoreCase = true) }?.folderId
            ?.takeIf { it.isNotBlank() }
        return fromCloud ?: _localDriveFolder.value?.first?.takeIf { it.isNotBlank() }
    }

    private fun saveDriveFolderLocally(folderId: String, folderName: String) {
        if (userEmail.isBlank() || folderId.isBlank()) return
        val key = userEmail.trim().lowercase()
        val cleanName = folderName.trim().ifBlank { "ChempionMen" }
        drivePrefs.edit()
            .putString("folder_id_$key", folderId.trim())
            .putString("folder_name_$key", cleanName)
            .apply()
        _localDriveFolder.value = folderId.trim() to cleanName
    }

    fun saveTypedDriveFolder(target: DriveFolderTarget, folderId: String, folderName: String) {
        if (!isAdmin || userEmail.isBlank() || folderId.isBlank()) return
        val key = userEmail.trim().lowercase()
        val cleanId = folderId.trim()
        val cleanName = folderName.trim().ifBlank { target.defaultFolderName }
        drivePrefs.edit()
            .putString("folder_id_${target.key}_$key", cleanId)
            .putString("folder_name_${target.key}_$key", cleanName)
            .apply()
        _driveTypedFolders.value = _driveTypedFolders.value + (target to (cleanId to cleanName))
        // Keep main cloud drive connection in sync (preferring Video folder or when empty)
        if (target == DriveFolderTarget.VIDEO || resolvedDriveFolderId() == null) {
            saveDriveConnection(cleanId, cleanName)
        }
    }

    fun saveDriveConnection(folderId: String, folderName: String) {
        if (!isAdmin || userEmail.isBlank()) return
        saveDriveFolderLocally(folderId, folderName)
        viewModelScope.launch {
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            cloudV4Repo.saveDriveConnection(userEmail, displayName, folderId, folderName)
        }
    }

    fun grantCoAdmin(email: String, displayName: String) {
        if (!isOwnerAdmin) return
        val v4 = v4StringsFor(uiState.value.prefs.language)
        viewModelScope.launch {
            val res = cloudV4Repo.grantCoAdmin(email, displayName, userEmail)
            _toastMessage.value = if (res.isSuccess) v4.rolePromotedToast
            else res.exceptionOrNull()?.localizedMessage ?: currentExtended().studioUploadFailed
        }
    }

    fun revokeCoAdmin(email: String) {
        if (!isOwnerAdmin) return
        val v4 = v4StringsFor(uiState.value.prefs.language)
        viewModelScope.launch {
            val res = cloudV4Repo.revokeCoAdmin(email)
            _toastMessage.value = if (res.isSuccess) v4.roleDemotedToast
            else res.exceptionOrNull()?.localizedMessage ?: currentExtended().studioUploadFailed
        }
    }

    fun saveCloudinarySettings(settings: CloudinarySettings) {
        if (!isAdmin) return
        val cloud = settings.cloudName.trim()
        val preset = settings.uploadPreset.trim()
        if (!Regex("^[a-z0-9_-]{3,64}$").matches(cloud) || preset.isBlank() || preset.startsWith("MY_")) {
            _toastMessage.value = currentSupport().cloudinaryInvalidToast
            return
        }
        val cleanSettings = CloudinarySettings(cloudName = cloud, uploadPreset = preset)
        viewModelScope.launch {
            val res = cloudRepo.saveCloudinarySettings(cleanSettings)
            if (res.isSuccess) {
                cloudinaryRepo.updateRuntimeSettings(cleanSettings)
                _toastMessage.value = currentSupport().cloudinarySavedToast
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun testCloudinaryConnection(settings: CloudinarySettings) {
        if (!isAdmin || _isTestingCloudinary.value) return
        val cloud = settings.cloudName.trim()
        val preset = settings.uploadPreset.trim()
        if (!Regex("^[a-z0-9_-]{3,64}$").matches(cloud) || preset.isBlank() || preset.startsWith("MY_")) {
            _toastMessage.value = currentSupport().cloudinaryInvalidToast
            return
        }
        val cleanSettings = CloudinarySettings(cloudName = cloud, uploadPreset = preset)
        viewModelScope.launch {
            _isTestingCloudinary.value = true
            val res = cloudinaryRepo.testConnection(cleanSettings)
            _isTestingCloudinary.value = false
            res.onSuccess {
                cloudRepo.saveCloudinarySettings(cleanSettings)
                cloudinaryRepo.updateRuntimeSettings(cleanSettings)
                _toastMessage.value = currentSupport().cloudinaryTestOkToast
            }.onFailure { err ->
                val detail = err.message.orEmpty().replace(Regex("[\r\n]+"), " ").trim().take(120)
                _toastMessage.value = currentSupport().cloudinaryTestFailToast(detail.ifBlank { "Error" })
            }
        }
    }

    fun openWalletSheet() {
        openSupportChat()
    }

    fun closeWalletSheet() {
        _isWalletSheetOpen.value = false
    }

    fun closePaywall() {
        _paywallTarget.value = null
    }

    fun openTopUpFromPaywall() {
        _paywallTarget.value = null
        openSupportChat()
    }

    fun openPaywallForVideo(video: SharedVideoItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && video.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.VIDEO,
            itemId = video.id,
            title = video.title,
            previewText = video.previewText.ifBlank { video.description },
            priceKgs = video.priceKgs,
            coverThumbBase64 = video.coverThumbBase64,
            language = video.language,
            isAdultContent = video.isAdultContent
        )
    }

    fun openPaywallForCourse(course: SharedCourseItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && course.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.COURSE,
            itemId = course.id,
            title = course.title,
            previewText = course.previewText.ifBlank { course.summary },
            priceKgs = course.priceKgs,
            coverThumbBase64 = course.imageThumbBase64,
            language = course.language,
            isAdultContent = course.isAdultContent
        )
    }

    fun openPaywallForPdf(pdf: SharedPdfItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && pdf.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.PDF,
            itemId = pdf.id,
            title = pdf.title,
            previewText = pdf.previewText.ifBlank { pdf.description },
            priceKgs = pdf.priceKgs,
            coverThumbBase64 = pdf.coverThumbBase64,
            language = pdf.language,
            isAdultContent = pdf.isAdultContent
        )
    }

    fun openPaywallForRecipe(recipe: RecipeItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && recipe.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.RECIPE,
            itemId = recipe.id,
            title = recipe.title,
            previewText = recipe.summary,
            priceKgs = recipe.priceKgs,
            coverThumbBase64 = recipe.imageThumbBase64,
            language = recipe.language,
            isAdultContent = recipe.isAdultContent
        )
    }

    fun openPaywallForAudio(audio: SharedAudioItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && audio.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.AUDIO,
            itemId = audio.id,
            title = audio.title,
            previewText = audio.previewText.ifBlank { audio.description },
            priceKgs = audio.priceKgs,
            coverThumbBase64 = audio.coverThumbBase64,
            language = audio.language,
            isAdultContent = audio.isAdultContent
        )
    }

    fun openCourseOnTrainingTab(course: SharedCourseItem) {
        val unlocked = isAdmin || course.priceKgs == 0 ||
            uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.COURSE, course.id))
        if (!unlocked) {
            openPaywallForCourse(course)
            return
        }
        _pendingTrainingCourse.value = course
        _librarySubTab.value = LibrarySubTab.TRAINING
        _activeTab.value = AppTab.LIBRARY
    }

    fun clearPendingTrainingCourse() {
        _pendingTrainingCourse.value = null
    }

    fun clearPendingRecipe() {
        _pendingRecipe.value = null
    }

    fun clearPendingLongVideo() {
        _pendingLongVideo.value = null
    }

    fun openPurchasedItems(filter: PurchasedFilter) {
        _purchasedFilter.value = filter
    }

    fun closePurchasedItems() {
        _purchasedFilter.value = null
    }

    fun openArticleTarget(linkedType: String, linkedItemId: String) {
        when (linkedType) {
            "PDF" -> uiState.value.sharedPdfs.find { it.id == linkedItemId }?.let { openSharedPdf(it) }
                ?: run {
                    _librarySubTab.value = LibrarySubTab.BOOKS
                    _activeTab.value = AppTab.LIBRARY
                }
            "VIDEO" -> {
                val vid = uiState.value.sharedVideos.find { it.id == linkedItemId }
                if (vid != null && !isAdmin && vid.priceKgs > 0 &&
                    !uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, vid.id))
                ) {
                    openPaywallForVideo(vid)
                } else if (vid != null && vid.isLongVideo) {
                    _pendingLongVideo.value = vid
                    _librarySubTab.value = LibrarySubTab.VIDEOS
                    _activeTab.value = AppTab.LIBRARY
                } else {
                    _activeTab.value = AppTab.SHORTS
                }
            }
            "COURSE" -> uiState.value.sharedCourses.find { it.id == linkedItemId }?.let { openCourseOnTrainingTab(it) }
                ?: run {
                    _librarySubTab.value = LibrarySubTab.TRAINING
                    _activeTab.value = AppTab.LIBRARY
                }
            "RECIPE" -> {
                val rc = uiState.value.recipes.find { it.id == linkedItemId }
                if (rc != null) {
                    val unlocked = isAdmin || rc.priceKgs == 0 ||
                        uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.RECIPE, rc.id))
                    if (unlocked) {
                        _pendingRecipe.value = rc
                        _librarySubTab.value = LibrarySubTab.RECIPES
                        _activeTab.value = AppTab.LIBRARY
                    } else openPaywallForRecipe(rc)
                } else {
                    _librarySubTab.value = LibrarySubTab.RECIPES
                    _activeTab.value = AppTab.LIBRARY
                }
            }
            "AUDIO" -> {
                _librarySubTab.value = LibrarySubTab.AUDIO
                _activeTab.value = AppTab.LIBRARY
            }
            "EXERCISE" -> {
                val exItem = exerciseTimers.value.find { it.id == linkedItemId }
                if (exItem != null) {
                    val unlocked = isAdmin || exItem.priceKgs == 0 ||
                        uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.EXERCISE, exItem.id))
                    if (unlocked) {
                        _pendingExerciseTimer.value = exItem
                        _librarySubTab.value = LibrarySubTab.EXERCISES
                        _activeTab.value = AppTab.LIBRARY
                    } else openPaywallForExercise(exItem)
                } else {
                    _librarySubTab.value = LibrarySubTab.EXERCISES
                    _activeTab.value = AppTab.LIBRARY
                }
            }
        }
    }

    fun openPaywallForExercise(ex: ExerciseTimerItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && ex.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.EXERCISE,
            itemId = ex.id,
            title = ex.title,
            previewText = ex.description.take(240),
            priceKgs = ex.priceKgs,
            coverThumbBase64 = ex.coverThumbBase64,
            language = ex.language,
            isAdultContent = ex.isAdultContent
        )
    }

    fun clearPendingExerciseTimer() {
        _pendingExerciseTimer.value = null
    }

    fun observeCourseModules(courseId: String?) {
        _activeCourseIdForModules.value = courseId
    }

    fun saveExerciseTimer(
        existingId: String?,
        title: String,
        description: String,
        priceKgs: Int,
        scheduleMode: ExerciseScheduleMode,
        steps: List<TimerStepSpec>,
        imageUri: Uri?,
        isPermanent: Boolean,
        language: AppLanguage,
        isAdult: Boolean,
        config: com.example.data.ExerciseTimerConfig = com.example.data.ExerciseTimerConfig()
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            val coverThumb = if (imageUri != null) {
                cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 640, quality = 72)
            } else ""
            val res = cloudV5Repo.saveExerciseTimer(
                existingId = existingId,
                title = title,
                description = description,
                priceKgs = priceKgs,
                scheduleMode = scheduleMode,
                steps = steps,
                coverThumbBase64 = coverThumb,
                isPermanent = isPermanent,
                language = language,
                isAdultContent = isAdult,
                sortOrder = if (isPermanent) 0 else exerciseTimers.value.size,
                config = config
            )
            _toastMessage.value = if (res.isSuccess) "Көнүгүү сакталды ✓" else currentExtended().studioUploadFailed
        }
    }

    fun deleteExerciseTimer(item: ExerciseTimerItem) {
        if (!isAdmin || item.isPermanent) return
        viewModelScope.launch {
            cloudV5Repo.deleteExerciseTimer(item.id)
        }
    }

    fun logExerciseCompletion(item: ExerciseTimerItem, durationSec: Int, stepsCompleted: Int) {
        viewModelScope.launch {
            val today = ExerciseScheduleHelper.todayDateKey()
            cloudV5Repo.logExerciseCompletion(
                exerciseId = item.id,
                exerciseTitle = item.title,
                dateKey = today,
                durationSec = durationSec,
                stepsCompleted = stepsCompleted
            )
        }
    }

    fun deleteExerciseLog(log: ExerciseLogItem) {
        viewModelScope.launch {
            cloudV5Repo.deleteExerciseLog(log.id)
        }
    }

    fun addCourseModule(
        courseId: String,
        title: String,
        description: String,
        itemType: String,
        linkedItemId: String,
        bodyText: String,
        imageUri: Uri?
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            val thumb = if (imageUri != null) {
                cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 640, quality = 72)
            } else ""
            val nextOrder = activeCourseModules.value.size
            val res = cloudV5Repo.saveCourseModule(
                courseId = courseId,
                existingModuleId = null,
                title = title,
                description = description,
                itemType = itemType,
                linkedItemId = linkedItemId,
                bodyText = bodyText,
                imageThumbBase64 = thumb,
                sortOrder = nextOrder
            )
            _toastMessage.value = if (res.isSuccess) "Кошулду ✓" else currentExtended().studioUploadFailed
        }
    }

    fun reorderCourseModules(courseId: String, ordered: List<CourseModuleItem>) {
        if (!isAdmin) return
        viewModelScope.launch {
            cloudV5Repo.reorderCourseModules(courseId, ordered)
        }
    }

    fun deleteCourseModule(courseId: String, moduleId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            cloudV5Repo.deleteCourseModule(courseId, moduleId)
        }
    }

    fun openPurchaseItem(purchase: PurchaseItem) {
        _purchasedFilter.value = null
        when (purchase.itemType) {
            UploadContentType.PDF -> openArticleTarget("PDF", purchase.itemId)
            UploadContentType.VIDEO -> openArticleTarget("VIDEO", purchase.itemId)
            UploadContentType.COURSE -> openArticleTarget("COURSE", purchase.itemId)
            UploadContentType.RECIPE -> openArticleTarget("RECIPE", purchase.itemId)
            UploadContentType.AUDIO -> {
                _librarySubTab.value = LibrarySubTab.AUDIO
                _activeTab.value = AppTab.LIBRARY
            }
            UploadContentType.EXERCISE -> openArticleTarget("EXERCISE", purchase.itemId)
            UploadContentType.ARTICLE -> Unit
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            prefsRepo.setDisclaimerAccepted(true)
            cloudRepo.updatePrefsField(
                mapOf("disclaimerAccepted" to true),
                uiState.value.prefs.copy(disclaimerAccepted = true)
            )
        }
    }

    // Onboarding & Profile
    fun completeOnboarding(
        language: AppLanguage,
        displayName: String,
        age: Int,
        gender: String,
        country: String,
        region: String,
        city: String,
        address: String
    ) {
        viewModelScope.launch {
            val safeAge = age.coerceIn(10, 120)
            val safeGender = gender.takeIf { it == "MALE" || it == "FEMALE" }.orEmpty()
            prefsRepo.saveProfile(
                language = language,
                displayName = displayName,
                age = safeAge,
                gender = safeGender,
                country = country,
                region = region,
                city = city,
                address = address,
                onboardingCompleted = true
            )
            val updated = uiState.value.prefs.copy(
                language = language,
                languageSelected = true,
                displayName = displayName.trim().take(80),
                age = safeAge,
                gender = safeGender,
                country = country.trim().take(80),
                region = region.trim().take(80),
                city = city.trim().take(80),
                address = address.trim().take(160),
                onboardingCompleted = true
            )
            val cloudUpdates = mutableMapOf<String, Any>(
                "language" to language.name,
                "displayName" to updated.displayName,
                "age" to safeAge.toLong(),
                "country" to updated.country,
                "region" to updated.region,
                "city" to updated.city,
                "address" to updated.address,
                "onboardingCompleted" to true
            )
            if (safeGender.isNotEmpty()) cloudUpdates["gender"] = safeGender
            cloudRepo.updatePrefsField(cloudUpdates, updated)
            cloudRepo.upsertUserDirectoryEntry(
                displayName = updated.displayName,
                age = safeAge,
                gender = safeGender,
                email = userEmail,
                country = updated.country,
                region = updated.region,
                city = updated.city,
                address = updated.address,
                language = language
            )
        }
    }

    fun updateProfile(
        displayName: String,
        age: Int,
        gender: String,
        country: String,
        region: String,
        city: String,
        address: String
    ) {
        viewModelScope.launch {
            val lang = uiState.value.prefs.language
            val safeAge = age.coerceIn(10, 120)
            val safeGender = gender.takeIf { it == "MALE" || it == "FEMALE" }.orEmpty()
            prefsRepo.saveProfile(
                language = lang,
                displayName = displayName,
                age = safeAge,
                gender = safeGender,
                country = country,
                region = region,
                city = city,
                address = address,
                onboardingCompleted = true
            )
            val updated = uiState.value.prefs.copy(
                displayName = displayName.trim().take(80),
                age = safeAge,
                gender = safeGender,
                country = country.trim().take(80),
                region = region.trim().take(80),
                city = city.trim().take(80),
                address = address.trim().take(160),
                onboardingCompleted = true
            )
            val cloudUpdates = mutableMapOf<String, Any>(
                "displayName" to updated.displayName,
                "age" to safeAge.toLong(),
                "country" to updated.country,
                "region" to updated.region,
                "city" to updated.city,
                "address" to updated.address,
                "onboardingCompleted" to true
            )
            if (safeGender.isNotEmpty()) cloudUpdates["gender"] = safeGender
            cloudRepo.updatePrefsField(cloudUpdates, updated)
            cloudRepo.upsertUserDirectoryEntry(
                displayName = updated.displayName,
                age = safeAge,
                gender = safeGender,
                email = userEmail,
                country = updated.country,
                region = updated.region,
                city = updated.city,
                address = updated.address,
                language = lang
            )
            _toastMessage.value = extendedStringsFor(lang).profileSavedToast
        }
    }

    // Wallet & Purchases
    fun submitTopUpRequest(
        bank: TopUpBank,
        amountKgs: Int,
        senderPhone: String,
        receiptUri: Uri?,
        note: String
    ) {
        if (_isSubmittingTopUp.value) return
        val hasPending = uiState.value.topUpRequests.any {
            it.userId == currentUserId && it.status == TopUpStatus.PENDING
        }
        if (hasPending) {
            _toastMessage.value = currentSupport().receiptPendingBlockedToast
            return
        }
        viewModelScope.launch {
            _isSubmittingTopUp.value = true
            var receiptUrl = ""
            var receiptThumb = ""
            if (receiptUri != null) {
                receiptThumb = cloudinaryRepo.createTinyImageThumbBase64(receiptUri, maxWidthPx = 360, quality = 60)
                if (cloudinaryRepo.isConfigured) {
                    val compressed = cloudinaryRepo.createCompressedImageFile(receiptUri, maxSidePx = 1080, quality = 75).getOrNull()
                    if (compressed != null) {
                        val uploaded = cloudinaryRepo.uploadRawFile(compressed, "image/jpeg", "mashyguu_receipts")
                        receiptUrl = uploaded.getOrNull()?.secureUrl.orEmpty()
                        compressed.delete()
                    }
                }
            }
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            val res = cloudRepo.submitTopUpRequest(
                userName = displayName,
                userEmail = userEmail,
                bank = bank,
                amountKgs = amountKgs,
                senderPhone = senderPhone,
                receiptUrl = receiptUrl,
                receiptThumbBase64 = receiptThumb,
                note = note
            )
            if (res.isSuccess) {
                val sp = currentSupport()
                val noteSuffix = if (note.isNotBlank()) "\n$note" else ""
                cloudRepo.recordReceiptSupportMessage(
                    userName = displayName,
                    userEmail = userEmail,
                    bank = bank,
                    amountKgs = amountKgs,
                    receiptThumbBase64 = receiptThumb,
                    summaryText = "${bank.label}: $amountKgs сом$noteSuffix\n${sp.receiptSentBannerTitle} ${sp.receiptSentBannerBody}"
                )
                _isSubmittingTopUp.value = false
                _toastMessage.value = "${sp.receiptSentBannerTitle} ${sp.receiptSentBannerBody}"
                fireLoudAlert(
                    notificationId = ("receipt_sent_${System.currentTimeMillis() / 1000}").hashCode(),
                    title = sp.notifReceiptSentTitle,
                    body = sp.notifReceiptSentBody(amountKgs)
                )
            } else {
                _isSubmittingTopUp.value = false
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun submitDynamicTopUpRequest(
        bankItem: PaymentBankItem?,
        amountKgs: Int,
        senderPhone: String,
        receiptUri: Uri?,
        note: String
    ) {
        if (_isSubmittingTopUp.value) return
        val hasPending = uiState.value.topUpRequests.any {
            it.userId == currentUserId && it.status == TopUpStatus.PENDING
        }
        if (hasPending) {
            _toastMessage.value = currentSupport().receiptPendingBlockedToast
            return
        }
        viewModelScope.launch {
            _isSubmittingTopUp.value = true
            var receiptUrl = ""
            var receiptThumb = ""
            if (receiptUri != null) {
                receiptThumb = cloudinaryRepo.createTinyImageThumbBase64(receiptUri, maxWidthPx = 420, quality = 68)
                if (cloudinaryRepo.isConfigured) {
                    val compressed = cloudinaryRepo.createCompressedImageFile(receiptUri, maxSidePx = 1080, quality = 75).getOrNull()
                    if (compressed != null) {
                        val uploaded = cloudinaryRepo.uploadRawFile(compressed, "image/jpeg", "mashyguu_receipts")
                        receiptUrl = uploaded.getOrNull()?.secureUrl.orEmpty()
                        compressed.delete()
                    }
                }
            }
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            val res = cloudV2Repo.submitDynamicTopUpRequest(
                userName = displayName,
                userEmail = userEmail,
                bankItem = bankItem,
                amountKgs = amountKgs,
                senderPhone = senderPhone,
                receiptUrl = receiptUrl,
                receiptThumbBase64 = receiptThumb,
                note = note
            )
            if (res.isSuccess) {
                val sp = currentSupport()
                val v4 = v4StringsFor(uiState.value.prefs.language)
                val bankLabel = bankItem?.name ?: "QR"
                val bankEnum = if (bankLabel.contains("o!", ignoreCase = true) || bankLabel.contains("о!", ignoreCase = true) || bankLabel.contains("obank", ignoreCase = true)) {
                    TopUpBank.OBANK
                } else {
                    TopUpBank.MBANK
                }
                val amtStr = if (amountKgs > 0) "$amountKgs сом" else "чек боюнча"
                val noteSuffix = if (note.isNotBlank()) "\n$note" else ""
                cloudRepo.recordReceiptSupportMessage(
                    userName = displayName,
                    userEmail = userEmail,
                    bank = bankEnum,
                    amountKgs = amountKgs.coerceAtLeast(1),
                    receiptThumbBase64 = receiptThumb,
                    summaryText = "$bankLabel: $amtStr$noteSuffix\n${v4.walletTopUpFlowChecking} — ${sp.receiptSentBannerBody}"
                )
                _isSubmittingTopUp.value = false
                _toastMessage.value = "${v4.walletTopUpFlowChecking} — ${sp.receiptSentBannerBody}"
            } else {
                _isSubmittingTopUp.value = false
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun confirmPurchase() {
        val target = _paywallTarget.value ?: return
        if (_isPurchasing.value) return
        viewModelScope.launch {
            _isPurchasing.value = true
            val res = cloudRepo.purchaseItemAtomically(target)
            _isPurchasing.value = false
            if (res.isSuccess) {
                _paywallTarget.value = null
                _toastMessage.value = currentWalletStrings().paywallPurchasedToast(target.title)
                when (target.itemType) {
                    UploadContentType.PDF -> uiState.value.sharedPdfs.find { it.id == target.itemId }?.let { openSharedPdf(it, skipLockCheck = true) }
                    UploadContentType.VIDEO -> {
                        val vid = uiState.value.sharedVideos.find { it.id == target.itemId }
                        if (vid != null && vid.isLongVideo) {
                            _pendingLongVideo.value = vid
                            _librarySubTab.value = LibrarySubTab.VIDEOS
                            _activeTab.value = AppTab.LIBRARY
                        } else {
                            _activeTab.value = AppTab.SHORTS
                        }
                    }
                    UploadContentType.COURSE -> uiState.value.sharedCourses.find { it.id == target.itemId }?.let {
                        _pendingTrainingCourse.value = it
                        _librarySubTab.value = LibrarySubTab.TRAINING
                        _activeTab.value = AppTab.LIBRARY
                    }
                    UploadContentType.RECIPE -> uiState.value.recipes.find { it.id == target.itemId }?.let {
                        _pendingRecipe.value = it
                        _librarySubTab.value = LibrarySubTab.RECIPES
                        _activeTab.value = AppTab.LIBRARY
                    }
                    UploadContentType.AUDIO -> {
                        _librarySubTab.value = LibrarySubTab.AUDIO
                        _activeTab.value = AppTab.LIBRARY
                    }
                    UploadContentType.EXERCISE -> {
                        exerciseTimers.value.find { it.id == target.itemId }?.let {
                            _pendingExerciseTimer.value = it
                        }
                        _librarySubTab.value = LibrarySubTab.EXERCISES
                        _activeTab.value = AppTab.LIBRARY
                    }
                    UploadContentType.ARTICLE -> Unit
                }
            } else {
                _toastMessage.value = currentWalletStrings().paywallPurchaseFailedToast
            }
        }
    }

    fun purchaseSharedPdfDirectly(pdf: SharedPdfItem) {
        if (_isPurchasing.value) return
        val currentBalance = uiState.value.wallet.balanceKgs
        if (currentBalance < pdf.priceKgs.toLong()) {
            openSupportChat()
            return
        }
        val target = PaywallTarget(
            itemType = UploadContentType.PDF,
            itemId = pdf.id,
            title = pdf.title,
            previewText = pdf.previewText.ifBlank { pdf.description },
            priceKgs = pdf.priceKgs,
            coverThumbBase64 = pdf.coverThumbBase64,
            language = pdf.language,
            isAdultContent = pdf.isAdultContent
        )
        viewModelScope.launch {
            _isPurchasing.value = true
            val res = cloudRepo.purchaseItemAtomically(target)
            _isPurchasing.value = false
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().paywallPurchasedToast(target.title)
            } else {
                _toastMessage.value = currentWalletStrings().paywallPurchaseFailedToast
            }
        }
    }

    fun savePaymentBank(name: String, accountNumber: String, recipientName: String, qrUri: Uri?) {
        if (!isAdmin) return
        viewModelScope.launch {
            var qrUrl = ""
            var qrThumb = ""
            if (qrUri != null) {
                qrThumb = cloudinaryRepo.createQrThumbBase64(qrUri)
                if (cloudinaryRepo.isConfigured) {
                    val compressed = cloudinaryRepo.createCompressedImageFile(qrUri, maxSidePx = 1080, quality = 85).getOrNull()
                    if (compressed != null) {
                        qrUrl = cloudinaryRepo.uploadRawFile(compressed, "image/jpeg", "mashyguu_qrs").getOrNull()?.secureUrl.orEmpty()
                        compressed.delete()
                    }
                }
            }
            val res = cloudV2Repo.savePaymentBank(
                bankId = null,
                name = name,
                accountNumber = accountNumber,
                recipientName = recipientName,
                qrImageUrl = qrUrl,
                qrThumbBase64 = qrThumb,
                sortOrder = uiState.value.paymentBanks.size
            )
            _toastMessage.value = if (res.isSuccess) currentWalletStrings().studioRequisitesSavedToast
            else currentExtended().studioUploadFailed
        }
    }

    fun deletePaymentBank(bank: PaymentBankItem) {
        if (!isAdmin) return
        viewModelScope.launch {
            cloudV2Repo.deletePaymentBank(bank.id)
        }
    }

    fun savePaymentSettings(settings: PaymentSettings) {
        viewModelScope.launch {
            val res = cloudRepo.savePaymentSettings(settings)
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().studioRequisitesSavedToast
            }
        }
    }

    fun approveTopUpRequest(request: TopUpRequestItem, exactAmountKgs: Int = request.amountKgs) {
        if (!isAdmin || exactAmountKgs <= 0) return
        viewModelScope.launch {
            val res = cloudV2Repo.approveTopUpWithExactAmount(request, exactAmountKgs)
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().studioApprovedToast(exactAmountKgs)
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun rejectTopUpRequest(request: TopUpRequestItem) {
        viewModelScope.launch {
            val res = cloudRepo.rejectTopUpRequest(request)
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().studioRejectedToast
            }
        }
    }

    // Media inspection & Admin Cloudinary RAW uploads
    suspend fun inspectMediaUri(uri: Uri): Result<SelectedMediaInfo> =
        cloudinaryRepo.inspectMediaUri(uri)

    fun publishAdminPdf(
        pdfUri: Uri,
        imageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        freePreviewPages: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (_isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f
            _mediaUploadStatusText.value = null
            _mediaUploadError.value = null
            try {
                val localRes = pdfRepo.importPdf(pdfUri, title)
                if (localRes.isFailure) {
                    reportUploadError(currentStrings().pdfImportError)
                    return@launch
                }
                val pdf = localRes.getOrThrow()
                var coverThumb = ""
                if (imageUri != null) {
                    coverThumb = runCatching { cloudinaryRepo.createTinyImageThumbBase64(imageUri) }.getOrDefault("")
                }
                if (coverThumb.isBlank()) {
                    coverThumb = runCatching { pdfRepo.createTinyCoverBase64(pdf) }.getOrDefault("")
                }

                val localPdfFile = pdfRepo.getPdfFile(pdf.fileName)
                val driveToken = ensureDriveToken(forceRefresh = false)
                val authorName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }

                if (driveToken.isNullOrBlank()) {
                    reportUploadError("Биринчи Настройкадан Google Дискти туташтырыңыз.")
                    return@launch
                }

                val pdfTotalBytes = localPdfFile.length()
                _mediaUploadStatusText.value = formatUploadProgressText(0f, pdfTotalBytes)
                val upRes = driveRepo.uploadWithFolderRecovery(
                    accessToken = driveToken,
                    file = localPdfFile,
                    mimeType = "application/pdf",
                    displayName = "${title.ifBlank { "book" }}.pdf",
                    savedFolderId = resolvedDriveFolderId(DriveFolderTarget.PDF),
                    fallbackFolderName = DriveFolderTarget.PDF.defaultFolderName,
                    mediaTypeTag = DriveFolderTarget.PDF.mediaTypeTag,
                    onFolderRecovered = { folder -> saveTypedDriveFolder(DriveFolderTarget.PDF, folder.id, folder.name) },
                    onTokenRefresh = { ensureDriveToken(forceRefresh = true) }
                ) { p ->
                    _mediaUploadProgress.value = p
                    _mediaUploadStatusText.value = formatUploadProgressText(p, pdfTotalBytes)
                }
                if (upRes.isSuccess) {
                    val fileId = upRes.getOrThrow().id
                    val publish = cloudV4Repo.publishDrivePdf(
                        pdfId = pdf.id,
                        title = title,
                        description = description,
                        previewText = previewText,
                        priceKgs = priceKgs,
                        freePreviewPages = freePreviewPages,
                        driveFileId = fileId,
                        driveOwnerEmail = userEmail,
                        pageCount = pdf.pageCount.coerceAtLeast(1),
                        fileSizeBytes = localPdfFile.length(),
                        coverThumbBase64 = coverThumb,
                        language = language,
                        isAdultContent = isAdult,
                        uploadedByName = authorName
                    )
                    if (publish.isSuccess) {
                        _toastMessage.value = currentExtended().studioPublishedToast
                    } else {
                        reportUploadError(formatUploadError(publish.exceptionOrNull() ?: Exception("Firestore error")))
                    }
                } else {
                    reportUploadError(formatUploadError(upRes.exceptionOrNull() ?: Exception("Drive upload error")))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                reportUploadError(formatUploadError(t))
            } finally {
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _mediaUploadStatusText.value = null
            }
        }
    }

    fun publishAdminVideo(
        videoUri: Uri,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        videoFormat: String = VideoFormat.SHORTS.wireValue
    ) {
        if (_isUploadingMedia.value) return
        val safeFormat = VideoFormat.fromWire(videoFormat).wireValue
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f
            _mediaUploadStatusText.value = null
            _mediaUploadError.value = null
            try {
                val driveToken = ensureDriveToken(forceRefresh = false)
                if (driveToken.isNullOrBlank()) {
                    reportUploadError("Биринчи Настройкадан Google Дискти туташтырыңыз.")
                    return@launch
                }

                _mediaUploadStatusText.value = "Жүктөө башталууда..."
                val info = cloudinaryRepo.inspectMediaUri(videoUri).getOrNull()
                val ext = info?.extension?.ifBlank { "mp4" } ?: "mp4"
                val mime = info?.mimeType?.ifBlank { "video/mp4" } ?: "video/mp4"
                val knownSize = info?.sizeBytes ?: -1L
                val maxAllowedBytes = 10L * 1024L * 1024L * 1024L // 10 GB
                if (knownSize > maxAllowedBytes) {
                    reportUploadError("Видео өлчөмү 10 GBдан ашпашы керек.")
                    return@launch
                }

                var coverThumb = ""
                if (coverImageUri != null) {
                    coverThumb = runCatching { cloudinaryRepo.createTinyImageThumbBase64(coverImageUri) }.getOrDefault("")
                }

                val videoId = "vid_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val authorName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }

                _mediaUploadStatusText.value = formatUploadProgressText(0f, knownSize)
                val upRes = driveRepo.uploadUriWithFolderRecovery(
                    accessToken = driveToken,
                    uri = videoUri,
                    knownSizeBytes = knownSize,
                    mimeType = mime,
                    displayName = "${title.ifBlank { "video" }}.$ext",
                    savedFolderId = resolvedDriveFolderId(DriveFolderTarget.VIDEO),
                    fallbackFolderName = DriveFolderTarget.VIDEO.defaultFolderName,
                    mediaTypeTag = DriveFolderTarget.VIDEO.mediaTypeTag,
                    onFolderRecovered = { folder -> saveTypedDriveFolder(DriveFolderTarget.VIDEO, folder.id, folder.name) },
                    onTokenRefresh = { ensureDriveToken(forceRefresh = true) }
                ) { p, _, total, speed ->
                    _mediaUploadProgress.value = p
                    _mediaUploadStatusText.value = formatUploadProgressText(p, total, speed)
                }
                val uploadedSize = upRes.getOrNull()?.sizeBytes ?: maxOf(knownSize, 0L)
                if (upRes.isFailure) {
                    reportUploadError("[DRIVE] ${formatUploadError(upRes.exceptionOrNull() ?: Exception("Drive upload error"), uploadedSize)}")
                    return@launch
                }
                val drvFile = upRes.getOrThrow()
                val publishResult: Result<Unit> = cloudV4Repo.publishDriveVideo(
                    videoId = videoId,
                    title = title,
                    description = description,
                    previewText = previewText,
                    priceKgs = priceKgs,
                    driveFileId = drvFile.id,
                    driveOwnerEmail = userEmail,
                    fileSizeBytes = drvFile.sizeBytes.takeIf { it > 0L } ?: uploadedSize,
                    durationSec = 0,
                    coverThumbBase64 = coverThumb,
                    language = language,
                    isAdultContent = isAdult,
                    videoFormat = safeFormat,
                    uploadedByName = authorName
                )

                if (publishResult.isSuccess) {
                    _toastMessage.value = currentExtended().studioPublishedToast
                } else {
                    reportUploadError("[SAVE] ${formatUploadError(publishResult.exceptionOrNull() ?: Exception("Firestore save error"), uploadedSize)}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                reportUploadError(formatUploadError(t))
            } finally {
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _mediaUploadStatusText.value = null
            }
        }
    }

    fun publishAdminRecipe(
        title: String,
        summary: String,
        ingredients: String,
        instructions: String,
        prepMinutes: Int,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        imageUri: Uri?
    ) {
        if (!isAdmin || _isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            var imgUrl = ""
            var imgThumb = ""
            if (imageUri != null) {
                imgThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 420, quality = 65)
            }
            val res = cloudV2Repo.publishRecipe(
                title = title,
                summary = summary,
                ingredients = ingredients,
                instructions = instructions,
                prepMinutes = prepMinutes,
                priceKgs = priceKgs,
                imageUrl = imgUrl,
                imageThumbBase64 = imgThumb,
                language = language,
                isAdultContent = isAdult,
                uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            )
            _isUploadingMedia.value = false
            _toastMessage.value = if (res.isSuccess) currentV2().adminRecipePublishedToast
            else currentExtended().studioUploadFailed
        }
    }

    fun deleteRecipe(recipe: RecipeItem) {
        if (!isAdmin) return
        viewModelScope.launch { cloudV2Repo.deleteRecipe(recipe.id) }
    }

    fun publishAdminArticle(
        title: String,
        subtitle: String,
        body: String,
        language: String,
        isPinned: Boolean,
        imageUri: Uri?,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String
    ) {
        if (!isAdmin || _isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            var imgUrl = ""
            var imgThumb = ""
            if (imageUri != null) {
                imgThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 480, quality = 68)
            }
            val res = cloudV2Repo.publishArticle(
                title = title,
                subtitle = subtitle,
                body = body,
                coverImageUrl = imgUrl,
                coverThumbBase64 = imgThumb,
                linkedType = linkedType,
                linkedItemId = linkedItemId,
                linkedItemTitle = linkedItemTitle,
                language = language,
                isPinned = isPinned,
                authorName = uiState.value.prefs.displayName.ifBlank { currentNewsStrings().authorAdmin }
            )
            _isUploadingMedia.value = false
            _toastMessage.value = if (res.isSuccess) currentV2().adminArticlePublishedToast
            else currentExtended().studioUploadFailed
        }
    }

    fun publishAdminStory(
        title: String,
        caption: String,
        imageUri: Uri?,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String
    ) {
        if (!isAdmin || _isUploadingMedia.value) return
        val cleanTitle = title.trim().ifBlank { linkedItemTitle.trim() }
        if (cleanTitle.isBlank()) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            var imgThumb = ""
            if (imageUri != null) {
                imgThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 640, quality = 72)
                if (imgThumb.length > 58_000) {
                    imgThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri, maxWidthPx = 420, quality = 60)
                }
            }
            val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val res = cloudV2Repo.publishArticle(
                title = cleanTitle,
                subtitle = "",
                body = caption.trim().ifBlank { cleanTitle },
                coverImageUrl = "",
                coverThumbBase64 = imgThumb,
                linkedType = linkedType,
                linkedItemId = linkedItemId,
                linkedItemTitle = linkedItemTitle,
                language = "ALL",
                isPinned = false,
                authorName = uiState.value.prefs.displayName.ifBlank { currentNewsStrings().authorAdmin },
                explicitId = storyId
            )
            _isUploadingMedia.value = false
            _toastMessage.value = if (res.isSuccess) "История жарыяланды ✓"
            else currentExtended().studioUploadFailed
        }
    }

    fun deleteArticle(article: ArticleItem) {
        if (!isAdmin) return
        viewModelScope.launch { cloudV2Repo.deleteArticle(article.id) }
    }

    fun observeVideoSocial(videoId: String) {
        _activeSocialVideoId.value = videoId
    }

    fun toggleVideoLike(videoId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            // Optimistic UI update
            _videoLikesMap.update { current ->
                val set = current[videoId].orEmpty().toMutableSet()
                if (currentlyLiked) set.remove(currentUserId) else set.add(currentUserId)
                current + (videoId to set)
            }
            cloudV2Repo.toggleVideoLike(videoId, currentlyLiked)
        }
    }

    fun addVideoComment(videoId: String, text: String) {
        val name = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
        viewModelScope.launch {
            cloudV2Repo.addVideoComment(videoId, name, text)
        }
    }

    fun deleteVideoComment(videoId: String, comment: VideoCommentItem) {
        viewModelScope.launch {
            cloudV2Repo.deleteVideoComment(videoId, comment.id)
        }
    }

    private val observedArticleLikeIds = mutableSetOf<String>()

    fun ensureArticleLikesLoaded(articleId: String) {
        if (articleId.isBlank() || !observedArticleLikeIds.add(articleId)) return
        viewModelScope.launch {
            cloudV2Repo.observeArticleLikes(articleId)
                .catch { e -> if (isPureCancellation(e)) throw e }
                .collect { likesSet ->
                    _articleLikesMap.update { it + (articleId to likesSet) }
                }
        }
    }

    fun observeArticleSocial(articleId: String) {
        _activeSocialArticleId.value = articleId
        ensureArticleLikesLoaded(articleId)
    }

    fun toggleArticleLike(articleId: String, currentlyLiked: Boolean) {
        if (articleId.isBlank()) return
        viewModelScope.launch {
            _articleLikesMap.update { current ->
                val set = current[articleId].orEmpty().toMutableSet()
                if (currentlyLiked) set.remove(currentUserId) else set.add(currentUserId)
                current + (articleId to set)
            }
            val result = cloudV2Repo.toggleArticleLike(articleId, currentlyLiked)
            if (result.isFailure) {
                // Revert optimistic toggle on failure
                _articleLikesMap.update { current ->
                    val set = current[articleId].orEmpty().toMutableSet()
                    if (currentlyLiked) set.add(currentUserId) else set.remove(currentUserId)
                    current + (articleId to set)
                }
            }
        }
    }

    fun addArticleComment(articleId: String, text: String) {
        if (articleId.isBlank()) return
        val name = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
        viewModelScope.launch {
            cloudV2Repo.addArticleComment(articleId, name, text)
        }
    }

    fun deleteArticleComment(articleId: String, comment: VideoCommentItem) {
        if (articleId.isBlank()) return
        viewModelScope.launch {
            cloudV2Repo.deleteArticleComment(articleId, comment.id)
        }
    }

    private var lastLikesSyncMillis = 0L

    fun loadAllMyLikes(force: Boolean = false) {
        val uid = currentUserId
        if (uid.isBlank()) return
        val now = System.currentTimeMillis()
        if (!force && now - lastLikesSyncMillis < 8_000L) return
        lastLikesSyncMillis = now
        val videoIds = uiState.value.sharedVideos.map { it.id }
        val articleIds = uiState.value.articles.map { it.id }
        viewModelScope.launch {
            val likedVideos = cloudV2Repo.fetchMyLikedIds("sharedVideos", videoIds)
            val likedArticles = cloudV2Repo.fetchMyLikedIds("articles", articleIds)
            if (likedVideos.isNotEmpty()) {
                _videoLikesMap.update { current ->
                    val next = current.toMutableMap()
                    likedVideos.forEach { vidId ->
                        next[vidId] = (next[vidId].orEmpty() + uid)
                    }
                    next
                }
            }
            if (likedArticles.isNotEmpty()) {
                _articleLikesMap.update { current ->
                    val next = current.toMutableMap()
                    likedArticles.forEach { artId ->
                        next[artId] = (next[artId].orEmpty() + uid)
                    }
                    next
                }
            }
        }
    }

    fun openVideoFromProfile(video: SharedVideoItem) {
        val unlocked = isAdmin || video.priceKgs == 0 ||
            uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
        if (!unlocked) {
            openPaywallForVideo(video)
        } else if (video.isLongVideo) {
            _pendingLongVideo.value = video
            _librarySubTab.value = LibrarySubTab.VIDEOS
            _activeTab.value = AppTab.LIBRARY
        } else {
            _activeTab.value = AppTab.SHORTS
        }
    }

    fun publishAdminCourse(
        imageUri: Uri?,
        title: String,
        summary: String,
        previewText: String,
        priceKgs: Int,
        instructions: String,
        category: String,
        durationMinutes: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (_isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f

            var imageUrl = ""
            var imagePublicId = ""
            var imageThumb = ""
            if (imageUri != null) {
                imageThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri)
            }

            val courseId = "crs_${UUID.randomUUID().toString().take(12)}"
            val publish = cloudRepo.publishSharedCourse(
                courseId = courseId,
                title = title,
                summary = summary,
                previewText = previewText,
                priceKgs = priceKgs,
                instructions = instructions,
                durationMinutes = durationMinutes,
                category = category,
                imageUrl = imageUrl,
                imagePublicId = imagePublicId,
                imageThumbBase64 = imageThumb,
                language = language,
                isAdultContent = isAdult,
                uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            )
            _isUploadingMedia.value = false
            _mediaUploadProgress.value = null
            if (publish.isSuccess) {
                _isAdminStudioOpen.value = false
                _toastMessage.value = currentExtended().studioPublishedToast
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    // PDF Library (private on-device + shared cached)
    fun getPdfThumbFile(thumbFileName: String): File? = pdfRepo.getThumbFile(thumbFileName)
    fun isSharedPdfCached(sharedId: String): Boolean = pdfRepo.hasSharedCache(sharedId)

    fun importPrivatePdf(uri: Uri) {
        if (_isImportingPdf.value) return
        viewModelScope.launch {
            _isImportingPdf.value = true
            val res = pdfRepo.importPdf(uri, null)
            _isImportingPdf.value = false
            res.onSuccess { pdf ->
                _toastMessage.value = currentStrings().pdfImportSuccess(pdf.title)
                _openPdfId.value = pdf.id
            }.onFailure {
                _toastMessage.value = currentStrings().pdfImportError
            }
        }
    }

    fun openSharedPdf(shared: SharedPdfItem, skipLockCheck: Boolean = false) {
        if (!isAdmin && !uiState.value.prefs.isAdult && shared.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        // Drive-linked PDFs are full downloadable PDFs (respecting price paywall)
        val isDrivePdf = shared.driveFileId.isNotBlank() || GoogleDriveRepository.isDriveUrl(shared.secureUrl)
        if (!isDrivePdf && (shared.isPagedMode || shared.secureUrl.isBlank())) {
            _openReaderChapterId.value = null
            _openPdfId.value = null
            _openPagedPdfId.value = shared.id
            return
        }
        // Paid Drive PDFs open directly into the reader so the first 5 pages are readable for free;
        // pages 6+ present the live balance purchase / top-up gate.
        openLegacyPdfFallback(shared)
    }

    fun openLegacyPdfFallback(shared: SharedPdfItem) {
        val driveKey = shared.driveFileId.ifBlank { shared.secureUrl }
        val isDrivePdf = shared.driveFileId.isNotBlank() || GoogleDriveRepository.isDriveUrl(shared.secureUrl)
        if (driveKey.isBlank()) {
            _toastMessage.value = currentStrings().downloadPdfFailed
            return
        }
        val localId = "cloud_${shared.id}"
        val cacheFile = pdfRepo.getSharedCacheFile(shared.id)
        val sizeMismatch = shared.fileSizeBytes > 0L && cacheFile.exists() && cacheFile.length() != shared.fileSizeBytes
        val existingLocal = uiState.value.userPdfs.find { it.id == localId }
        if (!sizeMismatch && existingLocal != null && existingLocal.fileName == cacheFile.name && pdfRepo.hasSharedCache(shared.id)) {
            _openPagedPdfId.value = null
            _openReaderChapterId.value = null
            _openPdfId.value = localId
            return
        }
        if (_downloadingSharedPdfId.value != null) return
        viewModelScope.launch {
            if (sizeMismatch) {
                runCatching { cacheFile.delete() }
                pdfRepo.removeSharedCache(shared.id)
            }
            if (!sizeMismatch && cacheFile.exists() && cacheFile.length() > 0L) {
                val registered = pdfRepo.registerSharedPdfCache(shared, cacheFile)
                _openPagedPdfId.value = null
                _openReaderChapterId.value = null
                _openPdfId.value = registered.id
                return@launch
            }
            _downloadingSharedPdfId.value = shared.id
            _pdfDownloadProgress.value = 0f
            val dl = if (isDrivePdf) {
                driveRepo.downloadDriveFile(driveKey, cacheFile, validatePdfHeader = true) { p ->
                    _pdfDownloadProgress.value = p
                }
            } else {
                cloudinaryRepo.downloadPdfToFile(shared.secureUrl, cacheFile) { p ->
                    _pdfDownloadProgress.value = p
                }
            }
            dl.onSuccess { file ->
                val registered = pdfRepo.registerSharedPdfCache(shared, file)
                _downloadingSharedPdfId.value = null
                _pdfDownloadProgress.value = 0f
                _openPagedPdfId.value = null
                _openReaderChapterId.value = null
                _openPdfId.value = registered.id
            }.onFailure { err ->
                _downloadingSharedPdfId.value = null
                _pdfDownloadProgress.value = 0f
                _toastMessage.value = err.localizedMessage?.take(120) ?: currentStrings().downloadPdfFailed
            }
        }
    }

    fun closePagedPdfReader() {
        _openPagedPdfId.value = null
    }

    fun deleteSharedPdf(shared: SharedPdfItem) {
        viewModelScope.launch {
            val localId = "cloud_${shared.id}"
            if (_openPdfId.value == localId) _openPdfId.value = null
            if (_openPagedPdfId.value == shared.id) _openPagedPdfId.value = null
            val res = cloudRepo.deleteSharedPdf(shared.id)
            if (res.isSuccess) {
                pdfRepo.removeSharedCache(shared.id)
                _toastMessage.value = currentStrings().sharedDeletedToast
            }
        }
    }

    private fun videoCacheExt(videoUrl: String): String {
        val candidate = videoUrl.substringBefore('?').substringAfterLast('.', "mp4").lowercase()
            .filter { it.isLetterOrDigit() }
        return if (candidate in ALLOWED_VIDEO_EXTENSIONS) candidate else "mp4"
    }

    fun isVideoCached(videoId: String): Boolean {
        val v = uiState.value.sharedVideos.find { it.id == videoId } ?: return false
        return cloudinaryRepo.hasMediaCache("vid_${v.id}", if (v.chunkCount > 0 || v.driveFileId.isNotBlank()) "mp4" else videoCacheExt(v.videoUrl))
    }

    /**
     * Returns an immediately streamable HTTPS URL for Google Drive or single-file videos
     * so long (1h+) videos begin playing progressively without waiting for a full download.
     */
    fun directStreamUrlForVideo(video: SharedVideoItem): String? {
        val driveId = video.driveFileId.ifBlank {
            if (GoogleDriveRepository.isDriveUrl(video.videoUrl)) {
                GoogleDriveRepository.extractDriveId(video.videoUrl)
            } else ""
        }
        if (driveId.isNotBlank()) {
            return GoogleDriveRepository.buildStreamUrl(driveId)
        }
        val url = video.videoUrl.trim()
        if (video.chunkCount == 0 && url.startsWith("https://")) {
            return url
        }
        return null
    }

    suspend fun ensureVideoCached(video: SharedVideoItem, onProgress: (Float) -> Unit): Result<File> {
        val isDrive = video.driveFileId.isNotBlank() || GoogleDriveRepository.isDriveUrl(video.videoUrl)
        val ext = if (video.chunkCount > 0 || isDrive) "mp4" else videoCacheExt(video.videoUrl)
        val cacheFile = cloudinaryRepo.getMediaCacheFile("vid_${video.id}", ext)
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            onProgress(1f)
            return Result.success(cacheFile)
        }
        return when {
            isDrive -> driveRepo.downloadDriveFile(
                fileIdOrUrl = video.driveFileId.ifBlank { video.videoUrl },
                destFile = cacheFile,
                validatePdfHeader = false,
                onProgress = onProgress
            )
            video.chunkCount > 0 -> {
                val urls = cloudV2Repo.getVideoChunkUrls(video.id)
                cloudinaryRepo.downloadAndAssembleChunks(urls, cacheFile, onProgress)
            }
            else -> cloudinaryRepo.downloadRawMediaToFile(video.videoUrl, cacheFile, validatePdfHeader = false, onProgress = onProgress)
        }
    }

    suspend fun ensureAudioCached(audio: SharedAudioItem, onProgress: (Float) -> Unit): Result<File> {
        val isDrive = audio.driveFileId.isNotBlank() || GoogleDriveRepository.isDriveUrl(audio.audioUrl)
        val cacheFile = cloudinaryRepo.getMediaCacheFile("aud_${audio.id}", "m4a")
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            onProgress(1f)
            return Result.success(cacheFile)
        }
        return if (isDrive) {
            driveRepo.downloadDriveFile(
                fileIdOrUrl = audio.driveFileId.ifBlank { audio.audioUrl },
                destFile = cacheFile,
                validatePdfHeader = false,
                onProgress = onProgress
            )
        } else {
            cloudinaryRepo.downloadRawMediaToFile(audio.audioUrl, cacheFile, validatePdfHeader = false, onProgress = onProgress)
        }
    }

    fun publishDrivePdf(
        driveFileId: String,
        imageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        freePreviewPages: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (!isAdmin || _isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0.4f
            val coverThumb = imageUri?.let { cloudinaryRepo.createTinyImageThumbBase64(it) }.orEmpty()
            val pdfId = "drvpdf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val res = cloudV4Repo.publishDrivePdf(
                pdfId = pdfId,
                title = title,
                description = description,
                previewText = previewText,
                priceKgs = priceKgs,
                freePreviewPages = freePreviewPages,
                driveFileId = driveFileId,
                driveOwnerEmail = userEmail,
                pageCount = 1,
                fileSizeBytes = 0L,
                coverThumbBase64 = coverThumb,
                language = language,
                isAdultContent = isAdult,
                uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            )
            _isUploadingMedia.value = false
            _mediaUploadProgress.value = null
            if (res.isSuccess) {
                _toastMessage.value = currentExtended().studioPublishedToast
            } else {
                reportUploadError(formatUploadError(res.exceptionOrNull() ?: Exception("Drive PDF error")))
            }
        }
    }

    fun publishDriveVideo(
        driveFileId: String,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        videoFormat: String
    ) {
        if (!isAdmin || _isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0.4f
            _mediaUploadError.value = null
            val coverThumb = coverImageUri?.let { cloudinaryRepo.createTinyImageThumbBase64(it) }.orEmpty()
            val videoId = "drvvid_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val res = cloudV4Repo.publishDriveVideo(
                videoId = videoId,
                title = title,
                description = description,
                previewText = previewText,
                priceKgs = priceKgs,
                driveFileId = driveFileId,
                driveOwnerEmail = userEmail,
                fileSizeBytes = 0L,
                durationSec = 0,
                coverThumbBase64 = coverThumb,
                language = language,
                isAdultContent = isAdult,
                videoFormat = videoFormat,
                uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            )
            _isUploadingMedia.value = false
            _mediaUploadProgress.value = null
            if (res.isSuccess) {
                _toastMessage.value = currentExtended().studioPublishedToast
            } else {
                reportUploadError(formatUploadError(res.exceptionOrNull() ?: Exception("Drive video error")))
            }
        }
    }

    fun publishAdminAudio(
        audioUri: Uri?,
        driveFileId: String,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (!isAdmin || _isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f
            _mediaUploadStatusText.value = null
            _mediaUploadError.value = null
            try {
                val coverThumb = coverImageUri?.let {
                    runCatching { cloudinaryRepo.createTinyImageThumbBase64(it) }.getOrDefault("")
                }.orEmpty()
                val audioId = "aud_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                var finalDriveId = driveFileId.trim()
                var finalUrl = if (finalDriveId.isNotBlank()) GoogleDriveRepository.buildDownloadUrl(finalDriveId) else ""
                var finalSize = 0L

                if (finalDriveId.isBlank() && audioUri != null) {
                    val token = ensureDriveToken(forceRefresh = false)
                    if (token.isNullOrBlank()) {
                        reportUploadError("Биринчи Настройкадан Google Дискти туташтырыңыз.")
                        return@launch
                    }
                    _mediaUploadStatusText.value = "Жүктөө башталууда..."
                    val info = cloudinaryRepo.inspectMediaUri(audioUri).getOrNull()
                    val ext = info?.extension?.ifBlank { "mp3" } ?: "mp3"
                    val mime = info?.mimeType?.ifBlank { "audio/mpeg" } ?: "audio/mpeg"
                    val knownSize = info?.sizeBytes ?: -1L
                    _mediaUploadStatusText.value = formatUploadProgressText(0f, knownSize)
                    val up = driveRepo.uploadUriWithFolderRecovery(
                        accessToken = token,
                        uri = audioUri,
                        knownSizeBytes = knownSize,
                        mimeType = mime,
                        displayName = "${title.ifBlank { "audio" }}.$ext",
                        savedFolderId = resolvedDriveFolderId(DriveFolderTarget.AUDIO),
                        fallbackFolderName = DriveFolderTarget.AUDIO.defaultFolderName,
                        mediaTypeTag = DriveFolderTarget.AUDIO.mediaTypeTag,
                        onFolderRecovered = { folder -> saveTypedDriveFolder(DriveFolderTarget.AUDIO, folder.id, folder.name) },
                        onTokenRefresh = { ensureDriveToken(forceRefresh = true) }
                    ) { p, _, total, speed ->
                        _mediaUploadProgress.value = p
                        _mediaUploadStatusText.value = formatUploadProgressText(p, total, speed)
                    }
                    if (up.isSuccess) {
                        val drvFile = up.getOrThrow()
                        finalDriveId = drvFile.id
                        finalSize = drvFile.sizeBytes.takeIf { it > 0L } ?: maxOf(knownSize, 0L)
                        finalUrl = GoogleDriveRepository.buildDownloadUrl(finalDriveId)
                    } else {
                        reportUploadError(formatUploadError(up.exceptionOrNull() ?: Exception("Drive audio error")))
                        return@launch
                    }
                }

                if (finalUrl.isBlank() && finalDriveId.isBlank()) {
                    reportUploadError(currentExtended().studioUploadFailed)
                    return@launch
                }

                val res = cloudV4Repo.publishSharedAudio(
                    audioId = audioId,
                    title = title,
                    description = description,
                    previewText = previewText,
                    priceKgs = priceKgs,
                    audioUrl = finalUrl,
                    driveFileId = finalDriveId,
                    driveOwnerEmail = if (finalDriveId.isNotBlank()) userEmail else "",
                    durationSec = 0,
                    fileSizeBytes = finalSize,
                    coverImageUrl = "",
                    coverThumbBase64 = coverThumb,
                    language = language,
                    isAdultContent = isAdult,
                    uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
                )
                if (res.isSuccess) {
                    _toastMessage.value = currentExtended().studioPublishedToast
                } else {
                    reportUploadError(formatUploadError(res.exceptionOrNull() ?: Exception("Audio publish error")))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                reportUploadError(formatUploadError(t))
            } finally {
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _mediaUploadStatusText.value = null
            }
        }
    }

    fun deleteSharedAudio(audio: SharedAudioItem) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = cloudV4Repo.deleteSharedAudio(audio.id)
            if (res.isSuccess) {
                cloudinaryRepo.removeMediaCache("aud_${audio.id}", "m4a")
                _toastMessage.value = currentStrings().sharedDeletedToast
            }
        }
    }

    fun deleteSharedVideo(video: SharedVideoItem) {
        viewModelScope.launch {
            val res = cloudRepo.deleteSharedVideo(video.id)
            if (res.isSuccess) {
                cloudinaryRepo.removeMediaCache("vid_${video.id}", videoCacheExt(video.videoUrl))
                _toastMessage.value = currentExtended().videoDeletedToast
            }
        }
    }

    fun deleteSharedCourse(course: SharedCourseItem) {
        viewModelScope.launch {
            val res = cloudRepo.deleteSharedCourse(course.id)
            if (res.isSuccess) {
                _toastMessage.value = currentExtended().courseDeletedToast
            }
        }
    }

    fun openPdf(pdfId: String) {
        _openReaderChapterId.value = null
        _openPdfId.value = pdfId
    }

    fun closePdfReader() {
        _openPdfId.value = null
    }

    suspend fun renderPdfPage(pdf: UserPdfEntity, pageIndex: Int, targetWidthPx: Int): Bitmap? =
        pdfRepo.renderPage(pdf, pageIndex, targetWidthPx)

    fun updatePdfPage(pdfId: String, pageIndex: Int) {
        viewModelScope.launch { pdfRepo.updateCurrentPage(pdfId, pageIndex) }
    }

    fun togglePdfBookmark(pdf: UserPdfEntity, pageIndex: Int) {
        viewModelScope.launch {
            val before = pdf.bookmarkedPages.contains(pageIndex)
            pdfRepo.toggleBookmarkPage(pdf, pageIndex)
            _toastMessage.value = if (before) currentStrings().bookmarkRemovedToast else currentStrings().bookmarkAddedToast
        }
    }

    fun deletePdf(pdf: UserPdfEntity) {
        viewModelScope.launch {
            if (_openPdfId.value == pdf.id) _openPdfId.value = null
            pdfRepo.deletePdf(pdf)
            _toastMessage.value = currentStrings().pdfDeletedToast
        }
    }

    // Built-in Book & Reader
    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun toggleBookmarksFilter(onlyBookmarks: Boolean) {
        _showBookmarksOnly.value = onlyBookmarks
    }

    fun openChapter(chapterId: String) {
        _openPdfId.value = null
        _openReaderChapterId.value = chapterId
        viewModelScope.launch {
            prefsRepo.setLastChapterId(chapterId)
            cloudRepo.updatePrefsField(
                mapOf("lastReadChapterId" to chapterId.take(64)),
                uiState.value.prefs.copy(lastReadChapterId = chapterId)
            )
        }
    }

    fun closeReader() {
        _openReaderChapterId.value = null
    }

    fun toggleBookmark(chapterId: String) {
        val current = uiState.value.bookmarkedChapterIds.contains(chapterId)
        viewModelScope.launch {
            val res = cloudRepo.setBookmark(chapterId, !current)
            if (res.isSuccess) {
                _toastMessage.value = if (current) currentStrings().bookmarkRemovedToast else currentStrings().bookmarkAddedToast
            }
        }
    }

    fun saveReadingPosition(chapterId: String, lastBlockIndex: Int, totalBlocks: Int) {
        val currentStored = uiState.value.readingProgress[chapterId]?.lastBlockIndex
        if (currentStored == lastBlockIndex) return
        val nextPair = chapterId to lastBlockIndex
        if (lastSavedProgress == nextPair) return
        lastSavedProgress = nextPair
        viewModelScope.launch {
            cloudRepo.saveReadingProgress(chapterId, lastBlockIndex, totalBlocks)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language, markSelected = true)
            cloudRepo.updatePrefsField(
                mapOf("language" to language.name),
                uiState.value.prefs.copy(language = language, languageSelected = true)
            )
        }
    }

    fun setReaderFontSize(sizeSp: Float) {
        val safe = sizeSp.coerceIn(13f, 24f)
        viewModelScope.launch {
            prefsRepo.setReaderFontSize(safe)
            cloudRepo.updatePrefsField(mapOf("readerFontSizeSp" to safe.toDouble()), uiState.value.prefs.copy(readerFontSizeSp = safe))
        }
    }

    fun setReaderTheme(theme: ReaderThemeMode) {
        viewModelScope.launch {
            prefsRepo.setReaderTheme(theme)
            cloudRepo.updatePrefsField(mapOf("readerTheme" to theme.name), uiState.value.prefs.copy(readerTheme = theme))
        }
    }

    fun setReaderUseSerif(useSerif: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReaderUseSerif(useSerif)
            cloudRepo.updatePrefsField(mapOf("readerUseSerif" to useSerif), uiState.value.prefs.copy(readerUseSerif = useSerif))
        }
    }

    fun setReaderLineSpacing(spacing: ReaderLineSpacing) {
        viewModelScope.launch {
            prefsRepo.setReaderLineSpacing(spacing)
            cloudRepo.updatePrefsField(mapOf("readerLineSpacing" to spacing.name), uiState.value.prefs.copy(readerLineSpacing = spacing))
        }
    }

    // Schedule & Journal
    fun toggleScheduleDay(weekNumber: Int, dayIndex: Int) {
        val key = "w${weekNumber}_d${dayIndex}"
        val done = uiState.value.completedDayKeys.contains(key)
        viewModelScope.launch { cloudRepo.setCompletedDay(key, weekNumber, dayIndex, !done) }
    }

    fun addMeasurement(lengthCm: Float, girthCm: Float, note: String) {
        viewModelScope.launch {
            val res = cloudRepo.addMeasurement(lengthCm, girthCm, note)
            if (res.isSuccess) _toastMessage.value = currentStrings().measurementSavedToast
        }
    }

    fun deleteMeasurement(id: String) {
        viewModelScope.launch {
            val res = cloudRepo.deleteMeasurement(id)
            if (res.isSuccess) _toastMessage.value = currentStrings().measurementDeletedToast
        }
    }

    // Theme & Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
            cloudRepo.updatePrefsField(mapOf("themeMode" to mode.name), uiState.value.prefs.copy(themeMode = mode))
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(enabled)
            cloudRepo.updatePrefsField(mapOf("soundEnabled" to enabled), uiState.value.prefs.copy(soundEnabled = enabled))
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setVibrationEnabled(enabled)
            cloudRepo.updatePrefsField(mapOf("vibrationEnabled" to enabled), uiState.value.prefs.copy(vibrationEnabled = enabled))
        }
    }

    fun resetAllData() {
        lastSavedProgress = null
        viewModelScope.launch {
            val res = cloudRepo.clearAllUserData()
            if (res.isSuccess) _toastMessage.value = currentStrings().dataClearedToast
        }
    }

    // Timer controls
    fun openTimerAtStep(stepIndex: Int, autoChain: Boolean = false) {
        stopTimerJob()
        val safeIdx = stepIndex.coerceIn(0, ProgramContent.EXERCISES.lastIndex)
        val total = ProgramContent.EXERCISES[safeIdx].durationMinutes * 60
        _timerState.value = TimerState(
            activeStepIndex = safeIdx,
            secondsLeft = total,
            totalSeconds = total,
            isRunning = false,
            autoChain = autoChain,
            sessionCompleted = false,
            isBreathingMode = false
        )
        _isTimerOpen.value = true
    }

    fun openBreathingTimer() {
        stopTimerJob()
        _timerState.value = TimerState(
            isBreathingMode = true,
            breathingPhase = BreathingPhase.INHALE,
            breathingSecondsLeft = BreathingPhase.INHALE.durationSec,
            breathingCycleCount = 0,
            isRunning = false
        )
        _isTimerOpen.value = true
    }

    fun closeTimer() {
        stopTimerJob()
        _timerState.update { it.copy(isRunning = false) }
        _isTimerOpen.value = false
    }

    fun minimizeTimer() {
        _isTimerOpen.value = false
    }

    fun reopenTimer() {
        _isTimerOpen.value = true
    }

    fun selectTimerStep(stepIndex: Int) {
        stopTimerJob()
        val safeIdx = stepIndex.coerceIn(0, ProgramContent.EXERCISES.lastIndex)
        val total = ProgramContent.EXERCISES[safeIdx].durationMinutes * 60
        _timerState.update {
            it.copy(
                activeStepIndex = safeIdx,
                secondsLeft = total,
                totalSeconds = total,
                isRunning = false,
                sessionCompleted = false,
                isBreathingMode = false
            )
        }
    }

    fun toggleAutoChain() {
        _timerState.update { it.copy(autoChain = !it.autoChain) }
    }

    fun toggleTimerRunning() {
        val current = _timerState.value
        if (current.isRunning) {
            stopTimerJob()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            if (current.isBreathingMode) startBreathingJob()
            else {
                if (current.secondsLeft <= 0) resetTimer()
                startWorkoutTimerJob()
            }
        }
    }

    fun resetTimer() {
        stopTimerJob()
        val current = _timerState.value
        if (current.isBreathingMode) {
            _timerState.value = current.copy(
                isRunning = false,
                breathingPhase = BreathingPhase.INHALE,
                breathingSecondsLeft = BreathingPhase.INHALE.durationSec,
                breathingCycleCount = 0
            )
        } else {
            val total = ProgramContent.EXERCISES[current.activeStepIndex].durationMinutes * 60
            _timerState.value = current.copy(secondsLeft = total, totalSeconds = total, isRunning = false, sessionCompleted = false)
        }
    }

    fun logCompletedSession() {
        viewModelScope.launch {
            val existing = uiState.value.completedDayKeys
            val lang = uiState.value.prefs.language
            val s = stringsFor(lang)
            var marked: Pair<Int, Int>? = null
            outer@ for (week in ProgramContent.WEEKS) {
                for (day in week.workoutDayIndices.sorted()) {
                    val key = "w${week.weekNumber}_d$day"
                    if (key !in existing) {
                        cloudRepo.setCompletedDay(key, week.weekNumber, day, true)
                        marked = week.weekNumber to day
                        break@outer
                    }
                }
            }
            _toastMessage.value = if (marked != null) {
                s.timerLoggedToast(marked.first, LocalizedContent.dayShortNames(lang)[marked.second])
            } else {
                s.timerAllDoneToast
            }
            closeTimer()
        }
    }

    private fun startWorkoutTimerJob() {
        stopTimerJob()
        _timerState.update { it.copy(isRunning = true, sessionCompleted = false) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _timerState.value
                if (!st.isRunning || st.isBreathingMode) break
                val next = st.secondsLeft - 1
                if (next > 0) {
                    _timerState.update { it.copy(secondsLeft = next) }
                } else {
                    if (st.autoChain && st.activeStepIndex < ProgramContent.EXERCISES.lastIndex) {
                        playCue(isFinal = false)
                        val nextIdx = st.activeStepIndex + 1
                        val nextTotal = ProgramContent.EXERCISES[nextIdx].durationMinutes * 60
                        _timerState.update {
                            it.copy(activeStepIndex = nextIdx, secondsLeft = nextTotal, totalSeconds = nextTotal, isRunning = true)
                        }
                    } else {
                        playCue(isFinal = true)
                        _timerState.update { it.copy(secondsLeft = 0, isRunning = false, sessionCompleted = true) }
                        break
                    }
                }
            }
        }
    }

    private fun startBreathingJob() {
        stopTimerJob()
        _timerState.update { it.copy(isRunning = true) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _timerState.value
                if (!st.isRunning || !st.isBreathingMode) break
                val next = st.breathingSecondsLeft - 1
                if (next > 0) {
                    _timerState.update { it.copy(breathingSecondsLeft = next) }
                } else {
                    val nextPhase = when (st.breathingPhase) {
                        BreathingPhase.INHALE -> BreathingPhase.HOLD
                        BreathingPhase.HOLD -> BreathingPhase.EXHALE
                        BreathingPhase.EXHALE -> BreathingPhase.INHALE
                    }
                    val nextCycles = if (st.breathingPhase == BreathingPhase.EXHALE) st.breathingCycleCount + 1 else st.breathingCycleCount
                    playCue(isFinal = false)
                    _timerState.update {
                        it.copy(breathingPhase = nextPhase, breathingSecondsLeft = nextPhase.durationSec, breathingCycleCount = nextCycles)
                    }
                }
            }
        }
    }

    private fun stopTimerJob() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun playCue(isFinal: Boolean) {
        val prefs = uiState.value.prefs
        if (!prefs.soundEnabled && !prefs.vibrationEnabled) return
        viewModelScope.launch(Dispatchers.Default) {
            if (prefs.soundEnabled) {
                runCatching {
                    val tone = if (isFinal) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
                    val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                    tg.startTone(tone, if (isFinal) 420 else 200)
                    delay(600)
                    runCatching { tg.release() }
                }
            }
            if (prefs.vibrationEnabled) {
                runCatching {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    val duration = if (isFinal) 350L else 130L
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(duration)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        stopTimerJob()
        super.onCleared()
    }

    private data class CloudBundle(
        val prefs: UserPrefs,
        val cloudLoaded: Boolean,
        val dayKeys: Set<String>,
        val measurements: List<MeasurementItem>,
        val bookmarkIds: Set<String>,
        val progressMap: Map<String, ReadingProgressItem>
    )

    private data class MediaBundle(
        val pdfs: List<SharedPdfItem>,
        val videos: List<SharedVideoItem>,
        val courses: List<SharedCourseItem>,
        val downloadingId: String?,
        val downloadProgress: Float
    )

    private data class WalletOverlay(
        val submitting: Boolean,
        val purchasing: Boolean,
        val walletOpen: Boolean,
        val paywallTarget: PaywallTarget?
    )

    private data class WalletBundle(
        val payCfg: PaymentSettings,
        val wallet: WalletAccount,
        val purchases: List<PurchaseItem>,
        val topUpRequests: List<TopUpRequestItem>,
        val overlay: WalletOverlay
    )

    private data class BookUiCore(
        val tab: AppTab,
        val chapters: List<BookChapter>,
        val loading: Boolean,
        val query: String,
        val bookmarksOnly: Boolean
    )

    private data class PdfUiCore(
        val openChapterId: String?,
        val openPdfId: String?,
        val importing: Boolean,
        val uploading: Boolean,
        val uploadProgress: Float?
    )

    private data class BookPdfBundle(
        val uiCore: BookUiCore,
        val results: List<ChapterSearchResult>,
        val pdfCore: PdfUiCore,
        val localPdfs: List<UserPdfEntity>
    )

    private data class OverlayBundle(
        val timerOpen: Boolean,
        val guideId: GuideTopicId?,
        val studioOpen: Boolean,
        val studioType: UploadContentType,
        val studioSection: Int,
        val pendingCourse: SharedCourseItem?,
        val toast: String?
    )

    private data class SupportBundle(
        val cloudinarySettings: CloudinarySettings,
        val isTestingCloudinary: Boolean,
        val userThread: SupportThreadItem?,
        val allThreads: List<SupportThreadItem>,
        val isChatOpen: Boolean,
        val activeAdminThreadId: String?,
        val activeMessages: List<SupportMessageItem>
    )

    private data class NewsBundle(
        val items: List<NewsItem>,
        val isOpen: Boolean,
        val isPublishing: Boolean,
        val lastSeenMillis: Long
    )

    private data class V2Bundle(
        val recipes: List<RecipeItem>,
        val articles: List<ArticleItem>,
        val paymentBanks: List<PaymentBankItem>,
        val openPagedPdfId: String?,
        val activePagedPdfPages: List<PdfPageItem>,
        val videoLikesMap: Map<String, Set<String>>,
        val activeVideoComments: List<VideoCommentItem>,
        val articleLikesMap: Map<String, Set<String>>,
        val activeArticleComments: List<VideoCommentItem>,
        val purchasedFilter: PurchasedFilter?,
        val pendingRecipe: RecipeItem?,
        val uploadStatusText: String?,
        val librarySubTab: LibrarySubTab,
        val pendingLongVideo: SharedVideoItem?,
        val userDirectory: List<UserDirectoryItem>
    )

    private data class V4Bundle(
        val isCoAdmin: Boolean,
        val sharedAudios: List<SharedAudioItem>,
        val adminRoles: List<AdminRoleItem>,
        val driveConnections: List<DriveConnectionItem>,
        val driveAccessToken: String?,
        val adminOpenedFromChatHub: Boolean,
        val driveTypedFolders: Map<DriveFolderTarget, Pair<String, String>>
    )

    private data class V2CombinedTail(
        val overlay: OverlayBundle,
        val support: SupportBundle,
        val news: NewsBundle,
        val v2: V2Bundle,
        val v4: V4Bundle
    )

    companion object {
        private val ALLOWED_VIDEO_EXTENSIONS = setOf("mp4", "webm", "mov", "mkv", "3gp", "m4v")
    }

    class Factory(
        private val application: Application,
        private val userId: String,
        private val userEmail: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getInstance(application)
            return AppViewModel(
                app = application,
                currentUserId = userId,
                userEmail = userEmail,
                prefsRepo = PreferencesRepository(application),
                bookRepo = BookRepository(application),
                cloudRepo = CloudSyncRepository(application),
                cloudV2Repo = CloudV2Repository(application),
                pdfRepo = PdfLibraryRepository(application, db.wellnessDao()),
                cloudinaryRepo = CloudinaryPdfRepository(application)
            ) as T
        }
    }
}
