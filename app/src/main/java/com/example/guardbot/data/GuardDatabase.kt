package com.example.guardbot.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import com.example.guardbot.factory.data.FactoryBannedUserEntity
import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryContestEntity
import com.example.guardbot.factory.data.FactoryDao
import com.example.guardbot.factory.data.FactoryGroupEntity
import com.example.guardbot.factory.data.FactoryItemEntity
import com.example.guardbot.factory.data.FactoryLogEntity
import com.example.guardbot.factory.data.FactorySubscriberEntity

@Database(
    entities = [
        GroupConfigEntity::class,
        BannedWordEntity::class,
        CustomReplyEntity::class,
        GroupMemberRoleEntity::class,
        UserWarningEntity::class,
        ModerationLogEntity::class,
        GlobalDevEntity::class,
        FactoryBotEntity::class,
        FactorySubscriberEntity::class,
        FactoryItemEntity::class,
        FactoryContestEntity::class,
        FactoryGroupEntity::class,
        FactoryLogEntity::class,
        FactoryBannedUserEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GuardDatabase : RoomDatabase() {
    abstract fun dao(): GuardDao
    abstract fun factoryDao(): FactoryDao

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
