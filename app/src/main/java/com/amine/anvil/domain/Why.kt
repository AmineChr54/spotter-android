package com.amine.anvil.domain

/** Why a lift is in the plan, in one or two sentences, with the study behind it. */
data class Why(val text: String, val study: String, val pubmed: Int) {
    val url get() = "https://pubmed.ncbi.nlm.nih.gov/$pubmed/"
}

private const val ACTIVITY = "That is muscle activity, not proven growth."
private val incline = Why("A bench at about 30° hits the upper chest best. Steeper, and your shoulders take over. $ACTIVITY", "Rodríguez-Ridao 2020", 33049982)

/** By planned lift, so every version of it shares the reason. */
private val whys = mapOf(
    BENCH to Why("You get strongest at the exact lift you train. That is why the free bar comes twice in the plan. For muscle alone, machines work just as well.", "Haugen 2023, review", 37582807),
    PULLUP to Why("All grips train the back about equally. Take the one that feels best. $ACTIVITY", "Dickie 2017", 28011412),
    LEG_PRESS to Why("Grows the thighs and glutes, but barely the muscle down the middle of the front thigh. Day C has leg extensions for that.", "Kinoshita 2026", 41630124),
    HACK to Why("Squats grow most of the thigh, but barely the muscle down the middle of the front. That is why leg extensions come right after.", "Kassiano 2026", 41379528),
    LEG_EXTENSION to Why("The muscle down the middle of the front thigh grew 13% with this and 1% with the leg press. One small trial with beginners.", "Kinoshita 2026", 41630124),
    "Incline_Dumbbell_Press" to incline, "Leverage_Incline_Chest_Press" to incline,
    "Cable_Seated_Lateral_Raise" to Why("Cable and dumbbells grew the side shoulder equally. Take whatever is free.", "Larsen 2025", 40692697),
    OVERHEAD to Why("With arms overhead the triceps grew 20%, with arms down 14%. One trial, 21 people.", "Maeo 2023", 35819335),
    PUSHDOWN to Why("Overhead grows the triceps more, so this is only the extra set on the arm day.", "Maeo 2023", 35819335),
    "Incline_Dumbbell_Curl" to Why("Incline and preacher curls grow different parts of the arm. The plan has both.", "Kassiano 2025", 39809454),
    "Preacher_Curl" to Why("The lower half of the curl grows the arm most, so open it almost fully every time.", "Pedrosa 2023", 36828324),
    "Hammer_Curls" to Why("Mostly for variety. In a small test, palms up worked the biceps and forearm slightly more. $ACTIVITY", "Coratella 2023", 36976950),
    "Dumbbell_Shoulder_Press" to Why("Dumbbells work the front shoulder a bit harder than a seated barbell. $ACTIVITY", "Saeterbakken 2013", 23096062),
    HINGE to Why("Hinging at the hips and curling the legs grow different parts of the hamstrings. The plan has both.", "Morin 2025", 40644669),
    "Dumbbell_Incline_Row" to Why("A narrow grip works the lats more, a wide one the upper back. $ACTIVITY", "Padovan 2026", 43081124),
    PULLDOWN to Why("All grips work about equally: 40 trained men showed no difference for the lats. In Jeff Nippard's test on himself underhand came first (72%, wide 61%), and he says there isn't a huge difference.", "Buonsenso 2025", 40981044),
    CURL to Why("Seated grew the hamstrings 14%, lying 9%. One trial, 20 people.", "Maeo 2021", 33009197),
    "Reverse_Machine_Flyes" to Why("Palms facing each other works the rear shoulder slightly more than palms down. $ACTIVITY", "Schoenfeld 2013", 23302754),
    CALF to Why("Standing grew the whole calf 5.6%, seated 2.1%. One trial, 14 beginners.", "Kinoshita 2023", 38156065),
)

fun whyFor(slot: String): Why? = whys[slot]
