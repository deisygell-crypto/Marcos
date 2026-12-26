package com.example

import android.app.Application
import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.data.GuardDatabase
import com.example.guardbot.data.GuardRepository
import com.example.guardbot.factory.BotSupervisorManager
import com.example.guardbot.factory.data.FactoryRepository
import com.example.guardbot.telegram.BotPollingManager
import com.example.guardbot.telegram.ProtectionEngine
import com.example.guardbot.telegram.TelegramApiClient

class GuardBotApplication : Application() {
    lateinit var database: GuardDatabase
        private set
    lateinit var repository: GuardRepository
        private set
    lateinit var factoryRepository: FactoryRepository
        private set
    lateinit var prefsStore: BotPrefsStore
        private set
    lateinit var apiClient: TelegramApiClient
        private set
    lateinit var protectionEngine: ProtectionEngine
        private set
    lateinit var pollingManager: BotPollingManager
        private set
    lateinit var factorySupervisor: BotSupervisorManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = GuardDatabase.getInstance(this)
        repository = GuardRepository(database.dao())
        factoryRepository = FactoryRepository(database.factoryDao())
        prefsStore = BotPrefsStore(this)
        apiClient = TelegramApiClient()
        protectionEngine = ProtectionEngine(this, apiClient, repository, prefsStore)
        pollingManager = BotPollingManager(apiClient, protectionEngine, repository, prefsStore)
        factorySupervisor = BotSupervisorManager(this, apiClient, factoryRepository, prefsStore)
    }
}
