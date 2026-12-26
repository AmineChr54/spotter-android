package com.amine.anvil.ui.session

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.CheckinEntity
import com.amine.anvil.domain.*
import com.amine.anvil.ui.theme.*

/** One required tap. The rest only shows up after it, and all of it can be skipped. */
@Composable
fun Checkin(workoutId: Long, onSave: (CheckinEntity) -> Unit, onSkip: () -> Unit) {
    var energy by remember { mutableIntStateOf(0) }
    var meal by remember { mutableStateOf<String?>(null) }
    var coffee by remember { mutableStateOf<String?>(null) }
    var crowd by remember { mutableStateOf<String?>(null) }
    Surface(shape = MaterialTheme.shapes.large, color = Panel, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("How is your energy?", style = MaterialTheme.typography.titleLarge)
            Chips(energyLabels, energyLabels.getOrNull(energy - 1)) { energy = energyLabels.indexOf(it) + 1 }
            if (energy > 0) {
                Text("Last meal", color = Muted)
                Chips(mealLabels, meal) { meal = it.takeIf { it != meal } }
                Text("Last coffee", color = Muted)
                Chips(coffeeLabels, coffee) { coffee = it.takeIf { it != coffee } }
                Text("Gym", color = Muted)
                Chips(crowdLabels, crowd) { crowd = it.takeIf { it != crowd } }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onSkip) { Text("Skip", color = Muted) }
                Spacer(Modifier.weight(1f))
                if (energy > 0) Button({
                    onSave(CheckinEntity(workoutId, energy, meal, coffee, crowd, System.currentTimeMillis()))
                }) { Text("Save") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(labels: List<String>, picked: String?, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEach { FilterChip(it == picked, { onPick(it) }, { Text(it) }) }
    }
}
