package com.amine.anvil.domain

import com.amine.anvil.data.db.SetEntity
import com.amine.anvil.data.db.WorkoutSummary
import kotlin.math.floor
import kotlin.math.round

private const val DAY_MS = 86_400_000L
private val legs = setOf(LEG_PRESS, HACK, HINGE, CURL, CALF)

data class Target(
    val kg: Double, val reps: Int, val rir: Int, val why: String,
    val role: String = "Work", val assisted: Boolean = false
) {
    fun label(each: Boolean = false): String {
        val load = when {
            assisted -> "Assisted"
            kg == 0.0 -> "Bodyweight"
            each -> "${kg.formatKg()} kg each"
            else -> "${kg.formatKg()} kg"
        }
        return "$load × $reps"
    }
}

data class Prescription(val lift: Lift, val targets: List<Target>, val previous: List<SetEntity>) {
    val each get() = variant(lift.id)?.perHand == true
    val summary: String get() = targets.groupBy { it.label(each) }.entries.joinToString("   ·   ") {
        (if (it.value.size > 1) "${it.value.size} sets of " else "") + it.key
    }
}

/** The set shows room for more than the whole rep range plus the planned reserve. */
private fun SetEntity.tooEasy(high: Int, reserve: Int) = !assisted && rir != null && reps + rir > high + reserve

/**
 * Load that should land on [low] reps with [reserve] left, from the Epley estimate.
 * At least one step up, at most about 15% so one generous rating cannot overshoot.
 */
private fun SetEntity.heavier(low: Int, reserve: Int, step: Double): Double {
    val ideal = weightKg * (1 + (reps + (rir ?: 0)) / 30.0) / (1 + (low + reserve) / 30.0)
    return maxOf(weightKg + step, floor(minOf(ideal, weightKg * 1.15) / step) * step)
}

private data class Visit(val sets: List<SetEntity>, val age: Long) {
    fun clean(min: Int, n: Int, reserve: Int = 1): Boolean =
        sets.size >= n && sets.take(n).all { it.reps >= min && (it.rir ?: reserve) >= reserve }
    fun strained(min: Int) = sets.any { it.reps < min || it.rir == 0 }
}

/**
 * Stateless prescriptions from completed sessions. The active workout's start time
 * anchors the lookback so a screen reload or midnight does not change the plan.
 */
class Coach(
    history: List<WorkoutSummary> = emptyList(),
    work: List<SetEntity> = emptyList(),
    private val now: Long = System.currentTimeMillis()
) {
    private val byWorkout = work.filterNot { it.isWarmup }.groupBy { it.workoutId }
    private val completed = history.filter { it.finishedAt != null && it.id in byWorkout }
        .sortedWith(compareByDescending<WorkoutSummary> { it.startedAt }.thenByDescending { it.id })
    private val training = completed.filter { DayType.from(it.dayType) in DayType.rotation }
    val count = training.size
    val intro = count < 6
    val next = DayType.next(training.map { it.dayType })
    val lastId = training.firstOrNull()?.id ?: 0L
    val pullupBest = completed.asSequence().flatMap { byWorkout.getValue(it.id).asSequence() }
        .filter { it.exerciseId == PULLUP && !it.assisted && it.weightKg == 0.0 }
        .maxOfOrNull { it.reps } ?: 0
    val stage get() = if (intro) "Foundation · ${count+1} of 6" else "Adaptive · Session ${count+1}"

    private fun visits(id: String, day: DayType): List<Visit> = completed.asSequence()
        .filter { id != BENCH || it.dayType == day.name }
        .mapNotNull { session ->
            val rows = byWorkout.getValue(session.id).filter { it.exerciseId == id }
                .sortedWith(compareBy<SetEntity> { it.performedAt }.thenBy { it.id })
            if (rows.isEmpty()) null else Visit(rows, (now-session.startedAt).coerceAtLeast(0) / DAY_MS)
        }.take(3).toList()

    fun plan(day: DayType, short: Boolean, swaps: Map<String, String> = emptyMap(),
             current: List<SetEntity> = emptyList(), foundation: Boolean = intro,
             strictPullups: Boolean = true): List<Prescription> {
        // Once a version has a set today, it stays for the whole workout.
        val logged = current.map { it.exerciseId }.distinct()
        val picks = day.lifts(false, foundation).associate { lift ->
            val ids = variantsOf(lift.slot).map { it.id }
            val done = logged.filter { it in ids }
            val pick = swaps[lift.slot] ?: lift.slot
            lift.slot to (if (done.isEmpty() || pick in done) pick else done.first())
        }
        return day.lifts(short, foundation, picks).map { base ->
            val past = visits(base.id,day)
            val last = past.firstOrNull()
            val stale = last != null && last.age >= 21
            val top = !foundation && day == DayType.A && base.id == BENCH
            val min = if (top) 4 else base.low
            val reset = !foundation && (stale || (past.size >= 2 && past.take(2).all { it.strained(min) }))
            val volume = when {
                foundation -> 2
                reset -> minOf(2,base.sets)
                base.slot == CALF -> if (last?.clean(base.low,1,2) == true) 2 else 1
                base.slot in legs -> {
                    val twoGood = past.size >= 2 && past.take(2).all { it.clean(base.low,2,2) }
                    val solid = twoGood && past.take(2).all { it.clean(base.low,3,2) }
                    minOf(base.sets, if (solid) 4 else if (twoGood) 3 else 2)
                }
                else -> base.sets
            }
            val lift = base.copy(sets=volume)
            val today = current.filter { it.exerciseId == lift.id && !it.isWarmup }.sortedBy { it.id }
            val rows = last?.sets.orEmpty()
            val first = rows.firstOrNull()
            val step = if (variant(lift.id)?.perHand == true) 2.0 else 2.5
            val body = lift.id in pullups
            val floorKg = when (lift.id) {
                BENCH, HINGE -> 20.0
                in pullups -> 0.0
                else -> step
            }
            fun lower(kg: Double, factor: Double): Double {
                if (kg <= floorKg) return kg
                return minOf(kg-step,round(kg*factor/step)*step).coerceAtLeast(floorKg)
            }
            val reserve = if (foundation || reset || stale) 3 else 2
            val baseWeight = first?.weightKg ?: seed(lift.id, day)
            val miss = last?.strained(min) == true
            val wasTop = top && rows.size >= 2 && rows[1].weightKg < baseWeight
            val enough = if (top && !wasTop) 2 else volume
            val capped = if (wasTop) {
                rows.size >= 3 && first != null && first.reps >= 5 &&
                    rows.drop(1).take(2).all { it.reps >= 8 && it.weightKg >= baseWeight * .88 }
            } else rows.size >= enough && rows.take(enough).all {
                it.weightKg == baseWeight && it.reps >= lift.high && it.assisted == first?.assisted
            }
            val effortOK = rows.take(enough).all { (it.rir ?: 2) >= 2 }
            val repeat = past.getOrNull(1)?.let { v ->
                v.clean(if (wasTop) 5 else lift.high,enough) && v.sets.first().weightKg == baseWeight
            } == true
            val room = rows.take(enough).all { (it.rir ?: 0) >= 2 } || repeat
            val increase = !foundation && !reset && !miss && capped && effortOK && room &&
                (baseWeight == 0.0 || step <= baseWeight * .101 || repeat)
            val easy = if (top || reset || stale || miss) null else rows.filter { !it.assisted }.maxByOrNull { it.weightKg }
            val jump = easy != null && (easy.tooEasy(lift.high,reserve) || first?.tooEasy(lift.high,reserve) == true && easy.weightKg > baseWeight)
            val assisted = body && !strictPullups && when {
                first == null -> true
                first.assisted -> !increase
                baseWeight == 0.0 && (miss || stale) -> true
                else -> false
            }
            val weight = when {
                assisted || first?.assisted == true -> 0.0
                jump -> if (easy.tooEasy(lift.high,reserve)) easy.heavier(lift.low,reserve,step) else easy.weightKg
                stale || reset -> lower(baseWeight,.9)
                miss -> lower(baseWeight,.95)
                increase -> baseWeight+step
                else -> baseWeight
            }
            val reason = when {
                stale -> "Three weeks away from this lift. Start lighter and check your form."
                reset -> "Two tough sessions. Fewer sets and more reps in reserve today."
                first == null && body && strictPullups -> "Strict reps. Stop with $reserve clean reps left."
                first == null && body -> "Start with support. Choose strict if these are easy without help."
                first == null && lift.id != lift.slot -> "First time on this version, so this is a guess. Find a weight that leaves $reserve clean reps."
                first == null -> "Starting estimate. Adjust to the equipment and leave $reserve clean reps."
                miss -> "Last time you missed the range or reached failure. Ease back."
                jump -> "Last time was too easy, so this is heavier."
                foundation -> "Build a baseline. Keep 2–3 clean reps in reserve."
                increase && first.assisted && !strictPullups -> "Assisted reps are solid. Try a strict set and use help if needed."
                increase -> "You cleared the range. Try one weight step up."
                capped -> "Repeat this load. Confirm two clean reps left before increasing."
                else -> "Build reps at your last load before increasing weight."
            }
            val topKg = today.firstOrNull()?.weightKg ?: weight
            val topReps = if (increase || reset || miss || !wasTop) 4 else
                if ((first?.rir ?: 2) >= 2) 5 else 4
            val targets = mutableListOf<Target>()
            repeat(volume) { index ->
                val prior = today.getOrNull(index-1)
                val old = rows.getOrNull(index)
                val back = top && index > 0
                val low = if (back) 6 else lift.low
                val high = if (back) 8 else lift.high
                val missedToday = prior != null && (prior.rir == 0 ||
                    prior.reps < (if (top && index == 1) 4 else low))
                // The last set today says more than the plan. The bench top set has its own back-off rule.
                val easyToday = !top && prior != null && prior.tooEasy(high,reserve)
                val previousKg = prior?.weightKg ?: targets.lastOrNull()?.kg ?: weight
                val nextKg = when {
                    top && index == 1 -> lower(topKg, if (missedToday || prior?.rir == 1) .9 else .925)
                    missedToday -> lower(previousKg,.95)
                    easyToday -> prior!!.heavier(low,reserve,step)
                    else -> previousKg
                }
                val support = body && !strictPullups && (prior?.let { it.assisted || (missedToday && nextKg == 0.0) } ?: targets.lastOrNull()?.assisted ?: assisted)
                val reps = when {
                    top && index == 0 -> topReps
                    missedToday || easyToday || reset || stale || miss -> low
                    prior?.rir == 1 -> low
                    // Same load again: keep the reps you just showed instead of starting over.
                    !back && prior != null && prior.weightKg == nextKg && prior.assisted == support && (prior.rir ?: 0) >= reserve ->
                        prior.reps.coerceIn(low,high)
                    increase || jump || old == null -> low
                    back && !wasTop -> low
                    old.weightKg != nextKg || old.assisted != support -> low
                    foundation -> (old.reps + if ((old.rir ?: 0) >= 3) 1 else 0).coerceIn(low,high)
                    else -> (old.reps + if ((old.rir ?: 2) >= 2) 1 else 0).coerceIn(low,high)
                }
                val explanation = when {
                    missedToday -> "Hard last set. Take the lighter target or stop if form slips."
                    easyToday -> "That was too easy. Go heavier for this set."
                    back -> "Back-off based on today's actual top set."
                    prior != null && prior.weightKg != weight -> "Based on the weight you just logged."
                    else -> reason
                }
                targets += Target(if (support) 0.0 else nextKg,reps,reserve,explanation,
                    if (back) "Back-off" else if (top) "Top set" else "Work",support)
            }
            Prescription(lift,targets,rows)
        }
    }

    private fun seed(id: String, day: DayType) =
        if (id == BENCH && day == DayType.C) 52.5 else variant(id)?.startKg ?: 7.5
}
