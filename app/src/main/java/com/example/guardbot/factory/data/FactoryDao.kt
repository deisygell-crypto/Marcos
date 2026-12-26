package com.example.guardbot.factory.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FactoryDao {
    // --- Bots ---
    @Query("SELECT * FROM factory_bots ORDER BY createdAtMs DESC")
    fun observeAllBots(): Flow<List<FactoryBotEntity>>

    @Query("SELECT * FROM factory_bots ORDER BY createdAtMs DESC")
    suspend fun getAllBotsOnce(): List<FactoryBotEntity>

    @Query("SELECT * FROM factory_bots WHERE botId = :botId LIMIT 1")
    fun observeBot(botId: Long): Flow<FactoryBotEntity?>

    @Query("SELECT * FROM factory_bots WHERE botId = :botId LIMIT 1")
    suspend fun getBot(botId: Long): FactoryBotEntity?

    @Query("SELECT * FROM factory_bots WHERE ownerUserId = :ownerId ORDER BY createdAtMs DESC")
    suspend fun getBotsByOwner(ownerId: Long): List<FactoryBotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBot(bot: FactoryBotEntity)

    @Query("UPDATE factory_bots SET isEnabled = :enabled WHERE botId = :botId")
    suspend fun setBotEnabled(botId: Long, enabled: Boolean)

    @Query("UPDATE factory_bots SET lastOffset = :offset WHERE botId = :botId")
    suspend fun setBotOffset(botId: Long, offset: Long)

    @Query("UPDATE factory_bots SET lastError = :error WHERE botId = :botId")
    suspend fun setBotError(botId: Long, error: String?)

    @Query("UPDATE factory_bots SET totalMessages = totalMessages + 1 WHERE botId = :botId")
    suspend fun incrementBotMessages(botId: Long)

    @Query("UPDATE factory_bots SET totalActions = totalActions + 1 WHERE botId = :botId")
    suspend fun incrementBotActions(botId: Long)

    @Query("UPDATE factory_bots SET totalUsers = (SELECT COUNT(*) FROM factory_subscribers WHERE botId = :botId) WHERE botId = :botId")
    suspend fun refreshBotUserCount(botId: Long)

    @Query("DELETE FROM factory_bots WHERE botId = :botId")
    suspend fun deleteBot(botId: Long)

    // --- Subscribers ---
    @Query("SELECT * FROM factory_subscribers WHERE key = :key LIMIT 1")
    suspend fun getSubscriber(key: String): FactorySubscriberEntity?

    @Query("SELECT * FROM factory_subscribers WHERE botId = :botId ORDER BY points DESC, joinedAtMs DESC")
    suspend fun getSubscribers(botId: Long): List<FactorySubscriberEntity>

    @Query("SELECT * FROM factory_subscribers WHERE botId = :botId ORDER BY points DESC, joinedAtMs DESC LIMIT 10")
    suspend fun getTopSubscribers(botId: Long): List<FactorySubscriberEntity>

    @Query("SELECT COUNT(*) FROM factory_subscribers WHERE botId = :botId")
    suspend fun countSubscribers(botId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriber(sub: FactorySubscriberEntity)

    @Query("UPDATE factory_subscribers SET isBlocked = :blocked WHERE botId = :botId AND userId = :userId")
    suspend fun setSubscriberBlocked(botId: Long, userId: Long, blocked: Boolean)

    @Query("UPDATE factory_subscribers SET points = points + :delta WHERE botId = :botId AND userId = :userId")
    suspend fun addSubscriberPoints(botId: Long, userId: Long, delta: Int)

    @Query("DELETE FROM factory_subscribers WHERE botId = :botId")
    suspend fun deleteSubscribersForBot(botId: Long)

    // --- Items (Buttons, Replies, Products, Notes, Banned words) ---
    @Query("SELECT * FROM factory_items WHERE botId = :botId AND kind = :kind ORDER BY id DESC")
    fun observeItems(botId: Long, kind: String): Flow<List<FactoryItemEntity>>

    @Query("SELECT * FROM factory_items WHERE botId = :botId AND kind = :kind ORDER BY id DESC")
    suspend fun getItems(botId: Long, kind: String): List<FactoryItemEntity>

    @Query("SELECT * FROM factory_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: Long): FactoryItemEntity?

    @Query("SELECT * FROM factory_items WHERE botId = :botId AND kind = :kind AND LOWER(keyText) = LOWER(:keyText) LIMIT 1")
    suspend fun findItemByKey(botId: Long, kind: String, keyText: String): FactoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: FactoryItemEntity): Long

    @Query("UPDATE factory_items SET counter = counter + 1 WHERE id = :id")
    suspend fun incrementItemCounter(id: Long)

    @Query("DELETE FROM factory_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM factory_items WHERE botId = :botId AND kind = :kind AND LOWER(keyText) = LOWER(:keyText)")
    suspend fun deleteItemByKey(botId: Long, kind: String, keyText: String)

    @Query("DELETE FROM factory_items WHERE botId = :botId")
    suspend fun deleteItemsForBot(botId: Long)

    // --- Contests ---
    @Query("SELECT * FROM factory_contests WHERE botId = :botId ORDER BY id DESC")
    suspend fun getContests(botId: Long): List<FactoryContestEntity>

    @Query("SELECT * FROM factory_contests WHERE id = :id LIMIT 1")
    suspend fun getContest(id: Long): FactoryContestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContest(contest: FactoryContestEntity): Long

    @Query("DELETE FROM factory_contests WHERE botId = :botId")
    suspend fun deleteContestsForBot(botId: Long)

    // --- Child Guard Groups ---
    @Query("SELECT * FROM factory_groups WHERE key = :key LIMIT 1")
    suspend fun getGroup(key: String): FactoryGroupEntity?

    @Query("SELECT * FROM factory_groups WHERE botId = :botId ORDER BY title ASC")
    suspend fun getGroups(botId: Long): List<FactoryGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: FactoryGroupEntity)

    @Query("UPDATE factory_groups SET totalBlocked = totalBlocked + 1 WHERE key = :key")
    suspend fun incrementGroupBlocked(key: String)

    @Query("DELETE FROM factory_groups WHERE botId = :botId")
    suspend fun deleteGroupsForBot(botId: Long)

    // --- Logs ---
    @Query("SELECT * FROM factory_logs ORDER BY timestampMs DESC LIMIT 250")
    fun observeAllLogs(): Flow<List<FactoryLogEntity>>

    @Query("SELECT * FROM factory_logs WHERE botId = :botId ORDER BY timestampMs DESC LIMIT 100")
    fun observeLogsForBot(botId: Long): Flow<List<FactoryLogEntity>>

    @Insert
    suspend fun insertLog(log: FactoryLogEntity)

    @Query("DELETE FROM factory_logs WHERE botId = :botId")
    suspend fun deleteLogsForBot(botId: Long)

    @Query("DELETE FROM factory_logs")
    suspend fun clearAllLogs()

    // --- Factory-wide banned users ---
    @Query("SELECT * FROM factory_banned_users WHERE userId = :userId LIMIT 1")
    suspend fun getBannedUser(userId: Long): FactoryBannedUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun banUser(entry: FactoryBannedUserEntity)

    @Query("DELETE FROM factory_banned_users WHERE userId = :userId")
    suspend fun unbanUser(userId: Long)

    @Query("SELECT * FROM factory_banned_users ORDER BY timestampMs DESC")
    fun observeBannedUsers(): Flow<List<FactoryBannedUserEntity>>
}
