package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ExerciseScheduleHelper
import com.example.data.ExerciseScheduleMode
import com.example.data.ExerciseTimerItem
import com.example.data.TimerStepSpec

private data class EditableStep(
    var name: String,
    var minutes: String,
    var seconds: String,
    var note: String
)

/**
 * Full Admin Exercise Timer builder modal (Play Market Timer style):
 * - Title, full description, price, language, 18+, optional cover photo
 * - 1-tap presets for "Кегел" and "Мүчөнү чоңойтуу (1+2 / 1+1 график)"
 * - Schedule rule: DAILY vs PROGRESSIVE_REST (1+2 / 1+1 rest days)
 * - Dynamic ordered list of steps (name + min + sec + note + ↑/↓ reorder + delete)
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
        isAdult: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initialExercise) { mutableStateOf(initialExercise?.title.orEmpty()) }
    var description by remember(initialExercise) { mutableStateOf(initialExercise?.description.orEmpty()) }
    var priceInput by remember(initialExercise) { mutableStateOf(initialExercise?.priceKgs?.takeIf { it > 0 }?.toString().orEmpty()) }
    var scheduleMode by remember(initialExercise) { mutableStateOf(initialExercise?.scheduleMode ?: ExerciseScheduleMode.DAILY) }
    var language by remember(initialExercise) { mutableStateOf(initialExercise?.language ?: defaultLanguage) }
    var isAdult by remember(initialExercise) { mutableStateOf(initialExercise?.isAdultContent ?: false) }
    var isPermanent by remember(initialExercise) { mutableStateOf(initialExercise?.isPermanent ?: false) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }

    val stepDrafts = remember(initialExercise) {
        mutableStateListOf<EditableStep>().apply {
            val existing = initialExercise?.steps.orEmpty()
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

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialExercise == null) "Көнүгүү таймер кошуу" else "Көнүгүүнү түзөтүү",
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
                if (initialExercise == null) {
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
                    label = { Text("Аты (мисалы: Кегел)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(5000) },
                    label = { Text("Түшүндүрмө (кантип аткарылат)") },
                    minLines = 3,
                    maxLines = 6,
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
                Text("Таймер кадамдары (${stepDrafts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)

                // Read refreshKey to re-compose on draft mutations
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
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && stepDrafts.isNotEmpty(),
                onClick = {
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
                    onSave(
                        initialExercise?.id,
                        title.trim(),
                        description.trim(),
                        priceInput.toIntOrNull() ?: 0,
                        scheduleMode,
                        steps,
                        coverUri,
                        isPermanent,
                        language,
                        isAdult
                    )
                }
            ) {
                Text("Сактоо")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Жабуу") }
        }
    )
}
