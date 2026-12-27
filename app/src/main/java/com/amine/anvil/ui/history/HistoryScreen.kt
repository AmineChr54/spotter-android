package com.amine.anvil.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.combine
import com.amine.anvil.domain.formatKg
import com.amine.anvil.domain.pullups
import com.amine.anvil.domain.versionsLike
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.data.db.SetEntity
import com.amine.anvil.data.db.WorkoutSummary
import com.amine.anvil.domain.DayType
import com.amine.anvil.ui.common.anvilFactory
import com.amine.anvil.ui.common.formatDuration
import com.amine.anvil.ui.common.formatWeekdayTime
import com.amine.anvil.ui.common.relativeDays
import com.amine.anvil.ui.session.SetDraft
import com.amine.anvil.ui.session.SetInputSheet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class LoggedLift(val id: String, val name: String, val assisted: Boolean, val sets: List<Pair<SetEntity, String>>, val exercise: ExerciseEntity?)

class HistoryViewModel(private val repo: Repository) : ViewModel() {
    fun details(id: Long) = combine(repo.setsForWorkout(id),repo.allExercises()) { sets,library ->
        val names = library.associateBy { it.id }
        sets.groupBy { it.exerciseId }.map { (key, rows) ->
            val lift = names[key]
            val name = lift?.name ?: key
            val unit = if (lift?.perHand == true) " kg each" else " kg"
            LoggedLift(key, name, rows.any { it.assisted }, rows.map { row ->
                val load = if (row.assisted) "Assisted" else if (row.weightKg == 0.0) "BW" else row.weightKg.formatKg()+unit
                row to (if(row.isWarmup) "Warm-up  " else "") + load + " × " + row.reps + (row.rir?.let { " ($it left)" } ?: "")
            }, lift)
        }
    }


    fun move(workoutId: Long, from: String, to: String) { viewModelScope.launch { repo.moveSets(workoutId, from, to) } }
    fun save(draft: SetDraft) {
        val old = draft.editing ?: return
        viewModelScope.launch {
            repo.updateSet(old.copy(weightKg = draft.weightKg, reps = draft.reps, isWarmup = draft.isWarmup,
                rir = if (draft.isWarmup) null else draft.rir, assisted = draft.assisted))
        }
    }
    fun delete(id: Long) { viewModelScope.launch { repo.discardWorkout(id) } }
    fun reopen(id: Long) { viewModelScope.launch { repo.reopenWorkout(id) } }
    val active = repo.activeWorkout().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun setAssisted(workoutId: Long, id: String, value: Boolean) { viewModelScope.launch { repo.setAssisted(workoutId, id, value) } }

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
                    text = "Finished sessions land here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    var cleaning by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(Modifier.padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("History  ·  ${sessions.size}", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                TextButton({ cleaning = !cleaning }) { Text(if (cleaning) "Done" else "Clean up") }
            }
        }
        items(sessions, key = { it.id }) { session ->
            SessionRow(session, vm, cleaning)
        }
    }
}

@Composable
private fun SessionRow(session: WorkoutSummary, vm: HistoryViewModel, cleaning: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (deleting) com.amine.anvil.ui.session.CancelDialog(session.setCount, { deleting = false }) { deleting = false; vm.delete(session.id) }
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
            if (cleaning) IconButton({ deleting = true }, Modifier.padding(start = 6.dp)) {
                Icon(Icons.Outlined.Delete, "Delete this workout", tint = MaterialTheme.colorScheme.error)
            }
        }

        if(expanded) {
            val rows by remember(session.id) { vm.details(session.id) }.collectAsState(initial=emptyList())
            rows.forEach { lift -> LoggedLiftRow(session.id, lift, vm) }
            val active by vm.active.collectAsState()
            Row(Modifier.padding(horizontal = 8.dp).padding(bottom = 8.dp)) {
                // Finished by accident: pick it up again on the Train tab.
                if (active == null && System.currentTimeMillis() - (session.finishedAt ?: 0L) < 6 * 3_600_000L)
                    TextButton({ vm.reopen(session.id) }) { Text("Continue workout") }
                Spacer(Modifier.weight(1f))
                TextButton({ deleting = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoggedLiftRow(workoutId: Long, lift: LoggedLift, vm: HistoryViewModel) {
    var correcting by remember(lift.id) { mutableStateOf(false) }
    val versions = versionsLike(lift.id)
    var draft by remember(lift.id) { mutableStateOf<SetDraft?>(null) }
    draft?.let { current ->
        if (lift.exercise != null) SetInputSheet(current, lift.exercise, { change -> draft = draft?.let(change) },
            { vm.save(current); draft = null }) { draft = null }
    }
    Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.amine.anvil.ui.common.Thumb(lift.id, Modifier.padding(end = 12.dp), 44.dp)
            Text(lift.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton({ correcting = !correcting }) { Text(if (correcting) "Close" else "Correct") }
        }
        if (!correcting) Text(lift.sets.joinToString("   ·   ") { it.second }, color = MaterialTheme.colorScheme.primary)
        if (correcting) {
            if (lift.exercise != null) {
                Text("Tap a set to change it", color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lift.sets.forEach { (set, label) -> AssistChip({
                        draft = SetDraft(set.exerciseId, set.weightKg, set.reps, set.isWarmup, "Change set", set.rir, set.assisted, lift.name, set)
                    }, { Text(label) }) }
                }
            }
            if (versions.isNotEmpty()) Text("What did you really do?", Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                versions.forEach { v -> FilterChip(v.id == lift.id, { if (v.id != lift.id) vm.move(workoutId, lift.id, v.id) }, { Text(v.label) }) }
            }
            if (lift.id in pullups) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(!lift.assisted, { vm.setAssisted(workoutId, lift.id, false) }, { Text("Strict") })
                FilterChip(lift.assisted, { vm.setAssisted(workoutId, lift.id, true) }, { Text("Assisted") })
            }
        }
    }
}
