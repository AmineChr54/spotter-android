package com.amine.anvil.domain

const val BENCH = "Barbell_Bench_Press_-_Medium_Grip"
const val PULLUP = "Pullups"

data class Lift(
    val id: String, val title: String, val low: Int, val high: Int, val rest: Int,
    val sets: Int = 3, val rir: String = "1–2",
) {
    val prescription get() = "$sets × $low–$high"
}

val grips = linkedMapOf(
    "Wide-Grip_Lat_Pulldown" to "Wide", "Close-Grip_Front_Lat_Pulldown" to "Close",
    "V-Bar_Pulldown" to "Neutral", "Underhand_Cable_Pulldowns" to "Underhand"
)

private val pull = Lift(PULLUP, "Pull-up", 5, 8, 150)
private val lateral = Lift("Cable_Seated_Lateral_Raise", "Cable lateral raise", 12, 20, 75, rir = "0–2")
private val plan = mapOf(
    DayType.A to listOf(
        Lift(BENCH, "Barbell bench press", 5, 6, 180), pull,
        Lift("Leg_Press", "Leg press", 8, 12, 120, rir = "2"),
        Lift("Incline_Dumbbell_Press", "Incline dumbbell press", 8, 12, 120),
        lateral, Lift("Triceps_Pushdown_-_Rope_Attachment", "Rope pushdown", 10, 15, 90, 2),
        Lift("Incline_Dumbbell_Curl", "Incline dumbbell curl", 10, 15, 90, 2)
    ),
    DayType.B to listOf(
        Lift("Dumbbell_Shoulder_Press", "Dumbbell shoulder press", 6, 10, 150),
        Lift("Romanian_Deadlift", "Romanian deadlift", 8, 10, 180, rir = "2–3"),
        Lift("Dumbbell_Incline_Row", "Chest-supported row", 8, 12, 120),
        Lift("Wide-Grip_Lat_Pulldown", "Lat pulldown", 8, 12, 120),
        Lift("Seated_Leg_Curl", "Seated leg curl", 10, 15, 90, 2),
        lateral, Lift("Reverse_Machine_Flyes", "Reverse pec deck", 12, 20, 75, 2),
        Lift("Hammer_Curls", "Hammer curls", 10, 15, 90, 2)
    ),
    DayType.C to listOf(
        Lift(BENCH, "Paused bench press", 6, 8, 180), pull,
        Lift("Hack_Squat", "Hack squat", 8, 12, 120, rir = "2"),
        Lift("Leverage_Incline_Chest_Press", "Incline machine press", 8, 12, 120),
        lateral, Lift("Cable_Rope_Overhead_Triceps_Extension", "Overhead rope extension", 10, 15, 90),
        Lift("Preacher_Curl", "Preacher curl", 10, 15, 90)
    )
)

fun DayType.lifts(short: Boolean, intro: Boolean, grip: String? = null): List<Lift> {
    val full = plan[this].orEmpty().map {
        if (it.id in grips && grip != null && grip in grips) it.copy(id = grip, title = "Lat pulldown · ${grips[grip]}") else it
    }
    val selected = if (short) full.take(3) else full
    return if (intro) selected.map { it.copy(sets = 2, rir = "2–3") } else selected
}

fun Lift.readyToAdd(previous: List<Pair<Double, Int>>): Boolean =
    previous.size >= sets && previous.take(sets).all {
        it.first == previous.first().first && it.second >= high
    }
