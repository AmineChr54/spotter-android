package com.amine.anvil.ui.session

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.amine.anvil.domain.*
import com.amine.anvil.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun Warmup(state: SessionState) {
    Warmup(state.dayType,state.exercises.firstOrNull()?.prescription?.targets?.firstOrNull()?.kg,false)
}

@Composable
fun Warmup(day: DayType, previous: Double?, startOpen: Boolean) {
    val first = day.lifts(false,false).firstOrNull()?.id
    var step by rememberSaveable(day) { mutableIntStateOf(0) }
    var open by rememberSaveable(day) { mutableStateOf(startOpen) }
    val load = previous ?: if (day == DayType.C) 52.5 else 60.0
    fun kg(ratio: Double) = ((load * ratio / 2.5).roundToInt() * 2.5).formatKg()
    fun dumbbells(fraction: Double) = ((previous ?: 14.0) * fraction / 2.0).roundToInt().coerceAtLeast(1)*2
    val steps = when {
        first == BENCH && load >= 35 -> listOf(
            "20 kg × 10" to "Empty 20 kg bar. Set your feet and touch your chest gently. Rest 45 seconds.",
            "${kg(.67)} kg × 5" to "Repeat the same bar path. Rest 60 seconds.",
            "${kg(.83)} kg × 2" to "Two smooth reps. Rest 1–2 min before working sets."
        )
        first == "Dumbbell_Shoulder_Press" -> listOf(
            "${dumbbells(.3)} kg each × 8" to "Start with very light dumbbells. Keep your ribs down and wrists over elbows. Rest 45 seconds.",
            "${dumbbells(.5)} kg each × 5" to "Use about half your planned load per hand. Rest 60 seconds.",
            "${dumbbells(.75)} kg each × 2" to "About three quarters of your working load. Rest 1–2 minutes."
        )
        else -> listOf("8 easy reps" to "Use a very light load or assistance.", "3 smooth reps" to "Add a little resistance and rest 1–2 minutes.")
    }
    Surface(shape=MaterialTheme.shapes.large,color=Panel) {
        Column(Modifier.padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.amine.anvil.R.drawable.object1),null,Modifier.size(46.dp))
                TextButton({ open = !open }) {
                Text(if (step == steps.size) "✓  Warm-up complete" else if(open) "Hide warm-up" else "Warm up with me   ·   5 min")
            }
            }
            if(open) {
                Text("Cold? Walk easily for 2–3 minutes. Already warm? Start here. Keep several reps in reserve.", color=Muted)
                if(first == BENCH && load >= 35) Text("Example for ${load.formatKg()} kg including the bar. Scale down for a lighter day. Use a spotter or safeties.", color=Muted)
                steps.getOrNull(step)?.let { (title, cue) ->
                    Text("${step+1} / ${steps.size}    $title",style=MaterialTheme.typography.titleLarge)
                    Text(cue)
                    Button(onClick={ step++ },modifier=Modifier.fillMaxWidth()) { Text("Done") }
                }
                Text("Before pull-ups, try 5 assisted reps then 2–3 with less help. Before your first leg exercise or hinge, rehearse it with 1–2 light sets.", color=Muted)
                Text("Stop for sharp pain. If the easy reps feel heavy, reduce the load. These steps do not count as work sets.",style=MaterialTheme.typography.bodySmall)
                if(step > 0) TextButton({ step = 0 }) { Text("Restart guide") }
            }
        }
    }
}
