package com.amine.anvil.data

import com.amine.anvil.data.db.AnvilDatabase
import com.amine.anvil.data.db.BodyWeightEntity
import com.amine.anvil.data.db.CheckinEntity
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
import kotlinx.coroutines.flow.first
import androidx.room.withTransaction
import com.amine.anvil.domain.Coach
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
    private val weights = db.bodyWeightDao()
    private val checkins = db.checkinDao()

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

    fun workSets() = sets.observeWork()
    suspend fun previousWork(id: String, day: String?) = sets.previousWork(id, day)

    fun coaching() = kotlinx.coroutines.flow.combine(history(), workSets(), activeWorkout()) { history, work, active ->
        Coach(history, work, active?.startedAt ?: System.currentTimeMillis())
    }

    // The launcher, widget and workout picker share a single atomic start operation.
    suspend fun startOrResume(dayType: DayType? = null, short: Boolean = false): Long = db.withTransaction {
        workouts.activeWorkout()?.let { return@withTransaction it.id }
        val coach = Coach(workouts.completed(), sets.completedWork())
        val day = dayType ?: coach.next
        val note = if (day in DayType.rotation) listOfNotNull(
            "plan", "short".takeIf { short }, "intro".takeIf { coach.intro }
        ).joinToString(",") else null
        workouts.insert(WorkoutEntity(
            dayType = day.name, note = note, startedAt = System.currentTimeMillis()
        ))
    }

    /** Empty sessions are dropped so the history stays honest. */
    suspend fun finishWorkout(id: Long) {
        if (sets.forWorkout(id).isEmpty()) {
            workouts.delete(id)
        } else {
            workouts.finish(id, System.currentTimeMillis())
        }
    }

    /** Skips and reorders today's lifts, see domain/Arrange.kt. */
    suspend fun changeNote(id: Long, change: (String?) -> String) = db.withTransaction {
        workouts.byId(id)?.let { workouts.setNote(id, change(it.note)) }
    }

    /** Deletes the workout and, by cascade, its sets. */
    suspend fun discardWorkout(id: Long) = workouts.delete(id)

    /** Puts a finished workout back in progress. Only one can be, so this does nothing while another runs. */
    suspend fun reopenWorkout(id: Long) = db.withTransaction {
        if (workouts.activeWorkout() == null) workouts.reopen(id)
    }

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
        rir: Int? = null,
        assisted: Boolean = false,
    ): SetResult {
        val previousBest = sets.bestE1rm(exerciseId)
        val e1rm = OneRepMax.forStorage(weightKg, reps, isWarmup || assisted)
        val id = sets.insert(
            SetEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                weightKg = weightKg,
                reps = reps,
                isWarmup = isWarmup,
                rir = if (isWarmup) null else rir,
                assisted = assisted,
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

    /** Puts a deleted set back under its old id, so it keeps its place. */
    suspend fun restoreSet(set: SetEntity) { sets.insert(set) }

    suspend fun moveSets(workoutId: Long, from: String, to: String) = sets.move(workoutId, from, to)

    suspend fun setAssisted(workoutId: Long, exerciseId: String, assisted: Boolean) =
        sets.setAssisted(workoutId, exerciseId, assisted)

    suspend fun updateSet(set: SetEntity) = sets.update(
        set.copy(e1rm = OneRepMax.forStorage(set.weightKg, set.reps, set.isWarmup || set.assisted))
    )

    // --- records ---------------------------------------------------------

    fun personalRecords(): Flow<List<PrRow>> = sets.observePersonalRecords()

    fun e1rmHistory(exerciseId: String): Flow<List<E1rmPoint>> = sets.observeE1rmHistory(exerciseId)

    // --- check-in --------------------------------------------------------

    fun checkins(): Flow<List<CheckinEntity>> = checkins.observeAll()

    suspend fun saveCheckin(entry: CheckinEntity) = checkins.save(entry)

    suspend fun exportCheckinCsv(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return buildString {
            appendLine("datetime,workoutId,energy,lastMeal,lastCoffee,gym")
            for (c in checkins.observeAll().first().reversed()) appendLine(
                listOf(stamp.format(Date(c.answeredAt)), c.workoutId, c.energy, c.meal ?: "", c.coffee ?: "", c.crowd ?: "")
                    .joinToString(",")
            )
        }
    }

    // --- body weight -----------------------------------------------------

    fun bodyWeights(): Flow<List<BodyWeightEntity>> = weights.observeAll()

    suspend fun logBodyWeight(scaleKg: Double, extrasKg: Double, worn: Set<String>) = weights.insert(
        BodyWeightEntity(measuredAt = System.currentTimeMillis(), scaleKg = scaleKg,
            extrasKg = extrasKg, items = worn.joinToString("|"))
    )

    suspend fun deleteBodyWeight(id: Long) = weights.delete(id)

    suspend fun exportBodyWeightCsv(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return buildString {
            appendLine("datetime,scaleKg,extrasKg,bodyKg,items")
            for (w in weights.observeAll().first().reversed()) appendLine(
                "${stamp.format(Date(w.measuredAt))},${w.scaleKg},${w.extrasKg}," +
                    String.format(Locale.US, "%.2f", w.bodyKg) + ",\"${w.items}\""
            )
        }
    }

    // --- export ----------------------------------------------------------

    /** Everything you have ever logged, as CSV, for backup or a spreadsheet. */
    suspend fun exportCsv(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val names = mutableMapOf<String, String>()
        return buildString {
            appendLine("datetime,workoutId,exercise,weightKg,reps,warmup,e1rm,rir,assisted")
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
                append(s.e1rm).append(',').append(s.rir ?: "").append(',')
                appendLine(if (s.assisted) 1 else 0)
            }
        }
    }
}
