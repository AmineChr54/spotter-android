package com.amine.anvil.ui.library

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amine.anvil.AnvilApp
import androidx.compose.ui.draw.clip
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.domain.DayType
import com.amine.anvil.ui.common.anvilFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(private val repo: Repository) : ViewModel() {

    val exercises: StateFlow<List<ExerciseEntity>> = repo.allExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleDay(exercise: ExerciseEntity, day: DayType) {
        viewModelScope.launch { repo.toggleDayType(exercise, day) }
    }

    fun toggleHidden(exercise: ExerciseEntity) {
        viewModelScope.launch { repo.setHidden(exercise.id, !exercise.isHidden) }
    }

    fun togglePinned(exercise: ExerciseEntity) {
        viewModelScope.launch { repo.setPinned(exercise.id, !exercise.isPinned) }
    }

    fun addCustom(name: String, days: Set<DayType>, perHand: Boolean, increment: Double) {
        viewModelScope.launch { repo.addCustomExercise(name, days, perHand, increment) }
    }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> LibraryViewModel(app.repository) }
    }
}

/**
 * Where the seeded defaults become yours: move an exercise between days, star
 * it onto the PR screen, or hide it so it stops cluttering the picker.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    exercises: List<ExerciseEntity>,
    onToggleDay: (ExerciseEntity, DayType) -> Unit,
    onToggleHidden: (ExerciseEntity) -> Unit,
    onTogglePinned: (ExerciseEntity) -> Unit,
    onCreate: (String, Set<DayType>, Boolean, Double) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var dayFilter by remember { mutableStateOf<DayType?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    val pictures = com.amine.anvil.ui.common.pictures()
    var illustrated by remember { mutableStateOf(true) }
    val visible = remember(query, dayFilter, exercises, illustrated) {
        exercises.asSequence()
            .filter { !illustrated || query.isNotBlank() || it.id in pictures || it.isCustom }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            .filter { dayFilter == null || it.dayTypes.split(",").contains(dayFilter!!.name) }
            .toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Exercises",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(onClick = { creating = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New")
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search ${exercises.size} exercises") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (query.isBlank()) FilterChip(illustrated,{ illustrated = !illustrated },{Text("With GIF")})
                DayType.freestyle.forEach { day ->
                    FilterChip(
                        selected = dayFilter == day,
                        onClick = { dayFilter = if (dayFilter == day) null else day },
                        label = { Text(day.label) },
                    )
                }
            }
        }
        item {
            Text(
                text = if (query.isBlank() && dayFilter == null)
                    "${visible.size} shown"
                else "${visible.size} matching",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
        }

        items(visible, key = { it.id }) { exercise ->
            LibraryRow(
                exercise = exercise,
                expanded = expandedId == exercise.id,
                onExpand = { expandedId = if (expandedId == exercise.id) null else exercise.id },
                onToggleDay = { onToggleDay(exercise, it) },
                onToggleHidden = { onToggleHidden(exercise) },
                onTogglePinned = { onTogglePinned(exercise) },
            )
        }
    }

    if (creating) {
        NewExerciseDialog(
            onCreate = { name, days, perHand, increment ->
                creating = false
                onCreate(name, days, perHand, increment)
            },
            onDismiss = { creating = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LibraryRow(
    exercise: ExerciseEntity,
    expanded: Boolean,
    onExpand: () -> Unit,
    onToggleDay: (DayType) -> Unit,
    onToggleHidden: () -> Unit,
    onTogglePinned: () -> Unit,
) {
    val days = exercise.dayTypes.split(",").filter { it.isNotBlank() }.toSet()

    Surface(
        onClick = onExpand,
        shape = MaterialTheme.shapes.medium,
        color = if (exercise.isHidden) MaterialTheme.colorScheme.surfaceContainerLowest
        else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!expanded) com.amine.anvil.ui.common.pictures()[exercise.id]?.let {
                    com.amine.anvil.ui.common.Movement(it, Modifier.size(56.dp).clip(MaterialTheme.shapes.small))
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (exercise.isHidden) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = days.joinToString(" - ") { DayType.from(it).label }
                            .ifBlank { "No day assigned" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onTogglePinned) {
                    Icon(
                        imageVector = if (exercise.isPinned) Icons.Default.Star
                        else Icons.Default.StarBorder,
                        contentDescription = "Pin to PR screen",
                        tint = if (exercise.isPinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onToggleHidden) {
                    Icon(
                        imageVector = if (exercise.isHidden) Icons.Default.VisibilityOff
                        else Icons.Default.Visibility,
                        contentDescription = "Show or hide",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (expanded) {
                com.amine.anvil.ui.common.Guide(exercise)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Appears on",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayType.freestyle.forEach { day ->
                        FilterChip(
                            selected = day.name in days,
                            onClick = { onToggleDay(day) },
                            label = { Text(day.label) },
                        )
                    }
                }
                if (exercise.perHand) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Logged per hand, ${exercise.increment} kg steps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
