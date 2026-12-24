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
            val completed = work.mapTo(hashSetOf()) { it.workoutId }
            val days = repo.history().first().filter { it.id in completed }.map { it.dayType }
            val day = active?.let { DayType.from(it.dayType) } ?: DayType.next(days)
            val count = days.count { DayType.from(it) in DayType.rotation }
            val lifts = day.lifts(active?.note?.contains("short") == true, count < 6, app.settings.grip.first())
            val done = work.filter { it.workoutId == active?.id }.groupingBy { it.exerciseId }.eachCount()
            val next = lifts.firstOrNull { (done[it.id] ?: 0) < it.sets }
            val total = lifts.sumOf { it.sets }
            val logged = lifts.sumOf { minOf(it.sets,done[it.id] ?: 0) }
            val open = PendingIntent.getActivity(app, 42,
                Intent(app, MainActivity::class.java).setAction("anvil.TRAIN")
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            for (id in ids) {
                val wide = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) >= 235
                val view = render(app,wide,active != null,day,next?.title,count,logged,total)
                view.setOnClickPendingIntent(android.R.id.background,open)
                manager.updateAppWidget(id,view)
            }
        }

        fun render(app: Context, wide: Boolean, live: Boolean, day: DayType, next: String?,
                   count: Int, logged: Int, total: Int): RemoteViews {
            val view = RemoteViews(app.packageName, R.layout.training_widget)
            view.setTextViewText(R.id.top, "SPOTTER  /  " + if (!live) "NEXT" else "LIVE")
            view.setTextViewText(R.id.name, if (!live) day.blurb else next ?: day.label)
            view.setTextViewText(R.id.action, if (live) "▶  Resume" + if (wide) "   $logged/$total" else ""
                else "▶  Day ${day.name}   ·   $count/20")
            view.setProgressBar(R.id.meter,if(!live) 20 else maxOf(1,total), if(!live) count else logged,false)
            view.setImageViewResource(R.id.figure, if(live) R.drawable.object1 else R.drawable.object0)
            val density=app.resources.displayMetrics.density
            view.setViewPadding(R.id.name,0,0,(density*if(wide) 92 else 38).toInt(),0)
            view.setViewPadding(R.id.figure,0,(density*if(wide) 16 else 65).toInt(),0,(density*14).toInt())
            if(!wide) view.setTextViewText(R.id.action, if(live) "Resume" else "Day ${day.name}")
            return view
        }
    }
}
