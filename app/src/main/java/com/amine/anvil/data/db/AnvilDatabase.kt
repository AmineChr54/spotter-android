package com.amine.anvil.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ExerciseEntity::class, WorkoutEntity::class, SetEntity::class, BodyWeightEntity::class,
        CheckinEntity::class],
    version = 4,
    exportSchema = true,
)
abstract class AnvilDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun setDao(): SetDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun checkinDao(): CheckinDao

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

        private val addCheckins = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `checkins` (`workoutId` INTEGER NOT NULL, `energy` INTEGER NOT NULL, " +
                        "`meal` TEXT, `coffee` TEXT, `crowd` TEXT, `answeredAt` INTEGER NOT NULL, PRIMARY KEY(`workoutId`), " +
                        "FOREIGN KEY(`workoutId`) REFERENCES `workouts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
            }
        }

        @Volatile private var instance: AnvilDatabase? = null

        fun get(context: Context): AnvilDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AnvilDatabase::class.java,
                "anvil.db",
            ).addMigrations(addEffort, addBodyWeight, addCheckins).build().also { instance = it }
        }
    }
}
