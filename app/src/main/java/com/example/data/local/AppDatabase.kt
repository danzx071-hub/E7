package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountProfileEntity::class,
        GearPieceEntity::class,
        AccountHeroEntity::class,
        SavedBuildEntity::class,
        OptimizationHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): AccountProfileDao
    abstract fun gearDao(): GearDao
    abstract fun heroDao(): AccountHeroDao
    abstract fun buildDao(): SavedBuildDao
    abstract fun historyDao(): OptimizationHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "e7_ultimate_optimizer.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
