package com.amine.anvil.domain

import kotlin.math.roundToInt

/** Typical values per 100 g. Brands differ, so the pack label wins. [portion] is only a sensible prefill in grams. */
data class Food(val name: String, val state: String, val kcal: Double, val protein: Double, val portion: Int) {
    /** Raw or cooked, dry or drained always shows, because mixing them up can double the result. */
    val label get() = if (state.isEmpty()) name else "$name, $state"
}

val foods = listOf(
    Food("Oven fries", "frozen", 160.0, 2.5, 200), Food("Rice", "dry", 350.0, 7.0, 100),
    Food("Rice", "cooked", 130.0, 2.7, 280), Food("Pasta", "dry", 355.0, 12.0, 125),
    Food("Pasta", "cooked", 155.0, 5.5, 280), Food("Bread", "", 240.0, 8.0, 90),
    Food("Protein bread", "", 260.0, 22.0, 90), Food("Protein wrap", "", 270.0, 15.0, 60),
    Food("Chicken breast", "raw", 110.0, 23.0, 150), Food("Chicken wings", "raw, no bone", 220.0, 18.0, 200),
    Food("Minced beef 20% fat", "raw", 240.0, 18.0, 150), Food("Tuna in water", "drained", 110.0, 25.0, 110),
    Food("Eggs", "no shell, 55 g each", 140.0, 12.5, 165), Food("Skyr, plain", "", 63.0, 11.0, 250),
    Food("Milk 1.5%", "", 47.0, 3.4, 300), Food("Gouda", "", 355.0, 24.0, 30),
    Food("Light cheese slices", "", 270.0, 29.0, 30), Food("Whey powder", "dry", 380.0, 78.0, 30),
    Food("Mixed vegetables", "frozen", 35.0, 2.5, 200), Food("Banana", "peeled", 90.0, 1.0, 120),
    Food("Mixed nuts", "", 620.0, 20.0, 40), Food("Hummus", "", 290.0, 7.0, 40),
    Food("Tomato sauce", "", 50.0, 1.5, 150), Food("Oil", "", 900.0, 0.0, 10),
    Food("Mayonnaise", "", 700.0, 1.0, 15), Food("Aioli", "", 650.0, 1.0, 15),
    Food("Creamy chipotle sauce", "varies a lot", 350.0, 1.0, 15),
)

/** Accepts "150" and "62,5". Null if it is not a plausible amount. */
fun parseGrams(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it <= 5000 }

/** Rounded only at the end, so many small items do not drift. */
fun foodEstimate(picked: List<Pair<Food, Double>>): String {
    val kcal = picked.sumOf { (food, grams) -> food.kcal * grams / 100 }
    val protein = picked.sumOf { (food, grams) -> food.protein * grams / 100 }
    return "about ${(kcal / 10).roundToInt() * 10} kcal  ·  ${protein.roundToInt()} g protein"
}
