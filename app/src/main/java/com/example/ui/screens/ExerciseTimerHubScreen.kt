package com.example.ui.screens

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.scale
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ExerciseLogItem
import com.example.data.ExerciseScheduleHelper
import com.example.data.ExerciseScheduleMode
import com.example.data.ExerciseTimerItem
import com.example.data.ExerciseTimerKind
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.UploadContentType
import com.example.ui.MainUiState
import com.example.ui.components.PillBadge
import kotlinx.coroutines.delay
import java.util.Calendar

private data class ExerciseHubStrings(
    val tabExercises: String,
    val tabHistory: String,
    val startExerciseBtn: String,
    val blockedTitle: String,
    val blockedBody: (Int, String) -> String,
    val blockedTodayDone: (String) -> String,
    val dailyLabel: String,
    val progressiveRestLabel: String,
    val stepsTitle: String,
    val emptyTitle: String,
    val emptySub: String,
    val nextLabel: String,
    val doneTitle: String,
    val doneSub: String,
    val openHistoryBtn: String,
    val historyDayTitle: (String, Int) -> String,
    val historyEmptyDay: String,
    val totalSessions: (Int) -> String,
    val todaySessions: (Int) -> String,
    val monthNames: List<String>,
    val weekDays: List<String>
)

private fun hubStrings(lang: AppLanguage): ExerciseHubStrings = when (lang) {
    AppLanguage.KY -> ExerciseHubStrings(
        tabExercises = "Көнүгүүлөр",
        tabHistory = "История",
        startExerciseBtn = "Көнүгүүнү баштоо",
        blockedTitle = "Бүгүн аткарууга мүмкүн эмес",
        blockedBody = { days, nextDate -> "Эс алуу күнү жүрүүдө. Дагы $days күн эс алып, $nextDate күнү аткарсаңыз болот." },
        blockedTodayDone = { nextDate -> "Бул көнүгүү бүгүн аткарылган. Кийинки уруксат берилген күн: $nextDate." },
        dailyLabel = "Күн сайын",
        progressiveRestLabel = "1+2 / 1+1 график",
        stepsTitle = "Таймер кадамдары",
        emptyTitle = "Азырынча көнүгүү жок",
        emptySub = "Админ + баскычы аркылуу таймер көнүгүүлөрүн кошкондо ушул жерде көрүнөт.",
        nextLabel = "Кийинки",
        doneTitle = "Азаматсыз!",
        doneSub = "Көнүгүү толук аяктады жана Историяга сакталды.",
        openHistoryBtn = "Историяны көрүү",
        historyDayTitle = { date, cnt -> "$date — $cnt көнүгүү аткарылды" },
        historyEmptyDay = "Бул күнү көнүгүү аткарылган эмес.",
        totalSessions = { n -> "Жалпы: $n" },
        todaySessions = { n -> "Бүгүн: $n" },
        monthNames = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"),
        weekDays = listOf("Дш", "Шш", "Шр", "Бш", "Жм", "Иш", "Жш")
    )
    AppLanguage.RU -> ExerciseHubStrings(
        tabExercises = "Упражнения",
        tabHistory = "История",
        startExerciseBtn = "Начать упражнение",
        blockedTitle = "Сегодня выполнять нельзя",
        blockedBody = { days, nextDate -> "День восстановления. Осталось дней отдыха: $days. Следующий доступ: $nextDate." },
        blockedTodayDone = { nextDate -> "Это упражнение уже выполнено сегодня. Следующий доступ: $nextDate." },
        dailyLabel = "Каждый день",
        progressiveRestLabel = "График 1+2 / 1+1",
        stepsTitle = "Этапы таймера",
        emptyTitle = "Упражнений пока нет",
        emptySub = "Когда админ добавит упражнения через +, они появятся здесь.",
        nextLabel = "Далее",
        doneTitle = "Отлично!",
        doneSub = "Упражнение завершено и автоматически сохранено в Историю.",
        openHistoryBtn = "Открыть Историю",
        historyDayTitle = { date, cnt -> "$date — выполнено: $cnt" },
        historyEmptyDay = "В этот день упражнений не было.",
        totalSessions = { n -> "Всего: $n" },
        todaySessions = { n -> "Сегодня: $n" },
        monthNames = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"),
        weekDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    )
    AppLanguage.UZ -> ExerciseHubStrings(
        tabExercises = "Mashqlar",
        tabHistory = "Tarix",
        startExerciseBtn = "Mashqni boshlash",
        blockedTitle = "Bugun bajarib bo‘lmaydi",
        blockedBody = { days, nextDate -> "Dam olish kuni. Yana $days kun dam olib, $nextDate kuni bajarishingiz mumkin." },
        blockedTodayDone = { nextDate -> "Bu mashq bugun bajarilgan. Keyingi ruxsat etilgan kun: $nextDate." },
        dailyLabel = "Har kuni",
        progressiveRestLabel = "1+2 / 1+1 grafik",
        stepsTitle = "Taymer bosqichlari",
        emptyTitle = "Hozircha mashq yo‘q",
        emptySub = "Admin + tugmasi orqali mashqlarni qo‘shganda shu yerda ko‘rinadi.",
        nextLabel = "Keyingi",
        doneTitle = "Barakalla!",
        doneSub = "Mashq yakunlandi va Tarixga saqlandi.",
        openHistoryBtn = "Tarixni ko‘rish",
        historyDayTitle = { date, cnt -> "$date — $cnt ta mashq bajarildi" },
        historyEmptyDay = "Bu kuni mashq bajarilmagan.",
        totalSessions = { n -> "Jami: $n" },
        todaySessions = { n -> "Bugun: $n" },
        monthNames = listOf("Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun", "Iyul", "Avgust", "Sentyabr", "Oktyabr", "Noyabr", "Dekabr"),
        weekDays = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")
    )
}

@Composable
fun ExerciseTimerHubContent(
    language: AppLanguage,
    uiState: MainUiState? = null,
    exercises: List<ExerciseTimerItem>,
    logs: List<ExerciseLogItem>,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    soundEnabledDefault: Boolean,
    vibrationEnabledDefault: Boolean,
    initialSelectedExercise: ExerciseTimerItem? = null,
    onClearInitialExercise: () -> Unit = {},
    onLockedExerciseClick: (ExerciseTimerItem) -> Unit,
    onEditExercise: (ExerciseTimerItem) -> Unit,
    onDeleteExercise: (ExerciseTimerItem) -> Unit,
    onLogCompleted: (ExerciseTimerItem, durationSec: Int, stepsCompleted: Int) -> Unit,
    onDeleteLog: (ExerciseLogItem) -> Unit,
    onStartStepTimer: (Int) -> Unit = {},
    onStartFullSession: () -> Unit = {},
    onOpenBreathing: () -> Unit = {},
    onToggleDay: (Int, Int) -> Unit = { _, _ -> },
    onAddMeasurement: (Float, Float, String) -> Unit = { _, _, _ -> },
    onDeleteMeasurement: (String) -> Unit = {},
    contentPadding: PaddingValues
) {
    val t = hubStrings(language)
    val s = LocalAppStrings.current
    val exStrings = LocalExtendedStrings.current
    val v2 = LocalV2Strings.current
    val w = LocalWalletStrings.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Exercises, 1 = History
    var isMainProgramOpen by remember { mutableStateOf(false) }
    var programSubTab by remember { mutableIntStateOf(0) }
    var detailExercise by remember(initialSelectedExercise) { mutableStateOf(initialSelectedExercise) }
    var runningExercise by remember { mutableStateOf<ExerciseTimerItem?>(null) }
    var pendingDelete by remember { mutableStateOf<ExerciseTimerItem?>(null) }

    if (isMainProgramOpen && uiState != null) {
        BackHandler { isMainProgramOpen = false }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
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
                ) { Text(exStrings.trainingSegExercises) }
                SegmentedButton(
                    selected = programSubTab == 1,
                    onClick = { programSubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(exStrings.trainingSegSchedule) }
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

    if (runningExercise != null) {
        val activeRun = runningExercise!!
        if (activeRun.timerKind == ExerciseTimerKind.BREATHING) {
            GuidedBreathingTimerScreen(
                exercise = activeRun,
                strings = t,
                soundEnabledDefault = soundEnabledDefault,
                vibrationEnabledDefault = vibrationEnabledDefault,
                onCompleted = { totalSec, cyclesCount ->
                    onLogCompleted(activeRun, totalSec, cyclesCount)
                },
                onOpenHistory = {
                    runningExercise = null
                    detailExercise = null
                    onClearInitialExercise()
                    subTab = 1
                },
                onClose = { runningExercise = null }
            )
        } else {
            IntervalExerciseTimerScreen(
                exercise = activeRun,
                strings = t,
                soundEnabledDefault = soundEnabledDefault,
                vibrationEnabledDefault = vibrationEnabledDefault,
                onCompleted = { totalSec, stepsCount ->
                    onLogCompleted(activeRun, totalSec, stepsCount)
                },
                onOpenHistory = {
                    runningExercise = null
                    detailExercise = null
                    onClearInitialExercise()
                    subTab = 1
                },
                onClose = { runningExercise = null }
            )
        }
        return
    }

    if (detailExercise != null) {
        val exItem = detailExercise!!
        val availability = remember(exItem, logs) {
            ExerciseScheduleHelper.checkAvailability(exItem, logs)
        }
        ExerciseTimerDetailScreen(
            exercise = exItem,
            strings = t,
            availability = availability,
            isAdmin = isAdmin,
            onEdit = { onEditExercise(exItem) },
            onStartClick = {
                runningExercise = exItem
            },
            onBack = {
                detailExercise = null
                onClearInitialExercise()
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = { Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("exercises_subtab_list")
            ) {
                Text(t.tabExercises, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = { Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("exercises_subtab_history")
            ) {
                Text(t.tabHistory, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = contentPadding.calculateBottomPadding() + 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Flagship "Мүчөнү чоңойтуу көнүгүүсү" moved here from Training
                if (uiState != null) {
                    item(key = "flagship_main_program") {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isMainProgramOpen = true }
                                .testTag("exercises_main_program_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF0E3D36), Color(0xFF176054), Color(0xFF0A2A25))
                                        )
                                    )
                                    .padding(20.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFD4AF37).copy(alpha = 0.22f),
                                        modifier = Modifier.size(50.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Outlined.FitnessCenter,
                                                contentDescription = null,
                                                tint = Color(0xFFFFD54F),
                                                modifier = Modifier.size(26.dp)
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
                                        shape = RoundedCornerShape(14.dp),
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
                }

                if (exercises.isEmpty()) {
                    item(key = "empty_custom_exercises") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(t.emptyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(t.emptySub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    items(exercises, key = { it.id }) { item ->
                        val unlocked = isAdmin || item.priceKgs == 0 ||
                            purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.EXERCISE, item.id))
                        val availability = remember(item, logs) {
                            ExerciseScheduleHelper.checkAvailability(item, logs)
                        }

                        val kindAccent = when (item.timerKind) {
                            ExerciseTimerKind.STEPS -> MaterialTheme.colorScheme.primary
                            ExerciseTimerKind.SETS -> Color(0xFFEA580C)
                            ExerciseTimerKind.BREATHING -> Color(0xFF0284C7)
                        }
                        val kindLabel = when (item.timerKind) {
                            ExerciseTimerKind.STEPS -> "Көнүгүү"
                            ExerciseTimerKind.SETS -> "Подход"
                            ExerciseTimerKind.BREATHING -> "Дем алуу"
                        }
                        val kindIcon = when (item.timerKind) {
                            ExerciseTimerKind.STEPS -> Icons.Outlined.Timer
                            ExerciseTimerKind.SETS -> Icons.Outlined.Repeat
                            ExerciseTimerKind.BREATHING -> Icons.Outlined.Air
                        }
                        val kindSummary = when (item.timerKind) {
                            ExerciseTimerKind.SETS -> {
                                val cfg = item.config
                                "${cfg.setsCount} подход • ${ExerciseScheduleHelper.formatCompactDuration(cfg.workSec)} / ${ExerciseScheduleHelper.formatCompactDuration(cfg.restSec)}"
                            }
                            ExerciseTimerKind.BREATHING -> {
                                val cfg = item.config
                                val pattern = if (cfg.holdSec > 0) "${cfg.inhaleSec}-${cfg.holdSec}-${cfg.exhaleSec} с" else "${cfg.inhaleSec}-${cfg.exhaleSec} с"
                                "${cfg.breathTotalMin} мүн • $pattern"
                            }
                            ExerciseTimerKind.STEPS -> ""
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (!availability.canStartToday && unlocked) MaterialTheme.colorScheme.outlineVariant
                                else kindAccent.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (unlocked) detailExercise = item
                                    else onLockedExerciseClick(item)
                                }
                                .testTag("exercise_timer_card_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (unlocked) kindAccent.copy(alpha = 0.14f) else Color(0xFFD4AF37).copy(alpha = 0.25f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (unlocked) kindIcon else Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = if (unlocked) kindAccent else Color(0xFF8C6B08),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (kindSummary.isNotBlank()) {
                                        Text(
                                            text = kindSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PillBadge(
                                            text = kindLabel,
                                            containerColor = kindAccent.copy(alpha = 0.13f),
                                            contentColor = kindAccent
                                        )
                                        if (!unlocked && item.priceKgs > 0) {
                                            PillBadge(
                                                text = "${item.priceKgs} ${w.walletCurrency}",
                                                containerColor = Color(0xFFD4AF37),
                                                contentColor = Color(0xFF1A1405)
                                            )
                                        }
                                        if (item.scheduleMode == ExerciseScheduleMode.PROGRESSIVE_REST && !availability.canStartToday && availability.nextAllowedDateKey != null) {
                                            PillBadge(
                                                text = ExerciseScheduleHelper.formatPrettyDate(availability.nextAllowedDateKey),
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                                if (isAdmin) {
                                    IconButton(onClick = { onEditExercise(item) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                    if (!item.isPermanent) {
                                        IconButton(onClick = { pendingDelete = item }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            ExerciseHistoryCalendarView(
                logs = logs,
                strings = t,
                onDeleteLog = onDeleteLog,
                contentPadding = contentPadding
            )
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.delete) },
            text = { Text(item.title) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteExercise(item)
                    pendingDelete = null
                }) { Text(s.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseTimerDetailScreen(
    exercise: ExerciseTimerItem,
    strings: ExerciseHubStrings,
    availability: com.example.data.ExerciseAvailability,
    isAdmin: Boolean,
    onEdit: () -> Unit,
    onStartClick: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val coverBmp by rememberBase64Bitmap(exercise.coverThumbBase64)
    var showBlockedDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = exercise.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exercise_detail_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = null)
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
                .padding(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Prominent TOP-LEFT Start button (as requested: "устунку сол жакта конугууну баштоо деп турушу керек")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (availability.canStartToday) onStartClick()
                        else showBlockedDialog = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (availability.canStartToday) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (availability.canStartToday) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.height(50.dp).testTag("exercise_start_top_left_btn")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.startExerciseBtn, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (!availability.canStartToday && availability.nextAllowedDateKey != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.blockedTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        val pretty = ExerciseScheduleHelper.formatPrettyDate(availability.nextAllowedDateKey)
                        Text(
                            text = if (availability.completedToday) strings.blockedTodayDone(pretty)
                            else strings.blockedBody(availability.remainingRestDays, pretty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Full uncropped image
            val bmp = coverBmp
            if (bmp != null && !bmp.isRecycled) {
                val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.2f)
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = exercise.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            // Modern Workout Stats Trio (Duration • Steps • Schedule)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val modeColor = when (exercise.timerKind) {
                    ExerciseTimerKind.STEPS -> MaterialTheme.colorScheme.primary
                    ExerciseTimerKind.SETS -> Color(0xFFEA580C)
                    ExerciseTimerKind.BREATHING -> Color(0xFF0284C7)
                }
                WorkoutStatTile(
                    label = "Убакыт",
                    value = ExerciseScheduleHelper.formatDurationMmSs(exercise.totalDurationSec),
                    accent = modeColor,
                    modifier = Modifier.weight(1f)
                )
                WorkoutStatTile(
                    label = "Кадам",
                    value = if (exercise.timerKind == ExerciseTimerKind.SETS) "${exercise.config.setsCount}" else "${exercise.steps.size}",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                WorkoutStatTile(
                    label = "График",
                    value = if (exercise.scheduleMode == ExerciseScheduleMode.PROGRESSIVE_REST) "1+2" else "Күн",
                    accent = Color(0xFF0D9488),
                    modifier = Modifier.weight(1f)
                )
            }

            if (exercise.description.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = exercise.description,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Text(
                text = strings.stepsTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            // Connected vertical timeline stepper
            Column(modifier = Modifier.fillMaxWidth()) {
                exercise.steps.forEachIndexed { idx, step ->
                    val isLast = idx == exercise.steps.lastIndex
                    val stepIsRest = step.name.contains("Эс алуу", ignoreCase = true)
                    val dotColor = if (stepIsRest) Color(0xFF0D9488) else MaterialTheme.colorScheme.primary
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(34.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = dotColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.5.dp, dotColor),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = dotColor
                                    )
                                }
                            }
                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(34.dp)
                                        .background(dotColor.copy(alpha = 0.25f))
                                )
                            }
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = if (isLast) 0.dp else 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(step.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (step.note.isNotBlank()) {
                                        Text(step.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = dotColor.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = ExerciseScheduleHelper.formatDurationMmSs(step.durationSec),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = dotColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBlockedDialog) {
        val nextDate = availability.nextAllowedDateKey?.let { ExerciseScheduleHelper.formatPrettyDate(it) }.orEmpty()
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text(strings.blockedTitle, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    if (availability.completedToday) strings.blockedTodayDone(nextDate)
                    else strings.blockedBody(availability.remainingRestDays, nextDate)
                )
            },
            confirmButton = {
                TextButton(onClick = { showBlockedDialog = false }) { Text("OK") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IntervalExerciseTimerScreen(
    exercise: ExerciseTimerItem,
    strings: ExerciseHubStrings,
    soundEnabledDefault: Boolean,
    vibrationEnabledDefault: Boolean,
    onCompleted: (totalSec: Int, stepsCompleted: Int) -> Unit,
    onOpenHistory: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val s = LocalAppStrings.current
    val steps = remember(exercise) {
        exercise.steps.ifEmpty { listOf(com.example.data.TimerStepSpec(exercise.title, 60)) }
    }

    val controllerSnap by com.example.data.ActiveTimerController.state.collectAsStateWithLifecycle()
    val isMineActive = controllerSnap.isActive &&
        controllerSnap.isCustomInterval &&
        controllerSnap.customExerciseId == exercise.id

    LaunchedEffect(exercise.id) {
        if (!isMineActive) {
            com.example.data.ActiveTimerController.startCustomInterval(
                context = context,
                exerciseId = exercise.id,
                title = exercise.title,
                steps = steps,
                startIndex = 0
            )
        }
    }

    var currentIdx by remember(exercise.id) { mutableIntStateOf(if (isMineActive) controllerSnap.stepIndex else 0) }
    var secLeft by remember(exercise.id) {
        mutableIntStateOf(if (isMineActive) controllerSnap.secondsLeft else steps[0].durationSec.coerceAtLeast(1))
    }
    var isRunning by remember(exercise.id) { mutableStateOf(if (isMineActive) controllerSnap.isRunning else true) }
    var isFinished by remember(exercise.id) { mutableStateOf(if (isMineActive) controllerSnap.isCompleted else false) }
    val soundOn = controllerSnap.soundEnabled
    var vibOn by remember { mutableStateOf(vibrationEnabledDefault) }

    LaunchedEffect(exercise.id, soundEnabledDefault) {
        if (!isMineActive) {
            com.example.data.ActiveTimerController.setSoundEnabled(soundEnabledDefault)
        }
    }

    val currentStep = steps[currentIdx.coerceIn(0, steps.lastIndex)]
    val totalStepSec = currentStep.durationSec.coerceAtLeast(1)
    val progress = ((totalStepSec - secLeft).toFloat() / totalStepSec.toFloat()).coerceIn(0f, 1f)
    val animProgress by animateFloatAsState(targetValue = progress, label = "timerArc")

    // Mirror controller state live so PiP & notification button taps immediately reflect on this screen
    LaunchedEffect(
        isMineActive,
        controllerSnap.stepIndex,
        controllerSnap.secondsLeft,
        controllerSnap.isRunning,
        controllerSnap.isCompleted
    ) {
        if (isMineActive) {
            val prevSec = secLeft
            val prevIdx = currentIdx
            currentIdx = controllerSnap.stepIndex.coerceIn(0, steps.lastIndex)
            secLeft = controllerSnap.secondsLeft
            isRunning = controllerSnap.isRunning
            isFinished = controllerSnap.isCompleted
            if (isRunning && secLeft != prevSec && secLeft in 1..3) {
                // Cue handled gently on UI
            }
            if (isRunning && currentIdx != prevIdx) {
                // Step advanced
            }
        }
    }

    DisposableEffect(isRunning, isFinished) {
        view.keepScreenOn = isRunning && !isFinished
        onDispose { view.keepScreenOn = false }
    }

    fun vibrateCue(finalCue: Boolean) {
        if (vibOn) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createOneShot(if (finalCue) 320L else 120L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(if (finalCue) 320L else 120L)
                }
            }
        }
    }

    fun manualFinishCue() {
        if (soundOn) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
                tg.startTone(ToneGenerator.TONE_PROP_ACK, 420)
                view.postDelayed({ runCatching { tg.release() } }, 600L)
            }
        }
        vibrateCue(finalCue = true)
    }

    // Wire completion callback + vibration once while screen is alive (audio cue is played by ActiveTimerController)
    DisposableEffect(exercise.id) {
        com.example.data.ActiveTimerController.onCustomCompleted = { completedId, totalSec, stepsCount ->
            if (completedId == exercise.id) {
                vibrateCue(finalCue = true)
                onCompleted(totalSec, stepsCount)
            }
        }
        onDispose {
            // Keep timer ticking in background MiniTimerBar / PiP / Notification!
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(exercise.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { (activity as? com.example.MainActivity)?.enterTimerPip() },
                        modifier = Modifier.testTag("interval_timer_pip_btn")
                    ) {
                        Icon(
                            Icons.Outlined.PictureInPictureAlt,
                            contentDescription = "Мини-терезе",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { com.example.data.ActiveTimerController.toggleSound(context) },
                        modifier = Modifier.testTag("interval_timer_sound_btn")
                    ) {
                        Icon(
                            if (soundOn) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                            contentDescription = if (soundOn) "Үндү өчүрүү" else "Үндү күйгүзүү",
                            tint = if (soundOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                    IconButton(onClick = { vibOn = !vibOn }) {
                        Icon(
                            Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = if (vibOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (isFinished) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(92.dp))
                Spacer(Modifier.height(16.dp))
                Text(strings.doneTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text(strings.doneSub, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(strings.openHistoryBtn, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClose,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(s.close)
                }
            }
        } else {
            val isSetsMode = exercise.timerKind == ExerciseTimerKind.SETS
            val isRestStep = isSetsMode && currentStep.name.contains("Эс алуу", ignoreCase = true)
            val primaryColor = when {
                isSetsMode && isRestStep -> Color(0xFF0D9488)
                isSetsMode -> Color(0xFFEA580C)
                else -> MaterialTheme.colorScheme.primary
            }
            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

            val isFinalCountdown = isRunning && secLeft in 1..3
            val pulseScale by animateFloatAsState(
                targetValue = if (isFinalCountdown) 1.09f else 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
                label = "finalCountdownPulse"
            )
            val activeAccent = if (isFinalCountdown) Color(0xFFE11D48) else primaryColor

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                activeAccent.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.background
                            ),
                            radius = 780f
                        )
                    )
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Multi-segment step progress bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        steps.forEachIndexed { idx, _ ->
                            val fillFrac = when {
                                idx < currentIdx -> 1f
                                idx == currentIdx -> animProgress
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFrac)
                                        .height(5.dp)
                                        .background(if (idx == currentIdx) activeAccent else primaryColor)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isSetsMode) {
                            PillBadge(
                                text = if (isRestStep) "ЭС АЛУУ" else "ЖУМУШ",
                                containerColor = activeAccent.copy(alpha = 0.16f),
                                contentColor = activeAccent
                            )
                        }
                        PillBadge(
                            text = "${currentIdx + 1} / ${steps.size}",
                            containerColor = primaryColor.copy(alpha = 0.14f),
                            contentColor = primaryColor
                        )
                    }
                    Text(
                        text = currentStep.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSetsMode) activeAccent else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    if (currentStep.note.isNotBlank()) {
                        Text(
                            text = currentStep.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Giant Full-Screen Timer Ring with soft ambient phase glow + final 3s pulse
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(282.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(activeAccent.copy(alpha = 0.16f), Color.Transparent)
                                ),
                                radius = size.minDimension / 2f
                            )
                            val strokeW = 18.dp.toPx()
                            val arcSize = size.minDimension - strokeW
                            val topLeft = Offset((size.width - arcSize) / 2f, (size.height - arcSize) / 2f)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(arcSize, arcSize),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = activeAccent,
                                startAngle = -90f,
                                sweepAngle = 360f * (1f - animProgress),
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(arcSize, arcSize),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = ExerciseScheduleHelper.formatDurationMmSs(secLeft),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 62.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isFinalCountdown) activeAccent else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.scale(pulseScale)
                            )
                            Text(
                                text = "${(animProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = activeAccent.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Live Next-Step Preview Card + Quick -15s / +15s pills
                    if (currentIdx < steps.lastIndex) {
                        val nextStep = steps[currentIdx + 1]
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.nextLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = nextStep.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                PillBadge(
                                    text = ExerciseScheduleHelper.formatDurationMmSs(nextStep.durationSec),
                                    containerColor = primaryColor.copy(alpha = 0.14f),
                                    contentColor = primaryColor
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { com.example.data.ActiveTimerController.adjustSeconds(context, -15) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("timer_minus_15_btn")
                        ) {
                            Text("-15с", fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = { com.example.data.ActiveTimerController.adjustSeconds(context, 15) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("timer_plus_15_btn")
                        ) {
                            Text("+15с", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Full Controls: Prev, Pause/Resume, Skip, Restart + prominent Mark Completed button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = {
                                    val prevIdx = (currentIdx - 1).coerceAtLeast(0)
                                    com.example.data.ActiveTimerController.startCustomInterval(
                                        context = context,
                                        exerciseId = exercise.id,
                                        title = exercise.title,
                                        steps = steps,
                                        startIndex = prevIdx
                                    )
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(Icons.Outlined.SkipPrevious, contentDescription = "Артка")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Артка", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = {
                                    com.example.data.ActiveTimerController.handleAction(
                                        context,
                                        com.example.data.ActiveTimerController.ACTION_TOGGLE
                                    )
                                },
                                modifier = Modifier.size(82.dp).testTag("timer_play_pause_big")
                            ) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isRunning) "Пауза" else "Баштоо",
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isRunning) "Пауза" else "Баштоо",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = {
                                    if (currentIdx < steps.lastIndex) {
                                        com.example.data.ActiveTimerController.handleAction(
                                            context,
                                            com.example.data.ActiveTimerController.ACTION_NEXT
                                        )
                                    } else {
                                        manualFinishCue()
                                        com.example.data.ActiveTimerController.dismiss(context)
                                        isRunning = false
                                        isFinished = true
                                        onCompleted(steps.sumOf { it.durationSec.coerceAtLeast(1) }, steps.size)
                                    }
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                modifier = Modifier.size(56.dp).testTag("timer_skip_step_btn")
                            ) {
                                Icon(Icons.Outlined.SkipNext, contentDescription = "Өткөрүү")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Өткөрүү", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = {
                                    com.example.data.ActiveTimerController.startCustomInterval(
                                        context = context,
                                        exerciseId = exercise.id,
                                        title = exercise.title,
                                        steps = steps,
                                        startIndex = 0
                                    )
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                modifier = Modifier.size(56.dp).testTag("timer_restart_btn")
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = "Кайра баштоо")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Кайталоо", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Button(
                        onClick = {
                            manualFinishCue()
                            com.example.data.ActiveTimerController.dismiss(context)
                            isRunning = false
                            isFinished = true
                            val elapsed = steps.take(currentIdx).sumOf { it.durationSec.coerceAtLeast(1) } +
                                (steps[currentIdx].durationSec.coerceAtLeast(1) - secLeft).coerceAtLeast(0)
                            onCompleted(elapsed.coerceAtLeast(1), currentIdx + 1)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("timer_mark_completed_btn")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Аткарылды деп белгилөө", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuidedBreathingTimerScreen(
    exercise: ExerciseTimerItem,
    strings: ExerciseHubStrings,
    soundEnabledDefault: Boolean,
    vibrationEnabledDefault: Boolean,
    onCompleted: (totalSec: Int, cyclesCompleted: Int) -> Unit,
    onOpenHistory: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val view = LocalView.current
    val s = LocalAppStrings.current

    val cfg = exercise.config
    val inhaleSec = cfg.inhaleSec.coerceIn(1, 30)
    val holdSec = cfg.holdSec.coerceIn(0, 30)
    val exhaleSec = cfg.exhaleSec.coerceIn(1, 30)
    val totalGoalSec = (cfg.breathTotalMin.coerceAtLeast(1) * 60)

    // 0 = INHALE, 1 = HOLD, 2 = EXHALE
    var phase by remember(exercise.id) { mutableIntStateOf(0) }
    var phaseSecLeft by remember(exercise.id) { mutableIntStateOf(inhaleSec) }
    var totalSecLeft by remember(exercise.id) { mutableIntStateOf(totalGoalSec) }
    var cycleCount by remember(exercise.id) { mutableIntStateOf(1) }
    var isRunning by remember(exercise.id) { mutableStateOf(true) }
    var isFinished by remember(exercise.id) { mutableStateOf(false) }
    var soundOn by remember { mutableStateOf(soundEnabledDefault) }
    var vibOn by remember { mutableStateOf(vibrationEnabledDefault) }

    DisposableEffect(isRunning, isFinished) {
        view.keepScreenOn = isRunning && !isFinished
        onDispose { view.keepScreenOn = false }
    }

    fun cue(finalCue: Boolean) {
        if (soundOn) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
                tg.startTone(if (finalCue) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, if (finalCue) 420 else 140)
            }
        }
        if (vibOn) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createOneShot(if (finalCue) 320L else 90L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(if (finalCue) 320L else 90L)
                }
            }
        }
    }

    LaunchedEffect(isRunning, isFinished) {
        if (!isRunning || isFinished) return@LaunchedEffect
        while (isRunning && !isFinished) {
            delay(1000L)
            if (totalSecLeft <= 1) {
                cue(finalCue = true)
                totalSecLeft = 0
                phaseSecLeft = 0
                isRunning = false
                isFinished = true
                onCompleted(totalGoalSec, cycleCount)
                break
            }
            totalSecLeft -= 1
            if (phaseSecLeft > 1) {
                phaseSecLeft -= 1
            } else {
                cue(finalCue = false)
                when (phase) {
                    0 -> {
                        if (holdSec > 0) {
                            phase = 1
                            phaseSecLeft = holdSec
                        } else {
                            phase = 2
                            phaseSecLeft = exhaleSec
                        }
                    }
                    1 -> {
                        phase = 2
                        phaseSecLeft = exhaleSec
                    }
                    else -> {
                        phase = 0
                        phaseSecLeft = inhaleSec
                        cycleCount += 1
                    }
                }
            }
        }
    }

    val phaseLabel = when (phase) {
        0 -> "ДЕМ АЛЫҢЫЗ"
        1 -> "КАРМАҢЫЗ"
        else -> "ЧЫГАРЫҢЫЗ"
    }
    val phaseSub = when (phase) {
        0 -> "Мурун менен акырын киргизиңиз"
        1 -> "Тынч кармап туруңуз"
        else -> "Ооз менен жай чыгарыңыз"
    }
    val phaseColor = when (phase) {
        0 -> Color(0xFF0284C7) // Sky blue
        1 -> Color(0xFFD97706) // Calm amber
        else -> Color(0xFF0D9488) // Deep teal
    }
    val targetFraction = when (phase) {
        0 -> 1.0f
        1 -> 1.0f
        else -> 0.46f
    }
    val animDurationMs = when (phase) {
        0 -> (inhaleSec * 1000).coerceAtLeast(300)
        1 -> 250
        else -> (exhaleSec * 1000).coerceAtLeast(300)
    }
    val circleScale by animateFloatAsState(
        targetValue = if (isRunning) targetFraction else 0.62f,
        animationSpec = tween(durationMillis = animDurationMs, easing = FastOutSlowInEasing),
        label = "breathScale"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(exercise.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    IconButton(onClick = { soundOn = !soundOn }) {
                        Icon(if (soundOn) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff, contentDescription = null)
                    }
                    IconButton(onClick = { vibOn = !vibOn }) {
                        Icon(
                            Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = if (vibOn) phaseColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (isFinished) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(92.dp))
                Spacer(Modifier.height(16.dp))
                Text(strings.doneTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text(strings.doneSub, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(strings.openHistoryBtn, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClose,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(s.close) }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                phaseColor.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.background
                            ),
                            radius = 780f
                        )
                    )
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillBadge(
                            text = "Айлампа $cycleCount",
                            containerColor = phaseColor.copy(alpha = 0.14f),
                            contentColor = phaseColor
                        )
                        PillBadge(
                            text = ExerciseScheduleHelper.formatDurationMmSs(totalSecLeft),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = phaseColor
                    )
                    Text(
                        text = phaseSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Animated Breathing Circle
                Box(
                    modifier = Modifier.size(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val maxR = size.minDimension / 2f
                        val activeR = maxR * circleScale
                        drawCircle(
                            color = phaseColor.copy(alpha = 0.12f),
                            radius = (activeR * 1.12f).coerceAtMost(maxR)
                        )
                        drawCircle(
                            color = phaseColor.copy(alpha = 0.24f),
                            radius = activeR
                        )
                        drawCircle(
                            color = phaseColor,
                            radius = (activeR * 0.78f).coerceAtLeast(36.dp.toPx())
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$phaseSecLeft",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 68.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "сек",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = { isRunning = !isRunning },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = phaseColor,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.size(82.dp).testTag("breath_play_pause_btn")
                            ) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isRunning) "Пауза" else "Баштоо",
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(if (isRunning) "Пауза" else "Баштоо", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = {
                                    isRunning = false
                                    phase = 0
                                    phaseSecLeft = inhaleSec
                                    totalSecLeft = totalGoalSec
                                    cycleCount = 1
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                modifier = Modifier.size(58.dp).testTag("breath_restart_btn")
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = "Кайра баштоо")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Кайталоо", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledIconButton(
                                onClick = { totalSecLeft += 60 },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                modifier = Modifier.size(58.dp).testTag("breath_add_min_btn")
                            ) {
                                Text("+1м", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Узартуу", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Button(
                        onClick = {
                            cue(finalCue = true)
                            isRunning = false
                            isFinished = true
                            val elapsed = (totalGoalSec - totalSecLeft).coerceAtLeast(1)
                            onCompleted(elapsed, cycleCount)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("breath_mark_completed_btn")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Аткарылды деп белгилөө", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseHistoryCalendarView(
    logs: List<ExerciseLogItem>,
    strings: ExerciseHubStrings,
    onDeleteLog: (ExerciseLogItem) -> Unit,
    contentPadding: PaddingValues
) {
    val todayKey = remember { ExerciseScheduleHelper.todayDateKey() }
    val initCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) } // 0-based
    var selectedDateKey by remember { mutableStateOf(todayKey) }

    val logsByDate = remember(logs) { logs.groupBy { it.dateKey } }
    val selectedDayLogs = logsByDate[selectedDateKey].orEmpty()
    val todayCount = logsByDate[todayKey]?.size ?: 0

    val monthCells = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayYear, displayMonth, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val mondayOffset = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - Calendar.MONDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        buildList<Int?> {
            repeat(mondayOffset) { add(null) }
            for (d in 1..daysInMonth) add(d)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary pills including current consecutive streak!
        item {
            val streakDays = remember(logs) {
                val activeDates = logs.map { it.dateKey }.toSet()
                val cal = Calendar.getInstance()
                var streak = 0
                val todayStr = ExerciseScheduleHelper.formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                if (!activeDates.contains(todayStr)) {
                    cal.add(Calendar.DAY_OF_MONTH, -1)
                }
                while (true) {
                    val key = ExerciseScheduleHelper.formatDateKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                    if (activeDates.contains(key)) {
                        streak += 1
                        cal.add(Calendar.DAY_OF_MONTH, -1)
                    } else {
                        break
                    }
                }
                streak
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBadge(
                    text = strings.totalSessions(logs.size),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                PillBadge(
                    text = strings.todaySessions(todayCount),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (streakDays > 0) {
                    PillBadge(
                        text = "$streakDays күн катарынан",
                        containerColor = Color(0xFFEA580C).copy(alpha = 0.16f),
                        contentColor = Color(0xFFEA580C)
                    )
                }
            }
        }

        // Monthly Calendar Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11; displayYear -= 1
                            } else displayMonth -= 1
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null)
                        }
                        Text(
                            text = "${strings.monthNames[displayMonth]} $displayYear",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = {
                            if (displayMonth == 11) {
                                displayMonth = 0; displayYear += 1
                            } else displayMonth += 1
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        strings.weekDays.forEach { wd ->
                            Text(
                                text = wd,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    monthCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                val day = week.getOrNull(i)
                                if (day == null) {
                                    Spacer(Modifier.weight(1f).height(48.dp))
                                } else {
                                    val key = ExerciseScheduleHelper.formatDateKey(displayYear, displayMonth, day)
                                    val count = logsByDate[key]?.size ?: 0
                                    val isSelected = key == selectedDateKey
                                    val isToday = key == todayKey

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDateKey = key }
                                            .testTag("history_day_$key"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday || count > 0) FontWeight.ExtraBold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (count > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) Color.White else Color(0xFF16A34A)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$count",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected day details
        item {
            Text(
                text = strings.historyDayTitle(
                    ExerciseScheduleHelper.formatPrettyDate(selectedDateKey),
                    selectedDayLogs.size
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (selectedDayLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.historyEmptyDay,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(selectedDayLogs, key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.exerciseTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            val clock = ExerciseScheduleHelper.formatClockTime(log.completedAtMillis)
                            val dur = ExerciseScheduleHelper.formatDurationMmSs(log.durationSec)
                            Text(
                                text = listOfNotNull(clock.takeIf { it.isNotBlank() }, dur).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLog(log) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
