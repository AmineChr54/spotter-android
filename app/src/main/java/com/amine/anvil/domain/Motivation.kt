package com.amine.anvil.domain

import com.amine.anvil.data.db.CheckinEntity
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.data.db.SetEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private const val DAY = 86_400_000.0

// --- beat last time ------------------------------------------------------

/** True if this set is better than the same set last time. */
fun SetEntity.beats(last: SetEntity): Boolean = when {
    assisted -> last.assisted && reps > last.reps
    last.assisted -> true
    weightKg == last.weightKg -> reps > last.reps
    weightKg > last.weightKg && reps >= last.reps -> true
    weightKg == 0.0 || last.weightKg == 0.0 -> false
    else -> weightKg * (1 + reps / 30.0) > last.weightKg * (1 + last.reps / 30.0)
}

fun SetEntity.short(): String = when {
    assisted -> "Assisted"
    weightKg == 0.0 -> "Bodyweight"
    else -> "${weightKg.formatKg()} kg"
} + " × $reps"

// --- next set ------------------------------------------------------------

/** [number] counts from one. [switch] means you move on to another lift. */
data class NextSet(val title: String, val target: Target, val number: Int, val each: Boolean, val switch: Boolean) {
    val label get() = "$title  ·  ${target.label(each)}"
    /** Written for the ear, and short: Android cuts the alert off after about ten seconds. */
    val spoken: String get() {
        val load = when {
            target.assisted -> "assisted"
            target.kg == 0.0 -> "bodyweight"
            // The voice is English, so a German decimal comma would be read as a pause.
            else -> "${target.kg.formatKg().replace(',', '.')} kilos" + if (each) " per hand" else ""
        }
        return (if (switch) "Next, ${title.replace("·", ",")}. " else "") +
            (if (switch && number == 1) "" else "Set $number. ") + "$load, ${target.reps} reps."
    }
}

/** Finishes the lift you are on before moving down the plan. */
fun nextSet(plan: List<Prescription>, today: List<SetEntity>): NextSet? {
    val done = today.filterNot { it.isWarmup }
    val last = done.maxByOrNull { it.id }?.exerciseId
    fun count(rx: Prescription) = done.count { it.exerciseId == rx.lift.id }
    val open = plan.filter { count(it) < it.targets.size }
    val rx = open.firstOrNull { it.lift.id == last } ?: open.firstOrNull() ?: return null
    return NextSet(rx.lift.title, rx.targets[count(rx)], count(rx) + 1, rx.each, rx.lift.id != last)
}

// --- weekly streak -------------------------------------------------------

const val WEEK_GOAL = 3

/** [weeks] in a row with [WEEK_GOAL] workouts. The running week counts once done and never breaks it. */
data class Streak(val thisWeek: Int, val weeks: Int)

fun streak(starts: List<Long>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Streak {
    fun monday(d: LocalDate) = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val perWeek = starts.groupingBy { monday(Instant.ofEpochMilli(it).atZone(zone).toLocalDate()) }.eachCount()
    val current = monday(today)
    val now = perWeek[current] ?: 0
    var weeks = if (now >= WEEK_GOAL) 1 else 0
    var week = current.minusWeeks(1)
    while ((perWeek[week] ?: 0) >= WEEK_GOAL) { weeks++; week = week.minusWeeks(1) }
    return Streak(now, weeks)
}

// --- bench forecast ------------------------------------------------------

sealed interface Forecast {
    data class NeedsData(val sessions: Int) : Forecast
    data object Reached : Forecast
    /** Not climbing, or so slowly that a date would be made up. */
    data object NoTrend : Forecast
    data class Around(val date: Long, val kgPerMonth: Double) : Forecast
}

const val FORECAST_SESSIONS = 5

/** Straight line through the best estimated max of each bench day in the last 120 days. */
fun forecast(points: List<Pair<Long, Double>>, goal: Double, now: Long): Forecast {
    val recent = points.filter { it.second > 0 && now - it.first <= 120 * DAY }
        .groupBy { (it.first / DAY).toLong() }.map { (_, day) -> day.maxBy { it.second } }.sortedBy { it.first }
    if (recent.any { it.second >= goal }) return Forecast.Reached
    if (recent.size < FORECAST_SESSIONS || recent.last().first - recent.first().first < 21 * DAY)
        return Forecast.NeedsData(recent.size)
    val xs = recent.map { (it.first - now) / DAY }
    val ys = recent.map { it.second }
    val mx = xs.average(); val my = ys.average()
    val slope = xs.zip(ys).sumOf { (x, y) -> (x - mx) * (y - my) } / xs.sumOf { (it - mx) * (it - mx) }
    val level = my - slope * mx // The line's value today.
    if (slope <= 0) return Forecast.NoTrend
    val days = ((goal - level) / slope).coerceAtLeast(1.0)
    return if (days > 730) Forecast.NoTrend else Forecast.Around(now + (days * DAY).toLong(), slope * 30)
}

// --- muscles of the week -------------------------------------------------

/** Around ten weekly sets is a common target for growth, not a hard limit. */
const val MUSCLE_GOAL = 10

/** What compound lifts train on the side, counted as half a set. */
private val helpers = mapOf(
    "chest" to listOf("triceps", "shoulders"), "shoulders" to listOf("triceps"),
    "lats" to listOf("biceps"), "middle back" to listOf("biceps"),
    "quadriceps" to listOf("glutes"), "hamstrings" to listOf("glutes"),
)
val mainMuscles = listOf("chest", "lats", "middle back", "shoulders", "biceps", "triceps", "quadriceps", "hamstrings", "glutes", "calves")

/** Working sets per muscle in the last seven days, in the order of [mainMuscles]. */
fun muscleSets(work: List<SetEntity>, library: Map<String, ExerciseEntity>, now: Long): Map<String, Double> {
    val sets = mainMuscles.associateWith { 0.0 }.toMutableMap()
    fun add(muscle: String, n: Double) { sets[muscle]?.let { sets[muscle] = it + n } }
    for (row in work) {
        if (row.isWarmup || now - row.performedAt > 7 * DAY) continue
        val lift = library[row.exerciseId] ?: continue
        add(lift.primaryMuscle, 1.0)
        if (lift.mechanic == "compound") helpers[lift.primaryMuscle]?.forEach { add(it, .5) }
    }
    return sets
}

// --- check-in ------------------------------------------------------------

val energyLabels = listOf("Flat", "Low", "Okay", "Good", "Great")
val mealLabels = listOf("Under 1 h", "1–2 h", "2–3 h", "Over 3 h")
val coffeeLabels = listOf("None", "Under 3 h", "3–6 h", "Over 6 h")
val crowdLabels = listOf("Empty", "Normal", "Packed")

const val INSIGHT_CHECKINS = 8

/** Compares average energy between answers. Needs three days on each side and a clear gap. */
fun insights(all: List<CheckinEntity>): List<String> {
    if (all.size < INSIGHT_CHECKINS) return emptyList()
    fun compare(text: (String) -> String, pick: (CheckinEntity) -> String?): Pair<Double, String>? {
        val answered = all.filter { pick(it) != null }
        return answered.groupBy { pick(it)!! }.mapNotNull { (answer, days) ->
            val rest = answered - days.toSet()
            if (days.size < 3 || rest.size < 3) return@mapNotNull null
            val with = days.map { it.energy }.average(); val without = rest.map { it.energy }.average()
            if (with - without < .7) null
            else (with - without) to String.format(Locale.US, "%s: energy %.1f instead of %.1f", text(answer), with, without)
        }.maxByOrNull { it.first }
    }
    return listOfNotNull(
        compare({ "Last meal ${it.lowercase()} before" }) { it.meal },
        compare({ if (it == "None") "No coffee before" else "Coffee ${it.lowercase()} before" }) { it.coffee },
        compare({ "${it} gym" }) { it.crowd },
    ).sortedByDescending { it.first }.map { it.second }
}
