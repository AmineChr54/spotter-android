package com.amine.anvil.domain

enum class DayType(val label: String, val blurb: String) {
    UPPER("Upper", "Chest, back, shoulders, arms"),
    PUSH("Push", "Chest, shoulders, triceps"),
    PULL("Pull", "Back, biceps, rear delts"),
    LEGS("Legs", "Quads, hamstrings, glutes, calves"),
    A("A · Chest + Legs", "Chest + Legs"),
    B("B · Shoulders + Back", "Shoulders + Back"),
    C("C · Chest + Arms", "Chest + Arms");

    companion object {
        val freestyle = listOf(UPPER, PUSH, PULL, LEGS)
        val rotation = listOf(A, B, C)
        fun from(raw: String) = entries.firstOrNull { it.name == raw } ?: UPPER
        fun next(historyNewestFirst: List<String>): DayType {
            val last = historyNewestFirst.map { from(it) }.firstOrNull { it in rotation }
            return rotation[(rotation.indexOf(last) + 1) % rotation.size]
        }
    }
}
