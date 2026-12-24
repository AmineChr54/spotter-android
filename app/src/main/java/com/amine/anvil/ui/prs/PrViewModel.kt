package com.amine.anvil.ui.prs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.E1rmPoint
import com.amine.anvil.data.db.PrRow
import com.amine.anvil.ui.common.anvilFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * A tracked lift always keeps its slot, whether or not it has a record yet --
 * an empty Bench Press card is a prompt to go and fill it, and a lift that
 * silently vanished would look like a bug.
 */
data class PinnedLift(
    val exerciseId: String,
    val name: String,
    val record: PrRow?,
)

data class PrState(
    val pinned: List<PinnedLift> = emptyList(),
    val others: List<PrRow> = emptyList(),
)

class PrViewModel(private val repo: Repository) : ViewModel() {

    val state: StateFlow<PrState> = combine(
        repo.personalRecords(),
        repo.pinnedExercises(),
    ) { records, pinnedExercises ->
        val byId = records.associateBy { it.exerciseId }
        PrState(
            pinned = pinnedExercises.map { PinnedLift(it.id, it.name, byId[it.id]) },
            others = records.filterNot { it.isPinned },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrState())

    private val selected = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val detail: StateFlow<PrDetail?> = selected
        .flatMapLatest { id ->
            if (id == null) {
                kotlinx.coroutines.flow.flowOf(null)
            } else {
                combine(repo.e1rmHistory(id), repo.personalRecords()) { points, records ->
                    val record = records.firstOrNull { it.exerciseId == id }
                    if (record == null) null else PrDetail(record, points)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun select(exerciseId: String?) {
        selected.value = exerciseId
    }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> PrViewModel(app.repository) }
    }
}

data class PrDetail(
    val record: PrRow,
    val points: List<E1rmPoint>,
)
