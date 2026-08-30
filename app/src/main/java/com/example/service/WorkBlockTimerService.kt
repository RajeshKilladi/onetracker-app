package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.model.WorkBlockIntervalType
import com.example.data.local.model.WorkBlockSessionStatus
import com.example.data.local.repository.AdvanceOutcome
import com.example.data.local.repository.WorkBlockRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground Service that maintains the active Work Block countdown timer accurately
 * even when the app is in the background or device screen is locked.
 *
 * It manages:
 * - Real-time tick countdown (1 second increments)
 * - State synchronization with Room Database
 * - Persistent notification with countdown and cycle indicator
 * - Sound and vibration triggers when an interval reaches 0:00 without auto-advancing
 * - Acknowledgment handling to proceed to the next interval
 */
class WorkBlockTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var timerJob: Job? = null

    private lateinit var repository: WorkBlockRepository
    private lateinit var notificationManager: NotificationManager

    private var currentSessionId: Long = -1L
    private var isRunning: Boolean = false

    companion object {
        const val CHANNEL_ID_RUNNING = "work_block_timer_running"
        const val CHANNEL_ID_ALERTS = "work_block_timer_alerts"
        const val NOTIFICATION_ID_RUNNING = 1001
        const val NOTIFICATION_ID_ALERT = 1002

        const val ACTION_START = "com.example.service.ACTION_START"
        const val ACTION_PAUSE = "com.example.service.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.service.ACTION_RESUME"
        const val ACTION_ACKNOWLEDGE = "com.example.service.ACTION_ACKNOWLEDGE"
        const val ACTION_ABANDON = "com.example.service.ACTION_ABANDON"
        const val ACTION_STOP = "com.example.service.ACTION_STOP"

        const val EXTRA_SESSION_ID = "extra_session_id"

        fun startSession(context: Context, sessionId: Long) {
            val intent = Intent(context, WorkBlockTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SESSION_ID, sessionId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pauseSession(context: Context) {
            val intent = Intent(context, WorkBlockTimerService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun resumeSession(context: Context) {
            val intent = Intent(context, WorkBlockTimerService::class.java).apply {
                action = ACTION_RESUME
            }
            context.startService(intent)
        }

        fun acknowledgeInterval(context: Context) {
            val intent = Intent(context, WorkBlockTimerService::class.java).apply {
                action = ACTION_ACKNOWLEDGE
            }
            context.startService(intent)
        }

        fun abandonSession(context: Context) {
            val intent = Intent(context, WorkBlockTimerService::class.java).apply {
                action = ACTION_ABANDON
            }
            context.startService(intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, WorkBlockTimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(applicationContext)
        repository = WorkBlockRepository(db.workBlockTemplateDao(), db.workBlockSessionDao())
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                if (sessionId > 0) {
                    currentSessionId = sessionId
                    startForeground(NOTIFICATION_ID_RUNNING, buildRunningNotification("Starting Work Block...", 0, 1, WorkBlockIntervalType.FOCUS, false))
                    startTimerLoop()
                }
            }
            ACTION_PAUSE -> {
                pauseTimer()
            }
            ACTION_RESUME -> {
                resumeTimer()
            }
            ACTION_ACKNOWLEDGE -> {
                handleAcknowledge()
            }
            ACTION_ABANDON -> {
                handleAbandon()
            }
            ACTION_STOP -> {
                stopTimerAndService()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        isRunning = true
        timerJob = serviceScope.launch {
            while (isActive && isRunning) {
                delay(1000L)
                val session = repository.getSessionByIdOnce(currentSessionId)
                if (session == null || session.status != WorkBlockSessionStatus.IN_PROGRESS.name) {
                    if (session?.status == WorkBlockSessionStatus.PAUSED.name) {
                        // Paused, update notification
                        updateNotificationForSession(session)
                    } else {
                        stopTimerAndService()
                    }
                    continue
                }

                if (session.awaitingAcknowledgment) {
                    // Waiting for user to acknowledge
                    updateNotificationForSession(session)
                    continue
                }

                val currentRemaining = session.remainingSecondsInInterval
                if (currentRemaining > 1) {
                    val newRemaining = currentRemaining - 1
                    repository.updateSessionState(
                        sessionId = currentSessionId,
                        remainingSeconds = newRemaining,
                        awaitingAcknowledgment = false
                    )
                    val updated = session.copy(remainingSecondsInInterval = newRemaining)
                    updateNotificationForSession(updated)
                } else {
                    // Interval reached 0:00!
                    repository.updateSessionState(
                        sessionId = currentSessionId,
                        remainingSeconds = 0,
                        awaitingAcknowledgment = true
                    )
                    val updated = session.copy(
                        remainingSecondsInInterval = 0,
                        awaitingAcknowledgment = true
                    )
                    updateNotificationForSession(updated)
                    triggerIntervalCompleteAlert(updated)
                }
            }
        }
    }

    private fun pauseTimer() {
        isRunning = false
        timerJob?.cancel()
        serviceScope.launch {
            val session = repository.getSessionByIdOnce(currentSessionId)
            if (session != null) {
                repository.pauseSession(currentSessionId, session.remainingSecondsInInterval)
                val updated = session.copy(status = WorkBlockSessionStatus.PAUSED.name)
                updateNotificationForSession(updated)
            }
        }
    }

    private fun resumeTimer() {
        serviceScope.launch {
            repository.resumeSession(currentSessionId)
            startTimerLoop()
        }
    }

    private fun handleAcknowledge() {
        serviceScope.launch {
            // Dismiss alert notification
            notificationManager.cancel(NOTIFICATION_ID_ALERT)
            when (val outcome = repository.acknowledgeAndAdvance(currentSessionId)) {
                is AdvanceOutcome.NextInterval -> {
                    // Continue timer for next interval
                    startTimerLoop()
                }
                is AdvanceOutcome.SessionCompleted -> {
                    // All 5 cycles completed!
                    triggerWorkBlockCompletedNotification()
                    stopTimerAndService()
                }
            }
        }
    }

    private fun handleAbandon() {
        serviceScope.launch {
            repository.abandonSession(currentSessionId)
            stopTimerAndService()
        }
    }

    private fun stopTimerAndService() {
        isRunning = false
        timerJob?.cancel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun updateNotificationForSession(session: com.example.data.local.model.WorkBlockSession) {
        val intervalType = try {
            WorkBlockIntervalType.valueOf(session.currentIntervalType)
        } catch (_: Exception) {
            WorkBlockIntervalType.FOCUS
        }
        val isPaused = session.status == WorkBlockSessionStatus.PAUSED.name
        val notification = buildRunningNotification(
            title = "Work Block Session",
            remainingSeconds = session.remainingSecondsInInterval,
            cycleIndex = session.currentCycleIndex,
            intervalType = intervalType,
            isPaused = isPaused,
            awaitingAcknowledgment = session.awaitingAcknowledgment
        )
        notificationManager.notify(NOTIFICATION_ID_RUNNING, notification)
    }

    private fun buildRunningNotification(
        title: String,
        remainingSeconds: Int,
        cycleIndex: Int,
        intervalType: WorkBlockIntervalType,
        isPaused: Boolean,
        awaitingAcknowledgment: Boolean = false
    ): Notification {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        val timeString = String.format("%02d:%02d", minutes, seconds)

        val contentText = if (awaitingAcknowledgment) {
            "Cycle $cycleIndex ${intervalType.name} Complete · Tap to Acknowledge"
        } else if (isPaused) {
            "Cycle $cycleIndex of 5 · ${intervalType.name} · PAUSED ($timeString)"
        } else {
            "Cycle $cycleIndex of 5 · ${intervalType.name} · $timeString remaining"
        }

        // Tap to open app
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID_RUNNING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Work Block · Cycle $cycleIndex")
            .setContentText(contentText)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        // Actions
        if (awaitingAcknowledgment) {
            val ackIntent = PendingIntent.getService(
                this,
                1,
                Intent(this, WorkBlockTimerService::class.java).apply { action = ACTION_ACKNOWLEDGE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_play, "Acknowledge & Continue", ackIntent)
        } else if (isPaused) {
            val resumeIntent = PendingIntent.getService(
                this,
                2,
                Intent(this, WorkBlockTimerService::class.java).apply { action = ACTION_RESUME },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_play, "Resume", resumeIntent)
        } else {
            val pauseIntent = PendingIntent.getService(
                this,
                3,
                Intent(this, WorkBlockTimerService::class.java).apply { action = ACTION_PAUSE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_pause, "Pause", pauseIntent)
        }

        return builder.build()
    }

    private fun triggerIntervalCompleteAlert(session: com.example.data.local.model.WorkBlockSession) {
        // Sound & Vibration
        triggerAlertFeedback()

        val intervalType = session.currentIntervalType
        val cycleIndex = session.currentCycleIndex
        val nextTypeDesc = if (intervalType == WorkBlockIntervalType.FOCUS.name) {
            if (cycleIndex == 5) "Work Block Complete!" else "Rest Interval"
        } else {
            "Cycle ${cycleIndex + 1} Focus Interval"
        }

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val ackIntent = PendingIntent.getService(
            this,
            4,
            Intent(this, WorkBlockTimerService::class.java).apply { action = ACTION_ACKNOWLEDGE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alertNotification = NotificationCompat.Builder(this, CHANNEL_ID_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Cycle $cycleIndex $intervalType Complete!")
            .setContentText("Tap to acknowledge and start $nextTypeDesc")
            .setContentIntent(contentIntent)
            .addAction(android.R.drawable.ic_media_play, "Acknowledge & Continue", ackIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_ALERT, alertNotification)
    }

    private fun triggerWorkBlockCompletedNotification() {
        triggerAlertFeedback()
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val completeNotification = NotificationCompat.Builder(this, CHANNEL_ID_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🎉 Work Block Completed!")
            .setContentText("Congratulations! You completed all 5 cycles (120 min focus).")
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_ALERT, completeNotification)
    }

    private fun triggerAlertFeedback() {
        try {
            // Play notification sound
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(applicationContext, soundUri)
            ringtone?.play()
        } catch (_: Exception) {
            // Ignore if audio is muted/unavailable
        }

        try {
            // Vibrate device
            val vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(vibrationPattern, -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(vibrationPattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(vibrationPattern, -1)
                }
            }
        } catch (_: Exception) {
            // Ignore if vibration unsupported
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val runningChannel = NotificationChannel(
                CHANNEL_ID_RUNNING,
                "Active Work Block Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing persistent status of active Work Block sessions"
                setShowBadge(false)
            }

            val alertsChannel = NotificationChannel(
                CHANNEL_ID_ALERTS,
                "Work Block Interval Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sound and vibration alerts when focus or rest intervals complete"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }

            notificationManager.createNotificationChannel(runningChannel)
            notificationManager.createNotificationChannel(alertsChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
