package com.amine.anvil.domain

/**
 * Another way to do a planned lift. Loads do not carry over between versions
 * (100 kg on a leg press is not a 100 kg squat), so each one has its own log.
 * [averageKg] is the average man's one-rep max from strengthlevel.com (December 2026),
 * per hand for dumbbells. The few versions without a table are set close to their
 * nearest relative. It only matters until you have logged the lift yourself.
 */
data class Variant(val id: String, val label: String, val averageKg: Double, val perHand: Boolean = false)

private val incline = arrayOf(
    Variant("Barbell_Incline_Bench_Press_-_Medium_Grip", "Barbell", 86.0),
    Variant("Smith_Machine_Incline_Bench_Press", "Smith", 80.0),
)

/** Planned lift id to its versions. The planned one comes first. */
private val variants: Map<String, List<Variant>> = listOf(
    listOf(Variant(BENCH, "Barbell", 96.0), Variant("Dumbbell_Bench_Press", "Dumbbells", 38.0, true),
        Variant("Leverage_Chest_Press", "Machine", 86.0), Variant("Smith_Machine_Bench_Press", "Smith", 90.0)),
    listOf(Variant(PULLUP, "Pull-up", 0.0), Variant("Chin-Up", "Chin-up", 0.0), Variant("V-Bar_Pullup", "Neutral grip", 0.0)),
    listOf(Variant(LEG_PRESS, "Leg press", 227.0), Variant(HACK, "Hack squat", 152.0),
        Variant("Smith_Machine_Squat", "Smith squat", 112.0), Variant("Barbell_Squat", "Barbell squat", 131.0),
        Variant("Dumbbell_Squat", "Dumbbell squat", 32.0, true)),
    listOf(Variant("Incline_Dumbbell_Press", "Dumbbells", 38.0, true), *incline,
        Variant("Leverage_Incline_Chest_Press", "Machine", 75.0)),
    listOf(Variant("Cable_Seated_Lateral_Raise", "Cable", 15.0), Variant("Side_Lateral_Raise", "Dumbbells", 16.0, true)),
    listOf(Variant("Triceps_Pushdown_-_Rope_Attachment", "Rope", 44.0), Variant("Triceps_Pushdown", "Straight bar", 54.0),
        Variant("Triceps_Pushdown_-_V-Bar_Attachment", "V-bar", 54.0), Variant("Machine_Triceps_Extension", "Machine", 71.0)),
    listOf(Variant("Incline_Dumbbell_Curl", "Incline dumbbells", 19.0, true), Variant("Seated_Dumbbell_Curl", "Seated dumbbells", 20.0, true),
        Variant("Barbell_Curl", "Barbell", 45.0), Variant("EZ-Bar_Curl", "EZ bar", 45.0),
        Variant("Standing_Biceps_Cable_Curl", "Cable", 49.0), Variant("Machine_Bicep_Curl", "Machine", 55.0)),
    listOf(Variant("Dumbbell_Shoulder_Press", "Dumbbells", 30.0, true), Variant("Machine_Shoulder_Military_Press", "Machine", 73.0),
        Variant("Seated_Barbell_Military_Press", "Barbell", 72.0), Variant("Smith_Machine_Overhead_Shoulder_Press", "Smith", 70.0)),
    listOf(Variant(HINGE, "Barbell", 122.0), Variant("Stiff-Legged_Dumbbell_Deadlift", "Dumbbells", 42.0, true),
        Variant("Smith_Machine_Stiff-Legged_Deadlift", "Smith", 110.0), Variant("Leverage_Deadlift", "Machine", 110.0)),
    listOf(Variant("Dumbbell_Incline_Row", "Dumbbells", 35.0, true), Variant("Leverage_Iso_Row", "Machine", 100.0),
        Variant("Seated_Cable_Rows", "Cable", 84.0), Variant("One-Arm_Dumbbell_Row", "One arm", 42.0, true),
        Variant("Bent_Over_Barbell_Row", "Barbell", 87.0)),
    listOf(Variant(PULLDOWN, "Wide", 82.0), Variant("Close-Grip_Front_Lat_Pulldown", "Close", 89.0),
        Variant("V-Bar_Pulldown", "Neutral", 86.0), Variant("Underhand_Cable_Pulldowns", "Underhand", 90.0),
        Variant("One_Arm_Lat_Pulldown", "One arm", 55.0), Variant("Straight-Arm_Pulldown", "Straight arm", 52.0)),
    listOf(Variant(CURL, "Seated", 80.0), Variant("Lying_Leg_Curls", "Lying", 63.0), Variant("Standing_Leg_Curl", "Standing", 45.0)),
    listOf(Variant("Reverse_Machine_Flyes", "Machine", 64.0), Variant("Cable_Rear_Delt_Fly", "Cable", 21.0),
        Variant("Reverse_Flyes", "Dumbbells", 17.0, true), Variant("Face_Pull", "Face pull", 45.0)),
    listOf(Variant("Hammer_Curls", "Dumbbells", 23.0, true), Variant("Cable_Hammer_Curls_-_Rope_Attachment", "Cable rope", 41.0),
        Variant("Cross_Body_Hammer_Curl", "Cross body", 22.0, true)),
    listOf(Variant(HACK, "Hack squat", 152.0), Variant(LEG_PRESS, "Leg press", 227.0),
        Variant("Smith_Machine_Squat", "Smith squat", 112.0), Variant("Barbell_Squat", "Barbell squat", 131.0),
        Variant("Dumbbell_Squat", "Dumbbell squat", 32.0, true)),
    listOf(Variant(LEG_EXTENSION, "Both legs", 99.0), Variant("Single-Leg_Leg_Extension", "One leg", 50.0)),
    listOf(Variant("Leverage_Incline_Chest_Press", "Machine", 75.0), *incline,
        Variant("Incline_Dumbbell_Press", "Dumbbells", 38.0, true)),
    listOf(Variant("Cable_Rope_Overhead_Triceps_Extension", "Cable rope", 41.0),
        Variant("Standing_Dumbbell_Triceps_Extension", "Dumbbell", 20.0, true), Variant("EZ-Bar_Skullcrusher", "EZ bar, lying", 42.0)),
    listOf(Variant("Preacher_Curl", "Bar", 43.0), Variant("Machine_Preacher_Curls", "Machine", 50.0),
        Variant("Cable_Preacher_Curl", "Cable", 42.0), Variant("One_Arm_Dumbbell_Preacher_Curl", "One dumbbell", 20.0, true)),
    listOf(Variant(CALF, "Seated", 91.0), Variant("Standing_Calf_Raises", "Standing machine", 137.0),
        Variant("Calf_Press_On_The_Leg_Press_Machine", "On the leg press", 197.0), Variant("Smith_Machine_Calf_Raise", "Smith", 120.0)),
).associateBy { it.first().id }

/** Versions with evidence or a practical edge, see docs/exercise-research.md. The others are about equal. */
val picks = mapOf(
    "Standing_Calf_Raises" to "Best pick", CURL to "Best pick", "Cable_Rope_Overhead_Triceps_Extension" to "Best pick",
    BENCH to "Good pick", "Incline_Dumbbell_Curl" to "Good pick", "Dumbbell_Incline_Row" to "Good pick",
    "Dumbbell_Shoulder_Press" to "Good pick", "Reverse_Machine_Flyes" to "Good pick",
)

/** Shared name of a slot's versions. Slots without one use the label alone. */
private val families = mapOf(
    BENCH to "Bench press", "Incline_Dumbbell_Press" to "Incline press", "Leverage_Incline_Chest_Press" to "Incline press",
    "Cable_Seated_Lateral_Raise" to "Lateral raise", "Triceps_Pushdown_-_Rope_Attachment" to "Triceps",
    "Incline_Dumbbell_Curl" to "Curl", "Dumbbell_Shoulder_Press" to "Shoulder press", HINGE to "Romanian deadlift",
    "Dumbbell_Incline_Row" to "Row", PULLDOWN to "Lat pulldown", CURL to "Leg curl", "Reverse_Machine_Flyes" to "Rear delts",
    "Hammer_Curls" to "Hammer curl", "Cable_Rope_Overhead_Triceps_Extension" to "Triceps extension",
    LEG_EXTENSION to "Leg extension", "Preacher_Curl" to "Preacher curl", CALF to "Calf raise",
)

private val byId = variants.values.flatten().associateBy { it.id }

fun variantsOf(slot: String): List<Variant> = variants[slot].orEmpty()
/** Every version of the lift that [id] belongs to, whichever version it is. */
fun versionsLike(id: String): List<Variant> =
    variants[id] ?: variants.values.firstOrNull { all -> all.any { it.id == id } }.orEmpty()
fun variant(id: String): Variant? = byId[id]

/** Loaded with plates on both sides, so people tend to log only one of them. */
fun platesOnBothSides(id: String) = id.startsWith("Smith_") || id.startsWith("Leverage_") || id == HACK || id == LEG_PRESS

/** Bodyweight lifts where assistance and added weight both make sense. */
val pullups = variantsOf(PULLUP).map { it.id }.toSet()

/** Swaps this lift for the version with [id], keeping its sets, reps and rest. */
fun Lift.swapTo(id: String?): Lift {
    if (id == null || id == slot) return this
    val v = variantsOf(slot).firstOrNull { it.id == id } ?: return this
    return copy(id = id, title = families[slot]?.let { "$it · ${v.label}" } ?: v.label)
}
