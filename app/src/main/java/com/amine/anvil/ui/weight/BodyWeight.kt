package com.amine.anvil.ui.weight

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amine.anvil.AnvilApp
import com.amine.anvil.data.Repository
import com.amine.anvil.data.db.BodyWeightEntity
import com.amine.anvil.data.db.E1rmPoint
import com.amine.anvil.data.prefs.SettingsStore
import com.amine.anvil.domain.*
import com.amine.anvil.ui.common.anvilFactory
import com.amine.anvil.ui.common.formatDate
import com.amine.anvil.ui.prs.E1rmChart
import com.amine.anvil.ui.theme.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class WeightState(
    /** Newest first. */
    val entries: List<BodyWeightEntity> = emptyList(),
    val gear: List<Gear> = gearDefaults,
    val ready: Boolean = false,
) {
    val average get() = weekAverage(entries.map { it.measuredAt to it.bodyKg })
}

class WeightViewModel(private val repo: Repository, private val settings: SettingsStore) : ViewModel() {
    val state = combine(repo.bodyWeights(), settings.gear) { entries, gear -> WeightState(entries, gear, true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightState())

    fun log(scaleKg: Double, worn: Set<String>) {
        val gear = state.value.gear
        viewModelScope.launch { repo.logBodyWeight(scaleKg, gearKg(gear, worn), worn) }
    }
    fun delete(id: Long) { viewModelScope.launch { repo.deleteBodyWeight(id) } }
    fun setGrams(name: String, grams: Int) { viewModelScope.launch { settings.setGearGrams(name, grams) } }
    fun export(onReady: (String) -> Unit) { viewModelScope.launch { onReady(repo.exportBodyWeightCsv()) } }

    companion object {
        fun factory() = anvilFactory { app: AnvilApp -> WeightViewModel(app.repository, app.settings) }
    }
}

private fun Double.kg() = String.format(Locale.US, "%.1f", this)

/** One quiet card on the Progress tab. Everything else is in the sheet behind it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyWeightCard() {
    val vm: WeightViewModel = viewModel(factory = WeightViewModel.factory())
    val state by vm.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    Surface({ open = true }, shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(24.dp, 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Body weight", style = MaterialTheme.typography.titleMedium)
                Text(state.average?.let { "${it.kg()} kg  ·  7-day average" } ?: "Not logged yet",
                    style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            Text("Weigh in", color = Fire, style = MaterialTheme.typography.labelLarge)
        }
    }
    if (open && state.ready) ModalBottomSheet({ open = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { WeightSheet(state, vm) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightSheet(state: WeightState, vm: WeightViewModel) {
    val context = LocalContext.current
    val last = state.entries.firstOrNull()
    var text by remember { mutableStateOf("") }
    // Most weigh-ins look like the one before.
    var worn by remember { mutableStateOf(last?.worn ?: gearUsual) }
    var adjusting by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(false) }
    val scale = parseScale(text)
    val extra = gearKg(state.gear, worn)

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Weigh in", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(text, { text = it.take(6) }, Modifier.fillMaxWidth(),
            label = { Text("The scale says") }, suffix = { Text("kg") },
            placeholder = last?.let { { Text(it.scaleKg.kg()) } },
            singleLine = true, isError = text.isNotBlank() && scale == null,
            shape = MaterialTheme.shapes.large, textStyle = MaterialTheme.typography.titleLarge,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Text("What are you wearing?", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.gear.forEach { g ->
                FilterChip(g.name in worn, { worn = if (g.name in worn) worn - g.name else worn + g.name }, { Text(g.name) })
            }
        }
        TextButton({ adjusting = !adjusting }) {
            Text(if (adjusting) "Done" else "Clothes  −${String.format(Locale.US, "%.2f", extra)} kg   ·   Adjust")
        }
        if (adjusting) state.gear.filter { it.name in worn }.forEach { g ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.name, Modifier.weight(1f))
                TextButton({ vm.setGrams(g.name, g.grams - 50) }) { Text("−") }
                Text("${g.grams} g")
                TextButton({ vm.setGrams(g.name, g.grams + 50) }) { Text("+") }
            }
        }
        if (scale != null) Text("You  ≈ ${(scale - extra).kg()} kg", style = MaterialTheme.typography.headlineSmall, color = Fire)
        Button({ scale?.let { vm.log(it, worn); text = "" } }, Modifier.fillMaxWidth().height(54.dp), enabled = scale != null) {
            Text("Save")
        }
        if (state.entries.size >= 2) E1rmChart(state.entries.reversed().map { E1rmPoint(it.measuredAt, it.bodyKg) })
        if (last != null) TextButton({ history = !history }) { Text(if (history) "Hide history" else "History") }
        if (history) {
            state.entries.take(30).forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${e.bodyKg.kg()} kg", style = MaterialTheme.typography.bodyLarge)
                        Text("${formatDate(e.measuredAt)}  ·  scale ${e.scaleKg.kg()} kg", color = Muted,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton({ vm.delete(e.id) }) { Icon(Icons.Default.Delete, "Delete weigh-in", tint = Muted, modifier = Modifier.size(18.dp)) }
                }
            }
            TextButton({
                vm.export { csv ->
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv")
                        .putExtra(Intent.EXTRA_TEXT, csv).putExtra(Intent.EXTRA_SUBJECT, "Spotter body weight"), "Export body weight"))
                }
            }) { Text("Export as CSV") }
        }
    }
}
