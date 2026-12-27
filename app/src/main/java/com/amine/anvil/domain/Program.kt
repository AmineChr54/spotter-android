package com.amine.anvil.domain

const val BENCH = "Barbell_Bench_Press_-_Medium_Grip"
const val PULLUP = "Pullups"
const val PULLDOWN = "Wide-Grip_Lat_Pulldown"

data class Lift(
    val id: String, val title: String, val low: Int, val high: Int, val rest: Int,
    val sets: Int = 3, val rir: String = "1–2",
    /** The planned lift this fills in for. Same as [id] unless you picked another version. */
    val slot: String = id,
) {
    val prescription get() = "$sets × $low–$high"
}

// Arm isolation recovers faster than compounds. Below about 60 seconds reps drop.
private const val ARM_REST = 75
private val pull = Lift(PULLUP, "Pull-up", 5, 8, 150)
private val lateral = Lift("Cable_Seated_Lateral_Raise", "Cable lateral raise", 12, 20, 75, rir = "0–2")
private val overhead = Lift(OVERHEAD, "Overhead rope extension", 10, 15, ARM_REST)
private val plan = mapOf(
    DayType.A to listOf(
        Lift(BENCH, "Barbell bench press", 5, 6, 180), pull,
        Lift("Leg_Press", "Leg press", 8, 12, 120, rir = "2"),
        Lift("Incline_Dumbbell_Press", "Incline dumbbell press", 8, 12, 120),
        lateral, overhead,
        Lift("Incline_Dumbbell_Curl", "Incline dumbbell curl", 10, 15, ARM_REST, 2)
    ),
    DayType.B to listOf(
        Lift("Dumbbell_Shoulder_Press", "Dumbbell shoulder press", 6, 10, 150),
        Lift("Romanian_Deadlift", "Romanian deadlift", 8, 10, 180, rir = "2–3"),
        Lift("Dumbbell_Incline_Row", "Chest-supported row", 8, 12, 120),
        Lift("Wide-Grip_Lat_Pulldown", "Lat pulldown", 8, 12, 120),
        Lift("Seated_Leg_Curl", "Seated leg curl", 10, 15, 90, 2),
        lateral, Lift("Reverse_Machine_Flyes", "Reverse pec deck", 12, 20, 75, 2),
        Lift("Hammer_Curls", "Hammer curls", 10, 15, ARM_REST, 2)
    ),
    DayType.C to listOf(
        Lift(BENCH, "Paused bench press", 6, 8, 180), pull,
        Lift("Hack_Squat", "Hack squat", 8, 12, 120, rir = "2"),
        Lift(LEG_EXTENSION, "Leg extension", 10, 15, 90, 2),
        Lift("Leverage_Incline_Chest_Press", "Incline machine press", 8, 12, 120),
        lateral, overhead, Lift(PUSHDOWN, "Rope pushdown", 10, 15, ARM_REST, 2),
        Lift("Preacher_Curl", "Preacher curl", 10, 15, ARM_REST)
    )
)

const val CALF = "Seated_Calf_Raise"
const val LEG_PRESS = "Leg_Press"
const val HACK = "Hack_Squat"
const val HINGE = "Romanian_Deadlift"
const val CURL = "Seated_Leg_Curl"
const val LEG_EXTENSION = "Leg_Extensions"
const val OVERHEAD = "Cable_Rope_Overhead_Triceps_Extension"
const val PUSHDOWN = "Triceps_Pushdown_-_Rope_Attachment"

/** Single-joint lifts where the last set goes close to failure. The slot counts, not the version. */
private val small = setOf(OVERHEAD, PUSHDOWN, LEG_EXTENSION, "Cable_Seated_Lateral_Raise", "Incline_Dumbbell_Curl",
    "Hammer_Curls", "Preacher_Curl", "Reverse_Machine_Flyes")
val Lift.isSmall get() = slot in small

private val calf = Lift(CALF, "Seated calf raise", 10, 15, 90, 2, "2")

// Intro retains the original movements. Full days budget 18 working sets, the arm day one more.
fun DayType.lifts(short: Boolean, intro: Boolean, swaps: Map<String, String> = emptyMap()): List<Lift> {
    val base = plan[this].orEmpty()
    val full = if (intro) base.map { it.copy(sets = 2, rir = "2–3") } else {
        val counts = when (this) {
            DayType.A -> listOf(3,2,4,2,2,1,2)
            DayType.B -> listOf(3,3,2,2,3,2,1,2)
            DayType.C -> listOf(3,2,2,2,2,2,2,1,1)
            else -> emptyList()
        }
        base.zip(counts) { lift, n -> lift.copy(sets=n) } +
            if (this == DayType.A || this == DayType.C) listOf(calf) else emptyList()
    }
    return (if (short) full.take(3) else full).map { it.swapTo(swaps[it.slot]) }
}
