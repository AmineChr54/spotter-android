package com.amine.anvil.domain

/** One timed step. [pic] is a key in assets/moves.txt. */
data class WarmupStep(val title: String, val cue: String, val seconds: Int, val pic: String)

/** How the warm-up starts. The machines take two minutes, the jumping jacks 40 seconds. */
enum class Cardio(val label: String) { JACKS("Jacks"), TREADMILL("Treadmill"), STAIRS("Stairs") }

/**
 * Four minutes in the open floor area with the pull-up bars: body weight, plus a
 * light kettlebell on two days. Everything happens in one place, unless you start on a machine.
 */
fun DayType.warmup(cardio: Cardio = Cardio.JACKS): List<WarmupStep> {
    val start = when (cardio) {
        Cardio.JACKS -> WarmupStep("Jumping jacks", "Easy pace.", 40, "warmup_jacks")
        Cardio.TREADMILL -> WarmupStep("Treadmill", "Brisk walk, a bit uphill. Swing your arms.", 120, "warmup_treadmill")
        Cardio.STAIRS -> WarmupStep("Stairmaster", "Easy pace. Do not hang on the rails.", 120, "warmup_stairs")
    }
    val circles = WarmupStep("Arm circles", "Forward, then backward.", 40, "warmup_circles")
    val hugs = WarmupStep("Open and hug", "Open wide, then reach across.", 40, "warmup_hugs")
    val scapPush = WarmupStep("Shoulder blade push-ups", "Arms straight. Only your shoulder blades move.", 40, "warmup_scap_push")
    val scapPull = WarmupStep("Hang and pull down", "Hang from the bar, arms straight. Pull your shoulders down. Feet can help.", 40, "warmup_scap_pull")
    val push = WarmupStep("Push-ups", "Knees down is fine. Stop well before it gets hard.", 40, "warmup_push")
    val squat = WarmupStep("Bodyweight squats", "Slow. Heels stay down.", 40, "Bodyweight_Squat")
    val twist = WarmupStep("Upper back twists", "Turn slowly to both sides.", 40, "warmup_twist")
    val hinge = WarmupStep("Hip hinge", "Hips back, back flat.", 40, "warmup_hinge")
    val swing = WarmupStep("Kettlebell swings", "Light kettlebell. The push comes from your hips.", 40, "warmup_swing")
    val legSwing = WarmupStep("Leg swings", "Swap legs halfway.", 40, "warmup_leg_swings")
    val goblet = WarmupStep("Kettlebell squats", "Light kettlebell at your chest. Go deep, slowly.", 40, "warmup_goblet")
    return when (this) {
        DayType.B, DayType.PULL -> listOf(start, hugs, twist, scapPull, hinge, swing)
        DayType.C -> listOf(start, legSwing, goblet, scapPush, scapPull, push)
        DayType.LEGS -> listOf(start, legSwing, squat, hinge, swing, goblet)
        else -> listOf(start, circles, scapPush, scapPull, squat, push)
    }
}
