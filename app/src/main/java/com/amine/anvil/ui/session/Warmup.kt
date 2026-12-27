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
import com.amine.anvil.AnvilApp
import com.amine.anvil.domain.*
import com.amine.anvil.ui.common.Movement
import com.amine.anvil.ui.common.formatClock
import com.amine.anvil.ui.common.pictures
import com.amine.anvil.ui.theme.*
import com.amine.anvil.ui.today.Tag
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A light set of the first lift with the [rest] after it. [bar] is the total barbell load, if there is one. */
private data class LightSet(val title: String, val cue: String, val rest: Int, val bar: Double? = null)

private fun lightSets(day: DayType, lift: Lift?, previous: Double?): List<LightSet> {
    val first = lift?.id
    val load = previous ?: if (day == DayType.C) 52.5 else 60.0
    fun kg(ratio: Double) = (load * ratio / 2.5).roundToInt() * 2.5
    fun dumbbells(fraction: Double) = ((previous ?: 14.0) * fraction / 2.0).roundToInt().coerceAtLeast(1)*2
    return when {
        first == BENCH && load >= 35 -> listOf(
            LightSet("20 kg × 10","Empty bar. You work up to ${load.formatKg()} kg.",45,20.0),
            LightSet("${kg(.67).formatKg()} kg × 5","Fast and clean.",60,kg(.67)),
            LightSet("${kg(.83).formatKg()} kg × 2","Last light set. Then ${load.formatKg()} kg. Use a spotter or safeties.",90,kg(.83)),
        )
        first != null && variant(first)?.perHand == true -> listOf(
            LightSet("${dumbbells(.3)} kg each × 8","Very light.",45),
            LightSet("${dumbbells(.5)} kg each × 5","Easy.",60),
            LightSet("${dumbbells(.75)} kg each × 2","Almost your working weight.",90),
        )
        else -> listOf(LightSet("8 easy reps","Very light.",45),
            LightSet("3 smooth reps","A bit heavier.",90))
    }
}

/**
 * Guided warm-up, one step at a time like focus mode. After Start the drills run
 * on by themselves with a buzz in between, so the phone can lie on the floor.
 */
@Composable
fun Warmup(day: DayType, lift: Lift?, previous: Double?, onDone: () -> Unit) {
    val context = LocalContext.current
    val settings = (context.applicationContext as AnvilApp).settings
    val scope = rememberCoroutineScope()
    val cardio by settings.cardio.collectAsState(Cardio.JACKS)
    val steps = remember(day,cardio) { day.warmup(cardio) }
    val light = remember(day,lift,previous) { lightSets(day,lift,previous) }
    val total = steps.size + light.size
    var index by rememberSaveable(day) { mutableIntStateOf(0) }
    var begun by rememberSaveable(day) { mutableStateOf(false) }
    // Wall-clock deadline while running, 0 while paused.
    var endsAt by rememberSaveable(day) { mutableLongStateOf(0L) }
    var leftMs by rememberSaveable(day) { mutableLongStateOf(steps[0].seconds * 1000L) }

    // Another start has another length. Once it has been started, the choice is gone.
    LaunchedEffect(cardio) { if (index == 0 && !begun) leftMs = steps[0].seconds * 1000L }

    // Rest between the light sets. The next set is already on screen, so the plates can go on.
    var restUntil by rememberSaveable(day) { mutableLongStateOf(0L) }
    var restMs by rememberSaveable(day) { mutableLongStateOf(0L) }
    LaunchedEffect(restUntil) {
        if (restUntil == 0L) return@LaunchedEffect
        while (true) {
            restMs = (restUntil - System.currentTimeMillis()).coerceAtLeast(0)
            if (restMs == 0L) break
            delay(200)
        }
        RestAlarm.buzz(context, 600)
        restUntil = 0L
    }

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
        val runsOn = index + 1 < steps.size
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
                    Text(if (step != null && index == 0 && cardio != Cardio.JACKS) "Then the open area with the pull-up bars"
                        else if (step != null) "Open area with the pull-up bars" else "Now at your first lift: ${lift?.title.orEmpty()}",style=MaterialTheme.typography.bodyMedium,color=Muted)
                }
                TextButton(onDone) { Text("Skip") }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                repeat(total) { i ->
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape)
                        .background(if(i <= index) Fire else MaterialTheme.colorScheme.surfaceContainerHighest))
                }
            }
            if (step != null) {
                if (index == 0 && !begun) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Cardio.entries.forEach { FilterChip(it == cardio,{ scope.launch { settings.setCardio(it) } },{ Text(it.label,maxLines=1) }) }
                }
                pictures()[step.pic]?.let { slug ->
                    Movement(slug,Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium))
                }
                Text(step.title,style=MaterialTheme.typography.headlineSmall)
                Text(step.cue,style=MaterialTheme.typography.bodyLarge)
                Text(formatClock(ceil(leftMs / 1000.0).toInt()),style=MaterialTheme.typography.displayLarge,color=Fire,
                    modifier=Modifier.align(Alignment.CenterHorizontally))
                LinearProgressIndicator({ 1f - leftMs / (step.seconds * 1000f) },Modifier.fillMaxWidth())
                steps.getOrNull(index + 1)?.let { Text("Next    ${it.title}",color=Muted) }
                Button({
                    begun = true
                    if (endsAt == 0L) endsAt = System.currentTimeMillis() + leftMs
                    else { leftMs = (endsAt - System.currentTimeMillis()).coerceAtLeast(0); endsAt = 0L }
                },Modifier.fillMaxWidth().height(54.dp)) {
                    Text(if (endsAt != 0L) "Pause" else if (leftMs < step.seconds * 1000L) "Continue" else "Start")
                }
                TextButton({ open(index + 1, endsAt != 0L) },
                    Modifier.fillMaxWidth()) { Text("Next step") }
            } else if (set != null || restUntil != 0L) {
                lift?.let { first -> pictures()[first.id]?.let { slug ->
                    Movement(slug,Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium))
                } }
                if (restUntil != 0L) {
                    Text("Rest",color=Muted,modifier=Modifier.align(Alignment.CenterHorizontally))
                    Text(formatClock(ceil(restMs / 1000.0).toInt()),style=MaterialTheme.typography.displayLarge,color=Fire,
                        modifier=Modifier.align(Alignment.CenterHorizontally))
                    Text(if (set == null) "Next    Your first working set" else "Next    ${set.title}",style=MaterialTheme.typography.titleMedium)
                    set?.bar?.let { BarLoad(it) }
                    Button({ restUntil = 0L; if (set == null) onDone() },Modifier.fillMaxWidth().height(54.dp)) {
                        Text(if (set == null) "Start working sets" else "I'm ready")
                    }
                } else if (set != null) {
                Text(set.title,style=MaterialTheme.typography.headlineSmall)
                Text(set.cue,style=MaterialTheme.typography.bodyLarge)
                set.bar?.let { BarLoad(it) }
                Button({ restMs = set.rest * 1000L; restUntil = System.currentTimeMillis() + restMs; index++ },Modifier.fillMaxWidth().height(54.dp)) {
                    Text("Done")
                }
                }
            } else {
                Text("Warm. Let's go.",style=MaterialTheme.typography.headlineSmall)
                Button(onDone,Modifier.fillMaxWidth().height(54.dp)) { Text("Start working sets") }
            }
        }
    }
}
