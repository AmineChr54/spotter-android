package com.amine.anvil.ui.today

import com.amine.anvil.domain.Forecast
import com.amine.anvil.domain.Streak
import com.amine.anvil.domain.forecast
import com.amine.anvil.domain.streak
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.PrRow
import com.amine.anvil.data.db.WorkoutEntity
import com.amine.anvil.domain.DayType
import com.amine.anvil.ui.common.anvilFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch


import com.amine.anvil.domain.BENCH
import com.amine.anvil.domain.PULLUP
import com.amine.anvil.domain.Coach
import com.amine.anvil.data.prefs.SettingsStore

data class TodayState(
    val active: WorkoutEntity? = null,
    val suggestion: DayType = DayType.A,
    val count: Int = 0,
    val bench: Double? = null,
    val estimate: Double? = null,
    val pullups: Int? = null,
    val recent: List<com.amine.anvil.data.db.WorkoutSummary> = emptyList(),
    val coach: Coach = Coach(),
    val swaps: Map<String, String> = emptyMap(), val strictPullups: Boolean = true,
    val live: List<com.amine.anvil.data.db.SetEntity> = emptyList(),
    val streak: Streak = Streak(0, 0),
    val forecast: Forecast = Forecast.NeedsData(0),
    val ready: Boolean = false,
)

class TodayViewModel(private val repo: Repository, settings: SettingsStore) : ViewModel() {
    val state = combine(repo.history(), repo.activeWorkout(), repo.workSets(), settings.style) { history, active, work, (swaps, strict) ->
        val coach = Coach(history,work,active?.startedAt ?: System.currentTimeMillis())
        val bench = work.filter { it.exerciseId == BENCH }
        TodayState(
            active = active,
            suggestion = coach.next, count = coach.count, coach = coach, swaps = swaps, strictPullups = strict,
            live = work.filter { it.workoutId == active?.id },
            bench = bench.maxOfOrNull { it.weightKg },
            estimate = bench.maxOfOrNull { it.e1rm }?.takeIf { it > 0 },
            pullups = work.filter { it.exerciseId == PULLUP && !it.assisted && it.weightKg == 0.0 }.maxOfOrNull { it.reps },
            streak = streak(history.filter { it.setCount > 0 }.map { it.startedAt }, java.time.LocalDate.now()),
            forecast = forecast(bench.map { it.performedAt to it.e1rm }, 100.0, System.currentTimeMillis()),
            recent = history, ready = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    fun cancel(context: android.content.Context) {
        val id = state.value.active?.id ?: return
        viewModelScope.launch {
            context.getSharedPreferences("rest", 0).edit().clear().apply()
            com.amine.anvil.ui.session.RestAlarm.cancel(context)
            repo.discardWorkout(id)
        }
    }

    private var opening = false
    fun start(dayType: DayType, short: Boolean, onStarted: (Long) -> Unit) {
        if (opening || !state.value.ready) return
        opening = true
        viewModelScope.launch {
            try { onStarted(repo.startOrResume(dayType, short)) } finally { opening = false }
        }
    }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> TodayViewModel(app.repository,app.settings) }
    }
}
