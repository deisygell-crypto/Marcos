package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        CodeSnippetEntity::class,
        GeneratedImageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OfuqDatabase : RoomDatabase() {
    abstract fun ofuqDao(): OfuqDao

    companion object {
        @Volatile
        private var INSTANCE: OfuqDatabase? = null

        fun getInstance(context: Context): OfuqDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfuqDatabase::class.java,
                    "ofuq_ai.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
