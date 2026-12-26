package com.amine.anvil.domain

import com.amine.anvil.data.db.SetEntity

/**
 * Changes to today's plan, kept in the workout's note next to "short" and "intro"
 * so every screen, the widget and the spoken next set agree on them.
 */
private const val SKIP = "skip:"
private const val LATER = "later:"

private fun String?.tokens() = this?.split(",").orEmpty().filter { it.isNotBlank() }
private fun String?.slots(kind: String) = tokens().filter { it.startsWith(kind) }.map { it.removePrefix(kind) }

fun skippedSlots(note: String?): List<String> = note.slots(SKIP)

fun skip(note: String?, slot: String) = (note.tokens() - (SKIP + slot) + (SKIP + slot)).joinToString(",")
fun unskip(note: String?, slot: String) = (note.tokens() - (SKIP + slot)).joinToString(",")
/** Moves a lift behind all others, also behind those put off before. */
fun putOff(note: String?, slot: String) = (note.tokens() - (LATER + slot) + (LATER + slot)).joinToString(",")

/** Applies skips and the new order. A lift skipped halfway keeps the sets that were done. */
fun List<Prescription>.arrange(note: String?, today: List<SetEntity>): List<Prescription> {
    val skipped = note.slots(SKIP)
    val later = note.slots(LATER)
    return mapNotNull { rx ->
        if (rx.lift.slot !in skipped) return@mapNotNull rx
        val done = today.count { it.exerciseId == rx.lift.id && !it.isWarmup }
        if (done == 0) null
        else rx.copy(lift = rx.lift.copy(sets = minOf(done, rx.lift.sets)), targets = rx.targets.take(done))
    }.sortedBy { later.indexOf(it.lift.slot) }
}
