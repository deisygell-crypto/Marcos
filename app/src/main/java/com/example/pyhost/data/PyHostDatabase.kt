package com.example.pyhost.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PyProjectEntity::class,
        VpsServerEntity::class,
        AuditLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PyHostDatabase : RoomDatabase() {
    abstract fun dao(): PyHostDao

    companion object {
        @Volatile
        private var INSTANCE: PyHostDatabase? = null

        fun getInstance(context: Context): PyHostDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PyHostDatabase::class.java,
                    "pyhost_vps.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
