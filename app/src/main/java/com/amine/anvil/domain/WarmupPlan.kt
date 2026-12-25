package com.amine.anvil.domain

enum class WarmupMachine(val label: String) { WALK("Incline walk"), STAIRS("Stairmaster") }

/** One timed step. [pic] is an exercise id with a movement picture. */
data class WarmupStep(
    val title: String, val cue: String, val seconds: Int,
    val machine: Boolean = false, val pic: String? = null,
)

val DayType.warmupMachine get() = if (this == DayType.C || this == DayType.LEGS) WarmupMachine.STAIRS else WarmupMachine.WALK

/** Three minutes on a machine, then two 30-second drills for the day's first lifts. */
fun DayType.warmup(machine: WarmupMachine = warmupMachine): List<WarmupStep> {
    val walk = machine == WarmupMachine.WALK
    val start = if (walk) WarmupStep("Find your pace", "Incline 5–8%, about 5 km/h. Let your arms swing. You should still be able to talk.", 60, true)
    else WarmupStep("Find your pace", "Slow, full steps. Stand tall and rest your hands lightly on the rails.", 60, true)
    // On the stairs one hand always stays on the rail.
    val side = if (walk) "" else " One hand stays on the rail. Swap halfway."
    val circles = WarmupStep("Arm circles", "Small circles, then bigger. Forward first, then backward.$side", 40, true)
    val hugs = WarmupStep("Open and hug", "Open your chest wide, then reach across your body.$side", 40, true)
    val reach = WarmupStep("Reach and pull", "Reach overhead, then pull your elbows down to your ribs.$side", 40, true)
    val rolls = WarmupStep("Shoulder rolls", "Big, slow rolls backward. Keep your neck loose.$side", 40, true)
    val finish = WarmupStep("Pick it up", "Slightly faster for the last stretch. Warm, not tired.", 40, true)

    val apart = WarmupStep("Band pull-aparts", "Light band, straight arms. Squeeze your shoulder blades together.", 30, pic = "Band_Pull_Apart")
    val push = WarmupStep("Incline push-ups", "Hands on a bench. Slow down, smooth up. Stop well before it gets hard.", 30, pic = "Incline_Push-Up")
    val hinge = WarmupStep("Hip hinge", "No bar. Hands on your hips, push them back, flat back, then stand tall.", 30, pic = "Good_Morning")
    val squat = WarmupStep("Bodyweight squats", "Slow and as deep as feels good. Heels stay down.", 30, pic = "Bodyweight_Squat")

    return when (this) {
        DayType.B, DayType.PULL -> listOf(start, reach, rolls, finish, hinge, apart)
        DayType.C -> listOf(start, circles, hugs, finish, squat, push)
        DayType.LEGS -> listOf(start, rolls, reach, finish, squat, hinge)
        else -> listOf(start, circles, hugs, finish, apart, push)
    }
}
