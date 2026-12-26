package com.example.netpulse.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CapturedFlowEntity::class,
        SessionEntity::class,
        RewriteRuleEntity::class,
        BreakpointRuleEntity::class,
        RepeaterTabEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NetPulseDatabase : RoomDatabase() {
    abstract fun dao(): NetPulseDao

    companion object {
        @Volatile
        private var INSTANCE: NetPulseDatabase? = null

        fun getInstance(context: Context): NetPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NetPulseDatabase::class.java,
                    "netpulse_inspector.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
