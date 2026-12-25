package com.example.guardbot.data

import kotlinx.coroutines.flow.Flow

class GuardRepository(private val dao: GuardDao) {
    val allGroups: Flow<List<GroupConfigEntity>> = dao.observeAllGroups()
    val recentLogs: Flow<List<ModerationLogEntity>> = dao.observeRecentLogs()
    val globalDevs: Flow<List<GlobalDevEntity>> = dao.observeGlobalDevs()

    fun observeGroup(chatId: Long): Flow<GroupConfigEntity?> = dao.observeGroup(chatId)
    fun observeBannedWords(chatId: Long): Flow<List<BannedWordEntity>> = dao.observeBannedWords(chatId)
    fun observeCustomReplies(chatId: Long): Flow<List<CustomReplyEntity>> = dao.observeCustomReplies(chatId)
    fun observeRoles(chatId: Long): Flow<List<GroupMemberRoleEntity>> = dao.observeRoles(chatId)
    fun observeWarnings(chatId: Long): Flow<List<UserWarningEntity>> = dao.observeWarnings(chatId)
    fun observeLogsForGroup(chatId: Long): Flow<List<ModerationLogEntity>> = dao.observeLogsForGroup(chatId)

    suspend fun getOrCreateGroup(
        chatId: Long,
        title: String,
        username: String = "",
        chatType: String = "supergroup"
    ): GroupConfigEntity {
        val existing = dao.getGroup(chatId)
        if (existing != null) {
            if (existing.title != title || existing.username != username || existing.chatType != chatType) {
                val updated = existing.copy(
                    title = title.ifBlank { existing.title },
                    username = username,
                    chatType = chatType,
                    lastActivityAt = System.currentTimeMillis()
                )
                dao.updateGroup(updated)
                return updated
            }
            return existing
        }
        val fresh = GroupConfigEntity(
            chatId = chatId,
            title = title.ifBlank { "مجموعة $chatId" },
            username = username,
            chatType = chatType,
            isActivated = true
        )
        dao.upsertGroup(fresh)
        // Seed isolated default welcome reply only for this group if desired
        return fresh
    }

    suspend fun getGroup(chatId: Long): GroupConfigEntity? = dao.getGroup(chatId)
    suspend fun getAllGroupsOnce(): List<GroupConfigEntity> = dao.getAllGroupsOnce()
    suspend fun saveGroup(group: GroupConfigEntity) = dao.upsertGroup(group)

    suspend fun deleteGroupComplete(chatId: Long) {
        dao.clearBannedWords(chatId)
        dao.clearCustomReplies(chatId)
        dao.clearRolesForGroup(chatId)
        dao.clearWarningsForGroup(chatId)
        dao.clearLogsForGroup(chatId)
        dao.deleteGroup(chatId)
    }

    suspend fun incrementBlocked(chatId: Long) = dao.incrementBlocked(chatId)
    suspend fun incrementMessages(chatId: Long) = dao.incrementMessages(chatId)
    suspend fun incrementJoins(chatId: Long) = dao.incrementJoins(chatId)

    // Banned words
    suspend fun getBannedWords(chatId: Long) = dao.getBannedWords(chatId)
    suspend fun addBannedWord(chatId: Long, word: String, action: String = "delete") {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return
        dao.insertBannedWord(BannedWordEntity(chatId = chatId, word = clean, action = action))
    }
    suspend fun removeBannedWordById(id: Long) = dao.deleteBannedWordById(id)
    suspend fun removeBannedWord(chatId: Long, word: String) = dao.deleteBannedWord(chatId, word.trim().lowercase())

    // Custom replies
    suspend fun getCustomReplies(chatId: Long) = dao.getCustomReplies(chatId)
    suspend fun addCustomReply(chatId: Long, trigger: String, response: String, matchExact: Boolean = true) {
        val cleanTrigger = trigger.trim().lowercase()
        val cleanResponse = response.trim()
        if (cleanTrigger.isEmpty() || cleanResponse.isEmpty()) return
        dao.insertCustomReply(
            CustomReplyEntity(
                chatId = chatId,
                trigger = cleanTrigger,
                response = cleanResponse,
                matchExact = matchExact
            )
        )
    }
    suspend fun removeCustomReplyById(id: Long) = dao.deleteCustomReplyById(id)
    suspend fun removeCustomReply(chatId: Long, trigger: String) = dao.deleteCustomReply(chatId, trigger.trim().lowercase())

    // Roles
    suspend fun getRole(chatId: Long, userId: Long): BotRole {
        val row = dao.getRole("$chatId:$userId") ?: return BotRole.MEMBER
        if (row.expiresAt > 0 && row.expiresAt < System.currentTimeMillis()) {
            dao.deleteRole(row.key)
            return BotRole.MEMBER
        }
        return row.parsedRole
    }

    suspend fun setRole(
        chatId: Long,
        userId: Long,
        userName: String,
        username: String,
        role: BotRole,
        expiresAt: Long = 0L
    ) {
        val key = "$chatId:$userId"
        if (role == BotRole.MEMBER) {
            dao.deleteRole(key)
        } else {
            dao.upsertRole(
                GroupMemberRoleEntity(
                    key = key,
                    chatId = chatId,
                    userId = userId,
                    displayName = userName,
                    username = username,
                    role = role.name,
                    expiresAt = expiresAt,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun getMembersByRole(chatId: Long, role: BotRole) = dao.getMembersByRole(chatId, role.name)

    // Warnings
    suspend fun addWarning(chatId: Long, userId: Long, userName: String, reason: String): Int {
        val key = "$chatId:$userId"
        val current = dao.getWarning(key)
        val nextCount = (current?.count ?: 0) + 1
        dao.upsertWarning(
            UserWarningEntity(
                key = key,
                chatId = chatId,
                userId = userId,
                userName = userName.ifBlank { current?.userName.orEmpty() },
                count = nextCount,
                lastReason = reason,
                updatedAt = System.currentTimeMillis()
            )
        )
        return nextCount
    }

    suspend fun clearWarnings(chatId: Long, userId: Long) {
        dao.deleteWarning("$chatId:$userId")
    }

    // Logs
    suspend fun log(
        chatId: Long,
        chatTitle: String,
        actionType: String,
        details: String,
        userId: Long = 0L,
        userName: String = ""
    ) {
        dao.insertLog(
            ModerationLogEntity(
                chatId = chatId,
                chatTitle = chatTitle,
                userId = userId,
                userName = userName,
                actionType = actionType,
                details = details,
                timestamp = System.currentTimeMillis()
            )
        )
        dao.trimOldLogs()
    }

    suspend fun clearAllLogs() = dao.clearAllLogs()
    suspend fun clearLogsForGroup(chatId: Long) = dao.clearLogsForGroup(chatId)

    // Global devs
    suspend fun getGlobalDevsOnce() = dao.getGlobalDevsOnce()
    suspend fun addGlobalDev(userId: Long, name: String) = dao.upsertGlobalDev(GlobalDevEntity(userId, name))
    suspend fun removeGlobalDev(userId: Long) = dao.deleteGlobalDev(userId)
}
