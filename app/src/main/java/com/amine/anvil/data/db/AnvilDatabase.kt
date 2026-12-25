package com.amine.anvil.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ExerciseEntity::class, WorkoutEntity::class, SetEntity::class, BodyWeightEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class AnvilDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun setDao(): SetDao
    abstract fun bodyWeightDao(): BodyWeightDao

    companion object {
        private val addEffort = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_entries ADD COLUMN rir INTEGER")
                db.execSQL("ALTER TABLE set_entries ADD COLUMN assisted INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val addBodyWeight = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `body_weights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`measuredAt` INTEGER NOT NULL, `scaleKg` REAL NOT NULL, `extrasKg` REAL NOT NULL, `items` TEXT NOT NULL)"
                )
            }
        }

        @Volatile private var instance: AnvilDatabase? = null

        fun get(context: Context): AnvilDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AnvilDatabase::class.java,
                "anvil.db",
            ).addMigrations(addEffort, addBodyWeight).build().also { instance = it }
        }
    }
}
