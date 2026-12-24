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
import androidx.compose.foundation.lazy.items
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
    activeCourseModules: List<CourseModuleItem> = emptyList(),
    onObserveCourseModules: (String?) -> Unit = {},
    onOpenModuleTarget: (itemType: String, linkedItemId: String) -> Unit = { _, _ -> },
    onAddCourseModule: (String, String, String, String, String, String, Uri?) -> Unit = { _, _, _, _, _, _, _ -> },
    onReorderCourseModules: (String, List<CourseModuleItem>) -> Unit = { _, _ -> },
    onDeleteCourseModule: (String, String) -> Unit = { _, _ -> },
    contentPadding: PaddingValues,
    showHeader: Boolean = true
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val v2 = LocalV2Strings.current
    val w = LocalWalletStrings.current

    var isMainProgramOpen by remember { mutableStateOf(false) }
    var programSubTab by remember { mutableIntStateOf(0) } // 0 = Steps/Timer, 1 = 5-week plan & journal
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

    if (isMainProgramOpen) {
        BackHandler { isMainProgramOpen = false }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 8.dp,
                        end = 16.dp,
                        top = contentPadding.calculateTopPadding() + 8.dp,
                        bottom = 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { isMainProgramOpen = false }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                }
                Text(
                    text = v2.trainingMainCardTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SegmentedButton(
                    selected = programSubTab == 0,
                    onClick = { programSubTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(ex.trainingSegExercises) }
                SegmentedButton(
                    selected = programSubTab == 1,
                    onClick = { programSubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(ex.trainingSegSchedule) }
            }
            if (programSubTab == 0) {
                ExercisesScreen(
                    language = uiState.prefs.language,
                    onStartStepTimer = onStartStepTimer,
                    onStartFullSession = onStartFullSession,
                    onOpenBreathing = onOpenBreathing,
                    contentPadding = PaddingValues(
                        top = 0.dp,
                        bottom = contentPadding.calculateBottomPadding() + 84.dp
                    )
                )
            } else {
                ScheduleScreen(
                    uiState = uiState,
                    onToggleDay = onToggleDay,
                    onStartFullSession = onStartFullSession,
                    onAddMeasurement = onAddMeasurement,
                    onDeleteMeasurement = onDeleteMeasurement,
                    contentPadding = PaddingValues(
                        top = 0.dp,
                        bottom = contentPadding.calculateBottomPadding() + 84.dp
                    )
                )
            }
        }
        return
    }

    LazyColumn(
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

        // #1 Hero Card: "Мүчөнү чоңойтуу көнүгүүсү" (all 5-week plan, timers, breathing & journal inside!)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isMainProgramOpen = true }
                    .testTag("training_main_program_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0E3D36), Color(0xFF176054), Color(0xFF0A2A25))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFD4AF37).copy(alpha = 0.22f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.FitnessCenter,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = v2.trainingMainCardTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = v2.trainingMainCardSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = { isMainProgramOpen = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD4AF37),
                                contentColor = Color(0xFF1A1405)
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(v2.trainingMainCardCta, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Admin-uploaded courses section
        if (visibleCourses.isNotEmpty()) {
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
