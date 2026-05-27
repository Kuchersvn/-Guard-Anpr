package com.example.guardanpr.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PlateEntity::class, HistoryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class PlateDatabase : RoomDatabase() {
    abstract fun plateDao(): PlateDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: PlateDatabase? = null

        // Миграция с версии 1 на 2 — добавляем ownerName
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plates ADD COLUMN ownerName TEXT NOT NULL DEFAULT ''")
            }
        }

        // Миграция с версии 2 на 3 — создаём таблицу history
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        plateNumber TEXT NOT NULL,
                        ownerName TEXT NOT NULL DEFAULT '',
                        isAllowed INTEGER NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """)
            }
        }

        fun getDatabase(context: Context): PlateDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PlateDatabase::class.java,
                    "plate_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}