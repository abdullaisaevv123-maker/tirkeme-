package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CourseModuleItem
import com.example.data.ExerciseTimerItem
import com.example.data.LocalAppStrings
import com.example.data.RecipeItem
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.ui.components.PillBadge

/**
 * Full-screen modular Training Course screen:
 * - Shows full uncropped cover image, description, and instructions
 * - Shows ordered modules: ARTICLE, PDF, VIDEO, AUDIO, RECIPE, EXERCISE
 * - Admins get a `+` button to add any module type + ↑/↓ arrows to set exact order + delete
 * - Regular users see only clean ordered content with zero admin controls!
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
    val coverBmp by rememberBase64Bitmap(course.imageThumbBase64)
    var showAddDialog by remember { mutableStateOf(false) }
    var readingArticleModule by remember { mutableStateOf<CourseModuleItem?>(null) }

    if (readingArticleModule != null) {
        val mod = readingArticleModule!!
        BackHandler { readingArticleModule = null }
        val modBmp by rememberBase64Bitmap(mod.imageThumbBase64)
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(mod.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { readingArticleModule = null }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                        }
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val bmp = modBmp
                if (bmp != null && !bmp.isRecycled) {
                    val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.2f)
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = mod.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(18.dp))
                    )
                }
                Text(mod.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                if (mod.description.isNotBlank()) {
                    Text(mod.description, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Text(mod.bodyText.ifBlank { mod.description }, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp))
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(course.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.ExtraBold)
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
                            modifier = Modifier.size(48.dp).testTag("course_add_module_fab")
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
                                        contentDescription = "Add module",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Full uncropped course cover image
            val bmp = coverBmp
            if (bmp != null && !bmp.isRecycled) {
                val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.2f)
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = course.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(22.dp))
                )
            }

            Text(
                text = course.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            if (course.summary.isNotBlank()) {
                Text(course.summary, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp))
            }
            if (course.instructions.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = course.instructions,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (modules.isNotEmpty() || isAdmin) {
                Text(
                    text = "Курс программасы (${modules.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (modules.isEmpty() && isAdmin) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Төмөнкү + баскычы аркылуу макала, PDF, видео, аудио, рецепт же көнүгүү кошуңуз.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            modules.forEachIndexed { idx, mod ->
                val (icon, label, tint) = moduleVisuals(mod.itemType)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (mod.itemType == "ARTICLE" && mod.linkedItemId.isBlank()) {
                                readingArticleModule = mod
                            } else {
                                onOpenModuleTarget(mod.itemType, mod.linkedItemId)
                            }
                        }
                        .testTag("course_module_${mod.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tint.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            PillBadge(text = label, containerColor = tint.copy(alpha = 0.14f), contentColor = tint)
                            Text(
                                text = mod.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (mod.description.isNotBlank()) {
                                Text(
                                    text = mod.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (isAdmin) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row {
                                    if (idx > 0) {
                                        IconButton(onClick = {
                                            val next = modules.toMutableList()
                                            val item = next.removeAt(idx)
                                            next.add(idx - 1, item)
                                            onReorderModules(course.id, next)
                                        }) {
                                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < modules.lastIndex) {
                                        IconButton(onClick = {
                                            val next = modules.toMutableList()
                                            val item = next.removeAt(idx)
                                            next.add(idx + 1, item)
                                            onReorderModules(course.id, next)
                                        }) {
                                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteModule(course.id, mod.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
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

private fun moduleVisuals(type: String): Triple<ImageVector, String, Color> = when (type.uppercase()) {
    "PDF" -> Triple(Icons.Outlined.PictureAsPdf, "PDF", Color(0xFFD97706))
    "VIDEO" -> Triple(Icons.Outlined.VideoLibrary, "Видео", Color(0xFFDC2626))
    "AUDIO" -> Triple(Icons.Outlined.Headphones, "Аудио", Color(0xFF9333EA))
    "RECIPE" -> Triple(Icons.Outlined.RestaurantMenu, "Рецепт", Color(0xFF059669))
    "EXERCISE" -> Triple(Icons.Outlined.Timer, "Көнүгүү", Color(0xFF2563EB))
    else -> Triple(Icons.AutoMirrored.Outlined.Article, "Макала", Color(0xFF7C3AED))
}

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

    val candidates: List<Pair<String, String>> = when (selectedType) {
        "PDF" -> allPdfs.map { it.id to it.title }
        "VIDEO" -> allVideos.map { it.id to it.title }
        "AUDIO" -> allAudios.map { it.id to it.title }
        "RECIPE" -> allRecipes.map { it.id to it.title }
        "EXERCISE" -> allExercises.map { it.id to it.title }
        else -> emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Курска бөлүм кошуу", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val types = listOf(
                        "ARTICLE" to "Макала",
                        "PDF" to "PDF",
                        "VIDEO" to "Видео",
                        "AUDIO" to "Аудио",
                        "RECIPE" to "Рецепт",
                        "EXERCISE" to "Көнүгүү"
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
                            "Бул бөлүмдө азырынча даяр материал жок. Биринчи ошол бөлүмдөн кошуп алыңыз.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Тандаңыз:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidates.take(25).forEach { (id, label) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (linkedId == id) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (linkedId == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        linkedId = id
                                        if (title.isBlank()) title = label
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (linkedId == id) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(12.dp)
                                    )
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
                        label = { Text("Толук текст") },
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
                        Text(if (imageUri != null) "Сүрөт тандалды ✓" else "Сүрөт кошуу (кааласа)")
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
