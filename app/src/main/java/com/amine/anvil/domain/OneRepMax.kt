package com.amine.anvil.domain

import kotlin.math.roundToInt

/**
 * Estimated one-rep max, the single number this app tracks progress with.
 *
 * Epley: e1RM = w * (1 + reps / 30). It is well behaved up to roughly ten reps
 * and starts flattering you above that, so sets beyond [MAX_PR_REPS] are logged
 * but never counted as a record -- otherwise a long back-off set would quietly
 * invent a PR you never hit.
 */
object OneRepMax {

    /** Sets above this rep count are excluded from PR math. */
    const val MAX_PR_REPS = 12

    fun epley(weightKg: Double, reps: Int): Double =
        if (reps <= 1) weightKg else weightKg * (1.0 + reps / 30.0)

    fun countsTowardPr(reps: Int, isWarmup: Boolean): Boolean =
        !isWarmup && reps in 1..MAX_PR_REPS

    /**
     * The value stored on a set row. Sets that cannot hold a record store 0.0
     * so that `MAX(e1rm)` in SQL never has to know about the rules above.
     */
    fun forStorage(weightKg: Double, reps: Int, isWarmup: Boolean): Double =
        if (countsTowardPr(reps, isWarmup)) epley(weightKg, reps) else 0.0
}

/** Trims trailing zeroes: 60.0 -> "60", 62.5 -> "62.5". */
fun Double.formatKg(): String =
    if (this == this.roundToInt().toDouble()) this.roundToInt().toString()
    else String.format("%.1f", this)
