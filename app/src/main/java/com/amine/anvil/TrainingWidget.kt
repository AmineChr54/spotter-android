package com.amine.anvil

import android.app.PendingIntent
import android.appwidget.*
import android.content.*

import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.amine.anvil.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TrainingWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = refresh(context)

    private fun refresh(context: Context) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { update(context.applicationContext as AnvilApp) } finally { pending.finish() }
        }
    }

    companion object {
        private val lock = Mutex()
        suspend fun update(app: AnvilApp) = lock.withLock {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, TrainingWidget::class.java))
            if (ids.isEmpty()) return@withLock
            val repo = app.repository
            val active = repo.activeWorkout().first()
            val work = repo.workSets().first()
            val coach = Coach(repo.history().first(), work, active?.startedAt ?: System.currentTimeMillis())
            val day = active?.let { DayType.from(it.dayType) } ?: coach.next
            val current = work.filter { it.workoutId == active?.id }
            val plan = coach.plan(day, active?.note?.contains("short") == true, app.settings.swaps.first(),
                current, active?.note?.contains("intro") ?: coach.intro, app.settings.strictPullups.first()).arrange(active?.note, current)
            val done = current.groupingBy { it.exerciseId }.eachCount()
            val next = plan.firstOrNull { (done[it.lift.id] ?: 0) < it.targets.size }
            val target = next?.let { it.targets[done[it.lift.id] ?: 0].label(it.each) }
            val total = plan.sumOf { it.targets.size }
            val logged = plan.sumOf { minOf(it.targets.size,done[it.lift.id] ?: 0) }
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            val open = PendingIntent.getActivity(app,42,app.resumeIntent(),flags)
            val start = PendingIntent.getActivity(app,43,Intent(app,WidgetStartActivity::class.java),flags)
            for (id in ids) {
                val width = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                val view = render(app,width == 0 || width >= 235,day,next?.lift?.title,target,logged,total,active?.startedAt)
                view.setOnClickPendingIntent(android.R.id.background,open)
                view.setOnClickPendingIntent(R.id.action,if (active == null) start else open)
                manager.updateAppWidget(id,view)
            }
        }

        fun render(app: Context, wide: Boolean, day: DayType, lift: String?, target: String?,
                   logged: Int, total: Int, startedAt: Long?): RemoteViews {
            val view = RemoteViews(app.packageName, if (wide) R.layout.training_widget else R.layout.training_mini)
            val live = startedAt != null
            val title = when (lift) {
                "Barbell bench press" -> "Bench"
                "Paused bench press" -> "Paused bench"
                "Dumbbell shoulder press" -> "DB press"
                "Incline dumbbell press" -> "Incline DB"
                "Overhead rope extension" -> "Overhead ext."
                else -> lift
            }
            val status = when {
                live && wide -> "LIVE   /   ${day.name}    ·    $logged/$total SETS"
                live -> "●  LIVE  ${day.name}"
                wide -> "SPOTTER   /   DAY ${day.name}"
                else -> "DAY ${day.name}"
            }
            view.setTextViewText(R.id.top,status)
            view.setTextViewText(R.id.name,if (wide) day.blurb else when (day) {
                DayType.A -> "Bench"
                DayType.B -> "Delts"
                DayType.C -> "Volume"
                else -> day.label
            })
            view.setTextViewText(R.id.target, when {
                title == null -> if (total == 0) day.label else "Ready to finish"
                wide -> "$title  ·  $target"
                live -> "$title  ·  $target"
                else -> "$target  ·  $total sets"
            })
            view.setTextViewText(R.id.action,when {
                live -> "▶   Resume"
                wide -> "▶   Start workout"
                else -> "▶   Start"
            })
            view.setViewVisibility(R.id.name, if (live) View.GONE else View.VISIBLE)
            view.setViewVisibility(R.id.elapsed, if (live) View.VISIBLE else View.GONE)
            val elapsed = (System.currentTimeMillis() - (startedAt ?: System.currentTimeMillis())).coerceAtLeast(0)
            view.setChronometer(R.id.elapsed, android.os.SystemClock.elapsedRealtime()-elapsed,null,live)
            view.setImageViewResource(R.id.figure, if (live) R.drawable.object1 else R.drawable.object0)
            if (!wide) {
                view.setInt(android.R.id.background,"setBackgroundResource",
                    if (live) R.drawable.mini_live else R.drawable.mini_idle)
                if (live) view.setTextColor(R.id.top,0xff384717.toInt())
            }
            return view
        }
    }
}
