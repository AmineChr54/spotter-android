package com.amine.anvil.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringExisting(exercises: List<ExerciseEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun byId(id: String): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE isHidden = 0 ORDER BY isFavorite DESC, name ASC")
    fun observeVisible(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isPinned = 1 ORDER BY name ASC")
    fun observePinned(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY isHidden ASC, isFavorite DESC, name ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    /**
     * dayTypes is a comma-joined list, so the LIKE is wrapped in commas on both
     * sides to stop PUSH from matching inside a longer token.
     */
    @Query(
        """
        SELECT * FROM exercises
        WHERE isHidden = 0 AND (',' || dayTypes || ',') LIKE ('%,' || :dayType || ',%')
        ORDER BY isFavorite DESC, name ASC
        """
    )
    fun observeForDay(dayType: String): Flow<List<ExerciseEntity>>

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Upsert
    suspend fun upsert(exercise: ExerciseEntity)

    /** The plan uses the deadlift machine for the Romanian deadlift. Older installs have it as a thigh lift. */
    @Query("UPDATE exercises SET primaryMuscle = 'hamstrings' WHERE id = 'Leverage_Deadlift' AND primaryMuscle = 'quadriceps'")
    suspend fun fixDeadliftMachine()

    @Query("UPDATE exercises SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE exercises SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean)

    @Query("UPDATE exercises SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE exercises SET dayTypes = :dayTypes WHERE id = :id")
    suspend fun setDayTypes(id: String, dayTypes: String)
}

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insert(workout: WorkoutEntity): Long

    @Update
    suspend fun update(workout: WorkoutEntity)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observe(id: Long): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun byId(id: Long): WorkoutEntity?

    @Query("UPDATE workouts SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String?)

    @Query("UPDATE workouts SET finishedAt = NULL WHERE id = :id")
    suspend fun reopen(id: Long)

    @Query("UPDATE workouts SET finishedAt = :finishedAt WHERE id = :id")
    suspend fun finish(id: Long, finishedAt: Long)

    @Query("SELECT * FROM workouts WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeWorkout(): WorkoutEntity?

    @Query("SELECT * FROM workouts WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<WorkoutEntity?>

    /** Most recent completed session of each day type, for the "6 days ago" hints. */
    @Query(
        """
        SELECT dayType, MAX(startedAt) AS startedAt FROM workouts
        WHERE finishedAt IS NOT NULL GROUP BY dayType
        """
    )
    fun observeLastPerDayType(): Flow<List<DayTypeStamp>>

    @Query(
        """
        SELECT w.id, w.dayType, w.startedAt, w.finishedAt,
               COUNT(s.id) AS setCount,
               COUNT(DISTINCT s.exerciseId) AS exerciseCount,
               COALESCE(SUM(s.weightKg * s.reps), 0) AS volumeKg
        FROM workouts w
        LEFT JOIN set_entries s ON s.workoutId = w.id
        WHERE w.finishedAt IS NOT NULL
        GROUP BY w.id
        ORDER BY w.startedAt DESC, w.id DESC
        """
    )
    suspend fun completed(): List<WorkoutSummary>

    @Query(
        """
        SELECT w.id, w.dayType, w.startedAt, w.finishedAt,
               COUNT(s.id) AS setCount,
               COUNT(DISTINCT s.exerciseId) AS exerciseCount,
               COALESCE(SUM(s.weightKg * s.reps), 0) AS volumeKg
        FROM workouts w
        LEFT JOIN set_entries s ON s.workoutId = w.id
        WHERE w.finishedAt IS NOT NULL
        GROUP BY w.id
        ORDER BY w.startedAt DESC, w.id DESC
        """
    )
    fun observeHistory(): Flow<List<WorkoutSummary>>
}

data class DayTypeStamp(val dayType: String, val startedAt: Long)

@Dao
interface SetDao {
    @Query("SELECT * FROM set_entries WHERE isWarmup = 0 AND workoutId IN (SELECT id FROM workouts WHERE finishedAt IS NOT NULL) ORDER BY performedAt DESC, id DESC")
    suspend fun completedWork(): List<SetEntity>

    @Query("SELECT * FROM set_entries WHERE isWarmup = 0 ORDER BY performedAt DESC, id DESC")
    fun observeWork(): Flow<List<SetEntity>>

    @Query("""
        SELECT * FROM set_entries WHERE exerciseId = :exercise AND isWarmup = 0
        AND workoutId = (
            SELECT w.id FROM workouts w JOIN set_entries s ON s.workoutId = w.id
            WHERE w.finishedAt IS NOT NULL AND s.exerciseId = :exercise AND s.isWarmup = 0
            AND (:day IS NULL OR w.dayType = :day)
            ORDER BY w.startedAt DESC LIMIT 1
        ) ORDER BY performedAt, id
    """)
    suspend fun previousWork(exercise: String, day: String?): List<SetEntity>


    @Insert
    suspend fun insert(set: SetEntity): Long

    @Update
    suspend fun update(set: SetEntity)

    @Query("DELETE FROM set_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM set_entries WHERE workoutId = :workoutId ORDER BY performedAt ASC, id ASC")
    fun observeForWorkout(workoutId: Long): Flow<List<SetEntity>>

    @Query("SELECT * FROM set_entries WHERE workoutId = :workoutId ORDER BY performedAt ASC, id ASC")
    suspend fun forWorkout(workoutId: Long): List<SetEntity>

    /**
     * The best working set ever recorded per exercise. The subquery picks the
     * top e1RM for that exercise and the outer row hands back the actual set
     * that produced it, so the UI can show "142 kg -- from 120 x 5".
     */
    @Query(
        """
        SELECT s.exerciseId AS exerciseId, e.name AS name, e.perHand AS perHand,
               e.isPinned AS isPinned, s.weightKg AS weightKg, s.reps AS reps,
               s.e1rm AS e1rm, s.performedAt AS performedAt
        FROM set_entries s
        JOIN exercises e ON e.id = s.exerciseId
        WHERE s.e1rm > 0 AND s.e1rm = (
            SELECT MAX(s2.e1rm) FROM set_entries s2 WHERE s2.exerciseId = s.exerciseId
        )
        GROUP BY s.exerciseId
        ORDER BY e.isPinned DESC, s.e1rm DESC
        """
    )
    fun observePersonalRecords(): Flow<List<PrRow>>

    @Query("SELECT COALESCE(MAX(e1rm), 0) FROM set_entries WHERE exerciseId = :exerciseId")
    suspend fun bestE1rm(exerciseId: String): Double

    /**
     * Best e1RM per calendar day, which is what the progress chart plots --
     * one point per session rather than one per set.
     */
    @Query(
        """
        SELECT MAX(performedAt) AS performedAt, MAX(e1rm) AS e1rm
        FROM set_entries
        WHERE exerciseId = :exerciseId AND e1rm > 0
        GROUP BY performedAt / 86400000
        ORDER BY performedAt ASC
        """
    )
    fun observeE1rmHistory(exerciseId: String): Flow<List<E1rmPoint>>

    /** Last time this exercise was trained, used to pre-fill the inputs. */
    @Query(
        """
        SELECT weightKg, reps, performedAt FROM set_entries
        WHERE exerciseId = :exerciseId AND workoutId != :excludingWorkoutId AND isWarmup = 0
        ORDER BY performedAt DESC LIMIT 1
        """
    )
    suspend fun lastPerformance(exerciseId: String, excludingWorkoutId: Long): LastPerformance?

    /** Files logged sets under another version of the lift. */
    @Query("UPDATE set_entries SET exerciseId = :to WHERE workoutId = :workoutId AND exerciseId = :from")
    suspend fun move(workoutId: Long, from: String, to: String)

    @Query("UPDATE set_entries SET assisted = :assisted WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun setAssisted(workoutId: Long, exerciseId: String, assisted: Boolean)

    @Query("SELECT * FROM set_entries ORDER BY performedAt ASC")
    suspend fun allSets(): List<SetEntity>
}

@Dao
interface BodyWeightDao {
    @Insert suspend fun insert(entry: BodyWeightEntity): Long

    @Query("DELETE FROM body_weights WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM body_weights ORDER BY measuredAt DESC, id DESC")
    fun observeAll(): Flow<List<BodyWeightEntity>>
}

@Dao
interface CheckinDao {
    @Upsert suspend fun save(entry: CheckinEntity)

    @Query("SELECT * FROM checkins ORDER BY answeredAt DESC")
    fun observeAll(): Flow<List<CheckinEntity>>
}
