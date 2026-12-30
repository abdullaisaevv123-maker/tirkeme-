package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActiveTimerController
import com.example.data.AppTab
import com.example.data.BookLibraryThemes
import com.example.data.LibrarySubTab
import com.example.data.LocalV2Strings
import com.example.data.LocalizedContent
import com.example.data.ProgramContent
import com.example.data.PurchaseItem
import com.example.data.TopUpStatus
import com.example.data.UploadContentType
import com.example.data.VideoFormat
import com.example.ui.components.FloatingNavBar
import com.example.ui.components.GuideDetailSheet
import com.example.ui.components.MiniTimerBar
import com.example.ui.components.PurchasePaywallSheet
import com.example.ui.components.WalletTopUpSheet
import com.example.ui.screens.AdminStudioScreen
import com.example.ui.screens.BookReaderScreen
import com.example.ui.screens.ChatHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryHubScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PagedBookReaderScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PurchasedItemsScreen
import com.example.ui.screens.SupportChatScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.VideoShortsScreen

@Composable
fun MashyguuApp(
    viewModel: AppViewModel,
    userEmail: String,
    userDisplayName: String,
    onSignOut: () -> Unit,
    onSwitchAccount: () -> Unit = onSignOut,
    hasAppPassword: Boolean = false,
    onSetAppPassword: (String) -> Unit = {},
    onClearAppPassword: () -> Unit = {},
    onSetupOptionalAccountSecurity: (birthDate: String, optionalPassword: String) -> Unit = { _, _ -> },
    incomingSharedReceiptUri: Uri? = null,
    onConsumeSharedReceiptUri: () -> Unit = {},
    onRequestEnterPip: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val floatingTimer by ActiveTimerController.state.collectAsStateWithLifecycle()
    val adminInitialVideoFormat by viewModel.adminStudioInitialVideoFormat.collectAsStateWithLifecycle()
    val allExerciseTimers by viewModel.exerciseTimers.collectAsStateWithLifecycle()
    val myExerciseLogs by viewModel.exerciseLogs.collectAsStateWithLifecycle()
    val activeCourseModules by viewModel.activeCourseModules.collectAsStateWithLifecycle()
    val pendingExerciseTimer by viewModel.pendingExerciseTimer.collectAsStateWithLifecycle()
    val mediaUploadError by viewModel.mediaUploadError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val v2 = LocalV2Strings.current
    val context = LocalContext.current

    val isAdmin = uiState.isEffectiveAdmin
    val isOwner = uiState.isOwnerAdmin

    // Multi-step tab back stack + double-back exit timer
    val tabBackStack = remember { mutableStateListOf<AppTab>() }
    var lastBackPressMillis by remember { mutableLongStateOf(0L) }
    var isHomeArticleOpen by remember { mutableStateOf(false) }
    var isLibrarySectionOpen by rememberSaveable { mutableStateOf(false) }
    var isProfileSettingsOpen by remember { mutableStateOf(false) }

    // Hoisted scroll states survive full-screen readers/players and tab switches
    val homeListState = rememberLazyListState()
    val libraryBooksListState = rememberLazyListState()
    val libraryVideosListState = rememberLazyListState()
    val libraryCoursesListState = rememberLazyListState()
    val libraryRecipesListState = rememberLazyListState()
    val libraryAudiosListState = rememberLazyListState()

    val navigateToTab: (AppTab) -> Unit = { target ->
        if (target != uiState.activeTab) {
            isHomeArticleOpen = false
            isProfileSettingsOpen = false
            viewModel.selectTab(target)
        }
    }

    val startupPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Graceful no-op if denied */ }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.CAMERA)
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (needed.isNotEmpty()) {
            startupPermLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    LaunchedEffect(incomingSharedReceiptUri) {
        if (incomingSharedReceiptUri != null) {
            viewModel.openSupportChat()
        }
    }

    // Wait briefly for cloud prefs before flashing Onboarding to returning users
    if (!uiState.cloudPrefsLoaded && !uiState.prefs.onboardingCompleted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    // 2-step onboarding right after Google Sign-In (Name/Age/Gender -> Verified Country/Location)
    if (uiState.cloudPrefsLoaded && !uiState.prefs.onboardingCompleted) {
        OnboardingScreen(
            initialLanguage = uiState.prefs.language,
            initialName = uiState.prefs.displayName.ifBlank { userDisplayName },
            onLanguagePreviewChange = { viewModel.setLanguage(it) },
            onComplete = { lang, name, age, gender, country, region, city, address ->
                viewModel.completeOnboarding(lang, name, age, gender, country, region, city, address)
            },
            onSetupOptionalAccountSecurity = onSetupOptionalAccountSecurity
        )
        return
    }

    val lang = uiState.prefs.language
    val isAdult = isAdmin || uiState.prefs.isAdult

    // Keep ActiveTimerController synchronized with built-in Workout/Breathing timer
    DisposableEffect(viewModel) {
        ActiveTimerController.onBuiltInAction = { action ->
            when (action) {
                ActiveTimerController.ACTION_TOGGLE -> viewModel.toggleTimerRunning()
                ActiveTimerController.ACTION_RESTART -> viewModel.resetTimer()
                ActiveTimerController.ACTION_NEXT -> {
                    val cur = viewModel.timerState.value
                    if (!cur.isBreathingMode) {
                        val nextIdx = (cur.activeStepIndex + 1) % ProgramContent.EXERCISES.size
                        viewModel.selectTimerStep(nextIdx)
                        if (!viewModel.timerState.value.isRunning) viewModel.toggleTimerRunning()
                    }
                }
                ActiveTimerController.ACTION_CLOSE -> viewModel.closeTimer()
            }
        }
        onDispose {
            ActiveTimerController.onBuiltInAction = null
        }
    }

    LaunchedEffect(
        uiState.isTimerOpen,
        timerState.isRunning,
        timerState.secondsLeft,
        timerState.activeStepIndex,
        timerState.sessionCompleted,
        timerState.isBreathingMode,
        timerState.breathingPhase,
        timerState.breathingSecondsLeft,
        lang
    ) {
        if (uiState.isTimerOpen || (timerState.isRunning && !floatingTimer.isCustomInterval)) {
            val exercisesList = LocalizedContent.exercises(lang)
            val ex = exercisesList[timerState.activeStepIndex.coerceIn(0, exercisesList.lastIndex)]
            if (timerState.isBreathingMode) {
                val (bLabel, _) = LocalizedContent.breathingLabel(timerState.breathingPhase, lang)
                ActiveTimerController.startOrUpdateBuiltIn(
                    context = context,
                    title = bLabel,
                    stepTitle = "Дем алуу",
                    stepIndex = timerState.breathingCycleCount,
                    stepCount = 1,
                    secondsLeft = timerState.breathingSecondsLeft,
                    totalSeconds = timerState.breathingPhase.durationSec.coerceAtLeast(1),
                    isRunning = timerState.isRunning,
                    isCompleted = false,
                    isBreathing = true
                )
            } else {
                ActiveTimerController.startOrUpdateBuiltIn(
                    context = context,
                    title = "Көнүгүү",
                    stepTitle = ex.title,
                    stepIndex = timerState.activeStepIndex,
                    stepCount = exercisesList.size,
                    secondsLeft = timerState.secondsLeft,
                    totalSeconds = timerState.totalSeconds.coerceAtLeast(1),
                    isRunning = timerState.isRunning,
                    isCompleted = timerState.sessionCompleted,
                    isBreathing = false
                )
            }
        }
    }
    val purchasedIds = remember(uiState.purchases) { uiState.purchasedKeys }
    val pendingTopUpCount = remember(uiState.topUpRequests) {
        uiState.topUpRequests.count { it.status == TopUpStatus.PENDING }
    }

    // Strict language + 18+ age partitioning across all tabs
    val visiblePdfs = remember(uiState.sharedPdfs, lang, isAdult) {
        uiState.sharedPdfs.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val visibleVideos = remember(uiState.sharedVideos, lang, isAdult) {
        uiState.sharedVideos.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val shortVideos = remember(visibleVideos) {
        visibleVideos.filter { !it.isLongVideo }
    }
    val longVideos = remember(visibleVideos) {
        visibleVideos.filter { it.isLongVideo }
    }
    val visibleCourses = remember(uiState.sharedCourses, lang, isAdult) {
        uiState.sharedCourses.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val visibleRecipes = remember(uiState.recipes, lang, isAdult) {
        uiState.recipes.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val visibleArticles = remember(uiState.articles, lang, isAdmin) {
        uiState.articles.filter { isAdmin || it.language == "ALL" || it.language == lang.name }
    }
    val visibleAudios = remember(uiState.sharedAudios, lang, isAdult) {
        uiState.sharedAudios.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val visibleExercises = remember(allExerciseTimers, lang, isAdult) {
        allExerciseTimers.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }

    val localizedChapters = remember(lang, uiState.chapters) {
        BookLibraryThemes.chaptersForLanguage(lang, uiState.chapters)
    }
    val openChapter = remember(uiState.openReaderChapterId, localizedChapters) {
        uiState.openReaderChapterId?.let { id -> localizedChapters.find { it.id == id } }
    }
    val openPdf = remember(uiState.openPdfId, uiState.userPdfs) {
        uiState.openPdfId?.let { id -> uiState.userPdfs.find { it.id == id } }
    }
    val openPagedPdf = remember(uiState.openPagedPdfId, uiState.sharedPdfs) {
        uiState.openPagedPdfId?.let { id -> uiState.sharedPdfs.find { it.id == id } }
    }

    val adminUnreadSupportCount = remember(uiState.supportThreads, isAdmin) {
        if (!isAdmin) 0
        else uiState.supportThreads.sumOf {
            if (it.unreadCountForAdmin > 0) it.unreadCountForAdmin
            else if (it.hasUnreadForAdmin || it.awaitingAdminReply) 1
            else 0
        }
    }
    val userUnreadSupportCount = remember(uiState.userSupportThread, isAdmin) {
        if (isAdmin) 0
        else {
            val thr = uiState.userSupportThread
            if (thr == null) 0
            else if (thr.unreadCountForUser > 0) thr.unreadCountForUser
            else if (thr.hasUnreadForUser) 1
            else 0
        }
    }
    val activeAdminSupportThread = remember(uiState.activeAdminSupportThreadId, uiState.supportThreads) {
        uiState.activeAdminSupportThreadId?.let { id -> uiState.supportThreads.find { it.userId == id } }
    }

    val visibleNews = remember(uiState.newsItems, lang, isAdmin) {
        uiState.newsItems.filter { isAdmin || it.language == "ALL" || it.language == lang.name }
    }
    val latestNews = visibleNews.firstOrNull()
    val unreadNewsCount = remember(visibleNews, uiState.lastSeenNewsMillis) {
        visibleNews.count { it.createdAtMillis > uiState.lastSeenNewsMillis }
    }
    val hasUnreadNews = unreadNewsCount > 0

    val chatBadgeTotal = if (isAdmin) {
        unreadNewsCount + pendingTopUpCount + adminUnreadSupportCount
    } else {
        unreadNewsCount + userUnreadSupportCount
    }

    val safePadding = WindowInsets.safeDrawing.asPaddingValues()
    val isFullScreenOverlay = openPagedPdf != null ||
        openPdf != null ||
        openChapter != null ||
        uiState.isTimerOpen ||
        uiState.isSupportChatOpen ||
        uiState.isNewsScreenOpen ||
        uiState.purchasedFilter != null ||
        (uiState.isAdminStudioOpen && isAdmin)

    // Instagram-style back navigation: from any non-Home tab root, jump straight to Home
    BackHandler(enabled = !isFullScreenOverlay) {
        if (uiState.activeTab != AppTab.HOME) {
            tabBackStack.clear()
            viewModel.selectTab(AppTab.HOME)
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMillis <= 2000L) {
                (context as? Activity)?.finish()
            } else {
                lastBackPressMillis = now
                Toast.makeText(context, v2.exitDoubleTapToast, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            openPagedPdf != null -> {
                key(openPagedPdf.id) {
                    val unlocked = isAdmin || openPagedPdf.priceKgs == 0 ||
                        purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.PDF, openPagedPdf.id))
                    PagedBookReaderScreen(
                        book = openPagedPdf,
                        pages = uiState.activePagedPdfPages,
                        isUnlocked = unlocked,
                        onUnlockClick = { viewModel.openPaywallForPdf(openPagedPdf) },
                        onBack = { viewModel.closePagedPdfReader() },
                        onDownloadLegacyPdf = if (openPagedPdf.secureUrl.isNotBlank()) {
                            { viewModel.openLegacyPdfFallback(openPagedPdf) }
                        } else null,
                        balanceKgs = uiState.wallet.balanceKgs,
                        isPurchasing = uiState.isPurchasing,
                        onBuyNowClick = { viewModel.purchaseSharedPdfDirectly(openPagedPdf) },
                        onTopUpClick = {
                            viewModel.closePagedPdfReader()
                            viewModel.openSupportChat()
                        }
                    )
                }
            }

            openPdf != null -> {
                key(openPdf.id) {
                    val linkedShared = remember(openPdf.id, uiState.sharedPdfs) {
                        if (openPdf.id.startsWith("cloud_")) {
                            val sharedId = openPdf.id.removePrefix("cloud_")
                            uiState.sharedPdfs.find { it.id == sharedId }
                        } else null
                    }
                    val unlocked = linkedShared == null || isAdmin || linkedShared.priceKgs == 0 ||
                        purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.PDF, linkedShared.id))
                    PdfReaderScreen(
                        pdf = openPdf,
                        readerTheme = uiState.prefs.readerTheme,
                        renderPage = { pageIdx, widthPx -> viewModel.renderPdfPage(openPdf, pageIdx, widthPx) },
                        onPageChanged = { pageIdx -> viewModel.updatePdfPage(openPdf.id, pageIdx) },
                        onToggleBookmark = { pageIdx -> viewModel.togglePdfBookmark(openPdf, pageIdx) },
                        onBack = { viewModel.closePdfReader() },
                        priceKgs = linkedShared?.priceKgs ?: 0,
                        isUnlocked = unlocked,
                        freePreviewPages = 5,
                        balanceKgs = uiState.wallet.balanceKgs,
                        isPurchasing = uiState.isPurchasing,
                        onBuyNowClick = linkedShared?.let { sPdf -> { viewModel.purchaseSharedPdfDirectly(sPdf) } },
                        onTopUpClick = {
                            viewModel.closePdfReader()
                            viewModel.openSupportChat()
                        }
                    )
                }
            }

            openChapter != null -> {
                key(openChapter.id) {
                    BookReaderScreen(
                        chapter = openChapter,
                        allChapters = localizedChapters,
                        prefs = uiState.prefs,
                        isBookmarked = uiState.bookmarkedChapterIds.contains(openChapter.id),
                        initialBlockIndex = uiState.readingProgress[openChapter.id]?.lastBlockIndex ?: 0,
                        onBack = { viewModel.closeReader() },
                        onOpenChapter = { viewModel.openChapter(it) },
                        onToggleBookmark = { viewModel.toggleBookmark(openChapter.id) },
                        onSaveProgress = { lastIdx, total -> viewModel.saveReadingPosition(openChapter.id, lastIdx, total) },
                        onFontSizeChange = { viewModel.setReaderFontSize(it) },
                        onReaderThemeChange = { viewModel.setReaderTheme(it) },
                        onUseSerifChange = { viewModel.setReaderUseSerif(it) },
                        onLineSpacingChange = { viewModel.setReaderLineSpacing(it) }
                    )
                }
            }

            uiState.isTimerOpen -> {
                TimerScreen(
                    timerState = timerState,
                    language = lang,
                    onSelectStep = { viewModel.selectTimerStep(it) },
                    onToggleRunning = { viewModel.toggleTimerRunning() },
                    onReset = { viewModel.resetTimer() },
                    onToggleAutoChain = { viewModel.toggleAutoChain() },
                    onLogCompleted = { viewModel.logCompletedSession() },
                    onClose = {
                        viewModel.closeTimer()
                        ActiveTimerController.dismiss(context)
                    },
                    onMinimize = { viewModel.minimizeTimer() },
                    onEnterPip = onRequestEnterPip
                )
            }

            uiState.isSupportChatOpen -> {
                SupportChatScreen(
                    thread = uiState.userSupportThread,
                    messages = uiState.activeSupportMessages,
                    paymentBanks = uiState.paymentBanks,
                    balanceKgs = uiState.wallet.balanceKgs,
                    hasPendingTopUp = uiState.topUpRequests.any {
                        it.userId == uiState.userId && it.status == com.example.data.TopUpStatus.PENDING
                    },
                    isSubmittingTopUp = uiState.isSubmittingTopUp,
                    incomingSharedPhotoUri = incomingSharedReceiptUri,
                    onConsumeSharedPhotoUri = onConsumeSharedReceiptUri,
                    onSendMessage = { viewModel.sendUserSupportMessage(it) },
                    onSendPhoto = { viewModel.sendUserSupportPhoto(it) },
                    onSendVoice = { b64, dur -> viewModel.sendUserSupportVoice(b64, dur) },
                    onSubmitTopUpReceipt = { bank, amount, uri, note ->
                        viewModel.submitDynamicTopUpRequest(bank, amount, "", uri, note)
                    },
                    onBack = { viewModel.closeSupportChat() }
                )
            }

            uiState.isNewsScreenOpen -> {
                NewsScreen(
                    items = visibleNews,
                    onBack = { viewModel.closeNewsScreen() }
                )
            }

            uiState.purchasedFilter != null -> {
                PurchasedItemsScreen(
                    filter = uiState.purchasedFilter!!,
                    purchases = uiState.purchases,
                    onOpenPurchase = { viewModel.openPurchaseItem(it) },
                    onBack = { viewModel.closePurchasedItems() }
                )
            }

            uiState.isAdminStudioOpen && isAdmin -> {
                AdminStudioScreen(
                    initialSection = uiState.adminStudioInitialSection,
                    initialVideoFormat = adminInitialVideoFormat,
                    returnToCallerOnBack = uiState.adminOpenedFromChatHub,
                    bottomNavPadding = 0.dp,
                    currentAdminEmail = userEmail,
                    isOwner = isOwner,
                    adminRoles = uiState.adminRoles,
                    driveConnections = uiState.driveConnections,
                    driveTypedFolders = uiState.driveTypedFolders,
                    driveAccessToken = uiState.driveAccessToken,
                    onDriveAccessToken = { viewModel.setDriveAccessToken(it) },
                    onDisconnectDrive = { viewModel.disconnectDriveAccount() },
                    onEnsureDriveFolder = { tok, name -> viewModel.ensureDriveFolder(tok, name) },
                    onListDriveFiles = { tok, folderId -> viewModel.listDriveFolderFiles(tok, folderId) },
                    onListAllDriveAppFiles = { tok, tag -> viewModel.listAllDriveAppFiles(tok, tag) },
                    onListDriveSubfolders = { tok, parentId -> viewModel.listDriveSubfolders(tok, parentId) },
                    onCreateDriveSubfolder = { tok, name, parentId -> viewModel.createDriveSubfolder(tok, name, parentId) },
                    onSaveDriveConnection = { folderId, folderName -> viewModel.saveDriveConnection(folderId, folderName) },
                    onSaveTypedDriveFolder = { target, folderId, folderName -> viewModel.saveTypedDriveFolder(target, folderId, folderName) },
                    onGrantAdmin = { email, name -> viewModel.grantCoAdmin(email, name) },
                    onRevokeAdmin = { email -> viewModel.revokeCoAdmin(email) },
                    defaultLanguage = lang,
                    isCloudinaryConfigured = uiState.isCloudinaryConfigured,
                    cloudinarySettings = uiState.cloudinarySettings,
                    isTestingCloudinary = uiState.isTestingCloudinary,
                    uploadProgress = uiState.mediaUploadProgress,
                    uploadStatusText = uiState.mediaUploadStatusText,
                    uploadErrorText = mediaUploadError,
                    onClearUploadError = { viewModel.clearMediaUploadError() },
                    isUploading = uiState.isUploadingMedia,
                    allPdfs = uiState.sharedPdfs,
                    allVideos = uiState.sharedVideos,
                    allAudios = uiState.sharedAudios,
                    allExercises = allExerciseTimers,
                    allCourses = uiState.sharedCourses,
                    allRecipes = uiState.recipes,
                    allArticles = uiState.articles,
                    paymentBanks = uiState.paymentBanks,
                    topUpRequests = uiState.topUpRequests,
                    supportThreads = uiState.supportThreads,
                    activeSupportThread = activeAdminSupportThread,
                    activeSupportMessages = uiState.activeSupportMessages,
                    newsList = uiState.newsItems,
                    userDirectory = uiState.userDirectory,
                    isPublishingNews = uiState.isPublishingNews,
                    onInspectMedia = { viewModel.inspectMediaUri(it) },
                    onSaveCloudinarySettings = { viewModel.saveCloudinarySettings(it) },
                    onTestCloudinary = { viewModel.testCloudinaryConnection(it) },
                    onPublishPdf = { pdfUri, imageUri, title, desc, preview, price, freePages, targetLang, adult ->
                        viewModel.publishAdminPdf(pdfUri, imageUri, title, desc, preview, price, freePages, targetLang, adult)
                    },
                    onPublishDrivePdf = { fileId, imageUri, title, desc, preview, price, freePages, targetLang, adult ->
                        viewModel.publishDrivePdf(fileId, imageUri, title, desc, preview, price, freePages, targetLang, adult)
                    },
                    onPublishVideo = { videoUri, imageUri, title, desc, preview, price, targetLang, adult, videoFormat ->
                        viewModel.publishAdminVideo(videoUri, imageUri, title, desc, preview, price, targetLang, adult, videoFormat)
                    },
                    onPublishDriveVideo = { fileId, imageUri, title, desc, preview, price, targetLang, adult, videoFormat ->
                        viewModel.publishDriveVideo(fileId, imageUri, title, desc, preview, price, targetLang, adult, videoFormat)
                    },
                    onPublishAudio = { audioUri, fileId, imageUri, title, desc, preview, price, targetLang, adult ->
                        viewModel.publishAdminAudio(audioUri, fileId, imageUri, title, desc, preview, price, targetLang, adult)
                    },
                    onPublishCourse = { imageUri, title, summary, preview, price, instr, cat, dur, targetLang, adult ->
                        viewModel.publishAdminCourse(imageUri, title, summary, preview, price, instr, cat, dur, targetLang, adult)
                    },
                    onPublishRecipe = { title, summary, ing, instr, prep, price, targetLang, adult, imageUri ->
                        viewModel.publishAdminRecipe(title, summary, ing, instr, prep, price, targetLang, adult, imageUri)
                    },
                    onPublishArticle = { title, sub, body, targetLang, pinned, imageUri, lType, lId, lTitle ->
                        viewModel.publishAdminArticle(title, sub, body, targetLang, pinned, imageUri, lType, lId, lTitle)
                    },
                    onPublishNews = { title, summary, body, category, targetLang, pinned, imageUri ->
                        viewModel.publishAdminNews(title, summary, body, category, targetLang, pinned, imageUri)
                    },
                    onDeletePdf = { viewModel.deleteSharedPdf(it) },
                    onDeleteVideo = { viewModel.deleteSharedVideo(it) },
                    onDeleteAudio = { viewModel.deleteSharedAudio(it) },
                    onDeleteCourse = { viewModel.deleteSharedCourse(it) },
                    onDeleteRecipe = { viewModel.deleteRecipe(it) },
                    onDeleteArticle = { viewModel.deleteArticle(it) },
                    onDeleteNews = { viewModel.deleteAdminNews(it) },
                    onSaveBank = { name, acc, rec, qr -> viewModel.savePaymentBank(name, acc, rec, qr) },
                    onDeleteBank = { viewModel.deletePaymentBank(it) },
                    onApproveTopUp = { req, exactAmt -> viewModel.approveTopUpRequest(req, exactAmt) },
                    onRejectTopUp = { viewModel.rejectTopUpRequest(it) },
                    onSelectSupportThread = { viewModel.selectAdminSupportThread(it) },
                    onSendAdminReply = { thread, text -> viewModel.sendAdminSupportReply(thread, text) },
                    onSendAdminPhoto = { thread, uri -> viewModel.sendAdminSupportPhoto(thread, uri) },
                    onSendAdminVoice = { thread, b64, dur -> viewModel.sendAdminSupportVoice(thread, b64, dur) },
                    onBack = { viewModel.closeAdminStudio() }
                )
            }

            else -> {
                val contentPad = PaddingValues(
                    top = safePadding.calculateTopPadding(),
                    bottom = safePadding.calculateBottomPadding()
                )
                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "mainTabs"
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                userDisplayName = userDisplayName,
                                balanceKgs = uiState.wallet.balanceKgs,
                                articles = visibleArticles,
                                latestNews = latestNews,
                                hasUnreadNews = hasUnreadNews,
                                isAdmin = isAdmin,
                                currentUserId = uiState.userId,
                                articleLikesMap = uiState.articleLikesMap,
                                activeArticleComments = uiState.activeArticleComments,
                                onEnsureArticleLikesLoaded = { viewModel.ensureArticleLikesLoaded(it) },
                                onObserveArticleSocial = { viewModel.observeArticleSocial(it) },
                                onToggleArticleLike = { id, liked -> viewModel.toggleArticleLike(id, liked) },
                                onAddArticleComment = { id, text -> viewModel.addArticleComment(id, text) },
                                onDeleteArticleComment = { id, comment -> viewModel.deleteArticleComment(id, comment) },
                                onAdminAddArticle = {
                                    viewModel.openAdminStudio(
                                        UploadContentType.ARTICLE,
                                        initialSection = 4,
                                        fromChatHub = true
                                    )
                                },
                                onOpenWallet = { viewModel.openWalletSheet() },
                                onOpenNews = { viewModel.openNewsScreen() },
                                onOpenArticleTarget = { t, id -> viewModel.openArticleTarget(t, id) },
                                onArticleOpenChanged = { isHomeArticleOpen = it },
                                exerciseTimers = allExerciseTimers,
                                isPublishingStory = uiState.isUploadingMedia,
                                onPublishStory = { title, caption, imageUri, linkedType, linkedItemId, linkedItemTitle ->
                                    viewModel.publishAdminStory(
                                        title = title,
                                        caption = caption,
                                        imageUri = imageUri,
                                        linkedType = linkedType,
                                        linkedItemId = linkedItemId,
                                        linkedItemTitle = linkedItemTitle
                                    )
                                },
                                onDeleteStory = { story -> viewModel.deleteArticle(story) },
                                listState = homeListState,
                                contentPadding = contentPad
                            )

                            AppTab.LIBRARY -> LibraryHubScreen(
                                selectedSubTab = uiState.librarySubTab,
                                onSelectSubTab = { viewModel.selectLibrarySubTab(it) },
                                isSectionOpen = isLibrarySectionOpen,
                                onSectionOpenChanged = { isLibrarySectionOpen = it },
                                booksListState = libraryBooksListState,
                                videosListState = libraryVideosListState,
                                coursesListState = libraryCoursesListState,
                                recipesListState = libraryRecipesListState,
                                audiosListState = libraryAudiosListState,
                                uiState = uiState,
                                currentUserId = uiState.userId,
                                isAdmin = isAdmin,
                                purchasedIds = purchasedIds,
                                visibleSharedPdfs = visiblePdfs,
                                downloadingSharedPdfId = uiState.downloadingSharedPdfId,
                                onOpenSharedPdf = { viewModel.openSharedPdf(it) },
                                onDeleteSharedPdf = { viewModel.deleteSharedPdf(it) },
                                visibleCourses = visibleCourses,
                                initialSelectedCourse = uiState.pendingTrainingCourse,
                                onClearInitialCourse = { viewModel.clearPendingTrainingCourse() },
                                onLockedCourseClick = { viewModel.openPaywallForCourse(it) },
                                onStartStepTimer = { idx -> viewModel.openTimerAtStep(idx, autoChain = false) },
                                onStartFullSession = { viewModel.openTimerAtStep(0, autoChain = true) },
                                onOpenBreathing = { viewModel.openBreathingTimer() },
                                onToggleDay = { w, d -> viewModel.toggleScheduleDay(w, d) },
                                onAddMeasurement = { l, g, n -> viewModel.addMeasurement(l, g, n) },
                                onDeleteMeasurement = { id -> viewModel.deleteMeasurement(id) },
                                onDeleteCourse = { viewModel.deleteSharedCourse(it) },
                                recipes = visibleRecipes,
                                initialSelectedRecipe = uiState.pendingRecipe,
                                onClearInitialRecipe = { viewModel.clearPendingRecipe() },
                                onLockedRecipeClick = { viewModel.openPaywallForRecipe(it) },
                                onDeleteRecipe = { viewModel.deleteRecipe(it) },
                                longVideos = longVideos,
                                initialSelectedLongVideo = uiState.pendingLongVideo,
                                onClearInitialLongVideo = { viewModel.clearPendingLongVideo() },
                                videoLikesMap = uiState.videoLikesMap,
                                activeComments = uiState.activeVideoComments,
                                ensureVideoCached = { v, onProg -> viewModel.ensureVideoCached(v, onProg) },
                                getStreamUrl = { viewModel.directStreamUrlForVideo(it) },
                                isVideoCached = { viewModel.isVideoCached(it) },
                                onLockedVideoClick = { viewModel.openPaywallForVideo(it) },
                                onDeleteVideo = { viewModel.deleteSharedVideo(it) },
                                onObserveVideoSocial = { viewModel.observeVideoSocial(it) },
                                onToggleVideoLike = { vidId ->
                                    val liked = uiState.videoLikesMap[vidId]?.contains(uiState.userId) == true
                                    viewModel.toggleVideoLike(vidId, liked)
                                },
                                onPostVideoComment = { vidId, text -> viewModel.addVideoComment(vidId, text) },
                                onDeleteVideoComment = { vidId, cm -> viewModel.deleteVideoComment(vidId, cm) },
                                audios = visibleAudios,
                                ensureAudioCached = { a, p -> viewModel.ensureAudioCached(a, p) },
                                onLockedAudioClick = { viewModel.openPaywallForAudio(it) },
                                onDeleteAudio = { viewModel.deleteSharedAudio(it) },
                                exercises = visibleExercises,
                                exerciseLogs = myExerciseLogs,
                                initialSelectedExercise = pendingExerciseTimer,
                                onClearInitialExercise = { viewModel.clearPendingExerciseTimer() },
                                onLockedExerciseClick = { viewModel.openPaywallForExercise(it) },
                                onSaveExercise = { id, t, d, p, m, st, uri, perm, l, ad, cfg ->
                                    viewModel.saveExerciseTimer(id, t, d, p, m, st, uri, perm, l, ad, cfg)
                                },
                                onDeleteExercise = { viewModel.deleteExerciseTimer(it) },
                                onLogExerciseCompleted = { ex, dur, cnt -> viewModel.logExerciseCompletion(ex, dur, cnt) },
                                onDeleteExerciseLog = { viewModel.deleteExerciseLog(it) },
                                activeCourseModules = activeCourseModules,
                                onObserveCourseModules = { viewModel.observeCourseModules(it) },
                                onOpenModuleTarget = { type, id -> viewModel.openArticleTarget(type, id) },
                                onAddCourseModule = { cid, t, d, type, lid, body, uri ->
                                    viewModel.addCourseModule(cid, t, d, type, lid, body, uri)
                                },
                                onReorderCourseModules = { cid, ordered -> viewModel.reorderCourseModules(cid, ordered) },
                                onDeleteCourseModule = { cid, mid -> viewModel.deleteCourseModule(cid, mid) },
                                onAdminAddClick = { subTab ->
                                    when (subTab) {
                                        LibrarySubTab.BOOKS -> viewModel.openAdminStudio(
                                            UploadContentType.PDF,
                                            initialSection = 0,
                                            fromChatHub = true
                                        )
                                        LibrarySubTab.TRAINING -> viewModel.openAdminStudio(
                                            UploadContentType.COURSE,
                                            initialSection = 3,
                                            fromChatHub = true
                                        )
                                        LibrarySubTab.RECIPES -> viewModel.openAdminStudio(
                                            UploadContentType.RECIPE,
                                            initialSection = 2,
                                            fromChatHub = true
                                        )
                                        LibrarySubTab.VIDEOS -> viewModel.openAdminStudio(
                                            UploadContentType.VIDEO,
                                            initialSection = 1,
                                            fromChatHub = true,
                                            initialVideoFormat = VideoFormat.LONG.wireValue
                                        )
                                        LibrarySubTab.AUDIO -> viewModel.openAdminStudio(
                                            UploadContentType.AUDIO,
                                            initialSection = 10,
                                            fromChatHub = true
                                        )
                                        LibrarySubTab.EXERCISES -> Unit
                                    }
                                },
                                onSubViewOpenChanged = { /* handled via hoisted isLibrarySectionOpen */ },
                                contentPadding = contentPad
                            )

                            AppTab.SHORTS -> VideoShortsScreen(
                                videos = shortVideos,
                                currentUserId = uiState.userId,
                                isAdmin = isAdmin,
                                isAdult = isAdult,
                                purchasedIds = purchasedIds,
                                videoLikesMap = uiState.videoLikesMap,
                                activeComments = uiState.activeVideoComments,
                                ensureVideoCached = { v, onProg -> viewModel.ensureVideoCached(v, onProg) },
                                getStreamUrl = { viewModel.directStreamUrlForVideo(it) },
                                isVideoCached = { viewModel.isVideoCached(it) },
                                onLockedVideoClick = { viewModel.openPaywallForVideo(it) },
                                onOpenAdminUpload = {
                                    viewModel.openAdminStudio(
                                        UploadContentType.VIDEO,
                                        initialSection = 1,
                                        fromChatHub = true,
                                        initialVideoFormat = VideoFormat.SHORTS.wireValue
                                    )
                                },
                                onDeleteVideo = { viewModel.deleteSharedVideo(it) },
                                onObserveVideoSocial = { viewModel.observeVideoSocial(it) },
                                onToggleLike = { vidId, liked -> viewModel.toggleVideoLike(vidId, liked) },
                                onAddComment = { vidId, text -> viewModel.addVideoComment(vidId, text) },
                                onDeleteComment = { vidId, cm -> viewModel.deleteVideoComment(vidId, cm) },
                                contentPadding = contentPad
                            )

                            AppTab.CHAT -> ChatHubScreen(
                                isAdmin = isAdmin,
                                latestNews = latestNews,
                                unreadNewsCount = unreadNewsCount,
                                supportThread = uiState.userSupportThread,
                                unreadSupportCount = userUnreadSupportCount,
                                adminPendingReceiptsCount = pendingTopUpCount,
                                adminUnreadSupportCount = adminUnreadSupportCount,
                                adminUsersCount = uiState.userDirectory.size,
                                adminTotalManagedCount = uiState.sharedPdfs.size + uiState.sharedVideos.size + uiState.sharedAudios.size + uiState.sharedCourses.size + uiState.recipes.size + uiState.articles.size,
                                adminNewsCount = uiState.newsItems.size,
                                onOpenNews = { viewModel.openNewsScreen() },
                                onOpenSupport = { viewModel.openSupportChat() },
                                onOpenAdminSection = { sec ->
                                    viewModel.openAdminStudio(
                                        UploadContentType.PDF,
                                        initialSection = sec,
                                        fromChatHub = true
                                    )
                                },
                                contentPadding = contentPad
                            )

                            AppTab.PROFILE -> ProfileScreen(
                                uiState = uiState,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                balanceKgs = uiState.wallet.balanceKgs,
                                pendingTopUpCount = if (isAdmin) pendingTopUpCount else 0,
                                onOpenWallet = { viewModel.openWalletSheet() },
                                onOpenPurchased = { viewModel.openPurchasedItems(it) },
                                onLoadAllLikes = { viewModel.loadAllMyLikes() },
                                onOpenLikedBook = { book -> viewModel.openSharedPdf(book) },
                                onOpenLikedVideo = { vid -> viewModel.openVideoFromProfile(vid) },
                                onUnlikeVideo = { vid -> viewModel.toggleVideoLike(vid.id, true) },
                                onUnlikeArticle = { art -> viewModel.toggleArticleLike(art.id, true) },
                                onSaveProfile = { name, age, gender, country, region, city, address ->
                                    viewModel.updateProfile(name, age, gender, country, region, city, address)
                                },
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onSoundChange = { viewModel.setSoundEnabled(it) },
                                onVibrationChange = { viewModel.setVibrationEnabled(it) },
                                onResetData = { viewModel.resetAllData() },
                                onSignOut = onSignOut,
                                onSwitchAccount = onSwitchAccount,
                                hasAppPassword = hasAppPassword,
                                onSetAppPassword = onSetAppPassword,
                                onClearAppPassword = onClearAppPassword,
                                onDriveAccessToken = { viewModel.setDriveAccessToken(it) },
                                onDisconnectDrive = { viewModel.disconnectDriveAccount() },
                                onEnsureDriveFolder = { tok, name -> viewModel.ensureDriveFolder(tok, name) },
                                onListDriveFiles = { tok, folderId -> viewModel.listDriveFolderFiles(tok, folderId) },
                                onListAllDriveAppFiles = { tok, tag -> viewModel.listAllDriveAppFiles(tok, tag) },
                                onListDriveSubfolders = { tok, parentId -> viewModel.listDriveSubfolders(tok, parentId) },
                                onCreateDriveSubfolder = { tok, name, parentId -> viewModel.createDriveSubfolder(tok, name, parentId) },
                                onSaveDriveConnection = { folderId, folderName -> viewModel.saveDriveConnection(folderId, folderName) },
                                onSaveTypedDriveFolder = { target, folderId, folderName -> viewModel.saveTypedDriveFolder(target, folderId, folderName) },
                                onSettingsOpenChanged = { isProfileSettingsOpen = it },
                                contentPadding = contentPad
                            )

                            AppTab.ADMIN -> ChatHubScreen(
                                isAdmin = isAdmin,
                                latestNews = latestNews,
                                unreadNewsCount = unreadNewsCount,
                                supportThread = uiState.userSupportThread,
                                unreadSupportCount = userUnreadSupportCount,
                                adminPendingReceiptsCount = pendingTopUpCount,
                                adminUnreadSupportCount = adminUnreadSupportCount,
                                adminUsersCount = uiState.userDirectory.size,
                                adminTotalManagedCount = uiState.sharedPdfs.size + uiState.sharedVideos.size + uiState.sharedAudios.size + uiState.sharedCourses.size + uiState.recipes.size + uiState.articles.size,
                                adminNewsCount = uiState.newsItems.size,
                                onOpenNews = { viewModel.openNewsScreen() },
                                onOpenSupport = { viewModel.openSupportChat() },
                                onOpenAdminSection = { sec ->
                                    viewModel.openAdminStudio(
                                        UploadContentType.PDF,
                                        initialSection = sec,
                                        fromChatHub = true
                                    )
                                },
                                contentPadding = contentPad
                            )
                        }
                    }

                    val hideBottomNav = (uiState.activeTab == AppTab.HOME && isHomeArticleOpen) ||
                        (uiState.activeTab == AppTab.LIBRARY && isLibrarySectionOpen) ||
                        (uiState.activeTab == AppTab.PROFILE && isProfileSettingsOpen)

                    if (!hideBottomNav) {
                        FloatingNavBar(
                            activeTab = if (uiState.activeTab == AppTab.ADMIN) AppTab.CHAT else uiState.activeTab,
                            isAdmin = false,
                            chatBadgeCount = chatBadgeTotal,
                            onSelectTab = navigateToTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Persistent compact bottom Mini-Timer Bar inside the app
                    if (floatingTimer.isActive && !uiState.isTimerOpen && !isFullScreenOverlay) {
                        MiniTimerBar(
                            snapshot = floatingTimer,
                            onOpenFull = {
                                if (!floatingTimer.isCustomInterval) {
                                    viewModel.reopenTimer()
                                } else {
                                    viewModel.selectTab(AppTab.LIBRARY)
                                }
                            },
                            onToggleRunning = {
                                ActiveTimerController.handleAction(context, ActiveTimerController.ACTION_TOGGLE)
                            },
                            onRestart = {
                                ActiveTimerController.handleAction(context, ActiveTimerController.ACTION_RESTART)
                            },
                            onNext = {
                                ActiveTimerController.handleAction(context, ActiveTimerController.ACTION_NEXT)
                            },
                            onEnterPip = onRequestEnterPip,
                            onToggleSound = {
                                ActiveTimerController.handleAction(context, ActiveTimerController.ACTION_TOGGLE_SOUND)
                            },
                            onClose = {
                                if (!floatingTimer.isCustomInterval) viewModel.closeTimer()
                                ActiveTimerController.dismiss(context)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = if (hideBottomNav) 12.dp else 82.dp)
                        )
                    }
                }
            }
        }

        val hideSnackNavOffset = isFullScreenOverlay ||
            (uiState.activeTab == AppTab.HOME && isHomeArticleOpen) ||
            (uiState.activeTab == AppTab.LIBRARY && isLibrarySectionOpen) ||
            (uiState.activeTab == AppTab.PROFILE && isProfileSettingsOpen)

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (hideSnackNavOffset) 14.dp else 86.dp)
        )

        uiState.activeGuideModal?.let { topicId ->
            val guideItem = LocalizedContent.guideItems(lang).find { it.id == topicId }
            if (guideItem != null) {
                GuideDetailSheet(
                    item = guideItem,
                    onDismiss = { viewModel.closeGuide() }
                )
            }
        }

        if (uiState.isWalletSheetOpen) {
            WalletTopUpSheet(
                balanceKgs = uiState.wallet.balanceKgs,
                paymentBanks = uiState.paymentBanks,
                paymentSettings = uiState.paymentSettings,
                myRequests = uiState.topUpRequests.filter { it.userId == uiState.userId },
                isSubmitting = uiState.isSubmittingTopUp,
                onSubmitDynamicRequest = { bankItem, amount, phone, receiptUri, note ->
                    viewModel.submitDynamicTopUpRequest(bankItem, amount, phone, receiptUri, note)
                },
                onOpenSupport = {
                    viewModel.closeWalletSheet()
                    viewModel.openSupportChat()
                },
                onDismiss = { viewModel.closeWalletSheet() }
            )
        }

        uiState.paywallTarget?.let { target ->
            PurchasePaywallSheet(
                target = target,
                balanceKgs = uiState.wallet.balanceKgs,
                isPurchasing = uiState.isPurchasing,
                onBuy = { viewModel.confirmPurchase() },
                onOpenTopUp = { viewModel.openTopUpFromPaywall() },
                onDismiss = { viewModel.closePaywall() }
            )
        }
    }
}
