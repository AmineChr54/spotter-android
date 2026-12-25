package com.amine.anvil.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.amine.anvil.domain.*
import com.amine.anvil.ui.common.Movement
import com.amine.anvil.ui.common.formatClock
import com.amine.anvil.ui.common.pictures
import com.amine.anvil.ui.theme.*
import com.amine.anvil.ui.today.Tag
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A light set of the first lift. [bar] is the total barbell load, if there is one. */
private data class LightSet(val title: String, val cue: String, val bar: Double? = null)

private fun lightSets(day: DayType, lift: Lift?, previous: Double?): List<LightSet> {
    val first = lift?.id
    val load = previous ?: if (day == DayType.C) 52.5 else 60.0
    fun kg(ratio: Double) = (load * ratio / 2.5).roundToInt() * 2.5
    fun dumbbells(fraction: Double) = ((previous ?: 14.0) * fraction / 2.0).roundToInt().coerceAtLeast(1)*2
    return when {
        first == BENCH && load >= 35 -> listOf(
            LightSet("20 kg × 10","Empty bar. Set your feet and touch your chest gently. Rest 45 seconds.",20.0),
            LightSet("${kg(.67).formatKg()} kg × 5","Repeat the same bar path. Rest 60 seconds.",kg(.67)),
            LightSet("${kg(.83).formatKg()} kg × 2","Two smooth reps. Rest 1–2 min before working sets. Use a spotter or safeties.",kg(.83)),
        )
        first != null && variant(first)?.perHand == true -> listOf(
            LightSet("${dumbbells(.3)} kg each × 8","Very light. Keep your wrists over your elbows. Rest 45 seconds."),
            LightSet("${dumbbells(.5)} kg each × 5","About half your planned load per hand. Rest 60 seconds."),
            LightSet("${dumbbells(.75)} kg each × 2","About three quarters of your working load. Rest 1–2 minutes."),
        )
        else -> listOf(LightSet("8 easy reps","Use a very light load or assistance."),
            LightSet("3 smooth reps","Add a little resistance and rest 1–2 minutes."))
    }
}

/**
 * Guided warm-up, one step at a time like focus mode. The machine steps run on
 * by themselves so the phone can sit on the console. Drills wait for Start,
 * because you have to walk over and get into position first.
 */
@Composable
fun Warmup(day: DayType, lift: Lift?, previous: Double?, onDone: () -> Unit) {
    val context = LocalContext.current
    var machine by rememberSaveable(day) { mutableStateOf(day.warmupMachine) }
    val steps = remember(day,machine) { day.warmup(machine) }
    val light = remember(day,lift,previous) { lightSets(day,lift,previous) }
    val total = steps.size + light.size
    var index by rememberSaveable(day) { mutableIntStateOf(0) }
    // Wall-clock deadline while running, 0 while paused.
    var endsAt by rememberSaveable(day) { mutableLongStateOf(0L) }
    var leftMs by rememberSaveable(day) { mutableLongStateOf(steps[0].seconds * 1000L) }

    fun open(i: Int, running: Boolean, from: Long = System.currentTimeMillis()) {
        index = i
        leftMs = (steps.getOrNull(i)?.seconds ?: 0) * 1000L
        endsAt = if (running && i < steps.size) from + leftMs else 0L
    }
    LaunchedEffect(endsAt) {
        if (endsAt == 0L) return@LaunchedEffect
        while (true) {
            leftMs = (endsAt - System.currentTimeMillis()).coerceAtLeast(0)
            if (leftMs == 0L) break
            delay(200)
        }
        val runsOn = steps[index].machine && steps.getOrNull(index + 1)?.machine == true
        RestAlarm.buzz(context, if (runsOn) 400 else 1000)
        open(index + 1, runsOn, endsAt)
    }

    val step = steps.getOrNull(index)
    val set = light.getOrNull(index - steps.size)
    Surface(shape=MaterialTheme.shapes.large,color=Panel,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Tag("WARM-UP    ·    ${(index+1).coerceAtMost(total)} OF $total",Fire)
                    Text(when {
                        step?.machine == true -> machine.label
                        step != null -> "Get ready"
                        else -> "Light sets of your first lift"
                    },style=MaterialTheme.typography.bodyMedium,color=Muted)
                }
                TextButton(onDone) { Text("Skip") }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                repeat(total) { i ->
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape)
                        .background(if(i <= index) Fire else MaterialTheme.colorScheme.surfaceContainerHighest))
                }
            }
            if (index == 0 && endsAt == 0L) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                WarmupMachine.entries.forEach { m -> FilterChip(machine == m,{ machine = m },{ Text(m.label) }) }
            }
            if (step != null) {
                step.pic?.let { pictures()[it] }?.let { slug ->
                    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                        Movement(slug,Modifier.weight(1f).height(130.dp))
                        Movement(slug,Modifier.weight(1f).height(130.dp),"end")
                    }
                }
                Text(step.title,style=MaterialTheme.typography.headlineSmall)
                Text(step.cue,style=MaterialTheme.typography.bodyLarge)
                Text(formatClock(ceil(leftMs / 1000.0).toInt()),style=MaterialTheme.typography.displayLarge,color=Fire,
                    modifier=Modifier.align(Alignment.CenterHorizontally))
                LinearProgressIndicator({ 1f - leftMs / (step.seconds * 1000f) },Modifier.fillMaxWidth())
                steps.getOrNull(index + 1)?.let { Text("Next    ${it.title}",color=Muted) }
                Button({
                    if (endsAt == 0L) endsAt = System.currentTimeMillis() + leftMs
                    else { leftMs = (endsAt - System.currentTimeMillis()).coerceAtLeast(0); endsAt = 0L }
                },Modifier.fillMaxWidth().height(54.dp)) {
                    Text(if (endsAt != 0L) "Pause" else if (leftMs < step.seconds * 1000L) "Continue" else "Start")
                }
                TextButton({ open(index + 1, endsAt != 0L && step.machine && steps.getOrNull(index + 1)?.machine == true) },
                    Modifier.fillMaxWidth()) { Text("Next step") }
            } else if (set != null) {
                Text(set.title,style=MaterialTheme.typography.headlineSmall)
                Text(set.cue,style=MaterialTheme.typography.bodyLarge)
                set.bar?.let { BarLoad(it) }
                Text("Does not count as a work set. If it feels heavy, reduce the load. Stop for sharp pain.",
                    style=MaterialTheme.typography.bodySmall,color=Muted)
                Button({ if (index + 1 == total) onDone() else index++ },Modifier.fillMaxWidth().height(54.dp)) {
                    Text(if (index + 1 == total) "Start working sets" else "Done")
                }
            }
        }
    }
}
