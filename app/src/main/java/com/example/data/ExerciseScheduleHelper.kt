package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ExerciseAvailability(
    val canStartToday: Boolean,
    val nextAllowedDateKey: String? = null,
    val remainingRestDays: Int = 0,
    val completedToday: Boolean = false
)

/**
 * Pure API-24-safe date math & JSON helpers for the interval Exercise Timer system.
 *
 * Schedule modes:
 * - DAILY: unlimited daily practice (e.g., Кегел, Дем алуу).
 * - PROGRESSIVE_REST (Мүчөнү чоңойтуу rule):
 *   - Max 1 completion per calendar day.
 *   - After the 1st completion: 2 full rest days (available on day + 3).
 *   - After every subsequent completion: 1 full rest day (available on day + 2).
 */
object ExerciseScheduleHelper {
    private fun dateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayDateKey(): String = dateFormat().format(Calendar.getInstance().time)

    fun formatDateKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): String =
        "%04d-%02d-%02d".format(Locale.US, year, monthZeroBased + 1, dayOfMonth)

    fun parseDateKeyToCalendar(dateKey: String): Calendar? = runCatching {
        val parts = dateKey.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toInt()
        val m = parts[1].toInt() - 1
        val d = parts[2].toInt()
        Calendar.getInstance().apply {
            clear()
            set(y, m, d, 0, 0, 0)
        }
    }.getOrNull()

    fun addDays(dateKey: String, days: Int): String {
        val cal = parseDateKeyToCalendar(dateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return dateFormat().format(cal.time)
    }

    fun daysBetween(fromDateKey: String, toDateKey: String): Int {
        val from = parseDateKeyToCalendar(fromDateKey) ?: return 0
        val to = parseDateKeyToCalendar(toDateKey) ?: return 0
        val diffMs = to.timeInMillis - from.timeInMillis
        return (diffMs / 86_400_000L).toInt()
    }

    fun formatPrettyDate(dateKey: String): String {
        val cal = parseDateKeyToCalendar(dateKey) ?: return dateKey
        val fmt = SimpleDateFormat("dd.MM.yyyy", Locale.US)
        return fmt.format(cal.time)
    }

    fun formatDurationMmSs(totalSec: Int): String {
        val safe = totalSec.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return "%02d:%02d".format(Locale.US, m, s)
    }

    fun formatClockTime(millis: Long): String {
        if (millis <= 0L) return ""
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%02d:%02d".format(Locale.US, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    /**
     * Checks whether the user can start [exercise] on [todayKey] given their [logs].
     */
    fun checkAvailability(
        exercise: ExerciseTimerItem,
        logs: List<ExerciseLogItem>,
        todayKey: String = todayDateKey()
    ): ExerciseAvailability {
        if (exercise.scheduleMode != ExerciseScheduleMode.PROGRESSIVE_REST) {
            return ExerciseAvailability(canStartToday = true)
        }
        val completedDates = logs
            .filter { it.exerciseId == exercise.id && it.dateKey.isNotBlank() }
            .map { it.dateKey }
            .distinct()
            .sorted()

        if (completedDates.isEmpty()) {
            return ExerciseAvailability(canStartToday = true)
        }

        val requiredRestDays = if (completedDates.size == 1) 2 else 1
        val lastDate = completedDates.last()
        val nextAllowed = addDays(lastDate, requiredRestDays + 1)

        if (todayKey in completedDates) {
            return ExerciseAvailability(
                canStartToday = false,
                nextAllowedDateKey = nextAllowed,
                remainingRestDays = requiredRestDays,
                completedToday = true
            )
        }

        val gap = daysBetween(todayKey, nextAllowed)
        return if (gap > 0) {
            ExerciseAvailability(
                canStartToday = false,
                nextAllowedDateKey = nextAllowed,
                remainingRestDays = gap,
                completedToday = false
            )
        } else {
            ExerciseAvailability(canStartToday = true)
        }
    }

    fun serializeSteps(steps: List<TimerStepSpec>): String =
        serializeExerciseSteps(steps, ExerciseTimerConfig())

    fun serializeExerciseSteps(steps: List<TimerStepSpec>, config: ExerciseTimerConfig): String {
        val arr = JSONArray()
        when (config.timerKind) {
            ExerciseTimerKind.SETS -> {
                arr.put(
                    JSONObject().apply {
                        put("_meta", ExerciseTimerKind.SETS.wireValue)
                        put("setsCount", config.setsCount.coerceIn(1, 50))
                        put("workSec", config.workSec.coerceIn(5, 3600))
                        put("restSec", config.restSec.coerceIn(0, 3600))
                    }
                )
            }
            ExerciseTimerKind.BREATHING -> {
                arr.put(
                    JSONObject().apply {
                        put("_meta", ExerciseTimerKind.BREATHING.wireValue)
                        put("breathTotalMin", config.breathTotalMin.coerceIn(1, 120))
                        put("inhaleSec", config.inhaleSec.coerceIn(1, 30))
                        put("holdSec", config.holdSec.coerceIn(0, 30))
                        put("exhaleSec", config.exhaleSec.coerceIn(1, 30))
                    }
                )
            }
            ExerciseTimerKind.STEPS -> Unit
        }
        steps.forEach { step ->
            val obj = JSONObject()
            obj.put("name", step.name.trim().ifBlank { "Кадам" }.take(80))
            obj.put("durationSec", step.durationSec.coerceIn(5, 7200))
            if (step.note.isNotBlank()) obj.put("note", step.note.trim().take(300))
            arr.put(obj)
        }
        return arr.toString()
    }

    fun parseSteps(json: String): List<TimerStepSpec> = parseExercisePayload(json).second

    fun parseExercisePayload(json: String): Pair<ExerciseTimerConfig, List<TimerStepSpec>> {
        if (json.isBlank()) return ExerciseTimerConfig() to emptyList()
        return runCatching {
            val arr = JSONArray(json)
            var config = ExerciseTimerConfig()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val meta = obj.optString("_meta", "").trim()
                    if (meta.isNotBlank()) {
                        config = when (ExerciseTimerKind.fromWire(meta)) {
                            ExerciseTimerKind.SETS -> ExerciseTimerConfig(
                                timerKind = ExerciseTimerKind.SETS,
                                setsCount = obj.optInt("setsCount", 4).coerceIn(1, 50),
                                workSec = obj.optInt("workSec", 40).coerceIn(5, 3600),
                                restSec = obj.optInt("restSec", 20).coerceIn(0, 3600)
                            )
                            ExerciseTimerKind.BREATHING -> ExerciseTimerConfig(
                                timerKind = ExerciseTimerKind.BREATHING,
                                breathTotalMin = obj.optInt("breathTotalMin", 5).coerceIn(1, 120),
                                inhaleSec = obj.optInt("inhaleSec", 4).coerceIn(1, 30),
                                holdSec = obj.optInt("holdSec", 4).coerceIn(0, 30),
                                exhaleSec = obj.optInt("exhaleSec", 6).coerceIn(1, 30)
                            )
                            ExerciseTimerKind.STEPS -> ExerciseTimerConfig()
                        }
                        continue
                    }
                    val name = obj.optString("name", "").trim()
                    val sec = obj.optInt("durationSec", 60).coerceIn(5, 7200)
                    val note = obj.optString("note", "").trim()
                    if (name.isNotBlank()) add(TimerStepSpec(name = name, durationSec = sec, note = note))
                }
            }
            config to list
        }.getOrDefault(ExerciseTimerConfig() to emptyList())
    }

    fun buildSetsSteps(setsCount: Int, workSec: Int, restSec: Int): List<TimerStepSpec> {
        val safeSets = setsCount.coerceIn(1, 50)
        val safeWork = workSec.coerceIn(5, 3600)
        val safeRest = restSec.coerceIn(0, 3600)
        return buildList {
            for (i in 1..safeSets) {
                add(
                    TimerStepSpec(
                        name = "Подход $i/$safeSets — Работа",
                        durationSec = safeWork,
                        note = "Күч топтоп, бир калыпта аткарыңыз"
                    )
                )
                if (i < safeSets && safeRest > 0) {
                    add(
                        TimerStepSpec(
                            name = "Подход $i/$safeSets — Эс алуу",
                            durationSec = safeRest,
                            note = "Жай дем алып, булчуңдарды бошотуңуз"
                        )
                    )
                }
            }
        }
    }

    fun breathingCycleSec(inhaleSec: Int, holdSec: Int, exhaleSec: Int): Int =
        (inhaleSec.coerceIn(1, 30) + holdSec.coerceIn(0, 30) + exhaleSec.coerceIn(1, 30)).coerceAtLeast(2)

    fun buildBreathingSteps(totalMin: Int, inhaleSec: Int, holdSec: Int, exhaleSec: Int): List<TimerStepSpec> {
        val safeIn = inhaleSec.coerceIn(1, 30)
        val safeHold = holdSec.coerceIn(0, 30)
        val safeOut = exhaleSec.coerceIn(1, 30)
        return buildList {
            add(TimerStepSpec("Дем алуу (киргизүү)", safeIn.coerceAtLeast(5), "$safeIn сек — мурун менен жай дем алыңыз"))
            if (safeHold > 0) {
                add(TimerStepSpec("Кармоо", safeHold.coerceAtLeast(5), "$safeHold сек — демди кармап туруңуз"))
            }
            add(TimerStepSpec("Чыгаруу", safeOut.coerceAtLeast(5), "$safeOut сек — акырын чыгарыңыз"))
        }
    }

    fun formatCompactDuration(totalSec: Int): String {
        val safe = totalSec.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return when {
            m > 0 && s > 0 -> "$m мүн $s сек"
            m > 0 -> "$m мүн"
            else -> "$s сек"
        }
    }

    /**
     * Built-in permanent presets that admins can insert with 1 tap (and customize price/steps).
     */
    fun muchoChonoytuuPresetSteps(): List<TimerStepSpec> = listOf(
        TimerStepSpec("Жылытуу", 300, "Жылуу суу же жылуу компресс менен 5 мүнөт жылытыңыз."),
        TimerStepSpec("Растяжка", 300, "Тынч, оорутпай акырын созуп кармап туруңуз."),
        TimerStepSpec("Негизги машыгуу", 600, "Бир калыптагы, жумшак кыймылдар менен аткарыңыз."),
        TimerStepSpec("Эс алуу жана Кегел", 180, "Дем алууну калыбына келтирип, жумшак Кегел жасаңыз.")
    )

    fun kegelPresetSteps(): List<TimerStepSpec> = listOf(
        TimerStepSpec("Даярдык (дем алуу)", 60, "Денеңизди бошотуп, жай дем алыңыз."),
        TimerStepSpec("Кысуу (1-айлампа)", 30, "Булчуңду акырын кысып кармаңыз."),
        TimerStepSpec("Эс алуу", 15, "Толук бошоңдоңуз."),
        TimerStepSpec("Кысуу (2-айлампа)", 30, "Бир калыпта кысып кармаңыз."),
        TimerStepSpec("Эс алуу", 15, "Толук бошоңдоңуз."),
        TimerStepSpec("Тез кысуулар", 45, "Ыкчам, бирок жумшак кайталаңыз.")
    )
}
