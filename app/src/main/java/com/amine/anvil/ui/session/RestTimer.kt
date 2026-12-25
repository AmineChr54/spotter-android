package com.amine.anvil.ui.session

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.amine.anvil.AnvilApp
import com.amine.anvil.R
import com.amine.anvil.resumeIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Immutable snapshot of the rest countdown, derived from a wall-clock deadline. */
data class RestState(
    val endsAt: Long? = null,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
) {
    val isRunning: Boolean get() = endsAt != null && remainingSeconds > 0
    val progress: Float
        get() = if (totalSeconds <= 0) 0f
        else (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
}

/**
 * Alerts you when rest is up: a long buzz, a chime in the headphones, a
 * notification, and Spotter itself coming to the front.
 *
 * It runs from a system alarm, not from the ViewModel, because Android freezes
 * the app's own timers while another app is on screen.
 */
object RestAlarm {

    private const val NOTIFICATION_ID = 4711
    private const val BUZZ_MS = 2000L
    private const val RATE = 44_100

    fun schedule(context: Context, endsAt: Long) {
        val show = PendingIntent.getActivity(context, 42, context.resumeIntent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        context.getSystemService(AlarmManager::class.java)
            .setAlarmClock(AlarmManager.AlarmClockInfo(endsAt, show), alarmIntent(context))
    }

    /** Drops a pending alarm and clears an alert that is already showing. */
    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context))
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    private fun alarmIntent(context: Context) = PendingIntent.getBroadcast(
        context, 44, Intent(context, RestReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal suspend fun fire(app: AnvilApp) {
        // The workout can be finished or deleted while the alarm is pending.
        val workout = app.getSharedPreferences("rest", 0).getLong("workout", -1L)
        if (app.repository.activeWorkout().first()?.id != workout) return
        buzz(app, BUZZ_MS)
        notify(app)
        // Android only lets a background app open itself with this permission.
        val busy = isTalking(app)
        if (!busy && app.settings.openAfterRest.first() && Settings.canDrawOverlays(app)) {
            app.startActivity(app.resumeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        if (!busy && app.settings.headphoneChime.first()) runCatching { chime(app) }
    }

    /** On a call, or another app is recording, such as a voice chat or dictation. */
    private fun isTalking(context: Context): Boolean {
        val audio = context.getSystemService(AudioManager::class.java)
        return audio.mode != AudioManager.MODE_NORMAL || audio.activeRecordingConfigurations.isNotEmpty()
    }

    /** Alarm usage, because Android drops ordinary vibrations from background apps. */
    fun buzz(context: Context, millis: Long) {
        context.getSystemService(VibratorManager::class.java).defaultVibrator.vibrate(
            VibrationEffect.createOneShot(millis, 255),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
        )
    }

    /** Three rising beeps, only if headphones are connected. Never the phone speaker. */
    private suspend fun chime(context: Context) {
        val headphones = context.getSystemService(AudioManager::class.java)
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in HEADPHONES } ?: return
        val samples = beeps()
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        try {
            track.write(samples, 0, samples.size)
            if (!track.setPreferredDevice(headphones)) return
            track.play()
            delay(samples.size * 1000L / RATE + 400)
        } finally {
            track.release()
        }
    }

    private fun beeps(): ShortArray {
        val lead = RATE * 3 / 10 // Bluetooth swallows the first moments of a new sound.
        val beep = RATE / 4
        val gap = RATE / 10
        val out = ShortArray(lead + 3 * (beep + gap))
        listOf(660.0, 880.0, 1175.0).forEachIndexed { n, hz ->
            for (i in 0 until beep) {
                val fade = min(1.0, min(i, beep - i) / (RATE * .01))
                out[lead + n * (beep + gap) + i] = (sin(2 * PI * hz * i / RATE) * fade * 22_000).toInt().toShort()
            }
        }
        return out
    }

    private val HEADPHONES = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
    )

    private fun notify(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(context, 42, context.resumeIntent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, AnvilApp.REST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_anvil)
            .setContentTitle(context.getString(R.string.rest_done_title))
            .setContentText(context.getString(R.string.rest_done_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }
}

class RestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { RestAlarm.fire(context.applicationContext as AnvilApp) } finally { pending.finish() }
        }
    }
}
