package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.VideoPlayerCache
import com.example.data.CourseModuleItem
import com.example.data.ExerciseLogItem
import com.example.data.ExerciseScheduleMode
import com.example.data.ExerciseTimerItem
import com.example.data.LibrarySubTab
import com.example.data.LocalAppStrings
import com.example.data.LocalV3Strings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.RecipeItem
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.TimerStepSpec
import com.example.data.UploadContentType
import com.example.data.VideoCommentItem
import com.example.ui.MainUiState
import com.example.ui.components.AdminExerciseTimerDialog
import com.example.ui.components.PillBadge
import com.example.ui.components.VideoCommentsSheet
import java.io.File

/**
 * Unified Library Hub (Tab 2 — keeps the Book icon in bottom nav):
 * Contains 4 clean sub-tabs:
 * 1. Китеп (Books grid)
 * 2. Тренинг (5-week plan + courses)
 * 3. Рецепт (Recipes)
 * 4. Видео (Long-format videos uploaded in chunks, with likes & comments)
 */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryHubScreen(
    selectedSubTab: LibrarySubTab,
    onSelectSubTab: (LibrarySubTab) -> Unit,
    uiState: MainUiState,
    currentUserId: String,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    visibleSharedPdfs: List<SharedPdfItem>,
    downloadingSharedPdfId: String?,
    onOpenSharedPdf: (SharedPdfItem) -> Unit,
    onDeleteSharedPdf: (SharedPdfItem) -> Unit,
    visibleCourses: List<SharedCourseItem>,
    initialSelectedCourse: SharedCourseItem?,
    onClearInitialCourse: () -> Unit,
    onLockedCourseClick: (SharedCourseItem) -> Unit,
    onStartStepTimer: (Int) -> Unit,
    onStartFullSession: () -> Unit,
    onOpenBreathing: () -> Unit,
    onToggleDay: (Int, Int) -> Unit,
    onAddMeasurement: (Float, Float, String) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onDeleteCourse: (SharedCourseItem) -> Unit,
    recipes: List<RecipeItem>,
    initialSelectedRecipe: RecipeItem?,
    onClearInitialRecipe: () -> Unit,
    onLockedRecipeClick: (RecipeItem) -> Unit,
    onDeleteRecipe: (RecipeItem) -> Unit,
    longVideos: List<SharedVideoItem>,
    initialSelectedLongVideo: SharedVideoItem?,
    onClearInitialLongVideo: () -> Unit,
    videoLikesMap: Map<String, Set<String>>,
    activeComments: List<VideoCommentItem>,
    ensureVideoCached: suspend (SharedVideoItem, (Float) -> Unit) -> Result<File>,
    getStreamUrl: (SharedVideoItem) -> String? = { null },
    isVideoCached: (String) -> Boolean,
    onLockedVideoClick: (SharedVideoItem) -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    onObserveVideoSocial: (String) -> Unit,
    onToggleVideoLike: (String) -> Unit,
    onPostVideoComment: (String, String) -> Unit,
    onDeleteVideoComment: (String, VideoCommentItem) -> Unit = { _, _ -> },
    audios: List<SharedAudioItem> = emptyList(),
    ensureAudioCached: suspend (SharedAudioItem, (Float) -> Unit) -> Result<File> = { _, _ -> Result.failure(IllegalStateException()) },
    onLockedAudioClick: (SharedAudioItem) -> Unit = {},
    onDeleteAudio: (SharedAudioItem) -> Unit = {},
    exercises: List<ExerciseTimerItem> = emptyList(),
    exerciseLogs: List<ExerciseLogItem> = emptyList(),
    initialSelectedExercise: ExerciseTimerItem? = null,
    onClearInitialExercise: () -> Unit = {},
    onLockedExerciseClick: (ExerciseTimerItem) -> Unit = {},
    onSaveExercise: (String?, String, String, Int, ExerciseScheduleMode, List<TimerStepSpec>, Uri?, Boolean, com.example.data.AppLanguage, Boolean, com.example.data.ExerciseTimerConfig) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteExercise: (ExerciseTimerItem) -> Unit = {},
    onLogExerciseCompleted: (ExerciseTimerItem, Int, Int) -> Unit = { _, _, _ -> },
    onDeleteExerciseLog: (ExerciseLogItem) -> Unit = {},
    activeCourseModules: List<CourseModuleItem> = emptyList(),
    onObserveCourseModules: (String?) -> Unit = {},
    onOpenModuleTarget: (String, String) -> Unit = { _, _ -> },
    onAddCourseModule: (String, String, String, String, String, String, Uri?) -> Unit = { _, _, _, _, _, _, _ -> },
    onReorderCourseModules: (String, List<CourseModuleItem>) -> Unit = { _, _ -> },
    onDeleteCourseModule: (String, String) -> Unit = { _, _ -> },
    onAdminAddClick: (LibrarySubTab) -> Unit = {},
    onSubViewOpenChanged: (Boolean) -> Unit = {},
    contentPadding: PaddingValues
) {
    val v3 = LocalV3Strings.current
    val v4 = LocalV4Strings.current
    var playingVideo by remember(initialSelectedLongVideo) { mutableStateOf(initialSelectedLongVideo) }
    var showExerciseEditor by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<ExerciseTimerItem?>(null) }

    var isSectionOpen by remember {
        mutableStateOf(
            initialSelectedCourse != null ||
                initialSelectedRecipe != null ||
                initialSelectedLongVideo != null ||
                initialSelectedExercise != null
        )
    }

    LaunchedEffect(
        initialSelectedCourse?.id,
        initialSelectedRecipe?.id,
        initialSelectedLongVideo?.id,
        initialSelectedExercise?.id
    ) {
        if (initialSelectedCourse != null ||
            initialSelectedRecipe != null ||
            initialSelectedLongVideo != null ||
            initialSelectedExercise != null
        ) {
            isSectionOpen = true
        }
    }

    // Hide bottom navigation bar completely inside ANY Library section, reader, exercise, recipe, or player!
    val isAnySubViewOpen = isSectionOpen || playingVideo != null
    LaunchedEffect(isAnySubViewOpen) {
        onSubViewOpenChanged(isAnySubViewOpen)
    }
    DisposableEffect(Unit) {
        onDispose { onSubViewOpenChanged(false) }
    }

    val sectionTitle = when (selectedSubTab) {
        LibrarySubTab.BOOKS -> v3.libSubBooks
        LibrarySubTab.TRAINING -> v3.libSubTraining
        LibrarySubTab.RECIPES -> v3.libSubRecipes
        LibrarySubTab.VIDEOS -> v3.libSubVideos
        LibrarySubTab.AUDIO -> v4.libSubAudio
        LibrarySubTab.EXERCISES -> "Көнүгүү"
    }

    if (playingVideo != null) {
        val video = playingVideo!!
        val likes = videoLikesMap[video.id].orEmpty()
        LongVideoPlayerScreen(
            video = video,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            isLiked = currentUserId.isNotBlank() && likes.contains(currentUserId),
            likeCount = likes.size,
            comments = activeComments,
            ensureVideoCached = ensureVideoCached,
            getStreamUrl = getStreamUrl,
            onObserveVideoSocial = { onObserveVideoSocial(video.id) },
            onToggleLike = { onToggleVideoLike(video.id) },
            onPostComment = { text -> onPostVideoComment(video.id, text) },
            onDeleteComment = { comment -> onDeleteVideoComment(video.id, comment) },
            onBack = {
                playingVideo = null
                onClearInitialLongVideo()
            }
        )
        return
    }

    if (!isSectionOpen) {
        // Centered, balanced flagship hub (Китеп, Тренинг, Рецепт, Видео, Аудио, Көнүгүү)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 24.dp,
                    bottom = contentPadding.calculateBottomPadding() + 112.dp
                ),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = v3.tabLibrary,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Керектүү бөлүмдү тандаңыз",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))

            val openTile: (LibrarySubTab) -> Unit = { tab ->
                onSelectSubTab(tab)
                isSectionOpen = true
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    LibraryHubCenterCard(
                        label = v3.libSubBooks,
                        count = visibleSharedPdfs.size,
                        icon = Icons.Outlined.MenuBook,
                        accentColor = Color(0xFF0F766E),
                        onClick = { openTile(LibrarySubTab.BOOKS) },
                        testTag = "lib_subtab_books",
                        modifier = Modifier.weight(1f)
                    )
                    LibraryHubCenterCard(
                        label = v3.libSubTraining,
                        count = visibleCourses.size,
                        icon = Icons.Outlined.FitnessCenter,
                        accentColor = Color(0xFF2563EB),
                        onClick = { openTile(LibrarySubTab.TRAINING) },
                        testTag = "lib_subtab_training",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    LibraryHubCenterCard(
                        label = v3.libSubRecipes,
                        count = recipes.size,
                        icon = Icons.Outlined.RestaurantMenu,
                        accentColor = Color(0xFFEA580C),
                        onClick = { openTile(LibrarySubTab.RECIPES) },
                        testTag = "lib_subtab_recipes",
                        modifier = Modifier.weight(1f)
                    )
                    LibraryHubCenterCard(
                        label = v3.libSubVideos,
                        count = longVideos.size,
                        icon = Icons.Outlined.VideoLibrary,
                        accentColor = Color(0xFF7C3AED),
                        onClick = { openTile(LibrarySubTab.VIDEOS) },
                        testTag = "lib_subtab_videos",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    LibraryHubCenterCard(
                        label = v4.libSubAudio,
                        count = audios.size,
                        icon = Icons.Outlined.Headphones,
                        accentColor = Color(0xFF0284C7),
                        onClick = { openTile(LibrarySubTab.AUDIO) },
                        testTag = "lib_subtab_audio",
                        modifier = Modifier.weight(1f)
                    )
                    LibraryHubCenterCard(
                        label = "Көнүгүү",
                        count = exercises.size + 1,
                        icon = Icons.Outlined.Timer,
                        accentColor = Color(0xFFD97706),
                        onClick = { openTile(LibrarySubTab.EXERCISES) },
                        testTag = "lib_subtab_exercises",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        return
    }

    // Full-screen section view with clean back arrow
    BackHandler { isSectionOpen = false }

    val hasNestedDetail = (selectedSubTab == LibrarySubTab.TRAINING && initialSelectedCourse != null) ||
        (selectedSubTab == LibrarySubTab.RECIPES && initialSelectedRecipe != null) ||
        (selectedSubTab == LibrarySubTab.EXERCISES && initialSelectedExercise != null)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (!hasNestedDetail) {
            TopAppBar(
                title = {
                    Text(
                        text = sectionTitle,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { isSectionOpen = false },
                        modifier = Modifier.testTag("library_section_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Артка"
                        )
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(
                            onClick = {
                                if (selectedSubTab == LibrarySubTab.EXERCISES) {
                                    editingExercise = null
                                    showExerciseEditor = true
                                } else {
                                    onAdminAddClick(selectedSubTab)
                                }
                            },
                            modifier = Modifier.size(48.dp).testTag("library_admin_add_fab")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = sectionTitle,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }

        val childPadding = PaddingValues(
            top = if (hasNestedDetail) contentPadding.calculateTopPadding() else 0.dp,
            bottom = contentPadding.calculateBottomPadding()
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedSubTab) {
                LibrarySubTab.BOOKS -> BookLibraryScreen(
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    visibleSharedPdfs = visibleSharedPdfs,
                    downloadingSharedPdfId = downloadingSharedPdfId,
                    onOpenSharedPdf = onOpenSharedPdf,
                    onDeleteSharedPdf = onDeleteSharedPdf,
                    contentPadding = childPadding,
                    showHeader = false
                )
                LibrarySubTab.TRAINING -> TrainingScreen(
                    uiState = uiState,
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    visibleCourses = visibleCourses,
                    initialSelectedCourse = initialSelectedCourse,
                    onClearInitialCourse = onClearInitialCourse,
                    onLockedCourseClick = onLockedCourseClick,
                    onStartStepTimer = onStartStepTimer,
                    onStartFullSession = onStartFullSession,
                    onOpenBreathing = onOpenBreathing,
                    onToggleDay = onToggleDay,
                    onAddMeasurement = onAddMeasurement,
                    onDeleteMeasurement = onDeleteMeasurement,
                    onDeleteCourse = onDeleteCourse,
                    allPdfs = visibleSharedPdfs,
                    allVideos = longVideos,
                    allAudios = audios,
                    allRecipes = recipes,
                    allExercises = exercises,
                    activeCourseModules = activeCourseModules,
                    onObserveCourseModules = onObserveCourseModules,
                    onOpenModuleTarget = onOpenModuleTarget,
                    onAddCourseModule = onAddCourseModule,
                    onReorderCourseModules = onReorderCourseModules,
                    onDeleteCourseModule = onDeleteCourseModule,
                    contentPadding = childPadding,
                    showHeader = false
                )
                LibrarySubTab.RECIPES -> RecipesScreen(
                    recipes = recipes,
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    initialSelectedRecipe = initialSelectedRecipe,
                    onClearInitialRecipe = onClearInitialRecipe,
                    onLockedRecipeClick = onLockedRecipeClick,
                    onDeleteRecipe = onDeleteRecipe,
                    contentPadding = childPadding,
                    showHeader = false
                )
                LibrarySubTab.VIDEOS -> LongVideosListContent(
                    videos = longVideos,
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    isVideoCached = isVideoCached,
                    onOpenVideo = { video ->
                        val unlocked = isAdmin || video.priceKgs == 0 ||
                            purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
                        if (unlocked) playingVideo = video else onLockedVideoClick(video)
                    },
                    onDeleteVideo = onDeleteVideo,
                    contentPadding = childPadding
                )
                LibrarySubTab.AUDIO -> AudioLibraryContent(
                    audios = audios,
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    ensureAudioCached = ensureAudioCached,
                    onLockedAudioClick = onLockedAudioClick,
                    onDeleteAudio = onDeleteAudio,
                    contentPadding = childPadding
                )
                LibrarySubTab.EXERCISES -> ExerciseTimerHubContent(
                    language = uiState.prefs.language,
                    uiState = uiState,
                    exercises = exercises,
                    logs = exerciseLogs,
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    soundEnabledDefault = uiState.prefs.soundEnabled,
                    vibrationEnabledDefault = uiState.prefs.vibrationEnabled,
                    initialSelectedExercise = initialSelectedExercise,
                    onClearInitialExercise = onClearInitialExercise,
                    onLockedExerciseClick = onLockedExerciseClick,
                    onEditExercise = { item ->
                        editingExercise = item
                        showExerciseEditor = true
                    },
                    onDeleteExercise = onDeleteExercise,
                    onLogCompleted = onLogExerciseCompleted,
                    onDeleteLog = onDeleteExerciseLog,
                    onStartStepTimer = onStartStepTimer,
                    onStartFullSession = onStartFullSession,
                    onOpenBreathing = onOpenBreathing,
                    onToggleDay = onToggleDay,
                    onAddMeasurement = onAddMeasurement,
                    onDeleteMeasurement = onDeleteMeasurement,
                    contentPadding = childPadding
                )
            }
        }
    }

    if (showExerciseEditor) {
        AdminExerciseTimerDialog(
            initialExercise = editingExercise,
            defaultLanguage = uiState.prefs.language,
            onSave = { exId, title, desc, price, mode, steps, imgUri, isPerm, lang, adult, cfg ->
                onSaveExercise(exId, title, desc, price, mode, steps, imgUri, isPerm, lang, adult, cfg)
                showExerciseEditor = false
                editingExercise = null
            },
            onDismiss = {
                showExerciseEditor = false
                editingExercise = null
            }
        )
    }
}

@Composable
private fun LibraryHubCenterCard(
    label: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .aspectRatio(1.05f)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp)
        ) {
            PillBadge(
                text = "$count",
                containerColor = accentColor.copy(alpha = 0.14f),
                contentColor = accentColor,
                modifier = Modifier.align(Alignment.TopEnd)
            )
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = accentColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LongVideosListContent(
    videos: List<SharedVideoItem>,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    isVideoCached: (String) -> Boolean,
    onOpenVideo: (SharedVideoItem) -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val v3 = LocalV3Strings.current
    val w = LocalWalletStrings.current
    var pendingDelete by remember { mutableStateOf<SharedVideoItem?>(null) }

    if (videos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 32.dp, end = 32.dp, bottom = contentPadding.calculateBottomPadding() + 80.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.PlayCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    text = v3.longVideosEmptyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = v3.longVideosEmptySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                val unlocked = isAdmin || video.priceKgs == 0 ||
                    purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
                val thumb by rememberBase64Bitmap(video.coverThumbBase64)
                val cached = remember(video.id) { isVideoCached(video.id) }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVideo(video) }
                        .testTag("long_video_card_${video.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(Color.Black)
                        ) {
                            val bmp = thumb
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = video.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF1F2937), Color(0xFF0F172A))
                                            )
                                        )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (unlocked) Color.White.copy(alpha = 0.92f) else Color(0xFFD4AF37),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (unlocked) Icons.Filled.PlayArrow else Icons.Outlined.Lock,
                                            contentDescription = v3.longVideoWatchBtn,
                                            tint = Color(0xFF111827),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!unlocked && video.priceKgs > 0) {
                                    PillBadge(
                                        text = "${video.priceKgs} ${w.walletCurrency}",
                                        containerColor = Color(0xFFD4AF37),
                                        contentColor = Color(0xFF1A1405)
                                    )
                                } else if (cached) {
                                    PillBadge(
                                        text = "OK",
                                        containerColor = Color(0xFF16A34A).copy(alpha = 0.85f),
                                        contentColor = Color.White
                                    )
                                } else {
                                    Spacer(Modifier.size(1.dp))
                                }

                                if (isAdmin) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.55f)
                                    ) {
                                        IconButton(onClick = { pendingDelete = video }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = s.delete,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (video.description.isNotBlank()) {
                                Text(
                                    text = video.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { video ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.sharedDeleteTitle) },
            text = { Text(s.sharedDeleteBody(video.title)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteVideo(video)
                    pendingDelete = null
                }) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
private fun LongVideoPlayerScreen(
    video: SharedVideoItem,
    currentUserId: String,
    isAdmin: Boolean,
    isLiked: Boolean,
    likeCount: Int,
    comments: List<VideoCommentItem>,
    ensureVideoCached: suspend (SharedVideoItem, (Float) -> Unit) -> Result<File>,
    getStreamUrl: (SharedVideoItem) -> String? = { null },
    onObserveVideoSocial: () -> Unit,
    onToggleLike: () -> Unit,
    onPostComment: (String) -> Unit,
    onDeleteComment: (VideoCommentItem) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val s = LocalAppStrings.current
    var cachedFile by remember(video.id) { mutableStateOf<File?>(null) }
    var directStreamUrl by remember(video.id) { mutableStateOf<String?>(null) }
    var fallbackToCache by remember(video.id) { mutableStateOf(false) }
    var isBuffering by remember(video.id) { mutableStateOf(true) }
    var progress by remember(video.id) { mutableFloatStateOf(0f) }
    var errorMsg by remember(video.id) { mutableStateOf<String?>(null) }
    var showComments by remember { mutableStateOf(false) }

    val playbackUri: Uri? = remember(cachedFile, directStreamUrl) {
        cachedFile?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
            ?: directStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    val exoPlayer = remember(video.id) {
        VideoPlayerCache.buildExoPlayer(
            context = context,
            repeatOne = false,
            fastStart = false
        )
    }

    LaunchedEffect(video.id, fallbackToCache) {
        onObserveVideoSocial()
        errorMsg = null
        if (!fallbackToCache) {
            val streamUrl = getStreamUrl(video)
            if (!streamUrl.isNullOrBlank()) {
                directStreamUrl = streamUrl
                isBuffering = true
                return@LaunchedEffect
            }
        }
        directStreamUrl = null
        isBuffering = true
        val res = ensureVideoCached(video) { p -> progress = p }
        res.onSuccess {
            cachedFile = it
            isBuffering = false
        }.onFailure {
            errorMsg = it.localizedMessage ?: "Video load error"
            isBuffering = false
        }
    }

    LaunchedEffect(exoPlayer, playbackUri) {
        if (playbackUri == null) return@LaunchedEffect
        exoPlayer.setMediaItem(MediaItem.fromUri(playbackUri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer, video.id) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                if (directStreamUrl != null && !fallbackToCache) {
                    directStreamUrl = null
                    fallbackToCache = true
                } else {
                    errorMsg = error.localizedMessage ?: "Video load error"
                    isBuffering = false
                }
            }
        }
        exoPlayer.addListener(listener)
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = video.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("long_video_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                when {
                    playbackUri != null -> {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = true
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    keepScreenOn = true
                                    setShowRewindButton(true)
                                    setShowFastForwardButton(true)
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { view ->
                                if (view.player !== exoPlayer) view.player = exoPlayer
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isBuffering) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                        }
                    }
                    errorMsg != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    errorMsg = null
                                    fallbackToCache = !fallbackToCache
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Кайра аракет")
                            }
                        }
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 36.dp)
                        ) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp)
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleLike,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("$likeCount")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showComments = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("${comments.size}", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (video.description.isNotBlank()) {
                    Text(
                        text = video.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showComments) {
        VideoCommentsSheet(
            comments = comments,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            onSendComment = onPostComment,
            onDeleteComment = onDeleteComment,
            onDismiss = { showComments = false }
        )
    }
}
