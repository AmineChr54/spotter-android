package com.amine.anvil.domain

/**
 * Another way to do a planned lift. Loads do not carry over between versions
 * (100 kg on a leg press is not a 100 kg squat), so each one has its own log.
 * [startKg] is only used the first time.
 */
data class Variant(val id: String, val label: String, val startKg: Double, val perHand: Boolean = false)

private val incline = arrayOf(
    Variant("Barbell_Incline_Bench_Press_-_Medium_Grip", "Barbell", 40.0),
    Variant("Smith_Machine_Incline_Bench_Press", "Smith", 30.0),
)

/** Planned lift id to its versions. The planned one comes first. */
private val variants: Map<String, List<Variant>> = listOf(
    listOf(Variant(BENCH, "Barbell", 60.0), Variant("Dumbbell_Bench_Press", "Dumbbells", 18.0, true),
        Variant("Leverage_Chest_Press", "Machine", 30.0), Variant("Smith_Machine_Bench_Press", "Smith", 40.0)),
    listOf(Variant(PULLUP, "Pull-up", 0.0), Variant("Chin-Up", "Chin-up", 0.0), Variant("V-Bar_Pullup", "Neutral grip", 0.0)),
    listOf(Variant(LEG_PRESS, "Leg press", 20.0), Variant(HACK, "Hack squat", 10.0),
        Variant("Smith_Machine_Squat", "Smith squat", 30.0), Variant("Barbell_Squat", "Barbell squat", 40.0),
        Variant("Dumbbell_Squat", "Dumbbell squat", 10.0, true)),
    listOf(Variant("Incline_Dumbbell_Press", "Dumbbells", 14.0, true), *incline,
        Variant("Leverage_Incline_Chest_Press", "Machine", 15.0)),
    listOf(Variant("Cable_Seated_Lateral_Raise", "Cable", 2.5), Variant("Side_Lateral_Raise", "Dumbbells", 6.0, true)),
    listOf(Variant("Triceps_Pushdown_-_Rope_Attachment", "Rope", 7.5), Variant("Triceps_Pushdown", "Straight bar", 10.0),
        Variant("Triceps_Pushdown_-_V-Bar_Attachment", "V-bar", 10.0), Variant("Machine_Triceps_Extension", "Machine", 10.0)),
    listOf(Variant("Incline_Dumbbell_Curl", "Incline dumbbells", 6.0, true), Variant("Seated_Dumbbell_Curl", "Seated dumbbells", 8.0, true),
        Variant("Barbell_Curl", "Barbell", 20.0), Variant("EZ-Bar_Curl", "EZ bar", 15.0),
        Variant("Standing_Biceps_Cable_Curl", "Cable", 10.0), Variant("Machine_Bicep_Curl", "Machine", 10.0)),
    listOf(Variant("Dumbbell_Shoulder_Press", "Dumbbells", 14.0, true), Variant("Machine_Shoulder_Military_Press", "Machine", 15.0),
        Variant("Seated_Barbell_Military_Press", "Barbell", 30.0), Variant("Smith_Machine_Overhead_Shoulder_Press", "Smith", 20.0)),
    listOf(Variant(HINGE, "Barbell", 20.0), Variant("Stiff-Legged_Dumbbell_Deadlift", "Dumbbells", 12.0, true),
        Variant("Smith_Machine_Stiff-Legged_Deadlift", "Smith", 20.0)),
    listOf(Variant("Dumbbell_Incline_Row", "Dumbbells", 10.0, true), Variant("Leverage_Iso_Row", "Machine", 20.0),
        Variant("Seated_Cable_Rows", "Cable", 25.0), Variant("One-Arm_Dumbbell_Row", "One arm", 14.0, true),
        Variant("Bent_Over_Barbell_Row", "Barbell", 30.0)),
    listOf(Variant(PULLDOWN, "Wide", 25.0), Variant("Close-Grip_Front_Lat_Pulldown", "Close", 25.0),
        Variant("V-Bar_Pulldown", "Neutral", 25.0), Variant("Underhand_Cable_Pulldowns", "Underhand", 25.0),
        Variant("One_Arm_Lat_Pulldown", "One arm", 10.0), Variant("Straight-Arm_Pulldown", "Straight arm", 10.0)),
    listOf(Variant(CURL, "Seated", 10.0), Variant("Lying_Leg_Curls", "Lying", 10.0), Variant("Standing_Leg_Curl", "Standing", 5.0)),
    listOf(Variant("Reverse_Machine_Flyes", "Machine", 7.5), Variant("Cable_Rear_Delt_Fly", "Cable", 2.5),
        Variant("Reverse_Flyes", "Dumbbells", 4.0, true), Variant("Face_Pull", "Face pull", 10.0)),
    listOf(Variant("Hammer_Curls", "Dumbbells", 6.0, true), Variant("Cable_Hammer_Curls_-_Rope_Attachment", "Cable rope", 10.0),
        Variant("Cross_Body_Hammer_Curl", "Cross body", 6.0, true)),
    listOf(Variant(HACK, "Hack squat", 10.0), Variant(LEG_PRESS, "Leg press", 20.0),
        Variant("Smith_Machine_Squat", "Smith squat", 30.0), Variant("Barbell_Squat", "Barbell squat", 40.0),
        Variant("Dumbbell_Squat", "Dumbbell squat", 10.0, true)),
    listOf(Variant("Leverage_Incline_Chest_Press", "Machine", 15.0), *incline,
        Variant("Incline_Dumbbell_Press", "Dumbbells", 14.0, true)),
    listOf(Variant("Cable_Rope_Overhead_Triceps_Extension", "Cable rope", 7.5),
        Variant("Standing_Dumbbell_Triceps_Extension", "Dumbbell", 8.0, true), Variant("EZ-Bar_Skullcrusher", "EZ bar, lying", 15.0)),
    listOf(Variant("Preacher_Curl", "Bar", 7.5), Variant("Machine_Preacher_Curls", "Machine", 10.0),
        Variant("Cable_Preacher_Curl", "Cable", 7.5), Variant("One_Arm_Dumbbell_Preacher_Curl", "One dumbbell", 6.0, true)),
    listOf(Variant(CALF, "Seated", 10.0), Variant("Standing_Calf_Raises", "Standing machine", 20.0),
        Variant("Calf_Press_On_The_Leg_Press_Machine", "On the leg press", 40.0), Variant("Smith_Machine_Calf_Raise", "Smith", 20.0)),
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
    "Incline_Dumbbell_Curl" to "Curl", "Dumbbell_Shoulder_Press" to "Shoulder press", HINGE to "Stiff-leg deadlift",
    "Dumbbell_Incline_Row" to "Row", PULLDOWN to "Lat pulldown", CURL to "Leg curl", "Reverse_Machine_Flyes" to "Rear delts",
    "Hammer_Curls" to "Hammer curl", "Cable_Rope_Overhead_Triceps_Extension" to "Triceps extension",
    "Preacher_Curl" to "Preacher curl", CALF to "Calf raise",
)

private val byId = variants.values.flatten().associateBy { it.id }

fun variantsOf(slot: String): List<Variant> = variants[slot].orEmpty()
/** Every version of the lift that [id] belongs to, whichever version it is. */
fun versionsLike(id: String): List<Variant> =
    variants[id] ?: variants.values.firstOrNull { all -> all.any { it.id == id } }.orEmpty()
fun variant(id: String): Variant? = byId[id]

/** Bodyweight lifts where assistance and added weight both make sense. */
val pullups = variantsOf(PULLUP).map { it.id }.toSet()

/** Swaps this lift for the version with [id], keeping its sets, reps and rest. */
fun Lift.swapTo(id: String?): Lift {
    if (id == null || id == slot) return this
    val v = variantsOf(slot).firstOrNull { it.id == id } ?: return this
    return copy(id = id, title = families[slot]?.let { "$it · ${v.label}" } ?: v.label)
}
