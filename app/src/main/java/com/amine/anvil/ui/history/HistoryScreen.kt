package com.amine.anvil.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.combine
import com.amine.anvil.domain.formatKg
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.WorkoutSummary
import com.amine.anvil.domain.DayType
import com.amine.anvil.ui.common.anvilFactory
import com.amine.anvil.ui.common.formatDuration
import com.amine.anvil.ui.common.formatWeekdayTime
import com.amine.anvil.ui.common.relativeDays
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

class HistoryViewModel(private val repo: Repository) : ViewModel() {
    fun details(id: Long) = combine(repo.setsForWorkout(id),repo.allExercises()) { sets,library ->
        val names = library.associateBy { it.id }
        sets.groupBy { it.exerciseId }.map { (key, rows) ->
            val lift = names[key]
            val name = lift?.name ?: key
            val unit = if (lift?.perHand == true) " kg each" else " kg"
            name to rows.joinToString("   ·   ") { row ->
                val load = if (row.assisted) "Assisted" else if (row.weightKg == 0.0) "BW" else row.weightKg.formatKg()+unit
                (if(row.isWarmup) "Warm-up  " else "") + load + " × " + row.reps + (row.rir?.let { " ($it RIR)" } ?: "")
            }
        }
    }


    val history: StateFlow<List<WorkoutSummary>> = repo.history()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> HistoryViewModel(app.repository) }
    }
}

@Composable
fun HistoryScreen(sessions: List<WorkoutSummary>, vm: HistoryViewModel) {
    if (sessions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp),
            ) {
                Text("No sessions yet", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Finished sessions land here. Empty ones are dropped automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "History  ·  ${sessions.size}",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }
        items(sessions, key = { it.id }) { session ->
            SessionRow(session, vm)
        }
    }
}

@Composable
private fun SessionRow(session: WorkoutSummary, vm: HistoryViewModel) {
    var expanded by remember { mutableStateOf(false) }
    Surface(onClick = { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = DayType.from(session.dayType).label + if (expanded) "   −" else "   +",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = formatWeekdayTime(session.startedAt) +
                        "  -  " + relativeDays(session.startedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if(session.setCount == 1) "1 set" else "${session.setCount} sets",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${session.volumeKg.roundToInt()} kg  -  " +
                        formatDuration(session.startedAt, session.finishedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if(expanded) {
            val rows by remember(session.id) { vm.details(session.id) }.collectAsState(initial=emptyList())
            rows.forEach { (name, numbers) ->
                Text(name,Modifier.padding(horizontal=18.dp),style=MaterialTheme.typography.titleMedium)
                Text(numbers,Modifier.padding(horizontal=18.dp).padding(bottom=18.dp),color=MaterialTheme.colorScheme.primary)
            }
        }
        }
    }
}
