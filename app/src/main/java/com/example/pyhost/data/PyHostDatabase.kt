package com.example.pyhost.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PyProjectEntity::class,
        VpsServerEntity::class,
        AuditLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class PyHostDatabase : RoomDatabase() {
    abstract fun dao(): PyHostDao

    companion object {
        @Volatile
        private var INSTANCE: PyHostDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE py_projects ADD COLUMN slotNumber INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE py_projects ADD COLUMN isolatedSectionId TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): PyHostDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PyHostDatabase::class.java,
                    "pyhost_vps.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
