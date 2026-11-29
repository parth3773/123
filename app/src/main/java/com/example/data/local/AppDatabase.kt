package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FarmerEntity::class,
        BankBranchEntity::class,
        LocationEntity::class,
        StaffEntity::class,
        AuditLogEntity::class,
        WhatsappLogEntity::class,
        ReminderEntity::class,
        BackupRecordEntity::class,
        SearchHistoryEntity::class,
        RecentlyViewedEntity::class,
        FarmerPlotEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun farmerDao(): FarmerDao
    abstract fun bankBranchDao(): BankBranchDao
    abstract fun locationDao(): LocationDao
    abstract fun governanceDao(): GovernanceDao
    abstract fun farmerPlotDao(): FarmerPlotDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `farmer_plots` (
                        `id` TEXT NOT NULL,
                        `farmerId` TEXT NOT NULL,
                        `plotName` TEXT NOT NULL,
                        `surveyNumber` TEXT NOT NULL,
                        `cropName` TEXT NOT NULL,
                        `season` TEXT NOT NULL,
                        `areaValue` REAL NOT NULL,
                        `areaUnit` TEXT NOT NULL,
                        `latitude` REAL NOT NULL,
                        `longitude` REAL NOT NULL,
                        `irrigationType` TEXT NOT NULL,
                        `sowingDate` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_farmer_plots_farmerId` ON `farmer_plots` (`farmerId`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "krushidhan_farmers.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
