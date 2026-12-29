package com.example.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.CourseModuleItem
import com.example.data.ExerciseTimerItem
import com.example.data.LocalAppStrings
import com.example.data.RecipeItem
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.ui.components.CourseArticleBlock
import com.example.ui.components.CourseAudioBlock
import com.example.ui.components.CourseExerciseBlock
import com.example.ui.components.CoursePdfBlock
import com.example.ui.components.CourseRecipeBlock
import com.example.ui.components.CourseSectionHeader
import com.example.ui.components.CourseVideoBlock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Editorial Magazine-Style Training Course Detail Screen.
 * Sections flow cleanly top-to-bottom separated by crisp divider lines ("сызык"):
 *   Hero Cover + Intro
 *   1. Макала жана сүрөттөр (full inline photos + readable text)
 *   2. Видеолор (real 16:9 thumbnail player cards)
 *   3. Аудио (real inline interactive audio players)
 *   4. Рецепттер (photo + divider + visible ingredients list + prep preview)
 *   5. Көнүгүүлөр (step timeline + Start Timer button)
 *   6. Китептер / PDF (portrait cover preview + Read button)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingCourseDetailScreen(
    course: SharedCourseItem,
    modules: List<CourseModuleItem>,
    isAdmin: Boolean,
    allPdfs: List<SharedPdfItem>,
    allVideos: List<SharedVideoItem>,
    allAudios: List<SharedAudioItem>,
    allRecipes: List<RecipeItem>,
    allExercises: List<ExerciseTimerItem>,
    ensureAudioCached: suspend (SharedAudioItem, (Float) -> Unit) -> Result<File> = { _, _ -> Result.failure(IllegalStateException()) },
    onOpenModuleTarget: (itemType: String, linkedItemId: String) -> Unit,
    onAddModule: (
        courseId: String,
        title: String,
        description: String,
        itemType: String,
        linkedItemId: String,
        bodyText: String,
        imageUri: Uri?
    ) -> Unit,
    onReorderModules: (courseId: String, ordered: List<CourseModuleItem>) -> Unit,
    onDeleteModule: (courseId: String, moduleId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val coverBmp by rememberBase64Bitmap(course.imageThumbBase64)
    var showAddDialog by remember { mutableStateOf(false) }
    var inspectedPhoto by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    // Inline Audio Player state
    val mediaPlayer = remember { MediaPlayer() }
    var activeAudioId by remember { mutableStateOf<String?>(null) }
    var loadingAudioId by remember { mutableStateOf<String?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var audioPosMs by remember { mutableIntStateOf(0) }
    var audioDurMs by remember { mutableIntStateOf(1) }
    var audioLoadProgress by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    LaunchedEffect(isAudioPlaying, activeAudioId) {
        while (isAudioPlaying && activeAudioId != null) {
            runCatching {
                audioPosMs = mediaPlayer.currentPosition
                audioDurMs = mediaPlayer.duration.coerceAtLeast(1)
            }
            delay(300L)
        }
    }

    val toggleAudioPlay: (SharedAudioItem) -> Unit = { audio ->
        if (activeAudioId == audio.id) {
            runCatching {
                if (mediaPlayer.isPlaying) {
                    mediaPlayer.pause()
                    isAudioPlaying = false
                } else {
                    mediaPlayer.start()
                    isAudioPlaying = true
                }
            }
        } else {
            scope.launch {
                loadingAudioId = audio.id
                audioLoadProgress = 0f
                runCatching { mediaPlayer.reset() }
                isAudioPlaying = false
                val res = ensureAudioCached(audio) { p -> audioLoadProgress = p }
                loadingAudioId = null
                res.onSuccess { file ->
                    runCatching {
                        mediaPlayer.reset()
                        mediaPlayer.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        mediaPlayer.setDataSource(file.absolutePath)
                        mediaPlayer.setOnCompletionListener {
                            isAudioPlaying = false
                            audioPosMs = 0
                        }
                        mediaPlayer.prepare()
                        audioDurMs = mediaPlayer.duration.coerceAtLeast(1)
                        audioPosMs = 0
                        activeAudioId = audio.id
                        mediaPlayer.start()
                        isAudioPlaying = true
                    }
                }.onFailure {
                    // Fallback to Audio library screen if direct inline cache fails
                    onOpenModuleTarget("AUDIO", audio.id)
                }
            }
        }
    }

    // Group modules into clean ordered editorial sections
    val articleModules = remember(modules) { modules.filter { it.itemType.equals("ARTICLE", true) } }
    val videoModules = remember(modules) { modules.filter { it.itemType.equals("VIDEO", true) } }
    val audioModules = remember(modules) { modules.filter { it.itemType.equals("AUDIO", true) } }
    val recipeModules = remember(modules) { modules.filter { it.itemType.equals("RECIPE", true) } }
    val exerciseModules = remember(modules) { modules.filter { it.itemType.equals("EXERCISE", true) } }
    val pdfModules = remember(modules) { modules.filter { it.itemType.equals("PDF", true) } }

    // Helper to reorder a single item inside its own section while keeping full course list consistent
    fun moveWithinSection(section: List<CourseModuleItem>, idx: Int, delta: Int) {
        val targetIdx = idx + delta
        if (targetIdx !in section.indices) return
        val a = section[idx]
        val b = section[targetIdx]
        val full = modules.toMutableList()
        val posA = full.indexOfFirst { it.id == a.id }
        val posB = full.indexOfFirst { it.id == b.id }
        if (posA >= 0 && posB >= 0) {
            full[posA] = b
            full[posB] = a
            onReorderModules(course.id, full)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = course.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("course_detail_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("course_add_module_fab")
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
                                        contentDescription = "Бөлүм кошуу",
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HERO: Uncropped Course Cover Image
            val bmp = coverBmp
            if (bmp != null && !bmp.isRecycled) {
                val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.65f, 2.1f)
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = course.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { inspectedPhoto = Triple(course.title, course.imageThumbBase64, course.imageUrl) }
                )
            } else if (course.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = course.imageUrl,
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { inspectedPhoto = Triple(course.title, "", course.imageUrl) }
                )
            }

            // Title + Metadata line
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (course.durationMinutes > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${course.durationMinutes} мүн",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (modules.isNotEmpty()) {
                        Text(
                            text = "${modules.size} материал",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Compact visual contents summary (clean inline icons, no ugly badges)
            if (modules.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val summaryParts = buildList {
                        if (articleModules.isNotEmpty()) add(Triple(Icons.AutoMirrored.Outlined.Article, "${articleModules.size} макала", Color(0xFF7C3AED)))
                        if (videoModules.isNotEmpty()) add(Triple(Icons.Outlined.VideoLibrary, "${videoModules.size} видео", Color(0xFFDC2626)))
                        if (audioModules.isNotEmpty()) add(Triple(Icons.Outlined.Headphones, "${audioModules.size} аудио", Color(0xFF9333EA)))
                        if (recipeModules.isNotEmpty()) add(Triple(Icons.Outlined.RestaurantMenu, "${recipeModules.size} рецепт", Color(0xFF059669)))
                        if (exerciseModules.isNotEmpty()) add(Triple(Icons.Outlined.FitnessCenter, "${exerciseModules.size} көнүгүү", Color(0xFF2563EB)))
                        if (pdfModules.isNotEmpty()) add(Triple(Icons.Outlined.PictureAsPdf, "${pdfModules.size} китеп", Color(0xFFD97706)))
                    }
                    items(summaryParts) { (icon, lbl, col) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = col, modifier = Modifier.size(16.dp))
                            Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = col)
                        }
                    }
                }
            }

            // Overview Article Text & Instructions with clean left vertical accent line ("сызык")
            if (course.summary.isNotBlank()) {
                Text(
                    text = course.summary,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (course.instructions.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(52.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = course.instructions,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 1. МАКАЛА ЖАНА СҮРӨТТӨР
            if (articleModules.isNotEmpty()) {
                CourseSectionHeader(
                    title = "Макала жана сүрөттөр",
                    count = articleModules.size,
                    icon = Icons.AutoMirrored.Outlined.Article,
                    accentColor = Color(0xFF7C3AED)
                )
                articleModules.forEachIndexed { idx, mod ->
                    CourseArticleBlock(
                        module = mod,
                        isAdmin = isAdmin,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < articleModules.lastIndex,
                        onInspectPhoto = { t, b64, url -> inspectedPhoto = Triple(t, b64, url) },
                        onMoveUp = { moveWithinSection(articleModules, idx, -1) },
                        onMoveDown = { moveWithinSection(articleModules, idx, +1) },
                        onDelete = { onDeleteModule(course.id, mod.id) }
                    )
                    if (idx < articleModules.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }
            }

            // 2. ВИДЕОЛОР
            if (videoModules.isNotEmpty()) {
                CourseSectionHeader(
                    title = "Видеолор",
                    count = videoModules.size,
                    icon = Icons.Outlined.VideoLibrary,
                    accentColor = Color(0xFFDC2626)
                )
                videoModules.forEachIndexed { idx, mod ->
                    val linkedVideo = allVideos.find { it.id == mod.linkedItemId }
                    CourseVideoBlock(
                        module = mod,
                        video = linkedVideo,
                        isAdmin = isAdmin,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < videoModules.lastIndex,
                        onPlay = { onOpenModuleTarget("VIDEO", mod.linkedItemId) },
                        onMoveUp = { moveWithinSection(videoModules, idx, -1) },
                        onMoveDown = { moveWithinSection(videoModules, idx, +1) },
                        onDelete = { onDeleteModule(course.id, mod.id) }
                    )
                }
            }

            // 3. АУДИО
            if (audioModules.isNotEmpty()) {
                CourseSectionHeader(
                    title = "Аудио",
                    count = audioModules.size,
                    icon = Icons.Outlined.Headphones,
                    accentColor = Color(0xFF9333EA)
                )
                audioModules.forEachIndexed { idx, mod ->
                    val linkedAudio = allAudios.find { it.id == mod.linkedItemId }
                    val isThisActive = linkedAudio != null && activeAudioId == linkedAudio.id
                    CourseAudioBlock(
                        module = mod,
                        audio = linkedAudio,
                        isPlaying = isThisActive && isAudioPlaying,
                        isLoading = linkedAudio != null && loadingAudioId == linkedAudio.id,
                        progressFraction = if (isThisActive) (audioPosMs.toFloat() / audioDurMs.coerceAtLeast(1).toFloat()) else 0f,
                        loadProgress = audioLoadProgress,
                        positionMs = if (isThisActive) audioPosMs else 0,
                        durationMs = if (isThisActive) audioDurMs else (linkedAudio?.durationSec ?: 0) * 1000,
                        isAdmin = isAdmin,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < audioModules.lastIndex,
                        onTogglePlay = {
                            if (linkedAudio != null) toggleAudioPlay(linkedAudio)
                            else onOpenModuleTarget("AUDIO", mod.linkedItemId)
                        },
                        onMoveUp = { moveWithinSection(audioModules, idx, -1) },
                        onMoveDown = { moveWithinSection(audioModules, idx, +1) },
                        onDelete = { onDeleteModule(course.id, mod.id) }
                    )
                }
            }

            // 4. РЕЦЕПТТЕР
            if (recipeModules.isNotEmpty()) {
                CourseSectionHeader(
                    title = "Рецепттер",
                    count = recipeModules.size,
                    icon = Icons.Outlined.RestaurantMenu,
                    accentColor = Color(0xFF059669)
                )
                recipeModules.forEachIndexed { idx, mod ->
                    val linkedRecipe = allRecipes.find { it.id == mod.linkedItemId }
                    CourseRecipeBlock(
                        module = mod,
                        recipe = linkedRecipe,
                        isAdmin = isAdmin,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < recipeModules.lastIndex,
                        onInspectPhoto = { t, b64, url -> inspectedPhoto = Triple(t, b64, url) },
                        onOpenFullRecipe = { onOpenModuleTarget("RECIPE", mod.linkedItemId) },
                        onMoveUp = { moveWithinSection(recipeModules, idx, -1) },
                        onMoveDown = { moveWithinSection(recipeModules, idx, +1) },
                        onDelete = { onDeleteModule(course.id, mod.id) }
                    )
                }
            }

            // 5. КӨНҮГҮҮЛӨР
            if (exerciseModules.isNotEmpty()) {
                CourseSectionHeader(
                    title = "Көнүгүүлөр",
                    count = exerciseModules.size,
                    icon = Icons.Outlined.FitnessCenter,
                    accentColor = Color(0xFF2563EB)
                )
                exerciseModules.forEachIndexed { idx, mod ->
                    val linkedEx = allExercises.find { it.id == mod.linkedItemId }
                    CourseExerciseBlock(
                        module = mod,
                        exercise = linkedEx,
                        isAdmin = isAdmin,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < exerciseModules.lastIndex,
                        onStartTimer = { onOpenModuleTarget("EXERCISE", mod.linkedItemId) },
                        onMoveUp = { moveWithinSection(exerciseModules, idx, -1) },
                        onMoveDown = { moveWithinSection(exerciseModules, idx, +1) },
                        onDelete = { onDeleteModule(course.id, mod.id) }
                    )
                }
            }

            // 6. КИТЕПТЕР / PDF
            if (pdfModules.isNotEmpty()) {
                CourseSectionHeader(
                    title = "Китептер",
                    count = pdfModules.size,
                    icon = Icons.Outlined.PictureAsPdf,
                    accentColor = Color(0xFFD97706)
                )
                pdfModules.forEachIndexed { idx, mod ->
                    val linkedPdf = allPdfs.find { it.id == mod.linkedItemId }
                    CoursePdfBlock(
                        module = mod,
                        pdf = linkedPdf,
                        isAdmin = isAdmin,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < pdfModules.lastIndex,
                        onOpenPdf = { onOpenModuleTarget("PDF", mod.linkedItemId) },
                        onMoveUp = { moveWithinSection(pdfModules, idx, -1) },
                        onMoveDown = { moveWithinSection(pdfModules, idx, +1) },
                        onDelete = { onDeleteModule(course.id, mod.id) }
                    )
                }
            }

            // Empty State
            if (modules.isEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isAdmin) {
                                "Бул курска макала + сүрөт, видео, аудио, рецепт же көнүгүү кошуңуз — алар өз-өзүнчө кооз сызыктар менен бөлүнүп көрсөтүлөт."
                            } else {
                                "Курстун материалдары даярдалууда."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isAdmin) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Материал кошуу", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen photo viewer when user taps any article/recipe/cover photo
    inspectedPhoto?.let { (photoTitle, base64, url) ->
        Dialog(
            onDismissRequest = { inspectedPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val photoBmp by rememberBase64Bitmap(base64)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.95f))
                    .clickable { inspectedPhoto = null }
            ) {
                val decoded = photoBmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = photoTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                } else if (url.isNotBlank()) {
                    AsyncImage(
                        model = url,
                        contentDescription = photoTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }
                IconButton(
                    onClick = { inspectedPhoto = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Жабуу", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        AddCourseModuleDialog(
            allPdfs = allPdfs,
            allVideos = allVideos,
            allAudios = allAudios,
            allRecipes = allRecipes,
            allExercises = allExercises,
            onSave = { title, desc, type, linkedId, body, uri ->
                onAddModule(course.id, title, desc, type, linkedId, body, uri)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

private data class PickerCandidate(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbBase64: String,
    val thumbUrl: String
)

@Composable
private fun AddCourseModuleDialog(
    allPdfs: List<SharedPdfItem>,
    allVideos: List<SharedVideoItem>,
    allAudios: List<SharedAudioItem>,
    allRecipes: List<RecipeItem>,
    allExercises: List<ExerciseTimerItem>,
    onSave: (
        title: String,
        description: String,
        itemType: String,
        linkedItemId: String,
        bodyText: String,
        imageUri: Uri?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf("ARTICLE") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var bodyText by remember { mutableStateOf("") }
    var linkedId by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    val candidates: List<PickerCandidate> = when (selectedType) {
        "VIDEO" -> allVideos.map { PickerCandidate(it.id, it.title, if (it.isLongVideo) "Видео" else "Кыска видео", it.coverThumbBase64, it.coverImageUrl) }
        "AUDIO" -> allAudios.map { PickerCandidate(it.id, it.title, "Аудио", it.coverThumbBase64, it.coverImageUrl) }
        "RECIPE" -> allRecipes.map { PickerCandidate(it.id, it.title, "${it.prepMinutes} мүн", it.imageThumbBase64, it.imageUrl) }
        "EXERCISE" -> allExercises.map { PickerCandidate(it.id, it.title, "${it.steps.size} кадам", it.coverThumbBase64, "") }
        "PDF" -> allPdfs.map { PickerCandidate(it.id, it.title, "${it.pageCount} бет", it.coverThumbBase64, it.coverImageUrl) }
        else -> emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Курска материал кошуу", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val types = listOf(
                        "ARTICLE" to "Макала/Сүрөт",
                        "VIDEO" to "Видео",
                        "AUDIO" to "Аудио",
                        "RECIPE" to "Рецепт",
                        "EXERCISE" to "Көнүгүү",
                        "PDF" to "Китеп"
                    )
                    items(types) { (code, lbl) ->
                        FilterChip(
                            selected = selectedType == code,
                            onClick = {
                                selectedType = code
                                linkedId = ""
                            },
                            label = { Text(lbl) }
                        )
                    }
                }

                if (selectedType != "ARTICLE") {
                    if (candidates.isEmpty()) {
                        Text(
                            "Бул бөлүмдө азырынча материал жок. Биринчи ошол бөлүмдөн жүктөп алыңыз.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Тандаңыз:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidates.take(25).forEach { item ->
                                val bmp by rememberBase64Bitmap(item.thumbBase64)
                                val selected = linkedId == item.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            linkedId = item.id
                                            if (title.isBlank()) title = item.title
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val decoded = bmp
                                        if (decoded != null && !decoded.isRecycled) {
                                            Image(
                                                bitmap = decoded.asImageBitmap(),
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        } else if (item.thumbUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = item.thumbUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(140) },
                    label = { Text("Аты") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(1000) },
                    label = { Text("Кыска түшүндүрмө") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (selectedType == "ARTICLE") {
                    OutlinedTextField(
                        value = bodyText,
                        onValueChange = { bodyText = it.take(8000) },
                        label = { Text("Макаланын толук тексти") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageUri != null) "Сүрөт тандалды ✓" else "Сүрөт кошуу")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (selectedType == "ARTICLE" || linkedId.isNotBlank()),
                onClick = {
                    onSave(title.trim(), description.trim(), selectedType, linkedId, bodyText.trim(), imageUri)
                }
            ) {
                Text("Кошуу")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Жабуу") }
        }
    )
}
