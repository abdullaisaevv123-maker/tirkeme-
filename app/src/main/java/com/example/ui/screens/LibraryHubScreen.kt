package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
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
    isSectionOpen: Boolean = false,
    onSectionOpenChanged: (Boolean) -> Unit = {},
    booksListState: LazyListState = rememberLazyListState(),
    videosListState: LazyListState = rememberLazyListState(),
    coursesListState: LazyListState = rememberLazyListState(),
    recipesListState: LazyListState = rememberLazyListState(),
    audiosListState: LazyListState = rememberLazyListState(),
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
            onSectionOpenChanged(true)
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
            upNextVideos = longVideos.filter { it.id != video.id },
            isAdmin = isAdmin,
            purchasedIds = purchasedIds,
            currentUserId = currentUserId,
            isLiked = currentUserId.isNotBlank() && likes.contains(currentUserId),
            likeCount = likes.size,
            comments = activeComments,
            ensureVideoCached = ensureVideoCached,
            getStreamUrl = getStreamUrl,
            onObserveVideoSocial = { onObserveVideoSocial(video.id) },
            onToggleLike = { onToggleVideoLike(video.id) },
            onPostComment = { text -> onPostVideoComment(video.id, text) },
            onDeleteComment = { comment -> onDeleteVideoComment(video.id, comment) },
            onSelectVideo = { next ->
                val unlocked = isAdmin || next.priceKgs == 0 ||
                    purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, next.id))
                if (unlocked) playingVideo = next else onLockedVideoClick(next)
            },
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
                onSectionOpenChanged(true)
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
                        imageRes = R.drawable.img_lib_books,
                        onClick = { openTile(LibrarySubTab.BOOKS) },
                        testTag = "lib_subtab_books",
                        modifier = Modifier.weight(1f)
                    )
                    LibraryHubCenterCard(
                        label = v3.libSubTraining,
                        count = visibleCourses.size,
                        icon = Icons.Outlined.FitnessCenter,
                        accentColor = Color(0xFF2563EB),
                        imageRes = R.drawable.img_lib_courses,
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
                        imageRes = R.drawable.img_lib_recipes,
                        onClick = { openTile(LibrarySubTab.RECIPES) },
                        testTag = "lib_subtab_recipes",
                        modifier = Modifier.weight(1f)
                    )
                    LibraryHubCenterCard(
                        label = v3.libSubVideos,
                        count = longVideos.size,
                        icon = Icons.Outlined.VideoLibrary,
                        accentColor = Color(0xFF7C3AED),
                        imageRes = R.drawable.img_lib_videos,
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
                        imageRes = R.drawable.img_lib_audio,
                        onClick = { openTile(LibrarySubTab.AUDIO) },
                        testTag = "lib_subtab_audio",
                        modifier = Modifier.weight(1f)
                    )
                    LibraryHubCenterCard(
                        label = "Көнүгүү",
                        count = exercises.size + 1,
                        icon = Icons.Outlined.Timer,
                        accentColor = Color(0xFFD97706),
                        imageRes = R.drawable.img_lib_exercises,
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
    BackHandler { onSectionOpenChanged(false) }

    val hasNestedDetail = (selectedSubTab == LibrarySubTab.BOOKS) ||
        (selectedSubTab == LibrarySubTab.TRAINING && initialSelectedCourse != null) ||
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
                        onClick = { onSectionOpenChanged(false) },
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
                    showHeader = true,
                    listState = booksListState,
                    currentUserId = currentUserId,
                    onBack = { onSectionOpenChanged(false) },
                    onAdminAddClick = { onAdminAddClick(LibrarySubTab.BOOKS) }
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
                    allVideos = uiState.sharedVideos,
                    allAudios = audios,
                    allRecipes = recipes,
                    allExercises = exercises,
                    ensureAudioCached = ensureAudioCached,
                    activeCourseModules = activeCourseModules,
                    onObserveCourseModules = onObserveCourseModules,
                    onOpenModuleTarget = onOpenModuleTarget,
                    onAddCourseModule = onAddCourseModule,
                    onReorderCourseModules = onReorderCourseModules,
                    onDeleteCourseModule = onDeleteCourseModule,
                    contentPadding = childPadding,
                    showHeader = false,
                    listState = coursesListState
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
                    showHeader = false,
                    listState = recipesListState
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
                    contentPadding = childPadding,
                    listState = videosListState
                )
                LibrarySubTab.AUDIO -> AudioLibraryContent(
                    audios = audios,
                    isAdmin = isAdmin,
                    purchasedIds = purchasedIds,
                    ensureAudioCached = ensureAudioCached,
                    onLockedAudioClick = onLockedAudioClick,
                    onDeleteAudio = onDeleteAudio,
                    contentPadding = childPadding,
                    listState = audiosListState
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
    modifier: Modifier = Modifier,
    imageRes: Int? = null
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
        shadowElevation = 3.dp,
        modifier = modifier
            .aspectRatio(1.05f)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        if (imageRes != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (LocalInspectionMode.current) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = imageRes,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Soft bottom scrim only so artwork stays bright & vivid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )

                PillBadge(
                    text = "$count",
                    containerColor = Color.White.copy(alpha = 0.92f),
                    contentColor = accentColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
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
}

@Composable
private fun LongVideosListContent(
    videos: List<SharedVideoItem>,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    isVideoCached: (String) -> Boolean,
    onOpenVideo: (SharedVideoItem) -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState()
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
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                val unlocked = isAdmin || video.priceKgs == 0 ||
                    purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
                val thumb by rememberBase64Bitmap(video.coverThumbBase64)
                val cached = remember(video.id) { isVideoCached(video.id) }
                val hasCoverUrl = video.coverImageUrl.isNotBlank()
                val context = LocalContext.current
                val watchFraction = remember(video.id) {
                    val prefs = context.getSharedPreferences("chempion_video_prefs", Context.MODE_PRIVATE)
                    val pos = prefs.getLong("pos_${video.id}", 0L)
                    val dur = prefs.getLong("dur_${video.id}", 0L)
                    if (dur > 0L && pos > 3_000L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVideo(video) }
                        .testTag("long_video_card_${video.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Sharp, clear thumbnail with NO dark veil — small sleek play badge in corner
                        Box(
                            modifier = Modifier
                                .width(132.dp)
                                .height(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F172A))
                        ) {
                            val bmp = thumb
                            when {
                                hasCoverUrl -> {
                                    AsyncImage(
                                        model = video.coverImageUrl,
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        filterQuality = FilterQuality.High,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                bmp != null && !bmp.isRecycled -> {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = video.title,
                                        contentScale = ContentScale.Crop,
                                        filterQuality = FilterQuality.High,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF1E293B), Color(0xFF334155))
                                                )
                                            )
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (unlocked) Color.White.copy(alpha = 0.94f) else Color(0xFFD4AF37),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Filled.PlayArrow else Icons.Outlined.Lock,
                                        contentDescription = v3.longVideoWatchBtn,
                                        tint = Color(0xFF111827),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            // Subtle watched-progress bar at the bottom edge of thumbnail
                            if (watchFraction > 0.02f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(watchFraction)
                                            .height(3.5.dp)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }

                        // Metadata & badges
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        containerColor = Color(0xFF16A34A).copy(alpha = 0.16f),
                                        contentColor = Color(0xFF15803D)
                                    )
                                }
                            }
                        }

                        if (isAdmin) {
                            IconButton(
                                onClick = { pendingDelete = video },
                                modifier = Modifier.testTag("long_video_delete_${video.id}")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = s.delete,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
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
    upNextVideos: List<SharedVideoItem> = emptyList(),
    purchasedIds: Set<String> = emptySet(),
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
    onSelectVideo: (SharedVideoItem) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val s = LocalAppStrings.current
    val w = LocalWalletStrings.current
    val videoPrefs = remember(context) { context.getSharedPreferences("chempion_video_prefs", Context.MODE_PRIVATE) }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    var cachedFile by remember(video.id) { mutableStateOf<File?>(null) }
    var directStreamUrl by remember(video.id) { mutableStateOf<String?>(null) }
    var fallbackToCache by remember(video.id) { mutableStateOf(false) }
    var isBuffering by remember(video.id) { mutableStateOf(true) }
    var firstFrameRendered by remember(video.id) { mutableStateOf(false) }
    var progress by remember(video.id) { mutableFloatStateOf(0f) }
    var errorMsg by remember(video.id) { mutableStateOf<String?>(null) }
    var showComments by remember { mutableStateOf(false) }
    var isFullscreen by remember(video.id) { mutableStateOf(false) }

    val savedResumeMs = remember(video.id) { videoPrefs.getLong("pos_${video.id}", 0L) }
    val savedDurationMs = remember(video.id) { videoPrefs.getLong("dur_${video.id}", 0L) }
    var appliedResume by remember(video.id) { mutableStateOf(false) }
    var showResumeHint by remember(video.id) {
        mutableStateOf(savedResumeMs > 5_000L && (savedDurationMs <= 0L || savedResumeMs < (savedDurationMs * 0.94f).toLong()))
    }

    var seekIndicatorText by remember { mutableStateOf<String?>(null) }
    var isSpeedBoostActive by remember { mutableStateOf(false) }
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudFraction by remember { mutableFloatStateOf(0f) }
    var gestureHudIsBrightness by remember { mutableStateOf(false) }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Fullscreen stays vertical when phone is held upright and rotates naturally only when tilted horizontally!
    DisposableEffect(activity, isFullscreen) {
        val win = activity?.window
        val controller = win?.let { WindowCompat.getInsetsController(it, it.decorView) }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (isFullscreen) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val playbackUri: Uri? = remember(cachedFile, directStreamUrl) {
        cachedFile?.takeIf { it.exists() }?.let { Uri.fromFile(it) }
            ?: directStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    val exoPlayer = remember(video.id) {
        VideoPlayerCache.buildExoPlayer(
            context = context,
            repeatOne = false,
            fastStart = true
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

    // Periodically persist playback position for instant auto-resume across sessions
    LaunchedEffect(exoPlayer, video.id, firstFrameRendered) {
        if (!firstFrameRendered) return@LaunchedEffect
        while (true) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0L && pos > 0L) {
                videoPrefs.edit()
                    .putLong("pos_${video.id}", pos)
                    .putLong("dur_${video.id}", dur)
                    .apply()
            }
            delay(3000L)
        }
    }

    // Auto-hide transient seek badge & brightness/volume HUD
    LaunchedEffect(seekIndicatorText) {
        if (seekIndicatorText != null) {
            delay(750L)
            seekIndicatorText = null
        }
    }
    LaunchedEffect(gestureHudLabel) {
        if (gestureHudLabel != null) {
            delay(950L)
            gestureHudLabel = null
        }
    }

    DisposableEffect(exoPlayer, video.id) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY && !appliedResume && savedResumeMs > 5_000L) {
                    appliedResume = true
                    val dur = exoPlayer.duration
                    if (dur <= 0L || savedResumeMs < (dur * 0.94f).toLong()) {
                        exoPlayer.seekTo(savedResumeMs)
                    }
                }
                if (playbackState == Player.STATE_ENDED) {
                    videoPrefs.edit().remove("pos_${video.id}").apply()
                }
            }

            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
                isBuffering = false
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
                val dur = exoPlayer.duration
                val pos = exoPlayer.currentPosition
                if (dur > 0L && pos > 0L) {
                    videoPrefs.edit()
                        .putLong("pos_${video.id}", pos)
                        .putLong("dur_${video.id}", dur)
                        .apply()
                }
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            if (dur > 0L && pos > 0L) {
                videoPrefs.edit()
                    .putLong("pos_${video.id}", pos)
                    .putLong("dur_${video.id}", dur)
                    .apply()
            }
            lifecycleOwner.lifecycle.removeObserver(obs)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val playerContent: @Composable (Modifier) -> Unit = { boxModifier ->
        Box(
            modifier = boxModifier
                .background(Color.Black)
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            when {
                playbackUri != null -> {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.view_player_texture, null) as PlayerView).apply {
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
                    if (!firstFrameRendered && video.coverThumbBase64.isNotBlank()) {
                        val previewBmp = remember(video.id, video.coverThumbBase64) {
                            decodeVideoThumbSafe(video.coverThumbBase64)
                        }
                        if (previewBmp != null && !previewBmp.isRecycled) {
                            Image(
                                bitmap = previewBmp.asImageBitmap(),
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (isBuffering || !firstFrameRendered) {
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

            // Left/Right upper gesture strips: double-tap -10s/+10s, hold for 2x preview, vertical drag brightness/volume
            if (playbackUri != null && firstFrameRendered) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 56.dp, bottom = 66.dp)
                        .align(Alignment.Center)
                ) {
                    // Left flank: double-tap -10s, hold 2x, vertical swipe brightness
                    Box(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxSize()
                            .pointerInput(video.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        val nextPos = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                        exoPlayer.seekTo(nextPos)
                                        seekIndicatorText = "-10с"
                                    },
                                    onLongPress = {
                                        isSpeedBoostActive = true
                                        exoPlayer.setPlaybackSpeed(2f)
                                    },
                                    onPress = {
                                        tryAwaitRelease()
                                        if (isSpeedBoostActive) {
                                            isSpeedBoostActive = false
                                            exoPlayer.setPlaybackSpeed(1f)
                                        }
                                    }
                                )
                            }
                            .pointerInput(video.id, isFullscreen) {
                                if (!isFullscreen || activity == null) return@pointerInput
                                detectVerticalDragGestures { _, dragAmount ->
                                    val lp = activity.window.attributes
                                    val cur = if (lp.screenBrightness in 0f..1f) lp.screenBrightness else 0.5f
                                    val next = (cur - dragAmount / 600f).coerceIn(0.05f, 1f)
                                    lp.screenBrightness = next
                                    activity.window.attributes = lp
                                    gestureHudIsBrightness = true
                                    gestureHudFraction = next
                                    gestureHudLabel = "${(next * 100).roundToInt()}%"
                                }
                            }
                    )
                    Spacer(Modifier.weight(0.36f))
                    // Right flank: double-tap +10s, hold 2x, vertical swipe volume
                    Box(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxSize()
                            .pointerInput(video.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        val dur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                        val nextPos = (exoPlayer.currentPosition + 10_000L).coerceAtMost(dur)
                                        exoPlayer.seekTo(nextPos)
                                        seekIndicatorText = "+10с"
                                    },
                                    onLongPress = {
                                        isSpeedBoostActive = true
                                        exoPlayer.setPlaybackSpeed(2f)
                                    },
                                    onPress = {
                                        tryAwaitRelease()
                                        if (isSpeedBoostActive) {
                                            isSpeedBoostActive = false
                                            exoPlayer.setPlaybackSpeed(1f)
                                        }
                                    }
                                )
                            }
                            .pointerInput(video.id, isFullscreen) {
                                if (!isFullscreen || audioManager == null) return@pointerInput
                                var accum = 0f
                                detectVerticalDragGestures { _, dragAmount ->
                                    accum += -dragAmount
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val stepThreshold = 42f
                                    if (kotlin.math.abs(accum) >= stepThreshold) {
                                        val delta = (accum / stepThreshold).toInt()
                                        accum -= delta * stepThreshold
                                        val nextVol = (curVol + delta).coerceIn(0, maxVol)
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                        gestureHudIsBrightness = false
                                        gestureHudFraction = nextVol.toFloat() / maxVol.toFloat()
                                        gestureHudLabel = "${((nextVol.toFloat() / maxVol.toFloat()) * 100).roundToInt()}%"
                                    }
                                }
                            }
                    )
                }
            }

            // Transient Hold-for-2x Pill
            AnimatedVisibility(
                visible = isSpeedBoostActive,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("2×", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.Outlined.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Transient Double-Tap Seek Pill (-10с / +10с)
            AnimatedVisibility(
                visible = seekIndicatorText != null,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
                modifier = Modifier
                    .align(if (seekIndicatorText?.startsWith("-") == true) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 28.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.68f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (seekIndicatorText?.startsWith("-") == true) Icons.Outlined.FastRewind else Icons.Outlined.FastForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = seekIndicatorText.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Transient Brightness / Volume HUD in Fullscreen
            AnimatedVisibility(
                visible = gestureHudLabel != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (gestureHudIsBrightness) Icons.Outlined.Brightness6 else Icons.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        LinearProgressIndicator(
                            progress = { gestureHudFraction.coerceIn(0f, 1f) },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.width(84.dp).height(4.dp)
                        )
                        Text(
                            text = gestureHudLabel.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Clean Fullscreen toggle button only (no extra Gear button)
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                IconButton(
                    onClick = { isFullscreen = !isFullscreen },
                    modifier = Modifier.testTag("video_fullscreen_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                        contentDescription = if (isFullscreen) "Кичирейтүү" else "Толук экран",
                        tint = Color.White
                    )
                }
            }
        }
    }

    if (isFullscreen) {
        playerContent(Modifier.fillMaxSize())
    } else {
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
                playerContent(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (showResumeHint) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Токтогон жерден улантылды (${formatVideoTimeMs(savedResumeMs)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        showResumeHint = false
                                        exoPlayer.seekTo(0L)
                                        videoPrefs.edit().remove("pos_${video.id}").apply()
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Башынан", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isLiked) Color(0xFFE11D48).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onToggleLike)
                                .testTag("video_like_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Лайк",
                                    tint = if (isLiked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "$likeCount",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLiked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showComments = true }
                                .testTag("video_comments_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Коммент", modifier = Modifier.size(19.dp))
                                Text("${comments.size}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (video.description.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = video.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    if (upNextVideos.isNotEmpty()) {
                        Text(
                            text = "Кийинки видеолор",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            upNextVideos.take(8).forEach { nextVid ->
                                val unlocked = isAdmin || nextVid.priceKgs == 0 ||
                                    purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, nextVid.id))
                                val nextThumb by rememberBase64Bitmap(nextVid.coverThumbBase64)
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectVideo(nextVid) }
                                        .testTag("video_up_next_${nextVid.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(108.dp)
                                                .height(66.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF0F172A))
                                        ) {
                                            when {
                                                nextVid.coverImageUrl.isNotBlank() -> {
                                                    AsyncImage(
                                                        model = nextVid.coverImageUrl,
                                                        contentDescription = nextVid.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                nextThumb != null && !nextThumb!!.isRecycled -> {
                                                    Image(
                                                        bitmap = nextThumb!!.asImageBitmap(),
                                                        contentDescription = nextVid.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (unlocked) Color.White.copy(alpha = 0.92f) else Color(0xFFD4AF37),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(4.dp)
                                                    .size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (unlocked) Icons.Filled.PlayArrow else Icons.Outlined.Lock,
                                                        contentDescription = null,
                                                        tint = Color(0xFF111827),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = nextVid.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!unlocked && nextVid.priceKgs > 0) {
                                                PillBadge(
                                                    text = "${nextVid.priceKgs} ${w.walletCurrency}",
                                                    containerColor = Color(0xFFD4AF37),
                                                    contentColor = Color(0xFF1A1405)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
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

private fun formatVideoTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun decodeVideoThumbSafe(base64Raw: String): Bitmap? {
    if (base64Raw.isBlank()) return null
    return runCatching {
        val clean = base64Raw.substringAfter("base64,", base64Raw)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}
