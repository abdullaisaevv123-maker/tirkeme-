package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ExerciseScheduleHelper
import com.example.data.ExerciseScheduleMode
import com.example.data.ExerciseTimerConfig
import com.example.data.ExerciseTimerItem
import com.example.data.ExerciseTimerKind
import com.example.data.TimerStepSpec

private data class EditableStep(
    var name: String,
    var minutes: String,
    var seconds: String,
    var note: String
)

/**
 * Full Admin Exercise Timer builder modal supporting 3 modes:
 * 1. Көнүгүү (Кадамдар / Интервал): custom named steps + presets
 * 2. Работа / Эс алуу (Подход): sets count + work min/sec + rest min/sec
 * 3. Дем алуу (Дыхание): total min + inhale sec + hold sec + exhale sec
 */
@Composable
fun AdminExerciseTimerDialog(
    initialExercise: ExerciseTimerItem? = null,
    defaultLanguage: AppLanguage,
    onSave: (
        existingId: String?,
        title: String,
        description: String,
        priceKgs: Int,
        scheduleMode: ExerciseScheduleMode,
        steps: List<TimerStepSpec>,
        imageUri: Uri?,
        isPermanent: Boolean,
        language: AppLanguage,
        isAdult: Boolean,
        config: ExerciseTimerConfig
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val initCfg = initialExercise?.config ?: ExerciseTimerConfig()
    var timerKind by remember(initialExercise) { mutableStateOf(initCfg.timerKind) }
    var title by remember(initialExercise) { mutableStateOf(initialExercise?.title.orEmpty()) }
    var description by remember(initialExercise) { mutableStateOf(initialExercise?.description.orEmpty()) }
    var priceInput by remember(initialExercise) { mutableStateOf(initialExercise?.priceKgs?.takeIf { it > 0 }?.toString().orEmpty()) }
    var scheduleMode by remember(initialExercise) { mutableStateOf(initialExercise?.scheduleMode ?: ExerciseScheduleMode.DAILY) }
    var language by remember(initialExercise) { mutableStateOf(initialExercise?.language ?: defaultLanguage) }
    var isAdult by remember(initialExercise) { mutableStateOf(initialExercise?.isAdultContent ?: false) }
    var isPermanent by remember(initialExercise) { mutableStateOf(initialExercise?.isPermanent ?: false) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }

    // Mode 1: Custom steps
    val stepDrafts = remember(initialExercise) {
        mutableStateListOf<EditableStep>().apply {
            val existing = if (initCfg.timerKind == ExerciseTimerKind.STEPS) initialExercise?.steps.orEmpty() else emptyList()
            if (existing.isNotEmpty()) {
                existing.forEach { st ->
                    add(EditableStep(st.name, (st.durationSec / 60).toString(), (st.durationSec % 60).toString(), st.note))
                }
            } else {
                add(EditableStep("Жылытуу", "2", "0", ""))
                add(EditableStep("Растяжка", "3", "0", ""))
            }
        }
    }
    var refreshKey by remember { mutableStateOf(0) }

    // Mode 2: Sets (Work / Rest)
    var setsCountInput by remember(initialExercise) {
        mutableStateOf((if (initCfg.setsCount > 0) initCfg.setsCount else 4).toString())
    }
    var workMinInput by remember(initialExercise) {
        mutableStateOf(((if (initCfg.workSec > 0) initCfg.workSec else 40) / 60).toString())
    }
    var workSecInput by remember(initialExercise) {
        mutableStateOf(((if (initCfg.workSec > 0) initCfg.workSec else 40) % 60).toString())
    }
    var restMinInput by remember(initialExercise) {
        mutableStateOf(((if (initCfg.timerKind == ExerciseTimerKind.SETS) initCfg.restSec else 20) / 60).toString())
    }
    var restSecInput by remember(initialExercise) {
        mutableStateOf(((if (initCfg.timerKind == ExerciseTimerKind.SETS) initCfg.restSec else 20) % 60).toString())
    }

    // Mode 3: Breathing
    var breathTotalMinInput by remember(initialExercise) {
        mutableStateOf((if (initCfg.breathTotalMin > 0) initCfg.breathTotalMin else 5).toString())
    }
    var inhaleSecInput by remember(initialExercise) {
        mutableStateOf((if (initCfg.inhaleSec > 0) initCfg.inhaleSec else 4).toString())
    }
    var holdSecInput by remember(initialExercise) {
        mutableStateOf((if (initCfg.timerKind == ExerciseTimerKind.BREATHING) initCfg.holdSec else 4).toString())
    }
    var exhaleSecInput by remember(initialExercise) {
        mutableStateOf((if (initCfg.exhaleSec > 0) initCfg.exhaleSec else 6).toString())
    }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri
    }

    val parsedSets = (setsCountInput.toIntOrNull() ?: 0).coerceIn(1, 50)
    val parsedWorkSec = ((workMinInput.toIntOrNull() ?: 0) * 60 + (workSecInput.toIntOrNull() ?: 0)).coerceIn(0, 3600)
    val parsedRestSec = ((restMinInput.toIntOrNull() ?: 0) * 60 + (restSecInput.toIntOrNull() ?: 0)).coerceIn(0, 3600)

    val parsedBreathMin = (breathTotalMinInput.toIntOrNull() ?: 0).coerceIn(0, 120)
    val parsedInhale = (inhaleSecInput.toIntOrNull() ?: 0).coerceIn(0, 30)
    val parsedHold = (holdSecInput.toIntOrNull() ?: 0).coerceIn(0, 30)
    val parsedExhale = (exhaleSecInput.toIntOrNull() ?: 0).coerceIn(0, 30)

    val canSave = title.isNotBlank() && when (timerKind) {
        ExerciseTimerKind.STEPS -> stepDrafts.isNotEmpty()
        ExerciseTimerKind.SETS -> (setsCountInput.toIntOrNull() ?: 0) >= 1 && parsedWorkSec >= 5
        ExerciseTimerKind.BREATHING -> parsedBreathMin >= 1 && parsedInhale >= 1 && parsedExhale >= 1
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialExercise == null) "Көнүгүү кошуу" else "Көнүгүүнү түзөтүү",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Көнүгүүнүн түрү:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseModeSelectorCard(
                        label = "Көнүгүү",
                        icon = Icons.Outlined.FitnessCenter,
                        selected = timerKind == ExerciseTimerKind.STEPS,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = { timerKind = ExerciseTimerKind.STEPS },
                        testTag = "exercise_kind_steps",
                        modifier = Modifier.weight(1f)
                    )
                    ExerciseModeSelectorCard(
                        label = "Работа /\nЭс алуу",
                        icon = Icons.Outlined.Repeat,
                        selected = timerKind == ExerciseTimerKind.SETS,
                        accentColor = Color(0xFFEA580C),
                        onClick = { timerKind = ExerciseTimerKind.SETS },
                        testTag = "exercise_kind_sets",
                        modifier = Modifier.weight(1f)
                    )
                    ExerciseModeSelectorCard(
                        label = "Дем алуу",
                        icon = Icons.Outlined.Air,
                        selected = timerKind == ExerciseTimerKind.BREATHING,
                        accentColor = Color(0xFF0284C7),
                        onClick = { timerKind = ExerciseTimerKind.BREATHING },
                        testTag = "exercise_kind_breathing",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (initialExercise == null && timerKind == ExerciseTimerKind.STEPS) {
                    Text("Даяр үлгүлөр:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = "Кегел"
                                description = "Кегел көнүгүүсү жамбаш булчуңдарын чыңдоо үчүн күн сайын жасалат. Таймердеги кадамдар боюнча акырын кысып, кайра бошотуңуз."
                                scheduleMode = ExerciseScheduleMode.DAILY
                                isPermanent = false
                                stepDrafts.clear()
                                ExerciseScheduleHelper.kegelPresetSteps().forEach { st ->
                                    stepDrafts.add(EditableStep(st.name, (st.durationSec / 60).toString(), (st.durationSec % 60).toString(), st.note))
                                }
                                refreshKey += 1
                            },
                            label = { Text("Кегел") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = "Мүчөнү чоңойтуу"
                                description = "1-жолу аткаргандан кийин 2 күн эс алынат. Андан кийин 1 күн аткаруу, 1 күн эс алуу графиги автоматтык түрдө иштейт."
                                scheduleMode = ExerciseScheduleMode.PROGRESSIVE_REST
                                isPermanent = true
                                stepDrafts.clear()
                                ExerciseScheduleHelper.muchoChonoytuuPresetSteps().forEach { st ->
                                    stepDrafts.add(EditableStep(st.name, (st.durationSec / 60).toString(), (st.durationSec % 60).toString(), st.note))
                                }
                                refreshKey += 1
                            },
                            label = { Text("Чоңойтуу 1+2/1+1", maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = {
                        Text(
                            when (timerKind) {
                                ExerciseTimerKind.STEPS -> "Аты (мисалы: Кегел)"
                                ExerciseTimerKind.SETS -> "Аты (мисалы: Отжимание / Планка)"
                                ExerciseTimerKind.BREATHING -> "Аты (мисалы: 4-4-6 Дем алуу)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("exercise_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(5000) },
                    label = { Text("Түшүндүрмө (кантип аткарылат)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text("Баасы (сом, 0 = акысыз)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("График:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = scheduleMode == ExerciseScheduleMode.DAILY,
                        onClick = { if (!isPermanent) scheduleMode = ExerciseScheduleMode.DAILY },
                        label = { Text("Күн сайын") }
                    )
                    FilterChip(
                        selected = scheduleMode == ExerciseScheduleMode.PROGRESSIVE_REST,
                        onClick = { scheduleMode = ExerciseScheduleMode.PROGRESSIVE_REST },
                        label = { Text("1+2 / 1+1") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { langOpt ->
                        FilterChip(
                            selected = language == langOpt,
                            onClick = { language = langOpt },
                            label = { Text(langOpt.shortCode) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("18+ контент", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isAdult, onCheckedChange = { isAdult = it })
                }

                OutlinedButton(
                    onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (coverUri != null) "Сүрөт тандалды ✓" else "Сүрөт кошуу (кааласа)")
                }

                HorizontalDivider()

                when (timerKind) {
                    ExerciseTimerKind.STEPS -> {
                        Text("Таймер кадамдары (${stepDrafts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        val _tick = refreshKey
                        stepDrafts.forEachIndexed { idx, step ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Кадам ${idx + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Row {
                                            if (idx > 0) {
                                                IconButton(onClick = {
                                                    val tmp = stepDrafts[idx]
                                                    stepDrafts[idx] = stepDrafts[idx - 1]
                                                    stepDrafts[idx - 1] = tmp
                                                    refreshKey += 1
                                                }) {
                                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (idx < stepDrafts.lastIndex) {
                                                IconButton(onClick = {
                                                    val tmp = stepDrafts[idx]
                                                    stepDrafts[idx] = stepDrafts[idx + 1]
                                                    stepDrafts[idx + 1] = tmp
                                                    refreshKey += 1
                                                }) {
                                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (stepDrafts.size > 1) {
                                                IconButton(onClick = {
                                                    stepDrafts.removeAt(idx)
                                                    refreshKey += 1
                                                }) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = step.name,
                                        onValueChange = { step.name = it.take(80); refreshKey += 1 },
                                        label = { Text("Кадам аты") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = step.minutes,
                                            onValueChange = { step.minutes = it.filter(Char::isDigit).take(3); refreshKey += 1 },
                                            label = { Text("Мүнөт") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = step.seconds,
                                            onValueChange = { step.seconds = it.filter(Char::isDigit).take(2); refreshKey += 1 },
                                            label = { Text("Секунд") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = step.note,
                                        onValueChange = { step.note = it.take(250); refreshKey += 1 },
                                        label = { Text("Эскертүү (кааласа)") },
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                stepDrafts.add(EditableStep("", "1", "0", ""))
                                refreshKey += 1
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Кадам кошуу", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    ExerciseTimerKind.SETS -> {
                        Text("Работа / Эс алуу (Подход)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(
                            value = setsCountInput,
                            onValueChange = { setsCountInput = it.filter(Char::isDigit).take(2) },
                            label = { Text("Подход саны (1–50)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sets_count_input")
                        )

                        Text("Работа убактысы:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFEA580C))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = workMinInput,
                                onValueChange = { workMinInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Мүнөт") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = workSecInput,
                                onValueChange = { workSecInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Секунд") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("Эс алуу убактысы:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF0D9488))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = restMinInput,
                                onValueChange = { restMinInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Мүнөт") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = restSecInput,
                                onValueChange = { restSecInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Секунд") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val totalSetsSec = parsedSets * parsedWorkSec + (parsedSets - 1).coerceAtLeast(0) * parsedRestSec
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEA580C).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFFEA580C).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "$parsedSets подход • Жалпы: ${ExerciseScheduleHelper.formatDurationMmSs(totalSetsSec)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFEA580C)
                                )
                                Text(
                                    text = "Работа: ${ExerciseScheduleHelper.formatCompactDuration(parsedWorkSec)}  •  Эс алуу: ${ExerciseScheduleHelper.formatCompactDuration(parsedRestSec)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    ExerciseTimerKind.BREATHING -> {
                        Text("Дем алуу жөндөөлөрү", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        OutlinedTextField(
                            value = breathTotalMinInput,
                            onValueChange = { breathTotalMinInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("Жалпы убакыт (мүнөт)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("breath_total_min_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = inhaleSecInput,
                                onValueChange = { inhaleSecInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Дем алуу\n(сек)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = holdSecInput,
                                onValueChange = { holdSecInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Кармоо\n(сек, 0=жок)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = exhaleSecInput,
                                onValueChange = { exhaleSecInput = it.filter(Char::isDigit).take(2) },
                                label = { Text("Чыгаруу\n(сек)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val cycle = ExerciseScheduleHelper.breathingCycleSec(
                            parsedInhale.coerceAtLeast(1),
                            parsedHold,
                            parsedExhale.coerceAtLeast(1)
                        )
                        val estCycles = if (parsedBreathMin > 0) (parsedBreathMin * 60) / cycle else 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0284C7).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "$parsedBreathMin мүн • ~$estCycles айлампа",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0284C7)
                                )
                                Text(
                                    text = if (parsedHold > 0) "Алуу $parsedInhale с • Кармоо $parsedHold с • Чыгаруу $parsedExhale с"
                                    else "Алуу $parsedInhale с • Чыгаруу $parsedExhale с",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    val (builtSteps, cfg) = when (timerKind) {
                        ExerciseTimerKind.STEPS -> {
                            val steps = stepDrafts.mapIndexed { i, d ->
                                val min = d.minutes.toIntOrNull() ?: 0
                                val sec = d.seconds.toIntOrNull() ?: 0
                                val total = (min * 60 + sec).coerceIn(5, 7200)
                                TimerStepSpec(
                                    name = d.name.trim().ifBlank { "Кадам ${i + 1}" },
                                    durationSec = total,
                                    note = d.note.trim()
                                )
                            }
                            steps to ExerciseTimerConfig(timerKind = ExerciseTimerKind.STEPS)
                        }
                        ExerciseTimerKind.SETS -> {
                            val sCount = parsedSets
                            val wSec = parsedWorkSec.coerceIn(5, 3600)
                            val rSec = parsedRestSec.coerceIn(0, 3600)
                            val steps = ExerciseScheduleHelper.buildSetsSteps(sCount, wSec, rSec)
                            steps to ExerciseTimerConfig(
                                timerKind = ExerciseTimerKind.SETS,
                                setsCount = sCount,
                                workSec = wSec,
                                restSec = rSec
                            )
                        }
                        ExerciseTimerKind.BREATHING -> {
                            val totalMin = parsedBreathMin.coerceIn(1, 120)
                            val inS = parsedInhale.coerceIn(1, 30)
                            val hS = parsedHold.coerceIn(0, 30)
                            val outS = parsedExhale.coerceIn(1, 30)
                            val steps = ExerciseScheduleHelper.buildBreathingSteps(totalMin, inS, hS, outS)
                            steps to ExerciseTimerConfig(
                                timerKind = ExerciseTimerKind.BREATHING,
                                breathTotalMin = totalMin,
                                inhaleSec = inS,
                                holdSec = hS,
                                exhaleSec = outS
                            )
                        }
                    }
                    onSave(
                        initialExercise?.id,
                        title.trim(),
                        description.trim(),
                        priceInput.toIntOrNull() ?: 0,
                        scheduleMode,
                        builtSteps,
                        coverUri,
                        isPermanent,
                        language,
                        isAdult,
                        cfg
                    )
                },
                modifier = Modifier.testTag("exercise_save_btn")
            ) {
                Text("Сактоо")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Жабуу") }
        }
    )
}

@Composable
private fun ExerciseModeSelectorCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .height(78.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
