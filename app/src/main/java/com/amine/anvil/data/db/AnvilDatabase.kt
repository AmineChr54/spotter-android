package com.amine.anvil.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ExerciseEntity::class, WorkoutEntity::class, SetEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AnvilDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun setDao(): SetDao

    companion object {
        @Volatile private var instance: AnvilDatabase? = null

        fun get(context: Context): AnvilDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AnvilDatabase::class.java,
                "anvil.db",
            ).build().also { instance = it }
        }
    }
}
