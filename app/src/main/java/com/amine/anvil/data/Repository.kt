package com.amine.anvil.data

import com.amine.anvil.data.db.AnvilDatabase
import com.amine.anvil.data.db.E1rmPoint
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.data.db.LastPerformance
import com.amine.anvil.data.db.PrRow
import com.amine.anvil.data.db.SetEntity
import com.amine.anvil.data.db.WorkoutEntity
import com.amine.anvil.data.db.WorkoutSummary
import com.amine.anvil.domain.DayType
import com.amine.anvil.domain.OneRepMax
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Outcome of logging a set, so the session screen knows when to celebrate. */
data class SetResult(
    val setId: Long,
    val isPersonalRecord: Boolean,
    val e1rm: Double,
    val previousBest: Double,
)

class Repository(private val db: AnvilDatabase) {

    private val exercises = db.exerciseDao()
    private val workouts = db.workoutDao()
    private val sets = db.setDao()

    // --- exercises -------------------------------------------------------

    fun exercisesForDay(dayType: DayType): Flow<List<ExerciseEntity>> =
        exercises.observeForDay(dayType.name)

    fun allExercises(): Flow<List<ExerciseEntity>> = exercises.observeAll()

    fun visibleExercises(): Flow<List<ExerciseEntity>> = exercises.observeVisible()

    fun pinnedExercises(): Flow<List<ExerciseEntity>> = exercises.observePinned()

    suspend fun exercise(id: String): ExerciseEntity? = exercises.byId(id)

    suspend fun setFavorite(id: String, favorite: Boolean) = exercises.setFavorite(id, favorite)

    suspend fun setHidden(id: String, hidden: Boolean) = exercises.setHidden(id, hidden)

    suspend fun setPinned(id: String, pinned: Boolean) = exercises.setPinned(id, pinned)

    suspend fun updateExercise(exercise: ExerciseEntity) = exercises.update(exercise)

    /** Adds or removes an exercise from one day's list. */
    suspend fun toggleDayType(exercise: ExerciseEntity, dayType: DayType) {
        val current = exercise.dayTypes.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (!current.remove(dayType.name)) current.add(dayType.name)
        exercises.setDayTypes(exercise.id, current.joinToString(","))
    }

    suspend fun addCustomExercise(
        name: String,
        dayTypes: Set<DayType>,
        perHand: Boolean,
        increment: Double,
    ): String {
        val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val id = "custom_" + slug + "_" + System.currentTimeMillis().toString().takeLast(5)
        exercises.upsert(
            ExerciseEntity(
                id = id,
                name = name.trim(),
                equipment = if (perHand) "dumbbell" else "barbell",
                primaryMuscle = "other",
                mechanic = "compound",
                force = "push",
                perHand = perHand,
                increment = increment,
                dayTypes = dayTypes.joinToString(",") { it.name },
                instructions = "",
                isCustom = true,
                isFavorite = true,
            )
        )
        return id
    }

    // --- workouts --------------------------------------------------------

    fun activeWorkout(): Flow<WorkoutEntity?> = workouts.observeActive()

    fun workout(id: Long): Flow<WorkoutEntity?> = workouts.observe(id)

    fun history(): Flow<List<WorkoutSummary>> = workouts.observeHistory()

    fun lastSessionPerDayType(): Flow<Map<DayType, Long>> =
        workouts.observeLastPerDayType().map { rows ->
            rows.associate { DayType.from(it.dayType) to it.startedAt }
        }

    /**
     * Resumes an unfinished session of the same type instead of starting a
     * duplicate. A stale session of a different type gets closed out rather
     * than left dangling forever.
     */
    fun workSets() = sets.observeWork()
    suspend fun previousWork(id: String, day: String?) = sets.previousWork(id, day)

    suspend fun startOrResume(dayType: DayType, note: String? = null): Long {
        val existing = workouts.activeWorkout()
        if (existing != null) {
            if (existing.dayType == dayType.name) return existing.id
            finishWorkout(existing.id)
        }
        return workouts.insert(
            WorkoutEntity(dayType = dayType.name, note = note, startedAt = System.currentTimeMillis())
        )
    }

    /** Empty sessions are dropped so the history stays honest. */
    suspend fun finishWorkout(id: Long) {
        if (sets.forWorkout(id).isEmpty()) {
            workouts.delete(id)
        } else {
            workouts.finish(id, System.currentTimeMillis())
        }
    }

    suspend fun discardWorkout(id: Long) = workouts.delete(id)

    // --- sets ------------------------------------------------------------

    fun setsForWorkout(workoutId: Long): Flow<List<SetEntity>> = sets.observeForWorkout(workoutId)

    suspend fun lastPerformance(exerciseId: String, excludingWorkoutId: Long): LastPerformance? =
        sets.lastPerformance(exerciseId, excludingWorkoutId)

    suspend fun logSet(
        workoutId: Long,
        exerciseId: String,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
    ): SetResult {
        val previousBest = sets.bestE1rm(exerciseId)
        val e1rm = OneRepMax.forStorage(weightKg, reps, isWarmup)
        val id = sets.insert(
            SetEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                weightKg = weightKg,
                reps = reps,
                isWarmup = isWarmup,
                performedAt = System.currentTimeMillis(),
                e1rm = e1rm,
            )
        )
        return SetResult(
            setId = id,
            isPersonalRecord = e1rm > 0.0 && e1rm > previousBest,
            e1rm = e1rm,
            previousBest = previousBest,
        )
    }

    suspend fun deleteSet(id: Long) = sets.delete(id)

    suspend fun updateSet(set: SetEntity) = sets.update(
        set.copy(e1rm = OneRepMax.forStorage(set.weightKg, set.reps, set.isWarmup))
    )

    // --- records ---------------------------------------------------------

    fun personalRecords(): Flow<List<PrRow>> = sets.observePersonalRecords()

    fun e1rmHistory(exerciseId: String): Flow<List<E1rmPoint>> = sets.observeE1rmHistory(exerciseId)

    // --- export ----------------------------------------------------------

    /** Everything you have ever logged, as CSV, for backup or a spreadsheet. */
    suspend fun exportCsv(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val names = mutableMapOf<String, String>()
        return buildString {
            appendLine("datetime,workoutId,exercise,weightKg,reps,warmup,e1rm")
            for (s in sets.allSets()) {
                val name = names.getOrPut(s.exerciseId) {
                    exercises.byId(s.exerciseId)?.name ?: s.exerciseId
                }
                append(stamp.format(Date(s.performedAt))).append(',')
                append(s.workoutId).append(',')
                append('"').append(name.replace("\"", "\"\"")).append('"').append(',')
                append(s.weightKg).append(',')
                append(s.reps).append(',')
                append(if (s.isWarmup) 1 else 0).append(',')
                appendLine(s.e1rm)
            }
        }
    }
}
