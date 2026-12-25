package com.example.guardbot.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GroupConfigEntity::class,
        BannedWordEntity::class,
        CustomReplyEntity::class,
        GroupMemberRoleEntity::class,
        UserWarningEntity::class,
        ModerationLogEntity::class,
        GlobalDevEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GuardDatabase : RoomDatabase() {
    abstract fun dao(): GuardDao

    companion object {
        @Volatile
        private var INSTANCE: GuardDatabase? = null

        fun getInstance(context: Context): GuardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GuardDatabase::class.java,
                    "telegram_guard_bot.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
