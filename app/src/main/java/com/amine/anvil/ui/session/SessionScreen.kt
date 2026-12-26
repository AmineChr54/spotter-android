package com.amine.anvil.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.rememberLazyListState
import com.amine.anvil.R
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.text.font.FontWeight
import com.amine.anvil.ui.common.Guide
import com.amine.anvil.ui.today.Tag
import com.amine.anvil.ui.theme.*
import com.amine.anvil.domain.*
import kotlinx.coroutines.delay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.SetEntity
import com.amine.anvil.domain.formatKg
import com.amine.anvil.ui.common.formatClock
import com.amine.anvil.ui.common.gymTime
import com.amine.anvil.ui.common.formatDuration
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(
    state: SessionState,
    rest: RestState,
    checkedIn: Boolean,
    onCheckin: (com.amine.anvil.data.db.CheckinEntity) -> Unit,
    onVariant: (slot: String, id: String) -> Unit,
    onStrictPullups: (Boolean) -> Unit,
    onAddExercise: () -> Unit,
    onAddSet: (String) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onStartRest: () -> Unit,
    onAdjustRest: (Int) -> Unit,
    onStopRest: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    // Focus mode is the default: one thing at a time, the rest one tap away.
    var focused by rememberSaveable { mutableStateOf(true) }
    var more by rememberSaveable { mutableStateOf(false) }
    var warm by rememberSaveable(state.workoutId) { mutableStateOf(false) }
    var skipped by rememberSaveable(state.workoutId) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val next = state.exercises.firstOrNull { it.lift != null && it.workingSets.size < it.lift.sets }
    LaunchedEffect(focused, next?.exercise?.id) {
        if (focused && next != null) listState.scrollToItem(0)
    }
    var confirmFinish by remember { mutableStateOf(false) }

    val target = state.exercises.sumOf { it.lift?.sets ?: 0 }
    val warming = target > 0 && state.totalSets == 0 && !warm
    val checking = warming && !checkedIn && !skipped
    val logged = state.exercises.sumOf { minOf(it.lift?.sets ?: 0, it.workingSets.size) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while(true) { delay(1000L); now = System.currentTimeMillis() } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.dayType.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = buildString {
                                append(if (state.loaded) gymTime(state.startedAt, now) else "…")
                                append("  ·  ")
                                append(if (target > 0) "$logged/$target" else state.totalSets.toString())
                                append(if (target == 0 && state.totalSets == 1) " set" else " sets")
                                if (state.volumeKg > 0) {
                                    append("  ·  ")
                                    append(state.volumeKg.roundToInt())
                                    append(" kg total")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { confirmFinish = true }) { Text("Finish") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = { if (target == 0)
            ExtendedFloatingActionButton(
                onClick = onAddExercise,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Exercise") },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (target > 0) LinearProgressIndicator(progress = { logged.toFloat()/target }, modifier = Modifier.fillMaxWidth())
            AnimatedVisibility(
                visible = rest.endsAt != null,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                RestBar(rest, onAdjustRest, onStopRest)
            }

            if (state.exercises.isEmpty()) {
                EmptySession(onAddExercise)
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (target > 0) item {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Tag(if(logged==target) "ALL SETS DONE" else if(state.short) "QUICK SESSION" else "WORKING SETS",Fire)
                                Text(if(logged==target) "Ready to finish" else if(focused) (if(checking) "Quick check-in" else if(warming) "Warm-up first" else "One lift at a time") else "$logged of $target complete",style=MaterialTheme.typography.bodyMedium)
                            }
                            if(next!=null) FilterChip(focused,{focused=!focused},{Text(if(focused)"Show all" else "Focus mode")})
                            else Button({confirmFinish=true}) { Text("Review") }
                        }
                    }
                    if(checking) item { Checkin(state.workoutId, onCheckin) { skipped = true } }
                    if(warming && !(checking && focused)) item {
                        Warmup(state.dayType,state.exercises.firstOrNull()?.lift,state.exercises.firstOrNull()?.prescription?.targets?.firstOrNull()?.kg) { warm = true }
                    }
                    items(if(focused && warming) emptyList() else if(focused && next!=null) listOf(next) else state.exercises, key = { it.exercise.id }) { entry ->
                        ExerciseBlock(
                            entry = entry, onVariant = onVariant,
                            strictPullups = state.strictPullups, onStrictPullups = onStrictPullups,
                            onAddSet = { onAddSet(entry.exercise.id) },
                            onDeleteSet = onDeleteSet,
                        )
                    }
                    if (focused && next != null && !more) item {
                        TextButton({ more = true }, Modifier.fillMaxWidth()) { Text("More", color = Muted) }
                    } else item {
                        OutlinedButton(onClick = onAddExercise, modifier = Modifier.fillMaxWidth()) { Text("+   Extra exercise") }
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = onStartRest,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Start rest timer") }
                    }
                }
            }
        }
    }

    if (confirmFinish && state.totalSets > 0) {
        Recap(state, { confirmFinish = false }, { confirmFinish = false; onFinish() })
    } else if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish session?") },
            text = {
                Text(
                    if (state.exercises.none { it.sets.isNotEmpty() }) "Nothing was logged, so this session will just be dropped."
                    else "Save warm-up sets only? Your rotation will stay here."
                )
            },
            confirmButton = {
                Button(onClick = { confirmFinish = false; onFinish() }) { Text("Finish") }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinish = false }) { Text("Keep going") }
            },
        )
    }
}

@Composable
private fun EmptySession(onAddExercise: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Text("Nothing logged yet", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Add your first exercise and the app will fill in last session's numbers for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAddExercise) { Text("Add exercise") }
        }
    }
}

/**
 * Rest countdown. Shows a wall-clock derived number, so backgrounding the app
 * mid-rest and coming back shows the truth rather than a paused timer.
 */
@Composable
private fun RestBar(rest: RestState, onAdjust: (Int) -> Unit, onStop: () -> Unit) {
    val done = rest.remainingSeconds <= 0
    val progress by animateFloatAsState(rest.progress, label = "restProgress")

    Surface(
        color = if (done) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (done) "Ready" else formatClock(rest.remainingSeconds),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = if (done) null else FontFamily.Monospace,
                )
                Spacer(Modifier.width(16.dp))
                TextButton(onClick = { onAdjust(-30) }, enabled = !done) { Text("-30s") }
                TextButton(onClick = { onAdjust(30) }, enabled = !done) { Text("+30s") }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onStop) {
                    Icon(Icons.Default.Close, contentDescription = "Stop rest timer")
                }
            }
            if (!done) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExerciseBlock(
    entry: SessionExercise, onVariant: (slot: String, id: String) -> Unit,
    strictPullups: Boolean, onStrictPullups: (Boolean) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
) {
    val lift = entry.lift
    val count = entry.workingSets.size
    val done = lift != null && count >= lift.sets
    var guide by remember { mutableStateOf(false) }
    if (guide) ModalBottomSheet(onDismissRequest = { guide = false },
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(.88f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(lift?.title ?: entry.exercise.name, style = MaterialTheme.typography.headlineSmall)
            if (entry.exercise.id == BENCH) Text("Warm up with the empty bar, then gradually increase to your working weight. Use safeties or a spotter. For paused reps, settle briefly at the chest without bouncing.", color = Fire)
            Guide(entry.exercise)
            Spacer(Modifier.height(30.dp))
        }
    }
    Surface(shape = MaterialTheme.shapes.large, color = Panel, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (lift != null) Tag("${if(done) "COMPLETE" else "SET ${count+1} OF ${lift.sets}"}    ·    ${formatClock(lift.rest)} REST", Fire)
            val versions = lift?.let { variantsOf(it.slot) }.orEmpty()
            var choosing by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(lift?.title ?: entry.exercise.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (versions.size > 1) TextButton({ choosing = !choosing }) { Text(if (choosing) "Close" else "Variation") }
            }
            if (choosing && lift != null) {
                Text(if (entry.sets.isEmpty()) "Each version has its own log and weights. Your choice is kept for next time."
                    else "The sets you logged today move to the version you pick.", color = Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    versions.forEach { v -> FilterChip(lift.id == v.id, { onVariant(lift.slot, v.id) }, { Text(v.label + picks[v.id]?.let { "  ·  $it" }.orEmpty()) }) }
                }
                if (lift.id in pullups) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(strictPullups, { onStrictPullups(true) }, { Text("Strict") })
                    FilterChip(!strictPullups, { onStrictPullups(false) }, { Text("Assisted") })
                }
            }
            if (lift != null && !done) com.amine.anvil.ui.common.ExercisePicture(entry.exercise.id) { guide = true }
            val beat = entry.previous.getOrNull(count)
            entry.next?.let { target ->
                Surface(shape=MaterialTheme.shapes.medium,color=Ink,modifier=Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text(target.label(entry.exercise.perHand),color=Fire,style=MaterialTheme.typography.titleLarge)
                        Text("${target.role}   ·   Leave ${target.rir} reps in reserve",style=MaterialTheme.typography.labelLarge)
                        beat?.let { Text("To beat   ${it.short()}",style=MaterialTheme.typography.labelLarge) }
                        Text(target.why,color=Muted,style=MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (entry.exercise.perHand && entry.next == null) Text("Weight per hand", style = MaterialTheme.typography.bodySmall, color = Muted)
            if (entry.previous.isNotEmpty() && (entry.next == null || beat == null)) {
                Text("Last   " + entry.previous.joinToString("   ·   ") { if(it.assisted) "Assisted × ${it.reps}" else "${it.weightKg.formatKg()} × ${it.reps}" },
                    style = MaterialTheme.typography.bodyMedium, color = Muted)

            }
            if (entry.sets.isNotEmpty()) HorizontalDivider()
            entry.sets.forEachIndexed { index, set ->
                val last = entry.previous.getOrNull(entry.workingSets.indexOf(set))
                SetRow(index+1, set, entry.exercise.perHand, last != null && set.beats(last)) { onDeleteSet(set.id) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // The picture opens the guide too, so the button only shows without one.
                if (lift == null || done || entry.exercise.id !in com.amine.anvil.ui.common.pictures())
                    OutlinedButton({ guide = true }, Modifier.heightIn(min=48.dp)) { Text("Guide") }
                Button(onAddSet, Modifier.weight(1f).heightIn(min=48.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = if (done) MaterialTheme.colorScheme.tertiaryContainer else Fire,
                        contentColor = if (done) MaterialTheme.colorScheme.tertiary else Ink)) {
                    Text(if (done) "✓  Done  /  + set" else if (lift == null) "+ Log set" else "Log set ${count+1} of ${lift.sets}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SetRow(index: Int, set: SetEntity, perHand: Boolean, better: Boolean, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (set.isWarmup) "W" else index.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(24.dp),
        )
        Text(
            text = if(set.assisted) "Assisted" else "${set.weightKg.formatKg()} kg" + if (perHand) " x2" else "",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${set.reps} reps" + (set.rir?.let { " · $it RIR" } ?: ""),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (better) Text("▲", Modifier.padding(end = 6.dp).semantics { contentDescription = "Better than last time" },
            color = MaterialTheme.colorScheme.tertiary)
        Text(
            text = if (set.e1rm > 0) "≈${set.e1rm.roundToInt()}" else "—",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp),
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete set",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Full-screen moment when a set beats the all-time best for that lift. */
@Composable
fun PrDialog(celebration: PrCelebration, onDismiss: () -> Unit) {
    LaunchedEffect(celebration) { }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New PR", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column {
                Text(celebration.exerciseName, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = celebration.e1rm.roundToInt().toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "kg e1RM",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Text(
                    text = "from ${celebration.weightKg.formatKg()} kg x ${celebration.reps}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (celebration.previousBest > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Previous best ${celebration.previousBest.roundToInt()} kg " +
                            "(+${(celebration.e1rm - celebration.previousBest).formatKg()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Nice") } },
    )
}
