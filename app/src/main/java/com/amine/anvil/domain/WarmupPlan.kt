package com.amine.anvil.domain

/** One timed step. [pic] is a key in assets/moves.txt. */
data class WarmupStep(val title: String, val cue: String, val seconds: Int, val pic: String)

/**
 * Four minutes in the open floor area with the pull-up bars: body weight, plus a
 * light kettlebell on two days. No machines, so everything happens in one place.
 */
fun DayType.warmup(): List<WarmupStep> {
    val jacks = WarmupStep("Jumping jacks", "Easy pace.", 40, "warmup_jacks")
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
        DayType.B, DayType.PULL -> listOf(jacks, hugs, twist, scapPull, hinge, swing)
        DayType.C -> listOf(jacks, legSwing, goblet, scapPush, scapPull, push)
        DayType.LEGS -> listOf(jacks, legSwing, squat, hinge, swing, goblet)
        else -> listOf(jacks, circles, scapPush, scapPull, squat, push)
    }
}
