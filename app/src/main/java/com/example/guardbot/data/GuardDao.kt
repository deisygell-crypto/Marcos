package com.example.guardbot.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GuardDao {
    // --- Groups (Isolated by chatId) ---
    @Query("SELECT * FROM group_configs ORDER BY lastActivityAt DESC")
    fun observeAllGroups(): Flow<List<GroupConfigEntity>>

    @Query("SELECT * FROM group_configs WHERE chatId = :chatId LIMIT 1")
    fun observeGroup(chatId: Long): Flow<GroupConfigEntity?>

    @Query("SELECT * FROM group_configs WHERE chatId = :chatId LIMIT 1")
    suspend fun getGroup(chatId: Long): GroupConfigEntity?

    @Query("SELECT * FROM group_configs")
    suspend fun getAllGroupsOnce(): List<GroupConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: GroupConfigEntity)

    @Update
    suspend fun updateGroup(group: GroupConfigEntity)

    @Query("DELETE FROM group_configs WHERE chatId = :chatId")
    suspend fun deleteGroup(chatId: Long)

    @Query("UPDATE group_configs SET totalBlockedActions = totalBlockedActions + 1, lastActivityAt = :now WHERE chatId = :chatId")
    suspend fun incrementBlocked(chatId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE group_configs SET totalMessagesProcessed = totalMessagesProcessed + 1, lastActivityAt = :now WHERE chatId = :chatId")
    suspend fun incrementMessages(chatId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE group_configs SET totalJoinsHandled = totalJoinsHandled + 1, lastActivityAt = :now WHERE chatId = :chatId")
    suspend fun incrementJoins(chatId: Long, now: Long = System.currentTimeMillis())

    // --- Banned Words (Per Group) ---
    @Query("SELECT * FROM banned_words WHERE chatId = :chatId ORDER BY createdAt DESC")
    fun observeBannedWords(chatId: Long): Flow<List<BannedWordEntity>>

    @Query("SELECT * FROM banned_words WHERE chatId = :chatId")
    suspend fun getBannedWords(chatId: Long): List<BannedWordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBannedWord(entity: BannedWordEntity)

    @Query("DELETE FROM banned_words WHERE id = :id")
    suspend fun deleteBannedWordById(id: Long)

    @Query("DELETE FROM banned_words WHERE chatId = :chatId AND word = :word")
    suspend fun deleteBannedWord(chatId: Long, word: String)

    @Query("DELETE FROM banned_words WHERE chatId = :chatId")
    suspend fun clearBannedWords(chatId: Long)

    // --- Custom Replies (Per Group) ---
    @Query("SELECT * FROM custom_replies WHERE chatId = :chatId ORDER BY createdAt DESC")
    fun observeCustomReplies(chatId: Long): Flow<List<CustomReplyEntity>>

    @Query("SELECT * FROM custom_replies WHERE chatId = :chatId")
    suspend fun getCustomReplies(chatId: Long): List<CustomReplyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomReply(entity: CustomReplyEntity)

    @Query("DELETE FROM custom_replies WHERE id = :id")
    suspend fun deleteCustomReplyById(id: Long)

    @Query("DELETE FROM custom_replies WHERE chatId = :chatId AND trigger = :trigger")
    suspend fun deleteCustomReply(chatId: Long, trigger: String)

    @Query("DELETE FROM custom_replies WHERE chatId = :chatId")
    suspend fun clearCustomReplies(chatId: Long)

    // --- Member Roles (Per Group) ---
    @Query("SELECT * FROM member_roles WHERE chatId = :chatId ORDER BY updatedAt DESC")
    fun observeRoles(chatId: Long): Flow<List<GroupMemberRoleEntity>>

    @Query("SELECT * FROM member_roles WHERE key = :key LIMIT 1")
    suspend fun getRole(key: String): GroupMemberRoleEntity?

    @Query("SELECT * FROM member_roles WHERE chatId = :chatId AND role = :role")
    suspend fun getMembersByRole(chatId: Long, role: String): List<GroupMemberRoleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRole(entity: GroupMemberRoleEntity)

    @Query("DELETE FROM member_roles WHERE key = :key")
    suspend fun deleteRole(key: String)

    @Query("DELETE FROM member_roles WHERE chatId = :chatId")
    suspend fun clearRolesForGroup(chatId: Long)

    // --- Warnings (Per Group) ---
    @Query("SELECT * FROM user_warnings WHERE chatId = :chatId AND count > 0 ORDER BY updatedAt DESC")
    fun observeWarnings(chatId: Long): Flow<List<UserWarningEntity>>

    @Query("SELECT * FROM user_warnings WHERE key = :key LIMIT 1")
    suspend fun getWarning(key: String): UserWarningEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWarning(entity: UserWarningEntity)

    @Query("DELETE FROM user_warnings WHERE key = :key")
    suspend fun deleteWarning(key: String)

    @Query("DELETE FROM user_warnings WHERE chatId = :chatId")
    suspend fun clearWarningsForGroup(chatId: Long)

    // --- Moderation Logs ---
    @Query("SELECT * FROM mod_logs ORDER BY timestamp DESC LIMIT 250")
    fun observeRecentLogs(): Flow<List<ModerationLogEntity>>

    @Query("SELECT * FROM mod_logs WHERE chatId = :chatId ORDER BY timestamp DESC LIMIT 150")
    fun observeLogsForGroup(chatId: Long): Flow<List<ModerationLogEntity>>

    @Insert
    suspend fun insertLog(log: ModerationLogEntity)

    @Query("DELETE FROM mod_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM mod_logs WHERE chatId = :chatId")
    suspend fun clearLogsForGroup(chatId: Long)

    @Query("DELETE FROM mod_logs WHERE id NOT IN (SELECT id FROM mod_logs ORDER BY timestamp DESC LIMIT 500)")
    suspend fun trimOldLogs()

    // --- Global Devs ---
    @Query("SELECT * FROM global_devs ORDER BY addedAt DESC")
    fun observeGlobalDevs(): Flow<List<GlobalDevEntity>>

    @Query("SELECT * FROM global_devs")
    suspend fun getGlobalDevsOnce(): List<GlobalDevEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGlobalDev(dev: GlobalDevEntity)

    @Query("DELETE FROM global_devs WHERE userId = :userId")
    suspend fun deleteGlobalDev(userId: Long)
}
