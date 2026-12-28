package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R

/**
 * Foreground Service keeping the active exercise timer running cleanly when the user
 * minimizes the app or switches to another app, with ongoing controls:
 * - Кайра баштоо (Restart)
 * - Пауза / Старт (Play / Pause)
 * - Алдыга (Next Step)
 */
class WorkoutTimerService : Service() {
    companion object {
        const val CHANNEL_ID = "workout_timer_ongoing_v1"
        const val NOTIFICATION_ID = 4208
        const val ACTION_SYNC = "com.example.timer.SERVICE_SYNC"
        const val ACTION_UPDATE_ONLY = "com.example.timer.SERVICE_UPDATE_ONLY"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action.orEmpty()
        when (action) {
            ActiveTimerController.ACTION_TOGGLE,
            ActiveTimerController.ACTION_RESTART,
            ActiveTimerController.ACTION_NEXT,
            ActiveTimerController.ACTION_CLOSE -> {
                ActiveTimerController.handleAction(this, action)
            }
        }

        val snapshot = ActiveTimerController.state.value
        if (!snapshot.isActive) {
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(snapshot)
        if (action == ACTION_UPDATE_ONLY) {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        } else {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }.onFailure {
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIFICATION_ID, notification)
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(snapshot: FloatingTimerSnapshot): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val restartPending = serviceActionPending(ActiveTimerController.ACTION_RESTART, 101)
        val togglePending = serviceActionPending(ActiveTimerController.ACTION_TOGGLE, 102)
        val nextPending = serviceActionPending(ActiveTimerController.ACTION_NEXT, 103)

        val titleText = "${snapshot.formattedTime}  •  ${snapshot.stepTitle.ifBlank { snapshot.title }}"
        val subText = if (snapshot.stepCount > 1) {
            "${snapshot.title} (${snapshot.stepIndex + 1}/${snapshot.stepCount})"
        } else {
            snapshot.title
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(if (snapshot.isRunning) R.drawable.ic_timer_play else R.drawable.ic_timer_pause)
            .setContentTitle(titleText)
            .setContentText(subText)
            .setContentIntent(openPending)
            .setOngoing(snapshot.isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setProgress(snapshot.totalSeconds.coerceAtLeast(1), snapshot.totalSeconds - snapshot.secondsLeft, false)
            .addAction(R.drawable.ic_timer_restart, "Кайра", restartPending)
            .addAction(
                if (snapshot.isRunning) R.drawable.ic_timer_pause else R.drawable.ic_timer_play,
                if (snapshot.isRunning) "Пауза" else "Старт",
                togglePending
            )
            .addAction(R.drawable.ic_timer_next, "Алдыга", nextPending)
            .build()
    }

    private fun serviceActionPending(action: String, reqCode: Int): PendingIntent {
        val intent = Intent(this, WorkoutTimerService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Көнүгүү таймери",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Көнүгүү убактысын жана башкаруу баскычтарын көрсөтөт"
                    setShowBadge(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun stopForegroundSafely() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }
}
