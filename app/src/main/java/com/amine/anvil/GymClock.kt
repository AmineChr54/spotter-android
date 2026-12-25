package com.amine.anvil

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationCompat
import androidx.lifecycle.lifecycleScope
import com.amine.anvil.data.db.WorkoutEntity
import com.amine.anvil.domain.DayType
import kotlinx.coroutines.launch

internal fun Context.resumeIntent() = Intent(this, MainActivity::class.java)
    .setAction("anvil.TRAIN")
    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

// Only the explicit Start action has a PendingIntent for this private activity.
class WidgetStartActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            (application as AnvilApp).repository.startOrResume()
            startActivity(resumeIntent())
            finish()
        }
    }
}

internal object GymClock {
    private const val CHANNEL = "workout_time"
    private const val ID = 202610

    fun sync(app: AnvilApp, active: WorkoutEntity?) {
        val manager = app.getSystemService(NotificationManager::class.java)
        if (active == null) {
            manager.cancel(ID)
            return
        }
        manager.createNotificationChannel(NotificationChannel(
            CHANNEL, "Gym clock", NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) })
        if (!manager.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(app,42,app.resumeIntent(),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(app,CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_anvil)
            .setContentTitle("Spotter  ·  ${DayType.from(active.dayType).label}")
            .setContentText("Workout in progress  ·  Tap to resume")
            .setContentIntent(open)
            .setWhen(active.startedAt).setUsesChronometer(true).setShowWhen(true)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .build()
        try { manager.notify(ID, notification) } catch (_: SecurityException) {
            // Notification permission may be revoked while a workout is open.
        }
    }
}
