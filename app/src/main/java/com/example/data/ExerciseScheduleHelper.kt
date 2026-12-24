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

    fun serializeSteps(steps: List<TimerStepSpec>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            val obj = JSONObject()
            obj.put("name", step.name.trim().ifBlank { "Кадам" }.take(80))
            obj.put("durationSec", step.durationSec.coerceIn(5, 7200))
            if (step.note.isNotBlank()) obj.put("note", step.note.trim().take(300))
            arr.put(obj)
        }
        return arr.toString()
    }

    fun parseSteps(json: String): List<TimerStepSpec> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    val sec = obj.optInt("durationSec", 60).coerceIn(5, 7200)
                    val note = obj.optString("note", "").trim()
                    if (name.isNotBlank()) add(TimerStepSpec(name = name, durationSec = sec, note = note))
                }
            }
        }.getOrDefault(emptyList())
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
