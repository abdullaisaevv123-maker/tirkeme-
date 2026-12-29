package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Snapshot of the currently active workout / interval / breathing timer.
 * Held in a process-wide singleton so it stays synchronized across:
 * - Full-screen TimerScreen & IntervalExerciseTimerScreen
 * - In-app floating bottom MiniTimerBar
 * - Android Picture-in-Picture (PiP) floating mini-bar over other apps
 * - Foreground Service ongoing notification with action buttons
 */
data class FloatingTimerSnapshot(
    val isActive: Boolean = false,
    val title: String = "",
    val stepTitle: String = "",
    val stepIndex: Int = 0,
    val stepCount: Int = 1,
    val secondsLeft: Int = 0,
    val totalSeconds: Int = 1,
    val isRunning: Boolean = false,
    val isCompleted: Boolean = false,
    val isCustomInterval: Boolean = false,
    val steps: List<TimerStepSpec> = emptyList(),
    val customExerciseId: String = "",
    val isBreathing: Boolean = false,
    val onOpenFullScreen: Boolean = false,
    val soundEnabled: Boolean = true
) {
    val progress: Float
        get() = ((totalSeconds - secondsLeft).toFloat() / totalSeconds.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)

    val formattedTime: String
        get() {
            val s = secondsLeft.coerceAtLeast(0)
            val m = s / 60
            val sec = s % 60
            return "%02d:%02d".format(m, sec)
        }
}

object ActiveTimerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    private val _state = MutableStateFlow(FloatingTimerSnapshot())
    val state: StateFlow<FloatingTimerSnapshot> = _state.asStateFlow()

    /** Optional hook so AppViewModel keeps its own built-in timerState synced if active. */
    @Volatile
    var onBuiltInAction: ((action: String) -> Unit)? = null

    /** Optional hook so MashyguuApp can reopen the exact timer screen when user taps the mini-bar. */
    @Volatile
    var onReopenRequested: (() -> Unit)? = null

    /** Optional hook invoked when a custom interval exercise finishes all steps. */
    @Volatile
    var onCustomCompleted: ((exerciseId: String, totalSec: Int, stepsCount: Int) -> Unit)? = null

    const val ACTION_TOGGLE = "com.example.timer.ACTION_TOGGLE"
    const val ACTION_RESTART = "com.example.timer.ACTION_RESTART"
    const val ACTION_NEXT = "com.example.timer.ACTION_NEXT"
    const val ACTION_CLOSE = "com.example.timer.ACTION_CLOSE"
    const val ACTION_TOGGLE_SOUND = "com.example.timer.ACTION_TOGGLE_SOUND"

    private fun playToneCue(toneType: Int, durationMs: Int = 140) {
        if (!_state.value.soundEnabled) return
        scope.launch(Dispatchers.Default) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
                try {
                    tg.startTone(toneType, durationMs)
                    delay((durationMs + 40).toLong())
                } finally {
                    tg.release()
                }
            }
        }
    }

    fun toggleSound(context: Context? = null) {
        _state.update { it.copy(soundEnabled = !it.soundEnabled) }
        if (context != null && _state.value.isActive) {
            syncServiceNotificationOnly(context.applicationContext)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _state.update { it.copy(soundEnabled = enabled) }
    }

    fun startOrUpdateBuiltIn(
        context: Context,
        title: String,
        stepTitle: String,
        stepIndex: Int,
        stepCount: Int,
        secondsLeft: Int,
        totalSeconds: Int,
        isRunning: Boolean,
        isCompleted: Boolean,
        isBreathing: Boolean
    ) {
        _state.value = FloatingTimerSnapshot(
            isActive = true,
            title = title,
            stepTitle = stepTitle,
            stepIndex = stepIndex,
            stepCount = stepCount.coerceAtLeast(1),
            secondsLeft = secondsLeft.coerceAtLeast(0),
            totalSeconds = totalSeconds.coerceAtLeast(1),
            isRunning = isRunning,
            isCompleted = isCompleted,
            isCustomInterval = false,
            isBreathing = isBreathing,
            soundEnabled = _state.value.soundEnabled
        )
        syncService(context)
    }

    fun startCustomInterval(
        context: Context,
        exerciseId: String,
        title: String,
        steps: List<TimerStepSpec>,
        startIndex: Int = 0
    ) {
        val safeSteps = steps.ifEmpty { listOf(TimerStepSpec(title.ifBlank { "Көнүгүү" }, 60)) }
        val idx = startIndex.coerceIn(0, safeSteps.lastIndex)
        val first = safeSteps[idx]
        val total = first.durationSec.coerceAtLeast(1)
        _state.value = FloatingTimerSnapshot(
            isActive = true,
            title = title,
            stepTitle = first.name,
            stepIndex = idx,
            stepCount = safeSteps.size,
            secondsLeft = total,
            totalSeconds = total,
            isRunning = true,
            isCompleted = false,
            isCustomInterval = true,
            steps = safeSteps,
            customExerciseId = exerciseId,
            soundEnabled = _state.value.soundEnabled
        )
        startInternalTicker(context.applicationContext)
        syncService(context)
    }

    fun handleAction(context: Context, action: String) {
        val st = _state.value
        if (!st.isActive) return
        if (!st.isCustomInterval) {
            onBuiltInAction?.invoke(action)
            if (action == ACTION_CLOSE) {
                dismiss(context)
            }
            return
        }
        when (action) {
            ACTION_TOGGLE -> {
                if (st.isCompleted) {
                    resetCurrent(context)
                } else {
                    val nextRun = !st.isRunning
                    _state.update { it.copy(isRunning = nextRun) }
                    if (nextRun) startInternalTicker(context.applicationContext) else stopInternalTicker()
                    syncService(context)
                }
            }
            ACTION_RESTART -> resetCurrent(context)
            ACTION_NEXT -> skipForward(context)
            ACTION_CLOSE -> dismiss(context)
            ACTION_TOGGLE_SOUND -> toggleSound(context)
        }
    }

    fun resetCurrent(context: Context) {
        val st = _state.value
        if (!st.isActive) return
        if (!st.isCustomInterval) {
            onBuiltInAction?.invoke(ACTION_RESTART)
            return
        }
        val safeSteps = st.steps.ifEmpty { listOf(TimerStepSpec(st.stepTitle.ifBlank { "Көнүгүү" }, 60)) }
        val idx = if (st.isCompleted) 0 else st.stepIndex.coerceIn(0, safeSteps.lastIndex)
        val step = safeSteps[idx]
        val total = step.durationSec.coerceAtLeast(1)
        _state.update {
            it.copy(
                stepIndex = idx,
                stepTitle = step.name,
                secondsLeft = total,
                totalSeconds = total,
                isCompleted = false,
                isRunning = true
            )
        }
        startInternalTicker(context.applicationContext)
        syncService(context)
    }

    fun skipForward(context: Context) {
        val st = _state.value
        if (!st.isActive) return
        if (!st.isCustomInterval) {
            onBuiltInAction?.invoke(ACTION_NEXT)
            return
        }
        val safeSteps = st.steps
        if (safeSteps.isEmpty()) return
        if (st.stepIndex < safeSteps.lastIndex) {
            val nextIdx = st.stepIndex + 1
            val nextStep = safeSteps[nextIdx]
            val total = nextStep.durationSec.coerceAtLeast(1)
            _state.update {
                it.copy(
                    stepIndex = nextIdx,
                    stepTitle = nextStep.name,
                    secondsLeft = total,
                    totalSeconds = total,
                    isCompleted = false,
                    isRunning = true
                )
            }
            startInternalTicker(context.applicationContext)
            syncService(context)
        } else {
            // Wrap or finish cleanly
            val first = safeSteps[0]
            val total = first.durationSec.coerceAtLeast(1)
            _state.update {
                it.copy(
                    stepIndex = 0,
                    stepTitle = first.name,
                    secondsLeft = total,
                    totalSeconds = total,
                    isCompleted = false,
                    isRunning = true
                )
            }
            startInternalTicker(context.applicationContext)
            syncService(context)
        }
    }

    fun adjustSeconds(context: Context, deltaSec: Int) {
        val st = _state.value
        if (!st.isActive || !st.isCustomInterval || st.isCompleted) return
        val nextLeft = (st.secondsLeft + deltaSec).coerceAtLeast(1)
        val nextTotal = maxOf(st.totalSeconds, nextLeft)
        _state.update { it.copy(secondsLeft = nextLeft, totalSeconds = nextTotal) }
        syncServiceNotificationOnly(context.applicationContext)
    }

    fun dismiss(context: Context) {
        stopInternalTicker()
        _state.value = FloatingTimerSnapshot(isActive = false)
        stopService(context)
    }

    private fun startInternalTicker(appContext: Context) {
        stopInternalTicker()
        tickJob = scope.launch {
            while (true) {
                delay(1000L)
                val st = _state.value
                if (!st.isActive || !st.isCustomInterval || !st.isRunning || st.isCompleted) break
                if (st.secondsLeft > 1) {
                    val nextSec = st.secondsLeft - 1
                    _state.update { it.copy(secondsLeft = nextSec) }
                    if (nextSec in 1..3) {
                        playToneCue(ToneGenerator.TONE_PROP_BEEP, 120)
                    }
                    syncServiceNotificationOnly(appContext)
                } else {
                    val steps = st.steps
                    if (st.stepIndex < steps.lastIndex) {
                        val nextIdx = st.stepIndex + 1
                        val nextStep = steps[nextIdx]
                        val nextTotal = nextStep.durationSec.coerceAtLeast(1)
                        _state.update {
                            it.copy(
                                stepIndex = nextIdx,
                                stepTitle = nextStep.name,
                                secondsLeft = nextTotal,
                                totalSeconds = nextTotal
                            )
                        }
                        playToneCue(ToneGenerator.TONE_PROP_BEEP2, 260)
                        syncServiceNotificationOnly(appContext)
                    } else {
                        _state.update { it.copy(secondsLeft = 0, isRunning = false, isCompleted = true) }
                        playToneCue(ToneGenerator.TONE_PROP_ACK, 420)
                        onCustomCompleted?.invoke(
                            st.customExerciseId,
                            steps.sumOf { it.durationSec.coerceAtLeast(1) },
                            steps.size
                        )
                        syncService(appContext)
                        break
                    }
                }
            }
        }
    }

    private fun stopInternalTicker() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun syncService(context: Context) {
        val st = _state.value
        val appCtx = context.applicationContext
        if (!st.isActive || (!st.isRunning && st.isCompleted)) {
            stopService(appCtx)
            return
        }
        val intent = Intent(appCtx, WorkoutTimerService::class.java).apply {
            action = WorkoutTimerService.ACTION_SYNC
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(appCtx, intent)
            } else {
                appCtx.startService(intent)
            }
        }
    }

    private fun syncServiceNotificationOnly(appContext: Context) {
        val intent = Intent(appContext, WorkoutTimerService::class.java).apply {
            action = WorkoutTimerService.ACTION_UPDATE_ONLY
        }
        runCatching { appContext.startService(intent) }
    }

    private fun stopService(context: Context) {
        runCatching {
            context.applicationContext.stopService(
                Intent(context.applicationContext, WorkoutTimerService::class.java)
            )
        }
    }
}
