package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ArticleItem
import com.example.data.ExerciseTimerItem
import com.example.data.RecipeItem
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.V2Strings
import kotlinx.coroutines.delay

data class HomeStoryEntry(
    val id: String,
    val title: String,
    val caption: String = "",
    val authorName: String = "Chempion Men",
    val imageUrl: String = "",
    val thumbBase64: String = "",
    val linkedType: String = "",
    val linkedItemId: String = "",
    val linkedItemTitle: String = "",
    val icon: ImageVector = Icons.Outlined.Campaign,
    val isAccent: Boolean = false,
    val hasBadgeDot: Boolean = false,
    val isPermanentStory: Boolean = false,
    val sourceArticle: ArticleItem? = null,
    val isNewsEntry: Boolean = false
)

/**
 * Beautiful rounded-rectangle Stories strip (intentionally distinct from Instagram circles).
 * Permanent stories created by Admins remain here until manually deleted.
 */
@Composable
fun HomeRectStoriesStrip(
    stories: List<HomeStoryEntry>,
    isAdmin: Boolean,
    onAddStory: () -> Unit,
    onOpenStoryAt: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAdmin && stories.isEmpty()) return
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isAdmin) {
            item(key = "home_story_add_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                    ),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .width(104.dp)
                        .height(152.dp)
                        .clickable(onClick = onAddStory)
                        .testTag("home_add_story_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "История кошуу",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "История кошуу",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
        items(stories.size, key = { stories[it].id }) { index ->
            val story = stories[index]
            HomeRectStoryCard(
                story = story,
                onClick = { onOpenStoryAt(index) }
            )
        }
    }
}

@Composable
private fun HomeRectStoryCard(
    story: HomeStoryEntry,
    onClick: () -> Unit
) {
    val decoded by rememberThumbBitmap(story.thumbBase64)
    val frameBrush = if (story.isAccent || story.hasBadgeDot || story.isPermanentStory) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFF59E0B),
                Color(0xFFE11D48),
                MaterialTheme.colorScheme.primary
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
            )
        )
    }

    Box(
        modifier = Modifier
            .width(106.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(frameBrush)
            .padding(2.5.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_story_${story.id}")
    ) {
        when {
            decoded != null && !decoded!!.isRecycled -> {
                Image(
                    bitmap = decoded!!.asImageBitmap(),
                    contentDescription = story.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            story.imageUrl.isNotBlank() -> {
                AsyncImage(
                    model = story.imageUrl,
                    contentDescription = story.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (story.isAccent) {
                                    listOf(Color(0xFF1F4E46), Color(0xFF0D2E28), Color(0xFF071A17))
                                } else {
                                    listOf(Color(0xFF1E3A5F), Color(0xFF10243E))
                                }
                            )
                        )
                ) {
                    Icon(
                        imageVector = story.icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 18.dp)
                            .size(44.dp)
                    )
                }
            }
        }

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.86f)
                        )
                    )
                )
        )

        // Top-left compact badge icon (linked content or News/Pin)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.56f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(7.dp)
        ) {
            Icon(
                imageVector = if (story.linkedType.isNotBlank()) linkedTypeIcon(story.linkedType) else story.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.padding(4.dp).size(14.dp)
            )
        }

        if (story.hasBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
        }

        // Crisp 2-line title inside bottom of card
        Text(
            text = story.title,
            style = MaterialTheme.typography.labelMedium.copy(lineHeight = 14.sp),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}

/**
 * Full-screen Status / Story Viewer with auto-advance progress bars, hold-to-pause,
 * left/right tap navigation, Admin delete action, and interactive Video/Book/Course link pill.
 */
@Composable
fun StoryStatusViewerDialog(
    stories: List<HomeStoryEntry>,
    initialIndex: Int,
    isAdmin: Boolean,
    v2: V2Strings,
    onOpenLinkedTarget: (linkedType: String, linkedItemId: String) -> Unit,
    onOpenNews: () -> Unit,
    onDeleteStory: (ArticleItem) -> Unit,
    onDismiss: () -> Unit
) {
    if (stories.isEmpty()) {
        onDismiss()
        return
    }
    var currentIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, stories.lastIndex)) }
    var progress by remember(currentIndex) { mutableFloatStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ArticleItem?>(null) }

    val active = stories.getOrNull(currentIndex) ?: run {
        onDismiss()
        return
    }
    val decoded by rememberThumbBitmap(active.thumbBase64)

    LaunchedEffect(currentIndex, isPaused, pendingDelete != null, stories.size) {
        if (isPaused || pendingDelete != null) return@LaunchedEffect
        val stepMs = 50L
        val durationMs = 6000L
        while (progress < 1f) {
            delay(stepMs)
            progress = (progress + stepMs.toFloat() / durationMs.toFloat()).coerceAtMost(1f)
        }
        if (currentIndex < stories.lastIndex) {
            currentIndex += 1
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF07110F))
                .pointerInput(currentIndex, stories.size) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            val isLeft = offset.x < size.width * 0.35f
                            if (isLeft) {
                                if (currentIndex > 0) currentIndex -= 1 else progress = 0f
                            } else {
                                if (currentIndex < stories.lastIndex) currentIndex += 1 else onDismiss()
                            }
                        }
                    )
                }
        ) {
            // Story visual background
            when {
                decoded != null && !decoded!!.isRecycled -> {
                    Image(
                        bitmap = decoded!!.asImageBitmap(),
                        contentDescription = active.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 72.dp, bottom = 140.dp)
                    )
                }
                active.imageUrl.isNotBlank() -> {
                    AsyncImage(
                        model = active.imageUrl,
                        contentDescription = active.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 72.dp, bottom = 140.dp)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF103730), Color(0xFF091B18), Color(0xFF040C0A))
                                )
                            )
                    )
                }
            }

            // Soft top & bottom gradient scrims
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))
                        )
                    )
            )

            // Segmented status progress bars + header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stories.indices.forEach { i ->
                        val frac = when {
                            i < currentIndex -> 1f
                            i == currentIndex -> progress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac)
                                    .background(Color.White)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF59E0B),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = active.authorName.take(2).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1405)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = active.authorName.ifBlank { "Chempion Men" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (active.isPermanentStory) "История • Туруктуу" else if (active.isNewsEntry) "Жаңылык" else "История",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    if (isAdmin && active.isPermanentStory && active.sourceArticle != null) {
                        IconButton(
                            onClick = { pendingDelete = active.sourceArticle },
                            modifier = Modifier.size(48.dp).testTag("story_viewer_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Өчүрүү",
                                tint = Color(0xFFFCA5A5)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("story_viewer_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Жабуу",
                            tint = Color.White
                        )
                    }
                }
            }

            // Bottom text & interactive link button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = active.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (active.caption.isNotBlank() && active.caption.trim() != active.title.trim()) {
                    Text(
                        text = active.caption,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (active.linkedType.isNotBlank() && active.linkedItemId.isNotBlank()) {
                    Button(
                        onClick = {
                            val type = active.linkedType
                            val id = active.linkedItemId
                            onDismiss()
                            onOpenLinkedTarget(type, id)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF1A1405)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("story_viewer_link_btn")
                    ) {
                        Icon(
                            imageVector = linkedTypeIcon(active.linkedType),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = active.linkedItemTitle.takeIf { it.isNotBlank() }
                                ?.let { "${linkedActionLabel(active.linkedType, v2)}: $it" }
                                ?: linkedActionLabel(active.linkedType, v2),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (active.isNewsEntry) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenNews()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0A2421)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text(
                            text = "Жаңылыктарды ачуу",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Историяны өчүрүү", fontWeight = FontWeight.Bold) },
            text = { Text("«${target.title}» историясын өчүрөсүзбү?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteStory(target)
                        pendingDelete = null
                        onDismiss()
                    }
                ) {
                    Text("Өчүрүү")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Жок") }
            }
        )
    }
}

private data class StoryLinkOption(
    val type: String,
    val id: String,
    val title: String
)

/**
 * Admin modal dialog to publish a permanent Story right from Home, with photo picker
 * and direct tag/link to any real Video, Book, Course, Recipe, Audio, or Exercise.
 */
@Composable
fun CreateStoryDialog(
    videos: List<SharedVideoItem>,
    books: List<SharedPdfItem>,
    courses: List<SharedCourseItem>,
    recipes: List<RecipeItem>,
    audios: List<SharedAudioItem>,
    exercises: List<ExerciseTimerItem>,
    isPublishing: Boolean,
    onPublish: (
        title: String,
        caption: String,
        imageUri: Uri?,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedType by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf<StoryLinkOption?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) imageUri = uri }

    val linkOptions = remember(selectedType, videos, books, courses, recipes, audios, exercises) {
        when (selectedType) {
            "VIDEO" -> videos.map { StoryLinkOption("VIDEO", it.id, it.title) }
            "PDF" -> books.map { StoryLinkOption("PDF", it.id, it.title) }
            "COURSE" -> courses.map { StoryLinkOption("COURSE", it.id, it.title) }
            "RECIPE" -> recipes.map { StoryLinkOption("RECIPE", it.id, it.title) }
            "AUDIO" -> audios.map { StoryLinkOption("AUDIO", it.id, it.title) }
            "EXERCISE" -> exercises.map { StoryLinkOption("EXERCISE", it.id, it.title) }
            else -> emptyList()
        }
    }

    val linkTypes = remember {
        listOf(
            "" to "Жок",
            "VIDEO" to "Видео",
            "PDF" to "Китеп",
            "COURSE" to "Курс",
            "RECIPE" to "Рецепт",
            "AUDIO" to "Аудио",
            "EXERCISE" to "Көнүгүү"
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        title = { Text("История кошуу", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Бул история сиз өчүргөнгө чейин башкы бетте турат.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Photo picker preview
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_story_pick_image_btn")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (imageUri != null) "Сүрөт тандалды ✓" else "Сүрөт тандоо")
                }

                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Аталышы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_story_title_input")
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Кыскача текст (милдеттүү эмес)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("create_story_caption_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Видео / Китеп белгилөө",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(linkTypes, key = { it.first }) { (type, label) ->
                        val active = selectedType == type
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedType = type
                                    selectedItem = null
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (selectedType.isNotBlank()) {
                    if (linkOptions.isEmpty()) {
                        Text(
                            text = "Бул бөлүмдө азырынча файл жок.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp)
                        ) {
                            LazyColumn(
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(linkOptions, key = { "${it.type}_${it.id}" }) { opt ->
                                    val chosen = selectedItem?.id == opt.id && selectedItem?.type == opt.type
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedItem = opt }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (chosen) Icons.Outlined.CheckCircle else linkedTypeIcon(opt.type),
                                                contentDescription = null,
                                                tint = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = opt.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val canSave = !isPublishing && (title.isNotBlank() || selectedItem != null)
            Button(
                enabled = canSave,
                onClick = {
                    val chosen = selectedItem
                    onPublish(
                        title.trim().ifBlank { chosen?.title.orEmpty() },
                        caption.trim(),
                        imageUri,
                        chosen?.type.orEmpty(),
                        chosen?.id.orEmpty(),
                        chosen?.title.orEmpty()
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("create_story_publish_btn")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Жарыялоо")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isPublishing, onClick = onDismiss) { Text("Жабуу") }
        }
    )
}

private fun linkedActionLabel(type: String, v2: V2Strings): String = when (type) {
    "PDF" -> v2.articleOpenLinkedBook
    "VIDEO" -> v2.articleOpenLinkedVideo
    "COURSE" -> v2.articleOpenLinkedCourse
    "RECIPE" -> v2.articleOpenLinkedRecipe
    "AUDIO" -> "Аудиону угуу"
    "EXERCISE" -> "Көнүгүүнү ачуу"
    else -> "Ачуу"
}
