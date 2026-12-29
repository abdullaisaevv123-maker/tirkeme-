package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.net.Uri
import com.example.data.CourseModuleItem
import com.example.data.ExerciseTimerItem
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.RecipeItem
import com.example.data.SharedAudioItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import java.io.File
import com.example.data.UploadContentType
import com.example.ui.MainUiState
import com.example.ui.components.PillBadge

/**
 * Clean, beginner-friendly Training Hub:
 * - Prominent #1 card: "Мүчөнү чоңойтуу көнүгүүсү" (opens full 5-week plan, steps, timer, breathing & measurements inside!)
 * - Clean visual list of Admin-uploaded courses below.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingScreen(
    uiState: MainUiState,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    visibleCourses: List<SharedCourseItem>,
    initialSelectedCourse: SharedCourseItem? = null,
    onClearInitialCourse: () -> Unit = {},
    onLockedCourseClick: (SharedCourseItem) -> Unit,
    onStartStepTimer: (Int) -> Unit,
    onStartFullSession: () -> Unit,
    onOpenBreathing: () -> Unit,
    onToggleDay: (weekNumber: Int, dayIndex: Int) -> Unit,
    onAddMeasurement: (lengthCm: Float, girthCm: Float, note: String) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onDeleteCourse: (SharedCourseItem) -> Unit,
    allPdfs: List<SharedPdfItem> = emptyList(),
    allVideos: List<SharedVideoItem> = emptyList(),
    allAudios: List<SharedAudioItem> = emptyList(),
    allRecipes: List<RecipeItem> = emptyList(),
    allExercises: List<ExerciseTimerItem> = emptyList(),
    ensureAudioCached: suspend (SharedAudioItem, (Float) -> Unit) -> Result<File> = { _, _ -> Result.failure(IllegalStateException()) },
    activeCourseModules: List<CourseModuleItem> = emptyList(),
    onObserveCourseModules: (String?) -> Unit = {},
    onOpenModuleTarget: (itemType: String, linkedItemId: String) -> Unit = { _, _ -> },
    onAddCourseModule: (String, String, String, String, String, String, Uri?) -> Unit = { _, _, _, _, _, _, _ -> },
    onReorderCourseModules: (String, List<CourseModuleItem>) -> Unit = { _, _ -> },
    onDeleteCourseModule: (String, String) -> Unit = { _, _ -> },
    contentPadding: PaddingValues,
    showHeader: Boolean = true,
    listState: LazyListState = rememberLazyListState()
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val v2 = LocalV2Strings.current
    val w = LocalWalletStrings.current

    var detailCourse by remember(initialSelectedCourse) { mutableStateOf(initialSelectedCourse) }
    var pendingDelete by remember { mutableStateOf<SharedCourseItem?>(null) }

    androidx.compose.runtime.LaunchedEffect(detailCourse?.id) {
        onObserveCourseModules(detailCourse?.id)
    }

    if (detailCourse != null) {
        val course = detailCourse!!
        TrainingCourseDetailScreen(
            course = course,
            modules = activeCourseModules,
            isAdmin = isAdmin,
            allPdfs = allPdfs,
            allVideos = allVideos,
            allAudios = allAudios,
            allRecipes = allRecipes,
            allExercises = allExercises,
            ensureAudioCached = ensureAudioCached,
            onOpenModuleTarget = onOpenModuleTarget,
            onAddModule = onAddCourseModule,
            onReorderModules = onReorderCourseModules,
            onDeleteModule = onDeleteCourseModule,
            onBack = {
                detailCourse = null
                onObserveCourseModules(null)
                onClearInitialCourse()
            }
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = if (showHeader) contentPadding.calculateTopPadding() + 12.dp else 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showHeader) {
            item {
                Text(
                    text = ex.tabTraining,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        // Admin-uploaded modular courses section
        if (visibleCourses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 72.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(74.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.FitnessCenter,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Text(
                            text = v2.trainingCoursesEmpty,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = v2.trainingCoursesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            items(visibleCourses, key = { it.id }) { course ->
                val unlocked = isAdmin || course.priceKgs == 0 ||
                    purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.COURSE, course.id))
                val bmp by rememberBase64Bitmap(course.imageThumbBase64)
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (unlocked) detailCourse = course
                            else onLockedCourseClick(course)
                        }
                ) {
                    Column {
                        val decoded = bmp
                        if (decoded != null && !decoded.isRecycled) {
                            Image(
                                bitmap = decoded.asImageBitmap(),
                                contentDescription = course.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(165.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillBadge(text = "${course.durationMinutes} мүн")
                                    if (!unlocked) {
                                        PillBadge(
                                            text = "${course.priceKgs} ${w.walletCurrency}",
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = Color.White
                                        )
                                    }
                                }
                                Text(
                                    course.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (course.summary.isNotBlank()) {
                                    Text(
                                        course.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!unlocked) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            } else if (isAdmin) {
                                IconButton(onClick = { pendingDelete = course }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.delete) },
            text = { Text(c.title) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCourse(c)
                    pendingDelete = null
                }) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}
