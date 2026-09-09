package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver responsible for receiving alarm triggers from AlarmManager,
 * firing audio alarms, displaying high-priority notifications with actions,
 * and handling dismissal and device reboot rescheduling.
 */
class JobAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.ACTION_TRIGGER_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.ACTION_DISMISS_ALARM"
        const val ACTION_OPEN_JOB = "com.example.ACTION_OPEN_JOB"

        const val EXTRA_JOB_ID = "extra_job_id"
        const val EXTRA_JOB_TITLE = "extra_job_title"
        const val EXTRA_REMINDER_REASON = "extra_reminder_reason"
        const val EXTRA_SCHEDULED_TIME = "extra_scheduled_time"

        private const val CHANNEL_ID = "job_alarm_channel_v2"
        private const val TAG = "JobAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        Log.d(TAG, "onReceive action: $action")

        when (action) {
            ACTION_TRIGGER_ALARM -> {
                val jobId = intent.getLongExtra(EXTRA_JOB_ID, -1L)
                if (jobId == -1L) return
                val jobTitle = intent.getStringExtra(EXTRA_JOB_TITLE) ?: "Job Reminder"
                val reason = intent.getStringExtra(EXTRA_REMINDER_REASON) ?: ""
                val scheduledTime = intent.getLongExtra(EXTRA_SCHEDULED_TIME, System.currentTimeMillis())

                // 1. Play phone-grade audible alarm and vibration pattern
                JobAlarmPlayer.startRinging(
                    context = context,
                    jobId = jobId,
                    jobTitle = jobTitle,
                    reason = reason,
                    scheduledTimeMillis = scheduledTime
                )

                // 2. Post high-priority notification with dismiss and view actions
                showAlarmNotification(context, jobId, jobTitle, reason)

                // 3. Mark reminder as fired in database
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getInstance(context)
                        db.jobDao().markReminderFired(jobId)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error marking reminder fired in DB", e)
                    }
                }
            }

            ACTION_DISMISS_ALARM -> {
                val jobId = intent.getLongExtra(EXTRA_JOB_ID, -1L)
                Log.d(TAG, "Dismissing alarm for job $jobId")
                JobAlarmPlayer.stopRinging(context)
                if (jobId != -1L) {
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(jobId.toInt())
                }
            }

            ACTION_OPEN_JOB -> {
                val jobId = intent.getLongExtra(EXTRA_JOB_ID, -1L)
                JobAlarmPlayer.stopRinging(context)
                if (jobId != -1L) {
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(jobId.toInt())
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                Log.d(TAG, "Device rebooted. Rescheduling all upcoming alarms...")
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getInstance(context)
                        val upcoming = db.jobDao().getUpcomingAlarmJobs(System.currentTimeMillis())
                        JobAlarmScheduler.rescheduleAll(context, upcoming)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error rescheduling alarms on boot", e)
                    }
                }
            }
        }
    }

    private fun showAlarmNotification(
        context: Context,
        jobId: Long,
        jobTitle: String,
        reason: String
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create high-importance alarm notification channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alarmSound: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.work_block_chime}")

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Job Alarms & Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority sound alarms for job deadlines and follow-ups"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 500, 800, 500, 800)
                setSound(alarmSound, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // PendingIntent to Dismiss Alarm
        val dismissIntent = Intent(context, JobAlarmReceiver::class.java).apply {
            action = ACTION_DISMISS_ALARM
            putExtra(EXTRA_JOB_ID, jobId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            jobId.toInt() + 200000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // PendingIntent to Open App & View Job
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_JOB
            putExtra(EXTRA_JOB_ID, jobId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            jobId.toInt() + 300000,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reasonDisplay = if (reason.isNotBlank()) "Reminder: $reason" else "Scheduled alarm for $jobTitle"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⏰ Job Alarm: $jobTitle")
            .setContentText(reasonDisplay)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("⏰ Job Alarm: $jobTitle")
                    .bigText("$reasonDisplay\n\nTap 'Dismiss Alarm' to silence sound.")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openAppPendingIntent)
            .setFullScreenIntent(openAppPendingIntent, true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss Alarm", dismissPendingIntent)
            .addAction(android.R.drawable.ic_menu_view, "Open Job", openAppPendingIntent)
            .build()

        notificationManager.notify(jobId.toInt(), notification)
    }
}
