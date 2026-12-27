package com.amine.anvil.domain

/** What to hold, what usually goes wrong, and what to match when the machine in your gym looks different. */
data class Tip(val grip: String, val mistakes: List<String>, val differs: String)

private const val PIN = "Set seat and pads so the machine's pivot lines up with your moving joint."
private const val STACK = "Weights differ between cable stations. Go by effort, not by the number."
private const val FREE = "Any bench or rack works. Copy the body position, not the equipment."

private fun tip(grip: String, a: String, b: String, differs: String) = Tip(grip, listOf(a, b), differs)

private val bench = tip("Overhand, a bit wider than shoulders. Thumbs around the bar.",
    "Elbows flared straight out. Keep them at about 45–70°.", "Bouncing the bar or lifting your hips.", FREE)
private val benchDumbbells = bench.copy(grip = "Palms forward or slightly turned in.",
    mistakes = listOf("Elbows flared straight out.", "Cutting the bottom short."))
private val chestMachine = tip("Handles at mid-chest height, wrists straight.",
    "Seat too low, so you press from the shoulders.", "Shoulders rolling forward at the end.", "Set the seat so the handles meet your mid-chest.")
private val inclineBar = bench.copy(mistakes = listOf("Bench too steep. 30° is enough.", "Bar landing on the neck. Aim for the upper chest."))
private val squat = tip("Bar on your upper back, hands just outside the shoulders.",
    "Knees falling inward.", "Heels lifting off the floor.", FREE)
private val legPress = tip("Hold the side handles. Feet shoulder-width, middle of the plate.",
    "Lower back rolling off the pad. Stop before that.", "Locking the knees hard at the top.",
    "Flat, 45° or seated: same feet, same depth. The kilos do not compare.")
private val pulldown = tip("Overhand, a bit wider than shoulders.",
    "Leaning far back and swinging.", "Pulling with the arms. Drive your elbows down.", STACK)
private val row = tip("Neutral, palms facing each other.",
    "Shrugging. Pull your elbows towards your hips.", "Jerking the weight with your back.",
    "Chest pad or not: keep your torso still. Seat height so you pull to your lower ribs.")
private val lateral = tip("Loose grip, palms down, elbows slightly bent.",
    "Swinging the weight up.", "Going far above shoulder height with a shrug.", STACK)
private val pushdown = tip("Palms facing each other, spread the rope at the bottom.",
    "Elbows drifting forward. Pin them to your sides.", "Leaning your whole body on it.", STACK)
private val curl = tip("Palms up, wrists straight.",
    "Swinging your body.", "Elbows moving forward.", FREE)
private val hammer = curl.copy(grip = "Thumbs up, palms facing each other.")
private val press = tip("Palms forward, wrists over elbows.",
    "Arching your lower back.", "Stopping halfway down. Go to about ear height.", FREE)
private val pressMachine = press.copy(differs = "Set the seat so the handles start at shoulder height.")
private val hinge = tip("Overhand, just outside your legs. Straps are fine.",
    "Rounding your back.", "Squatting it. Push your hips back, knees only soft.", FREE)
private val legCurl = tip("Hold the handles. Pad behind your ankles, never on your shins.",
    "Knee not in line with the machine's pivot.", "Letting the weight drop on the way back.", PIN)
private val legExtension = tip("Hold the side handles. Pad on your lower shins, just above the feet.",
    "Knee not in line with the machine's pivot.", "Swinging the weight up and dropping it.", PIN)
private val rear = tip("Palms facing each other, elbows slightly bent.",
    "Squeezing with the shoulder blades instead of moving the arms.", "Too heavy, so it turns into a row.", "Chest on the pad, handles at shoulder height.")
private val overhead = tip("Palms facing each other, elbows close to your head.",
    "Elbows flaring wide.", "Arching your back to push it up.", STACK)
private val preacher = curl.copy(mistakes = listOf("Dropping fast into the stretch.", "Lifting your elbows off the pad."),
    differs = "Armpits at the top of the pad. Adjust the seat for that.")
private val calf = tip("Balls of your feet on the edge, heels free.",
    "Bouncing. Pause at the bottom.", "Half reps. Go all the way up and down.", "Seated, standing or on a leg press: full stretch, full height.")
private val pullup = tip("Overhand, a bit wider than shoulders.",
    "Swinging or kicking.", "Half reps. Start from straight arms.", "Any stable bar works.")

private val tips: Map<String, Tip> = mapOf(
    BENCH to bench, "Dumbbell_Bench_Press" to benchDumbbells, "Leverage_Chest_Press" to chestMachine, "Smith_Machine_Bench_Press" to bench,
    "Barbell_Incline_Bench_Press_-_Medium_Grip" to inclineBar, "Smith_Machine_Incline_Bench_Press" to inclineBar,
    "Incline_Dumbbell_Press" to benchDumbbells.copy(mistakes = listOf("Bench too steep. 30° is enough.", "Cutting the bottom short.")),
    "Leverage_Incline_Chest_Press" to chestMachine.copy(grip = "Handles at upper-chest height, wrists straight.", differs = "Set the seat so the handles meet your upper chest."),
    PULLUP to pullup, "Chin-Up" to pullup.copy(grip = "Underhand, shoulder-width."), "V-Bar_Pullup" to pullup.copy(grip = "Neutral, palms facing each other."),
    LEG_PRESS to legPress,
    HACK to squat.copy(grip = "Hold the handles. Feet shoulder-width, middle of the plate.", mistakes = listOf("Lower back leaving the pad.", "Stopping far above parallel."),
        differs = "Any angle works. Back flat on the pad, whole foot on the plate."),
    "Smith_Machine_Squat" to squat.copy(mistakes = listOf("Feet right under the bar. Put them slightly in front.", "Knees falling inward.")),
    "Barbell_Squat" to squat, "Dumbbell_Squat" to squat.copy(grip = "One dumbbell in each hand, arms straight."),
    "Cable_Seated_Lateral_Raise" to lateral, "Side_Lateral_Raise" to lateral.copy(differs = FREE),
    "Triceps_Pushdown_-_Rope_Attachment" to pushdown, "Triceps_Pushdown" to pushdown.copy(grip = "Overhand, shoulder-width."),
    "Triceps_Pushdown_-_V-Bar_Attachment" to pushdown.copy(grip = "Overhand, thumbs up on the V."),
    "Machine_Triceps_Extension" to pushdown.copy(grip = "Handles firm, wrists straight.", mistakes = listOf("Elbows lifting off the pad.", "Half reps."), differs = PIN),
    "Incline_Dumbbell_Curl" to curl.copy(mistakes = listOf("Elbows moving forward. Let them hang.", "Bench too flat. About 60° is good.")),
    "Seated_Dumbbell_Curl" to curl, "Barbell_Curl" to curl.copy(grip = "Underhand, shoulder-width."),
    "EZ-Bar_Curl" to curl.copy(grip = "Underhand on the angled part."), "Standing_Biceps_Cable_Curl" to curl.copy(differs = STACK),
    "Machine_Bicep_Curl" to preacher.copy(differs = PIN),
    "Dumbbell_Shoulder_Press" to press, "Machine_Shoulder_Military_Press" to pressMachine,
    "Seated_Barbell_Military_Press" to press.copy(grip = "Overhand, just outside the shoulders."),
    "Smith_Machine_Overhead_Shoulder_Press" to press.copy(grip = "Overhand, just outside the shoulders.", differs = "Bench so the bar passes just in front of your face."),
    HINGE to hinge, "Stiff-Legged_Dumbbell_Deadlift" to hinge.copy(grip = "Palms facing your legs, dumbbells close to you."),
    "Smith_Machine_Stiff-Legged_Deadlift" to hinge,
    "Leverage_Deadlift" to hinge.copy(differs = "A bar near the floor that is part of the machine. Log the plates of both sides together."),
    "Dumbbell_Incline_Row" to row.copy(differs = "No free incline bench? Set any bench to about 30–45°, chest on it."),
    "Leverage_Iso_Row" to row, "Seated_Cable_Rows" to row.copy(differs = STACK),
    "One-Arm_Dumbbell_Row" to row.copy(differs = FREE), "Bent_Over_Barbell_Row" to row.copy(grip = "Overhand, a bit wider than shoulders.",
        mistakes = listOf("Rounding your back.", "Standing up more with every rep."), differs = FREE),
    PULLDOWN to pulldown, "Close-Grip_Front_Lat_Pulldown" to pulldown.copy(grip = "Overhand, hands just inside shoulder-width."),
    "V-Bar_Pulldown" to pulldown.copy(grip = "Palms facing each other. V handle or a wide bar with parallel grips."),
    "Underhand_Cable_Pulldowns" to pulldown.copy(grip = "Underhand, shoulder-width."),
    "One_Arm_Lat_Pulldown" to pulldown.copy(grip = "One handle, palm facing in."),
    "Straight-Arm_Pulldown" to pulldown.copy(grip = "Overhand, shoulder-width, elbows almost straight.",
        mistakes = listOf("Bending the elbows into a pushdown.", "Rocking your body.")),
    LEG_EXTENSION to legExtension, "Single-Leg_Leg_Extension" to legExtension,
    CURL to legCurl, "Lying_Leg_Curls" to legCurl.copy(mistakes = listOf("Hips lifting off the pad.", "Letting the weight drop on the way back.")),
    "Standing_Leg_Curl" to legCurl,
    "Reverse_Machine_Flyes" to rear, "Cable_Rear_Delt_Fly" to rear.copy(grip = "Left cable in the right hand and the other way round.", differs = STACK),
    "Reverse_Flyes" to rear.copy(differs = FREE),
    "Face_Pull" to rear.copy(grip = "Rope, thumbs towards you.", mistakes = listOf("Pulling to the chest. Aim for your face.", "Too heavy, so you lean back."), differs = STACK),
    "Hammer_Curls" to hammer, "Cable_Hammer_Curls_-_Rope_Attachment" to hammer.copy(differs = STACK), "Cross_Body_Hammer_Curl" to hammer,
    "Cable_Rope_Overhead_Triceps_Extension" to overhead,
    "Standing_Dumbbell_Triceps_Extension" to overhead.copy(grip = "One dumbbell per hand, palms facing in.", differs = FREE),
    "EZ-Bar_Skullcrusher" to overhead.copy(grip = "Overhand on the inner angled part.", mistakes = listOf("Elbows flaring wide.", "Lowering it fast towards your face."), differs = FREE),
    "Preacher_Curl" to preacher.copy(grip = "Underhand, shoulder-width."), "Machine_Preacher_Curls" to preacher, "Cable_Preacher_Curl" to preacher,
    "One_Arm_Dumbbell_Preacher_Curl" to preacher,
    CALF to calf, "Standing_Calf_Raises" to calf, "Calf_Press_On_The_Leg_Press_Machine" to calf.copy(mistakes = listOf("Bending your knees to help.", "Half reps.")),
    "Smith_Machine_Calf_Raise" to calf,
)

fun tipFor(id: String): Tip? = tips[id]
