package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CourseModuleItem
import com.example.data.ExerciseTimerItem
import com.example.data.RecipeItem
import com.example.data.SharedAudioItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.ui.screens.rememberBase64Bitmap

/**
 * Editorial divider line + numbered section title inside a Training Course.
 */
@Composable
fun CourseSectionHeader(
    title: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            thickness = 1.2.dp,
            color = accentColor.copy(alpha = 0.28f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (count > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Subtle admin bar rendered only for admins inside each course block.
 */
@Composable
fun CourseModuleAdminControls(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canMoveUp) {
            IconButton(onClick = onMoveUp) {
                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Жогору", modifier = Modifier.size(18.dp))
            }
        }
        if (canMoveDown) {
            IconButton(onClick = onMoveDown) {
                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Төмөн", modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = "Өчүрүү",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * 1. Article / Photo section rendered directly inline inside the course (magazine style).
 */
@Composable
fun CourseArticleBlock(
    module: CourseModuleItem,
    isAdmin: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onInspectPhoto: (title: String, base64: String, url: String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val bmp by rememberBase64Bitmap(module.imageThumbBase64)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_article_block_${module.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val decoded = bmp
        if (decoded != null && !decoded.isRecycled) {
            val ratio = (decoded.width.toFloat() / decoded.height.coerceAtLeast(1).toFloat()).coerceIn(0.65f, 2.0f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onInspectPhoto(module.title, module.imageThumbBase64, "") }
            ) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = module.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.ZoomIn,
                            contentDescription = "Сүрөттү чоңойтуу",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        if (module.title.isNotBlank()) {
            Text(
                text = module.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (module.description.isNotBlank()) {
            Text(
                text = module.description,
                style = MaterialTheme.typography.titleSmall.copy(lineHeight = 22.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (module.bodyText.isNotBlank()) {
            Text(
                text = module.bodyText,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (isAdmin) {
            CourseModuleAdminControls(canMoveUp, canMoveDown, onMoveUp, onMoveDown, onDelete)
        }
    }
}

/**
 * 2. Video section rendered like a real video player preview card.
 */
@Composable
fun CourseVideoBlock(
    module: CourseModuleItem,
    video: SharedVideoItem?,
    isAdmin: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onPlay: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBase64 = video?.coverThumbBase64.orEmpty().ifBlank { module.imageThumbBase64 }
    val thumbUrl = video?.coverImageUrl.orEmpty()
    val bmp by rememberBase64Bitmap(thumbBase64)
    val durationSec = video?.durationSec ?: 0
    val displayTitle = module.title.ifBlank { video?.title.orEmpty() }
    val displayDesc = module.description.ifBlank { video?.description.orEmpty() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("course_video_block_${module.id}")
    ) {
        Column {
            // True 16:9 video preview frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0B1220)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (thumbUrl.isNotBlank()) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Cinematic scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            )
                        )
                )
                // Glowing Play button
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Видеону ойнотуу",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                // Bottom metadata strip
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = if (video?.isLongVideo == false) "КЫСКА ВИДЕО" else "ВИДЕО САБАК",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (durationSec > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = formatCourseDuration(durationSec),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            // Title + description row
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (displayDesc.isNotBlank()) {
                    Text(
                        text = displayDesc,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAdmin) {
                    CourseModuleAdminControls(canMoveUp, canMoveDown, onMoveUp, onMoveDown, onDelete)
                }
            }
        }
    }
}

/**
 * 3. Audio section rendered as a tactile inline audio player card.
 */
@Composable
fun CourseAudioBlock(
    module: CourseModuleItem,
    audio: SharedAudioItem?,
    isPlaying: Boolean,
    isLoading: Boolean,
    progressFraction: Float,
    loadProgress: Float,
    positionMs: Int,
    durationMs: Int,
    isAdmin: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTogglePlay: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBase64 = audio?.coverThumbBase64.orEmpty().ifBlank { module.imageThumbBase64 }
    val thumbUrl = audio?.coverImageUrl.orEmpty()
    val bmp by rememberBase64Bitmap(thumbBase64)
    val accent = Color(0xFF7C3AED)
    val displayTitle = module.title.ifBlank { audio?.title.orEmpty() }
    val displayDesc = module.description.ifBlank { audio?.description.orEmpty() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (isPlaying) 0.55f else 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTogglePlay)
            .testTag("course_audio_block_${module.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFF9333EA)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val decoded = bmp
                    if (decoded != null && !decoded.isRecycled) {
                        Image(
                            bitmap = decoded.asImageBitmap(),
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (thumbUrl.isNotBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (displayDesc.isNotBlank()) {
                        Text(
                            text = displayDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val metaText = when {
                        isLoading -> "Жүктөлүүдө ${(loadProgress * 100).toInt()}%..."
                        isPlaying || positionMs > 0 -> "${formatCourseDuration(positionMs / 1000)} / ${formatCourseDuration((durationMs / 1000).coerceAtLeast(audio?.durationSec ?: 0))}"
                        (audio?.durationSec ?: 0) > 0 -> formatCourseDuration(audio?.durationSec ?: 0)
                        else -> "Аудио сабак"
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accent,
                    contentColor = Color.White,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onTogglePlay)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Угуу",
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
            if (isLoading || isPlaying || positionMs > 0) {
                LinearProgressIndicator(
                    progress = { if (isLoading) loadProgress.coerceIn(0f, 1f) else progressFraction.coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = accent.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
            }
            if (isAdmin) {
                CourseModuleAdminControls(canMoveUp, canMoveDown, onMoveUp, onMoveDown, onDelete)
            }
        }
    }
}

/**
 * 4. Recipe section rendered like a real recipe card WITH photo, divider lines,
 *    and visible ingredients list ("Колдонула турган нерселер").
 */
@Composable
fun CourseRecipeBlock(
    module: CourseModuleItem,
    recipe: RecipeItem?,
    isAdmin: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onInspectPhoto: (title: String, base64: String, url: String) -> Unit,
    onOpenFullRecipe: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBase64 = recipe?.imageThumbBase64.orEmpty().ifBlank { module.imageThumbBase64 }
    val thumbUrl = recipe?.imageUrl.orEmpty()
    val bmp by rememberBase64Bitmap(thumbBase64)
    val accent = Color(0xFF059669)
    val displayTitle = module.title.ifBlank { recipe?.title.orEmpty() }
    val displaySummary = module.description.ifBlank { recipe?.summary.orEmpty() }
    val ingredientsList = (recipe?.ingredients.orEmpty())
        .lines()
        .map { it.trim().trimStart('-', '•', '*', '—').trim() }
        .filter { it.isNotBlank() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_recipe_block_${module.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Recipe full photo
            val decoded = bmp
            if ((decoded != null && !decoded.isRecycled) || thumbUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clickable { onInspectPhoto(displayTitle, thumbBase64, thumbUrl) }
                ) {
                    if (decoded != null && !decoded.isRecycled) {
                        Image(
                            bitmap = decoded.asImageBitmap(),
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                )
                            )
                    )
                    if ((recipe?.prepMinutes ?: 0) > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${recipe?.prepMinutes} мүн",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.RestaurantMenu, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (displaySummary.isNotBlank()) {
                    Text(
                        text = displaySummary,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Visible Ingredients ("Колдонула турган нерселер") separated by hairline dividers
                if (ingredientsList.isNotEmpty()) {
                    HorizontalDivider(color = accent.copy(alpha = 0.25f))
                    Text(
                        text = "Колдонула турган нерселер",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        ingredientsList.forEachIndexed { idx, ing ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = ing,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < ingredientsList.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }

                // Short preview of preparation steps
                val instr = recipe?.instructions.orEmpty().trim()
                if (instr.isNotBlank()) {
                    HorizontalDivider(color = accent.copy(alpha = 0.25f))
                    Text(
                        text = "Даярдоо ыкмасы",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = instr,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (recipe != null) {
                    OutlinedButton(
                        onClick = onOpenFullRecipe,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Толук рецептти ачуу",
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    }
                }

                if (isAdmin) {
                    CourseModuleAdminControls(canMoveUp, canMoveDown, onMoveUp, onMoveDown, onDelete)
                }
            }
        }
    }
}

/**
 * 5. Exercise section rendered like a structured workout card with steps and Start Timer button.
 */
@Composable
fun CourseExerciseBlock(
    module: CourseModuleItem,
    exercise: ExerciseTimerItem?,
    isAdmin: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onStartTimer: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBase64 = exercise?.coverThumbBase64.orEmpty().ifBlank { module.imageThumbBase64 }
    val bmp by rememberBase64Bitmap(thumbBase64)
    val accent = Color(0xFF2563EB)
    val displayTitle = module.title.ifBlank { exercise?.title.orEmpty() }
    val displayDesc = module.description.ifBlank { exercise?.description.orEmpty() }
    val steps = exercise?.steps.orEmpty()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_exercise_block_${module.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val decoded = bmp
            if (decoded != null && !decoded.isRecycled) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.14f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (exercise != null) {
                            val totalMin = (exercise.totalDurationSec / 60).coerceAtLeast(1)
                            Text(
                                text = "${steps.size} кадам • ~$totalMin мүнөт",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (displayDesc.isNotBlank()) {
                    Text(
                        text = displayDesc,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (steps.isNotEmpty()) {
                    HorizontalDivider(color = accent.copy(alpha = 0.2f))
                    Column {
                        steps.take(6).forEachIndexed { idx, step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${idx + 1}. ${step.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatCourseDuration(step.durationSec),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            if (idx < steps.take(6).lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onStartTimer,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Көнүгүүнү баштоо", fontWeight = FontWeight.Bold)
                }
                if (isAdmin) {
                    CourseModuleAdminControls(canMoveUp, canMoveDown, onMoveUp, onMoveDown, onDelete)
                }
            }
        }
    }
}

/**
 * 6. PDF / Book section rendered with its portrait cover art and read button.
 */
@Composable
fun CoursePdfBlock(
    module: CourseModuleItem,
    pdf: SharedPdfItem?,
    isAdmin: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpenPdf: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val thumbBase64 = pdf?.coverThumbBase64.orEmpty().ifBlank { module.imageThumbBase64 }
    val thumbUrl = pdf?.coverImageUrl.orEmpty()
    val bmp by rememberBase64Bitmap(thumbBase64)
    val accent = Color(0xFFD97706)
    val displayTitle = module.title.ifBlank { pdf?.title.orEmpty() }
    val displayDesc = module.description.ifBlank { pdf?.description.orEmpty() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPdf)
            .testTag("course_pdf_block_${module.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(92.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    val decoded = bmp
                    if (decoded != null && !decoded.isRecycled) {
                        Image(
                            bitmap = decoded.asImageBitmap(),
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (thumbUrl.isNotBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if ((pdf?.pageCount ?: 0) > 0) {
                        Text(
                            text = "${pdf?.pageCount} бет",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (displayDesc.isNotBlank()) {
                        Text(
                            text = displayDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Китепти окуу →",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            if (isAdmin) {
                CourseModuleAdminControls(canMoveUp, canMoveDown, onMoveUp, onMoveDown, onDelete)
            }
        }
    }
}

private fun formatCourseDuration(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%d:%02d".format(m, s)
}
