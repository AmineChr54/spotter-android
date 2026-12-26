package com.amine.anvil.ui.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.amine.anvil.domain.*
import com.amine.anvil.ui.prs.QuietCard
import com.amine.anvil.ui.theme.*
import kotlinx.coroutines.launch

/** A calculator, not a diary: the picks only last until the app is closed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodCard() {
    var open by remember { mutableStateOf(false) }
    // Food index and grams, which survives a rotation or a change of tab.
    var picked by rememberSaveable { mutableStateOf(listOf<Pair<Int, Double>>()) }
    QuietCard("Food estimate", if (picked.isEmpty()) "Rough calories and protein" else foodEstimate(picked.resolve()), "Open") { open = true }
    if (open) ModalBottomSheet({ open = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        FoodSheet(picked) { picked = it }
    }
}

private fun List<Pair<Int, Double>>.resolve() = map { (i, grams) -> foods[i] to grams }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodSheet(picked: List<Pair<Int, Double>>, onChange: (List<Pair<Int, Double>>) -> Unit) {
    var choice by rememberSaveable { mutableStateOf<Int?>(null) }
    var text by rememberSaveable { mutableStateOf("") }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(horizontal = 24.dp).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Food estimate", style = MaterialTheme.typography.headlineSmall)
        if (picked.isNotEmpty()) {
            Text(foodEstimate(picked.resolve()), style = MaterialTheme.typography.titleLarge, color = Fire)
            Column {
                picked.forEachIndexed { n, (i, grams) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(foods[i].label, Modifier.weight(1f))
                        Text("${grams.formatKg()} g", color = Muted)
                        IconButton({ onChange(picked.filterIndexed { at, _ -> at != n }) }) {
                            Icon(Icons.Default.Close, "Remove ${foods[i].label}", Modifier.size(18.dp), tint = Muted)
                        }
                    }
                }
                TextButton({ onChange(emptyList()) }) { Text("Clear") }
            }
        }
        choice?.let { i ->
            val grams = parseGrams(text)
            OutlinedTextField(text, { text = it.take(6) }, Modifier.fillMaxWidth(),
                label = { Text(foods[i].label) }, suffix = { Text("g") }, singleLine = true,
                isError = text.isNotBlank() && grams == null, shape = MaterialTheme.shapes.large,
                supportingText = { Text(grams?.let { foodEstimate(listOf(foods[i] to it)) } ?: "Type the grams") },
                textStyle = MaterialTheme.typography.titleLarge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Button({ grams?.let { onChange(picked + (i to it)); choice = null } }, Modifier.fillMaxWidth().height(54.dp),
                enabled = grams != null) { Text("Add") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            foods.forEachIndexed { i, food ->
                FilterChip(choice == i, {
                    choice = i
                    text = food.portion.toString()
                    scope.launch { scroll.animateScrollTo(0) }
                }, { Text(food.label) })
            }
        }
        Text("Typical values. The pack label is more accurate. Nothing here is saved.",
            style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}
