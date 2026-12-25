package com.amine.anvil.ui.prs

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.CheckinEntity
import com.amine.anvil.domain.*
import com.amine.anvil.ui.common.WeekFigure
import com.amine.anvil.ui.common.anvilFactory
import com.amine.anvil.ui.theme.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProgressState(
    val muscles: Map<String, Double> = mainMuscles.associateWith { 0.0 },
    val checkins: List<CheckinEntity> = emptyList(),
) {
    val trained get() = muscles.filterValues { it >= 1 }.keys
}

class ProgressViewModel(private val repo: Repository) : ViewModel() {
    val state = combine(repo.workSets(), repo.allExercises(), repo.checkins()) { work, library, checkins ->
        ProgressState(muscleSets(work, library.associateBy { it.id }, System.currentTimeMillis()), checkins)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressState())

    fun export(onReady: (String) -> Unit) { viewModelScope.launch { onReady(repo.exportCheckinCsv()) } }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> ProgressViewModel(app.repository) }
    }
}

/** Two quiet cards. Details are one tap away. */
@Composable
fun ProgressCards() {
    val vm: ProgressViewModel = viewModel(factory = ProgressViewModel.factory())
    val state by vm.state.collectAsStateWithLifecycle()
    var muscles by remember { mutableStateOf(false) }
    var days by remember { mutableStateOf(false) }
    QuietCard("Muscles this week", "${state.trained.size} of ${mainMuscles.size} trained", "Map") { muscles = true }
    if (state.checkins.isNotEmpty()) QuietCard("Good days",
        if (state.checkins.size < INSIGHT_CHECKINS) "${state.checkins.size} of $INSIGHT_CHECKINS check-ins" else "What they have in common", "Look") { days = true }
    if (muscles) MuscleMap(state) { muscles = false }
    if (days) GoodDays(state.checkins, vm) { days = false }
}

@Composable
private fun QuietCard(title: String, line: String, action: String, onClick: () -> Unit) {
    Surface(onClick, shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(24.dp, 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(line, style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            Text(action, color = Fire, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MuscleMap(state: ProgressState, close: () -> Unit) {
    Dialog(close) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Last 7 days", style = MaterialTheme.typography.headlineSmall)
                Text("Trained muscles light up  ·  Drag to rotate", color = Fire)
                WeekFigure(state.trained, Modifier.fillMaxWidth().weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    state.muscles.entries.chunked((mainMuscles.size + 1) / 2).forEach { half ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            half.forEach { (muscle, sets) ->
                                Row {
                                    Text(muscle.replaceFirstChar { it.uppercase() }, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    Text(sets.formatKg(), style = MaterialTheme.typography.bodySmall, color = if (sets >= MUSCLE_GOAL) Fire else Muted)
                                }
                                LinearProgressIndicator({ (sets / MUSCLE_GOAL).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Text("Helping muscles count as half a set. A full bar is $MUSCLE_GOAL sets, a rough target and not a limit.",
                    style = MaterialTheme.typography.bodySmall, color = Muted)
                Button(close, Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoodDays(checkins: List<CheckinEntity>, vm: ProgressViewModel, close: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(close) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Good days", style = MaterialTheme.typography.headlineSmall)
            val found = insights(checkins)
            when {
                checkins.size < INSIGHT_CHECKINS -> Text("${INSIGHT_CHECKINS - checkins.size} more check-ins until the first comparison.")
                found.isEmpty() -> Text("No clear pattern yet.")
                else -> found.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
            Text("Energy runs from 1 to 5. This is a pattern, not proof.", color = Muted, style = MaterialTheme.typography.bodySmall)
            TextButton({
                vm.export { csv ->
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv")
                        .putExtra(Intent.EXTRA_TEXT, csv).putExtra(Intent.EXTRA_SUBJECT, "Spotter check-ins"), "Export check-ins"))
                }
            }) { Text("Export as CSV") }
        }
    }
}
