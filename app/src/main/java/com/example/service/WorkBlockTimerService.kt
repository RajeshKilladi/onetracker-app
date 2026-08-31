package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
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
import com.example.data.local.model.WorkBlockSession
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
import kotlin.math.abs

/**
 * Formats seconds into a standard string representation for Work Block timer displays:
 * - Non-negative time: "MM:SS" (e.g. "24:00", "00:00")
 * - Negative / Overtime: "-M:SS" (e.g. "-0:05", "-0:47", "-5:00")
 */
fun formatWorkBlockTime(remainingSeconds: Int): String {
    return if (remainingSeconds < 0) {
        val absSec = abs(remainingSeconds)
        val minutes = absSec / 60
        val seconds = absSec % 60
        String.format("-%d:%02d", minutes, seconds)
    } else {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        String.format("%02d:%02d", minutes, seconds)
    }
}

/**
 * Foreground Service that maintains the active Work Block countdown timer accurately
 * even when the app is in the background or device screen is locked.
 *
 * It manages:
 * - Real-time tick countdown (1 second increments)
 * - State synchronization with Room Database
 * - Persistent notification with countdown and cycle indicator
 * - Custom chime and vibration triggers when an interval reaches 0:00 without auto-advancing
 * - Unattended interval repeat chime every 10 seconds of overtime
 * - 5-minute auto-pause when unattended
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
        const val CHANNEL_ID_ALERTS_OLD = "work_block_timer_alerts"
        const val CHANNEL_ID_ALERTS = "work_block_timer_alerts_v2"
        const val NOTIFICATION_ID_RUNNING = 1001
        const val NOTIFICATION_ID_ALERT = 1002

        const val ACTION_START = "com.example.service.ACTION_START"
        const val ACTION_PAUSE = "com.example.service.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.service.ACTION_RESUME"
        const val ACTION_ACKNOWLEDGE = "com.example.service.ACTION_ACKNOWLEDGE"
        const val ACTION_ABANDON = "com.example.service.ACTION_ABANDON"
        const val ACTION_STOP = "com.example.service.ACTION_STOP"

        const val EXTRA_SESSION_ID = "extra_session_id"

        // 5 minutes = 300 seconds maximum unattended overtime threshold
        const val MAX_UNATTENDED_OVERTIME_SECONDS = 300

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
                    startForeground(
                        NOTIFICATION_ID_RUNNING,
                        buildRunningNotification("Starting Work Block...", 0, 1, WorkBlockIntervalType.FOCUS, false)
                    )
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
                    // Waiting for user acknowledgment: count into negative overtime
                    val currentRemaining = session.remainingSecondsInInterval
                    val newRemaining = currentRemaining - 1

                    if (abs(newRemaining) >= MAX_UNATTENDED_OVERTIME_SECONDS) {
                        // 5 minutes (300 seconds) unattended without acknowledgment:
                        // Stop repeating chime and auto-pause session preserving interval/cycle state
                        val pausedSeconds = -MAX_UNATTENDED_OVERTIME_SECONDS
                        repository.pauseSession(currentSessionId, pausedSeconds)
                        val pausedSession = session.copy(
                            status = WorkBlockSessionStatus.PAUSED.name,
                            remainingSecondsInInterval = pausedSeconds
                        )
                        updateNotificationForSession(pausedSession)
                        notificationManager.cancel(NOTIFICATION_ID_ALERT)
                    } else {
                        // Overtime ticking within 5 minutes: update state and persistent notification
                        repository.updateSessionState(
                            sessionId = currentSessionId,
                            remainingSeconds = newRemaining,
                            awaitingAcknowledgment = true
                        )
                        val updated = session.copy(
                            remainingSecondsInInterval = newRemaining,
                            awaitingAcknowledgment = true
                        )
                        updateNotificationForSession(updated)

                        // Repeat chime every 10 seconds of overtime
                        if (abs(newRemaining) % 10 == 0) {
                            triggerIntervalCompleteAlert(updated)
                        }
                    }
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
        // Stop any active repeat alert chime immediately
        notificationManager.cancel(NOTIFICATION_ID_ALERT)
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
            // Dismiss alert notification and stop repeating chime immediately
            notificationManager.cancel(NOTIFICATION_ID_ALERT)
            when (repository.acknowledgeAndAdvance(currentSessionId)) {
                is AdvanceOutcome.NextInterval -> {
                    // Continue timer for next interval (overtime discarded)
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
            notificationManager.cancel(NOTIFICATION_ID_ALERT)
            repository.abandonSession(currentSessionId)
            stopTimerAndService()
        }
    }

    private fun stopTimerAndService() {
        isRunning = false
        timerJob?.cancel()
        notificationManager.cancel(NOTIFICATION_ID_ALERT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun updateNotificationForSession(session: WorkBlockSession) {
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
        val timeString = formatWorkBlockTime(remainingSeconds)

        val contentText = if (isPaused && awaitingAcknowledgment) {
            "Cycle $cycleIndex ${intervalType.name} Complete · PAUSED ($timeString) · Tap to Acknowledge"
        } else if (awaitingAcknowledgment) {
            "Cycle $cycleIndex ${intervalType.name} Complete · $timeString · Tap to Acknowledge"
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

            if (isPaused) {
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

    private fun triggerIntervalCompleteAlert(session: WorkBlockSession) {
        // Direct custom chime sound & vibration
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

        val timeString = formatWorkBlockTime(session.remainingSecondsInInterval)
        val alertNotification = NotificationCompat.Builder(this, CHANNEL_ID_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Cycle $cycleIndex $intervalType Complete! ($timeString)")
            .setContentText("Tap to acknowledge and start $nextTypeDesc")
            .setContentIntent(contentIntent)
            .addAction(android.R.drawable.ic_media_play, "Acknowledge & Continue", ackIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOnlyAlertOnce(false)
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
            // Direct playback of custom work_block_chime.mp3
            val mediaPlayer = MediaPlayer.create(applicationContext, R.raw.work_block_chime)
            mediaPlayer?.setOnCompletionListener { mp ->
                try {
                    mp.stop()
                    mp.release()
                } catch (_: Exception) {}
            }
            mediaPlayer?.start()
        } catch (_: Exception) {
            // Ignore if audio device is unavailable
        }

        try {
            // Vibrate device
            val vibrationPattern = longArrayOf(0, 500, 200, 500)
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

            // Remove legacy channel with default system sound so custom sound takes effect
            try {
                notificationManager.deleteNotificationChannel(CHANNEL_ID_ALERTS_OLD)
            } catch (_: Exception) {}

            val soundUri = Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${packageName}/${R.raw.work_block_chime}")
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val alertsChannel = NotificationChannel(
                CHANNEL_ID_ALERTS,
                "Work Block Interval Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sound and vibration alerts when focus or rest intervals complete"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setSound(soundUri, audioAttributes)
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
