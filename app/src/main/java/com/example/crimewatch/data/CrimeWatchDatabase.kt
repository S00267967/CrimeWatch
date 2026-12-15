package com.example.crimewatch.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/*
 * ROOM DATABASE CLASS
 * Tells Room which tables (entities) belong to the database
 * and gives the rest of the app access to the DAO.
 */
@Database(
    entities = [Incident::class],
    version = 2,          // 2: added the photoPath column for CameraX photos
    exportSchema = false
)
abstract class CrimeWatchDatabase : RoomDatabase() {

    abstract fun incidentDao(): IncidentDao

    companion object {
        // A single database instance is shared across the whole app
        @Volatile
        private var INSTANCE: CrimeWatchDatabase? = null

        // Returns the existing database, or builds it the first time
        fun getDatabase(context: Context): CrimeWatchDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CrimeWatchDatabase::class.java,
                    "crimewatch_database"
                )
                    // During development: if the version number goes up (e.g. when a
                    // photo column is added later) rebuild the tables instead of crashing
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
