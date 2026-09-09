package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import com.example.data.local.model.JobEntity

/**
 * Handles scheduling, canceling, and rescheduling Android system alarms for jobs.
 * Uses AlarmManager.setAlarmClock for high-priority, clock-alarm grade prompt reliability.
 */
object JobAlarmScheduler {

    private const val TAG = "JobAlarmScheduler"

    fun scheduleAlarm(
        context: Context,
        jobId: Long,
        jobTitle: String,
        reminderTimeMillis: Long,
        reason: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val triggerIntent = Intent(context, JobAlarmReceiver::class.java).apply {
            action = JobAlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(JobAlarmReceiver.EXTRA_JOB_ID, jobId)
            putExtra(JobAlarmReceiver.EXTRA_JOB_TITLE, jobTitle)
            putExtra(JobAlarmReceiver.EXTRA_REMINDER_REASON, reason)
            putExtra(JobAlarmReceiver.EXTRA_SCHEDULED_TIME, reminderTimeMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            jobId.toInt(),
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            action = JobAlarmReceiver.ACTION_OPEN_JOB
            putExtra(JobAlarmReceiver.EXTRA_JOB_ID, jobId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val showPendingIntent = PendingIntent.getActivity(
            context,
            jobId.toInt() + 100000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(reminderTimeMillis, showPendingIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, reminderTimeMillis, pendingIntent)
            }
            Log.d(TAG, "Scheduled alarm clock for job $jobId at $reminderTimeMillis")
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission restricted, falling back to setAndAllowWhileIdle", e)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTimeMillis, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, reminderTimeMillis, pendingIntent)
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to schedule fallback alarm", ex)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm for job $jobId", e)
        }
    }

    fun cancelAlarm(context: Context, jobId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val triggerIntent = Intent(context, JobAlarmReceiver::class.java).apply {
            action = JobAlarmReceiver.ACTION_TRIGGER_ALARM
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            jobId.toInt(),
            triggerIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled alarm for job $jobId")
        }
    }

    fun rescheduleAll(context: Context, jobs: List<JobEntity>) {
        val now = System.currentTimeMillis()
        jobs.filter { it.reminderTimeMillis != null && it.reminderTimeMillis > now && !it.isReminderFired }
            .forEach { job ->
                scheduleAlarm(
                    context = context,
                    jobId = job.id,
                    jobTitle = job.title,
                    reminderTimeMillis = job.reminderTimeMillis!!,
                    reason = job.reminderReason ?: ""
                )
            }
    }
}
