package com.example.guardbot.factory.data

import kotlinx.coroutines.flow.Flow

class FactoryRepository(private val dao: FactoryDao) {
    val allBots: Flow<List<FactoryBotEntity>> = dao.observeAllBots()
    val allLogs: Flow<List<FactoryLogEntity>> = dao.observeAllLogs()
    val bannedUsers: Flow<List<FactoryBannedUserEntity>> = dao.observeBannedUsers()

    fun observeBot(botId: Long): Flow<FactoryBotEntity?> = dao.observeBot(botId)
    fun observeLogsForBot(botId: Long): Flow<List<FactoryLogEntity>> = dao.observeLogsForBot(botId)
    fun observeItems(botId: Long, kind: String): Flow<List<FactoryItemEntity>> = dao.observeItems(botId, kind)

    suspend fun getAllBotsOnce(): List<FactoryBotEntity> = dao.getAllBotsOnce()
    suspend fun getBot(botId: Long): FactoryBotEntity? = dao.getBot(botId)
    suspend fun getBotsByOwner(ownerId: Long): List<FactoryBotEntity> = dao.getBotsByOwner(ownerId)
    suspend fun saveBot(bot: FactoryBotEntity) = dao.upsertBot(bot)
    suspend fun setBotEnabled(botId: Long, enabled: Boolean) = dao.setBotEnabled(botId, enabled)
    suspend fun setBotOffset(botId: Long, offset: Long) = dao.setBotOffset(botId, offset)
    suspend fun setBotError(botId: Long, error: String?) = dao.setBotError(botId, error)
    suspend fun incrementBotMessages(botId: Long) = dao.incrementBotMessages(botId)
    suspend fun incrementBotActions(botId: Long) = dao.incrementBotActions(botId)

    suspend fun deleteBotCompletely(botId: Long) {
        dao.deleteSubscribersForBot(botId)
        dao.deleteItemsForBot(botId)
        dao.deleteContestsForBot(botId)
        dao.deleteGroupsForBot(botId)
        dao.deleteLogsForBot(botId)
        dao.deleteBot(botId)
    }

    suspend fun recordSubscriber(
        botId: Long,
        userId: Long,
        firstName: String,
        username: String,
        referredBy: Long = 0L
    ): Pair<FactorySubscriberEntity, Boolean> {
        val key = "$botId:$userId"
        val existing = dao.getSubscriber(key)
        if (existing != null) {
            val updated = existing.copy(firstName = firstName, username = username)
            dao.upsertSubscriber(updated)
            return updated to false
        }
        val fresh = FactorySubscriberEntity(
            key = key,
            botId = botId,
            userId = userId,
            firstName = firstName,
            username = username,
            referredByUserId = if (referredBy != userId) referredBy else 0L
        )
        dao.upsertSubscriber(fresh)
        dao.refreshBotUserCount(botId)
        if (referredBy != 0L && referredBy != userId) {
            dao.addSubscriberPoints(botId, referredBy, 1)
        }
        return fresh to true
    }

    suspend fun getSubscriber(botId: Long, userId: Long): FactorySubscriberEntity? =
        dao.getSubscriber("$botId:$userId")

    suspend fun getSubscribers(botId: Long): List<FactorySubscriberEntity> = dao.getSubscribers(botId)
    suspend fun getTopSubscribers(botId: Long): List<FactorySubscriberEntity> = dao.getTopSubscribers(botId)
    suspend fun countSubscribers(botId: Long): Int = dao.countSubscribers(botId)
    suspend fun setSubscriberBlocked(botId: Long, userId: Long, blocked: Boolean) =
        dao.setSubscriberBlocked(botId, userId, blocked)

    suspend fun addSubscriberPoints(botId: Long, userId: Long, delta: Int) =
        dao.addSubscriberPoints(botId, userId, delta)

    suspend fun getItems(botId: Long, kind: String): List<FactoryItemEntity> = dao.getItems(botId, kind)
    suspend fun getItemById(id: Long): FactoryItemEntity? = dao.getItemById(id)
    suspend fun findItemByKey(botId: Long, kind: String, keyText: String): FactoryItemEntity? =
        dao.findItemByKey(botId, kind, keyText)

    suspend fun addItem(item: FactoryItemEntity): Long = dao.insertItem(item)
    suspend fun incrementItemCounter(id: Long) = dao.incrementItemCounter(id)
    suspend fun deleteItemById(id: Long) = dao.deleteItemById(id)
    suspend fun deleteItemByKey(botId: Long, kind: String, keyText: String) =
        dao.deleteItemByKey(botId, kind, keyText)

    suspend fun getContests(botId: Long): List<FactoryContestEntity> = dao.getContests(botId)
    suspend fun getContest(id: Long): FactoryContestEntity? = dao.getContest(id)
    suspend fun saveContest(contest: FactoryContestEntity): Long = dao.upsertContest(contest)

    suspend fun getOrCreateGroup(botId: Long, chatId: Long, title: String): FactoryGroupEntity {
        val key = "$botId:$chatId"
        val existing = dao.getGroup(key)
        if (existing != null) {
            if (existing.title != title && title.isNotBlank()) {
                val updated = existing.copy(title = title)
                dao.upsertGroup(updated)
                return updated
            }
            return existing
        }
        val fresh = FactoryGroupEntity(key = key, botId = botId, chatId = chatId, title = title)
        dao.upsertGroup(fresh)
        return fresh
    }

    suspend fun getGroups(botId: Long): List<FactoryGroupEntity> = dao.getGroups(botId)
    suspend fun saveGroup(group: FactoryGroupEntity) = dao.upsertGroup(group)
    suspend fun incrementGroupBlocked(botId: Long, chatId: Long) = dao.incrementGroupBlocked("$botId:$chatId")

    suspend fun isUserBanned(userId: Long): Boolean = dao.getBannedUser(userId) != null
    suspend fun banUser(userId: Long, reason: String) = dao.banUser(FactoryBannedUserEntity(userId, reason))
    suspend fun unbanUser(userId: Long) = dao.unbanUser(userId)

    suspend fun log(botId: Long, botName: String, level: String, message: String) {
        dao.insertLog(FactoryLogEntity(botId = botId, botName = botName, level = level, message = message))
    }

    suspend fun clearAllLogs() = dao.clearAllLogs()
}
