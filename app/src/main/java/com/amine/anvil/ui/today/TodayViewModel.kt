package com.amine.anvil.ui.today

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

data class TodayState(
    val active: WorkoutEntity? = null,
    val suggestion: DayType = DayType.A,
    val count: Int = 0,
    val bench: Double? = null,
    val estimate: Double? = null,
    val pullups: Int? = null,
    val recent: List<com.amine.anvil.data.db.WorkoutSummary> = emptyList(),
    val ready: Boolean = false,
)

class TodayViewModel(private val repo: Repository) : ViewModel() {
    val state = combine(repo.history(), repo.activeWorkout(), repo.workSets()) { history, active, work ->
        val ids = work.mapTo(mutableSetOf()) { it.workoutId }
        val completed = history.filter { it.id in ids }.map { it.dayType }
        val bench = work.filter { it.exerciseId == BENCH }
        TodayState(
            active = active,
            suggestion = DayType.next(completed),
            count = completed.count { DayType.from(it) in DayType.rotation },
            bench = bench.maxOfOrNull { it.weightKg },
            estimate = bench.maxOfOrNull { it.e1rm }?.takeIf { it > 0 },
            pullups = work.filter { it.exerciseId == PULLUP && it.weightKg == 0.0 }.maxOfOrNull { it.reps },
            recent = history, ready = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    private var opening = false
    fun start(dayType: DayType, short: Boolean, onStarted: (Long) -> Unit) {
        if (opening || !state.value.ready) return
        val note = if (dayType in DayType.rotation) listOfNotNull(
            "plan", "short".takeIf { short }, "intro".takeIf { state.value.count < 6 }
        ).joinToString(",") else null
        opening = true
        viewModelScope.launch {
            try { onStarted(repo.startOrResume(dayType, note)) } finally { opening = false }
        }
    }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> TodayViewModel(app.repository) }
    }
}
