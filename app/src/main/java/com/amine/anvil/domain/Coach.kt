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

/** People who log lifts are stronger than most, so an unknown lifter starts at 80% of their average. */
private const val UNKNOWN_LIFTER = .8

/** First weight for ten easy reps of a lift outside the plan. */
fun startingLoad(id: String): Double? = variant(id)?.let {
    val step = if (it.perHand) 2.0 else 2.5
    floor(it.averageKg * UNKNOWN_LIFTER / (1 + 13 / 30.0) / step) * step
}

/** Barbells can pin you, so without a rating they climb in smaller jumps. */
private val barbells = setOf(BENCH, HINGE, "Barbell_Squat", "Barbell_Incline_Bench_Press_-_Medium_Grip",
    "Seated_Barbell_Military_Press", "Bent_Over_Barbell_Row")

/** Loaded with plates on a 20 kg bar. */
fun isBarbell(id: String) = id in barbells

/** Free-weight presses say a lot about each other, much more than a leg press or a curl does. */
private val presses = setOf(BENCH, "Dumbbell_Bench_Press", "Incline_Dumbbell_Press", "Barbell_Incline_Bench_Press_-_Medium_Grip",
    "Dumbbell_Shoulder_Press", "Seated_Barbell_Military_Press")

/** A paused bench is about 5% lighter. */
private const val PAUSED = .95

/**
 * The set shows room for more than the whole rep range plus the planned reserve.
 * Unrated or "4+ left", it also counts when the load is under half of what this lifter
 * should manage ([guess]).
 */
private fun SetEntity.tooEasy(low: Int, high: Int, reserve: Int, guess: Double) = !assisted &&
    (reps + (rir ?: 0) > high + reserve || (rir == null || rir >= 4) && weightKg > 0 && reps >= low && weightKg < guess * .5)

/**
 * Load that should land on [low] reps with [reserve] left, from the Epley estimate.
 * Usually at most 15% up. Far below [guess] the estimate says little, because
 * "4+ left" can mean twenty, so the load may climb faster until it gets there.
 */
private fun SetEntity.heavier(low: Int, reserve: Int, step: Double, guess: Double): Double {
    val ideal = weightKg * (1 + (reps + (rir ?: 0)) / 30.0) / (1 + (low + reserve) / 30.0)
    val fast = if ((rir ?: 0) >= 4) 2.0 else if (exerciseId in barbells) 1.25 else 1.5
    val aim = if (weightKg < guess * .7 && (rir == null || rir >= 4)) minOf(guess, weightKg * fast)
        else minOf(ideal, weightKg * 1.15)
    return maxOf(weightKg + step, floor(aim / step) * step)
}

private data class Visit(val sets: List<SetEntity>, val age: Long) {
    fun clean(min: Int, n: Int, reserve: Int = 1): Boolean =
        sets.size >= n && sets.take(n).all { it.reps >= min && (it.rir ?: reserve) >= reserve }
    /** On [small] lifts going to failure is part of the plan, so only missed reps count. */
    fun strained(min: Int, small: Boolean = false) = sets.any { it.reps < min || it.rir == 0 && !small }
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

    /**
     * How strong this lifter is compared with the average, from every lift with a rated set.
     * Each lift pulls the starting assumption a bit further towards the real number.
     * A free-weight press is judged by the other presses alone, once there is one.
     */
    private fun strength(current: List<SetEntity>, id: String): Double {
        val known = (byWorkout.filterKeys { id -> completed.any { it.id == id } }.values.flatten() + current)
            .filter { !it.isWarmup && !it.assisted && it.weightKg > 0 && it.rir != null && it.rir <= 3 && it.reps + it.rir <= 20 }
            .groupBy { it.exerciseId }
            .let { all -> if (id in presses) all.filterKeys { it in presses }.ifEmpty { all } else all }
            .mapNotNull { (id, sets) ->
                val average = variant(id)?.averageKg?.takeIf { it > 0 } ?: return@mapNotNull null
                sets.maxOf { it.weightKg * (1 + (it.reps + it.rir!!) / 30.0) } / average
            }
        return ((UNKNOWN_LIFTER + known.sum()) / (known.size + 1)).coerceIn(.4, 1.3)
    }

    /** Best estimated bench max of the last six weeks, whichever day it was on. Unrated sets count as all out. */
    private val benchMax = completed.filter { (now - it.startedAt) / DAY_MS < 42 }
        .flatMap { byWorkout.getValue(it.id) }
        .filter { it.exerciseId == BENCH && it.weightKg > 0 && it.reps > 0 && it.reps + (it.rir ?: 0) <= 15 }
        .maxOfOrNull { it.weightKg * (1 + (it.reps + (it.rir ?: 0)) / 30.0) }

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
            val reset = !foundation && (stale || (past.size >= 2 && past.take(2).all { it.strained(min,base.isSmall) }))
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
                in barbells -> 20.0
                in pullups -> 0.0
                else -> step
            }
            fun lower(kg: Double, factor: Double): Double {
                if (kg <= floorKg) return kg
                return minOf(kg-step,round(kg*factor/step)*step).coerceAtLeast(floorKg)
            }
            val reserve = if (foundation || reset || stale) 3 else 2
            // Heavy and paused bench have their own logs, but one says what the other can do.
            val own = if (lift.id == BENCH && benchMax != null)
                (floor(benchMax * (if (day == DayType.C) PAUSED else 1.0) / (1 + (lift.low + reserve) / 30.0) / step) * step).coerceAtLeast(floorKg)
            else null
            val guess = own ?: guess(lift, day, strength(current, lift.id), step, floorKg)
            val small = lift.isSmall
            val miss = last?.strained(min,small) == true
            // Started too heavy last time and found the right load later in the session: start there.
            val settled = if (miss && !top) rows.lastOrNull { it.reps >= lift.low && (small || it.rir != 0) && it.weightKg < rows.first().weightKg } else null
            val baseWeight = settled?.weightKg ?: first?.weightKg ?: guess
            val wasTop = top && rows.size >= 2 && rows[1].weightKg < baseWeight
            val enough = if (top && !wasTop) 2 else volume
            val capped = if (wasTop) {
                rows.size >= 3 && first != null && first.reps >= 5 &&
                    rows.drop(1).take(2).all { it.reps >= 8 && it.weightKg >= baseWeight * .88 }
            } else rows.size >= enough && rows.take(enough).all {
                it.weightKg == baseWeight && it.reps >= lift.high && it.assisted == first?.assisted
            }
            val effortOK = small || rows.take(enough).all { (it.rir ?: 2) >= 2 }
            val repeat = past.getOrNull(1)?.let { v ->
                v.clean(if (wasTop) 5 else lift.high,enough) && v.sets.first().weightKg == baseWeight
            } == true
            val room = small || rows.take(enough).all { (it.rir ?: 0) >= 2 } || repeat
            val increase = !foundation && !reset && !miss && capped && effortOK && room &&
                (baseWeight == 0.0 || step <= baseWeight * .101 || repeat)
            val easy = if (top || reset || stale || miss) null else rows.filter { !it.assisted }.maxByOrNull { it.weightKg }
            val jump = easy != null && (easy.tooEasy(lift.low,lift.high,reserve,guess) || first?.tooEasy(lift.low,lift.high,reserve,guess) == true && easy.weightKg > baseWeight)
            // A set rated hard is believed. Otherwise the lift may not trail behind the other bench day.
            val behind = own != null && first != null && !top && !stale && !reset && !miss &&
                (first.rir == null || first.rir >= 3) && first.weightKg < own
            val assisted = body && !strictPullups && when {
                first == null -> true
                first.assisted -> !increase
                baseWeight == 0.0 && (miss || stale) -> true
                else -> false
            }
            val weight = when {
                assisted || first?.assisted == true -> 0.0
                behind -> own!!
                jump -> if (easy.tooEasy(lift.low,lift.high,reserve,guess)) easy.heavier(lift.low,reserve,step,guess) else easy.weightKg
                stale || reset -> lower(baseWeight,.9)
                settled != null && !reset -> baseWeight
                miss -> lower(baseWeight,.95)
                increase -> baseWeight+step
                else -> baseWeight
            }
            val reason = when {
                stale -> "First time in three weeks. Start lighter."
                reset -> "Two hard sessions. Lighter today."
                first == null && body && strictPullups -> "Strict reps."
                first == null && body -> "Use support."
                first == null && own != null || behind -> "From your best recent bench."
                first == null -> "Estimate. Adapts after this set."
                miss -> "Too heavy last time."
                jump -> "Too easy last time."
                increase && first.assisted && !strictPullups -> "Try it strict."
                increase -> "One step up."
                else -> ""
            }
            val topKg = today.firstOrNull()?.weightKg ?: weight
            val topReps = if (increase || reset || miss || !wasTop) 4 else
                if ((first?.rir ?: 2) >= 2) 5 else 4
            val targets = mutableListOf<Target>()
            repeat(volume) { index ->
                val prior = today.getOrNull(index-1)
                val old = rows.getOrNull(index)
                val back = top && index > 0
                val push = small && index == volume - 1 && !reset && !stale
                val low = if (back) 6 else lift.low
                val high = if (back) 8 else lift.high
                val missedToday = prior != null && (prior.rir == 0 && !small ||
                    prior.reps < (if (top && index == 1) 4 else low))
                // The last set today says more than the plan. The bench top set has its own back-off rule.
                val easyToday = !top && prior != null && prior.tooEasy(low,high,reserve,guess)
                val previousKg = prior?.weightKg ?: targets.lastOrNull()?.kg ?: weight
                val nextKg = when {
                    top && index == 1 -> lower(topKg, if (missedToday || prior?.rir == 1) .9 else .925)
                    missedToday -> {
                        // Two reps short needs a small cut, eight short a big one.
                        val real = (1 + prior!!.reps / 30.0) / (1 + (low + reserve) / 30.0)
                        lower(previousKg, if (prior.reps < low - 2) real.coerceIn(.7,.95) else .95)
                    }
                    easyToday -> prior!!.heavier(low,reserve,step,guess)
                    else -> previousKg
                }
                val support = body && !strictPullups && (prior?.let { it.assisted || (missedToday && nextKg == 0.0) } ?: targets.lastOrNull()?.assisted ?: assisted)
                val reps = when {
                    top && index == 0 -> topReps
                    missedToday || easyToday || reset || stale || miss -> low
                    prior?.rir == 1 -> low
                    // Same load again: keep the reps you just showed instead of starting over.
                    !back && prior != null && prior.weightKg == nextKg && prior.assisted == support && (prior.rir ?: 0) >= reserve ->
                        (prior.reps + prior.rir!! - reserve).coerceIn(low,high)
                    increase || jump || behind || old == null -> low
                    back && !wasTop -> low
                    old.weightKg != nextKg || old.assisted != support -> low
                    push -> (old.reps + 1).coerceIn(low,high)
                    foundation -> (old.reps + if ((old.rir ?: 0) >= 3) 1 else 0).coerceIn(low,high)
                    else -> (old.reps + if ((old.rir ?: 2) >= 2) 1 else 0).coerceIn(low,high)
                }
                val explanation = when {
                    missedToday -> "That was heavy. Lighter now."
                    easyToday -> "Too easy. Go heavier."
                    back -> "Lighter after the top set."
                    prior != null -> if (reps > prior.reps) "Same weight, more reps." else ""
                    else -> reason
                }
                targets += Target(if (support) 0.0 else nextKg,reps,if (push) 1 else reserve,explanation,
                    if (push) "Last set" else if (back) "Back-off" else if (top) "Top set" else "Work",support)
            }
            Prescription(lift,targets,rows)
        }
    }

    /** Working load for the middle ground of strangers' averages and what this lifter has shown. */
    private fun guess(lift: Lift, day: DayType, strength: Double, step: Double, floorKg: Double): Double {
        val average = variant(lift.id)?.averageKg ?: return step
        if (average == 0.0) return 0.0
        val paused = if (lift.id == BENCH && day == DayType.C) .9 else 1.0
        return (floor(average * strength * paused / (1 + (lift.low + 3) / 30.0) / step) * step).coerceAtLeast(floorKg)
    }
}
