package com.amine.anvil.domain

/** Something you may wear or carry on the scale, with a typical weight you can correct. */
data class Gear(val name: String, val grams: Int)

val gearDefaults = listOf(
    Gear("Shoes", 700), Gear("T-shirt", 200), Gear("Shorts", 200), Gear("Underwear, socks", 100),
    Gear("Phone", 300), Gear("Joggers", 400), Gear("Jeans", 650), Gear("Hoodie", 600),
    Gear("Jacket", 900), Gear("Keys, wallet", 200), Gear("Backpack", 3000),
)

/** What a first weigh-in at the gym most likely includes. */
val gearUsual = setOf("Shoes", "T-shirt", "Shorts", "Underwear, socks", "Phone")

fun gearKg(gear: List<Gear>, worn: Set<String>): Double = gear.filter { it.name in worn }.sumOf { it.grams } / 1000.0

/** Accepts "78.4" and "78,4". Null if it cannot be a person's weight. */
fun parseScale(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..300.0 }

private const val WEEK_MS = 7 * 86_400_000L

/** Mean of the seven days up to the newest entry. Water and food move single readings by a kilo or more. */
fun weekAverage(entries: List<Pair<Long, Double>>): Double? {
    val newest = entries.maxOfOrNull { it.first } ?: return null
    return entries.filter { it.first > newest - WEEK_MS }.map { it.second }.average()
}
