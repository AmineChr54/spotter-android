package com.amine.anvil.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ExerciseEntity::class, WorkoutEntity::class, SetEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AnvilDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun setDao(): SetDao

    companion object {
        private val addEffort = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_entries ADD COLUMN rir INTEGER")
                db.execSQL("ALTER TABLE set_entries ADD COLUMN assisted INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile private var instance: AnvilDatabase? = null

        fun get(context: Context): AnvilDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AnvilDatabase::class.java,
                "anvil.db",
            ).addMigrations(addEffort).build().also { instance = it }
        }
    }
}
