package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountProfileEntity::class,
        GearPieceEntity::class,
        AccountHeroEntity::class,
        SavedBuildEntity::class,
        OptimizationHistoryEntity::class
    ],
    version = 2,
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

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gear_pieces_profileId` ON `gear_pieces` (`profileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gear_pieces_profileId_equippedHeroId` ON `gear_pieces` (`profileId`, `equippedHeroId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_heroes_profileId` ON `account_heroes` (`profileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_builds_profileId` ON `saved_builds` (`profileId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_optimization_history_profileId` ON `optimization_history` (`profileId`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "e7_ultimate_optimizer.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
