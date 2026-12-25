package com.amine.anvil.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Seeded once from assets/exercises.json, then owned by the user -- renaming an
 * exercise or moving it between day types just edits this row. Re-seeding on a
 * later launch only inserts ids that are missing, so edits survive updates.
 */
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val equipment: String,
    val primaryMuscle: String,
    val mechanic: String,
    val force: String,
    /** True when the logged number is the weight of ONE dumbbell/kettlebell. */
    val perHand: Boolean,
    /** Step size of the +/- buttons, matching real plate and rack increments. */
    val increment: Double,
    /** Comma-separated [com.amine.anvil.domain.DayType] names. */
    val dayTypes: String,
    val instructions: String,
    /** The four lifts that get a fixed spot at the top of the PR screen. */
    val isPinned: Boolean = false,
    /** Shown first inside its day type. */
    val isFavorite: Boolean = false,
    /** Hidden from pickers without losing the history attached to it. */
    val isHidden: Boolean = false,
    val isCustom: Boolean = false,
)

@Entity(tableName = "workouts", indices = [Index("startedAt")])
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayType: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val note: String? = null,
)

@Entity(
    tableName = "set_entries",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("workoutId"), Index("exerciseId"), Index("performedAt")],
)
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean = false,
    val performedAt: Long,
    /**
     * Denormalised estimated 1RM, 0.0 for sets that cannot hold a record.
     * Stored rather than computed so PR lookups are a plain SQL MAX().
     */
    val e1rm: Double,
    val rir: Int? = null,
    @androidx.room.ColumnInfo(defaultValue = "0") val assisted: Boolean = false,
)

@Entity(tableName = "body_weights")
data class BodyWeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val measuredAt: Long,
    val scaleKg: Double,
    /** Clothes and pockets at the time, so later corrections do not rewrite history. */
    val extrasKg: Double,
    /** [com.amine.anvil.domain.Gear] names joined by "|". */
    val items: String,
) {
    val bodyKg get() = scaleKg - extrasKg
    val worn get() = items.split("|").filter { it.isNotBlank() }.toSet()
}

/** How you felt when a workout started. Answers other than energy are optional labels. */
@Entity(
    tableName = "checkins",
    foreignKeys = [ForeignKey(entity = WorkoutEntity::class, parentColumns = ["id"],
        childColumns = ["workoutId"], onDelete = ForeignKey.CASCADE)],
)
data class CheckinEntity(
    @PrimaryKey val workoutId: Long,
    /** One to five. */
    val energy: Int,
    val meal: String?,
    val coffee: String?,
    val crowd: String?,
    val answeredAt: Long,
)
