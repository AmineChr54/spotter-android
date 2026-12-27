package com.amine.anvil.data.seed

import android.content.Context
import android.util.Log
import com.amine.anvil.data.db.ExerciseDao
import com.amine.anvil.data.db.ExerciseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Loads the bundled exercise library into Room.
 *
 * Data is yuhonas/free-exercise-db (public domain), trimmed and tagged with day
 * types by tools/gen-seed.js. Inserts ignore ids that already exist, so this can
 * run on every launch without trampling edits the user made to their library.
 */
class ExerciseSeeder(
    private val context: Context,
    private val dao: ExerciseDao,
) {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Runs on a background thread at startup. A malformed asset must never take
     * the app down with it -- an empty library is recoverable, a crash loop on
     * launch is not -- so failures are logged and swallowed.
     */
    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (dao.count() > 0) {
            runCatching { dao.fixDeadliftMachine() }.onFailure { Log.e(TAG, "Could not update the deadlift machine", it) }
            return@withContext
        }
        runCatching {
            val raw = context.assets.open(ASSET).bufferedReader().use { it.readText() }
            val seeds = json.decodeFromString<List<SeedExercise>>(raw)
            dao.insertAllIgnoringExisting(seeds.map { it.toEntity() })
        }.onFailure {
            Log.e(TAG, "Could not seed the exercise library from $ASSET", it)
        }
        Unit
    }

    private fun SeedExercise.toEntity() = ExerciseEntity(
        id = id,
        name = name,
        equipment = equipment,
        primaryMuscle = primaryMuscle,
        mechanic = mechanic,
        force = force,
        perHand = perHand,
        increment = increment,
        dayTypes = dayTypes.joinToString(","),
        instructions = instructions,
        isPinned = id in PINNED,
        isFavorite = id in PINNED || id in STARTERS,
    )

    companion object {
        private const val TAG = "ExerciseSeeder"
        private const val ASSET = "exercises.json"

        /** The four lifts that get a permanent slot on the PR screen. */
        val PINNED = setOf(
            "Barbell_Bench_Press_-_Medium_Grip",
            "Incline_Dumbbell_Press",
            "Dumbbell_Shoulder_Press",
            "Barbell_Squat",
        )

        /**
         * Sensible companions so the first session of each day type is not an
         * empty search box. Everything here is editable in the app.
         */
        val STARTERS = setOf(
            // push
            "Barbell_Incline_Bench_Press_-_Medium_Grip", "Dumbbell_Bench_Press",
            "Dips_-_Triceps_Version", "Lateral_Raise_-_With_Bands",
            "Side_Lateral_Raise", "Triceps_Pushdown", "Standing_Military_Press",
            // pull
            "Pullups", "Bent_Over_Barbell_Row", "One-Arm_Dumbbell_Row",
            "Wide-Grip_Lat_Pulldown", "Face_Pull", "Barbell_Curl",
            "Hammer_Curls", "Seated_Cable_Rows",
            // legs
            "Barbell_Deadlift", "Romanian_Deadlift", "Leg_Press",
            "Leg_Extensions", "Lying_Leg_Curls", "Standing_Calf_Raises",
            "Barbell_Walking_Lunge", "Split_Squat_with_Dumbbells",
        )
    }
}
