package com.amine.anvil.ui.session

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.amine.anvil.AnvilApp
import com.amine.anvil.MainActivity
import com.amine.anvil.R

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
 * Buzzes and posts a notification when rest is up.
 *
 * The countdown itself lives on a wall-clock deadline in the ViewModel, so
 * leaving the app and coming back shows the right number rather than a timer
 * that quietly paused itself.
 */
object RestAlarm {

    fun fire(context: Context) {
        vibrate(context)
        notify(context)
    }

    fun cancel(context: Context) {
        NotificationManagerCompatSafe(context)?.cancel(NOTIFICATION_ID)
    }

    private fun vibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        } ?: return
        // Two short pulses: distinct from a message buzz without being a siren.
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1)
        )
    }

    private fun notify(context: Context) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, AnvilApp.REST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_anvil)
            .setContentTitle(context.getString(R.string.rest_done_title))
            .setContentText(context.getString(R.string.rest_done_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompatSafe(context)?.notify(NOTIFICATION_ID, notification)
    }

    @Suppress("FunctionName")
    private fun NotificationManagerCompatSafe(context: Context): NotificationManager? =
        context.getSystemService(NotificationManager::class.java)

    private const val NOTIFICATION_ID = 4711
}
