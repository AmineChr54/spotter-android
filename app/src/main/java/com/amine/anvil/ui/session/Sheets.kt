package com.amine.anvil.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.domain.OneRepMax
import com.amine.anvil.domain.formatKg
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AssistChip
import kotlin.math.roundToInt

/**
 * The set input. Everything here is a big round button because it gets used
 * with one sweaty thumb between sets -- no keyboard, no text fields.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetInputSheet(
    draft: SetDraft,
    exercise: ExerciseEntity,
    onChange: ((SetDraft) -> SetDraft) -> Unit,
    onCommit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = draft.title ?: exercise.name,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            draft.lastTimeLabel?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))

            if (draft.exerciseId in com.amine.anvil.domain.pullups) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(draft.assisted, { onChange { it.copy(assisted=true,weightKg=0.0) } }, { Text("Assisted") })
                    FilterChip(!draft.assisted, { onChange { it.copy(assisted=false) } }, { Text("Strict / weighted") })
                }
            }
            if (!draft.assisted) Stepper(
                label = if (exercise.equipment == "body only") "added kg" else if (exercise.perHand) "kg per hand" else "kg",
                value = draft.weightKg.formatKg(),
                onDecrement = {
                    onChange { d ->
                        d.copy(weightKg = (d.weightKg - exercise.increment).coerceAtLeast(0.0))
                    }
                },
                onIncrement = {
                    onChange { d -> d.copy(weightKg = d.weightKg + exercise.increment) }
                },
            )

            if (!draft.assisted) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-10, 10).forEach { jump ->
                    AssistChip({ onChange { d -> d.copy(weightKg = (d.weightKg + jump).coerceAtLeast(0.0)) } },
                        { Text(if (jump < 0) "− 10 kg" else "+ 10 kg") })
                }
            }
            if (draft.exerciseId == com.amine.anvil.domain.BENCH) BarLoad(draft.weightKg)
            if (com.amine.anvil.domain.platesOnBothSides(draft.exerciseId)) Text(
                "With plates, count both sides: ${(draft.weightKg / 2).formatKg()} kg on each.",
                Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            Stepper(
                label = "reps",
                value = draft.reps.toString(),
                onDecrement = { onChange { d -> d.copy(reps = (d.reps - 1).coerceAtLeast(1)) } },
                onIncrement = { onChange { d -> d.copy(reps = d.reps + 1) } },
            )

            Spacer(Modifier.height(20.dp))

            val e1rm = OneRepMax.forStorage(draft.weightKg, draft.reps, draft.isWarmup)
            Text(
                text = when {
                    draft.isWarmup -> "Warm-up, no PR"
                    draft.assisted -> "Assisted"
                    draft.weightKg == 0.0 -> "Bodyweight · reps only"
                    e1rm <= 0.0 -> "Over ${OneRepMax.MAX_PR_REPS} reps, no PR"
                    else -> "= ${e1rm.roundToInt()} kg estimated 1RM"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))

            if (!draft.isWarmup) {
                Text("How many more could you do?",style=MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (n in 0..4) {
                        FilterChip(draft.rir == n, { onChange { it.copy(rir=if(it.rir==n) null else n) } },
                            { Text(if(n==4) "4+" else n.toString()) })
                    }
                }
            }
            FilterChip(
                selected = draft.isWarmup,
                onClick = { onChange { d -> d.copy(isWarmup = !d.isWarmup) } },
                label = { Text("Warm-up set") },
                leadingIcon = if (draft.isWarmup) {
                    { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(18.dp)) }
                } else null,
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onCommit,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Text(if (draft.editing != null) "Save" else "Log set", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        FilledIconButton(
            onClick = onDecrement,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FilledIconButton(
            onClick = onIncrement,
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Increase $label")
        }
    }
}

/**
 * Exercise picker. Defaults to the current day's list; the search box falls
 * back to the whole 665-exercise library so nothing is ever unreachable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    dayLabel: String,
    dayOptions: List<ExerciseEntity>,
    allOptions: List<ExerciseEntity>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val results = remember(query, dayOptions, allOptions) {
        if (query.isBlank()) dayOptions.ifEmpty { allOptions.take(30) }
        else allOptions.filter { it.name.contains(query, ignoreCase = true) }.take(60)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(
                text = if (query.isBlank()) "$dayLabel exercises" else "All exercises",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search all exercises") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            if (results.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Nothing matches \"$query\"",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(results, key = { it.id }) { exercise ->
                        ExerciseRow(exercise) { onPick(exercise.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseRow(exercise: ExerciseEntity, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.amine.anvil.ui.common.pictures()[exercise.id]?.let {
                com.amine.anvil.ui.common.Movement(it, Modifier.size(64.dp).clip(MaterialTheme.shapes.small))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = exercise.equipment.replaceFirstChar { it.uppercase() } +
                        " - " + exercise.primaryMuscle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (exercise.isPinned) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "Tracked lift",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}
