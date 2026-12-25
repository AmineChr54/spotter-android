package com.amine.anvil

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Bundle
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.AnvilDatabase
import com.amine.anvil.data.prefs.SettingsStore
import com.amine.anvil.data.seed.ExerciseSeeder
import com.amine.anvil.ui.session.RestBubble
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*

/**
 * Single-user offline app, so the whole dependency graph is three objects held
 * by the Application. A DI framework would be more machinery than this earns.
 */
class AnvilApp : Application() {

    lateinit var repository: Repository
        private set
    lateinit var settings: SettingsStore
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** True while a Spotter screen is showing. */
    @Volatile var visible = false
        private set

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                if (activity is MainActivity) { visible = true; RestBubble.hide(this@AnvilApp) }
            }
            override fun onActivityStopped(activity: Activity) { if (activity is MainActivity) visible = false }
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        val db = AnvilDatabase.get(this)
        repository = Repository(db)
        settings = SettingsStore(this)
        createRestChannel()
        appScope.launch {
            repository.activeWorkout().distinctUntilChanged().collect { GymClock.sync(this@AnvilApp,it) }
        }
        appScope.launch {
            combine(repository.activeWorkout(), repository.workSets(), repository.history(), settings.style) { _, _, _, _ -> Unit }
                .conflate().collect { runCatching { TrainingWidget.update(this@AnvilApp) } }
        }
        appScope.launch { ExerciseSeeder(this@AnvilApp, db.exerciseDao()).seedIfNeeded() }
    }

    fun refreshClock() {
        appScope.launch { GymClock.sync(this@AnvilApp,repository.activeWorkout().first()) }
    }

    private fun createRestChannel() {
        val channel = NotificationChannel(
            REST_CHANNEL_ID,
            getString(R.string.rest_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.rest_channel_description)
            setShowBadge(false)
            // RestAlarm does its own buzz and chime.
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java).run {
            // Android ignores changes to an existing channel, so 2.2 needed a new one.
            deleteNotificationChannel("rest_timer")
            createNotificationChannel(channel)
        }
    }

    companion object {
        const val REST_CHANNEL_ID = "rest_alert"
    }
}
