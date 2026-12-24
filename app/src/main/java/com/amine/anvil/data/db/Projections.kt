package com.amine.anvil.data.db

/** One row of the PR screen: the best set ever recorded for an exercise. */
data class PrRow(
    val exerciseId: String,
    val name: String,
    val perHand: Boolean,
    val isPinned: Boolean,
    val weightKg: Double,
    val reps: Int,
    val e1rm: Double,
    val performedAt: Long,
)

/** A point on an exercise's progress chart: best e1RM of a single session. */
data class E1rmPoint(
    val performedAt: Long,
    val e1rm: Double,
)

/** What this exercise looked like last time, shown as the number to beat. */
data class LastPerformance(
    val weightKg: Double,
    val reps: Int,
    val performedAt: Long,
)

/** History list row. */
data class WorkoutSummary(
    val id: Long,
    val dayType: String,
    val startedAt: Long,
    val finishedAt: Long?,
    val setCount: Int,
    val exerciseCount: Int,
    val volumeKg: Double,
)
