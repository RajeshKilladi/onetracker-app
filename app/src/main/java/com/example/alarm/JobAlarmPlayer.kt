package com.example.alarm

import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages phone-like audible alarm ringing and vibration patterns for Job Reminders.
 * Rings alarm audio on loop, pulses the vibrator, and provides prompt state for the UI.
 */
object JobAlarmPlayer {

    private val _activeAlarm = MutableStateFlow<RingingAlarmData?>(null)
    val activeAlarm: StateFlow<RingingAlarmData?> = _activeAlarm.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var autoSilenceRunnable: Runnable? = null

    @Synchronized
    fun startRinging(
        context: Context,
        jobId: Long,
        jobTitle: String,
        reason: String,
        scheduledTimeMillis: Long
    ) {
        stopRinging(context)

        _activeAlarm.value = RingingAlarmData(
            jobId = jobId,
            jobTitle = jobTitle,
            reason = reason,
            scheduledTimeMillis = scheduledTimeMillis
        )

        // 1. Play looping alarm sound through the alarm audio stream
        try {
            var soundUri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (soundUri == null) {
                soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }
            if (soundUri == null) {
                soundUri = Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.work_block_chime}")
            }

            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, soundUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            // Fallback to embedded raw chime audio
            try {
                mediaPlayer = MediaPlayer.create(context, R.raw.work_block_chime)?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    start()
                }
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }

        // 2. Pulse vibration pattern
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            val pattern = longArrayOf(0, 800, 500, 800, 500, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0)) // 0 repeats
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 3. Auto-silence safety timer after 2 minutes so device battery is preserved
        autoSilenceRunnable = Runnable {
            stopRinging(context)
        }
        mainHandler.postDelayed(autoSilenceRunnable!!, 120_000L)
    }

    @Synchronized
    fun stopRinging(context: Context) {
        _activeAlarm.value = null

        autoSilenceRunnable?.let { mainHandler.removeCallbacks(it) }
        autoSilenceRunnable = null

        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
