package com.example.guardbot.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.guardDataStore by preferencesDataStore(name = "guard_bot_prefs")

data class BotPreferences(
    val botToken: String = "",
    val ownerId: Long = 0L,
    val botId: Long = 0L,
    val botUsername: String = "",
    val botFirstName: String = "",
    val isConfigured: Boolean = false,
    val isRunning: Boolean = false,
    val lastUpdateOffset: Long = 0L,
    val isDarkTheme: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val welcomeDefaultChannelUrl: String = "",
    val globalForceSubEnabled: Boolean = false,
    val globalForceSubChannel: String = "",
    val globalForceSubUrl: String = "",
    val userStoppedExplicitly: Boolean = false,
    // Master Bot Factory settings
    val factoryEnabled: Boolean = true,
    val factoryMasterToken: String = "",
    val factoryMasterBotId: Long = 0L,
    val factoryMasterUsername: String = "",
    val factoryMasterFirstName: String = "",
    val factoryMasterOffset: Long = 0L,
    val factoryPublicMode: Boolean = true,
    val factoryMaxBotsPerUser: Int = 3,
    val factoryForceSubEnabled: Boolean = false,
    val factoryForceSubChannel: String = "",
    val factoryForceSubUrl: String = "",
    val factoryWelcomeText: String = "أهلاً بك في مصنع البوتات الشامل! اختر من الأزرار لصنع وإدارة بوتاتك الحقيقية."
)

class BotPrefsStore(private val context: Context) {
    private object Keys {
        val BOT_TOKEN = stringPreferencesKey("bot_token")
        val OWNER_ID = longPreferencesKey("owner_id")
        val BOT_ID = longPreferencesKey("bot_id")
        val BOT_USERNAME = stringPreferencesKey("bot_username")
        val BOT_FIRST_NAME = stringPreferencesKey("bot_first_name")
        val IS_CONFIGURED = booleanPreferencesKey("is_configured")
        val IS_RUNNING = booleanPreferencesKey("is_running")
        val LAST_OFFSET = longPreferencesKey("last_update_offset")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val CHANNEL_URL = stringPreferencesKey("welcome_channel_url")
        val GLOBAL_FS_ENABLED = booleanPreferencesKey("global_force_sub_enabled")
        val GLOBAL_FS_CHANNEL = stringPreferencesKey("global_force_sub_channel")
        val GLOBAL_FS_URL = stringPreferencesKey("global_force_sub_url")
        val USER_STOPPED = booleanPreferencesKey("user_stopped_explicitly")
        val FACTORY_ENABLED = booleanPreferencesKey("factory_enabled")
        val FACTORY_TOKEN = stringPreferencesKey("factory_master_token")
        val FACTORY_BOT_ID = longPreferencesKey("factory_master_bot_id")
        val FACTORY_USERNAME = stringPreferencesKey("factory_master_username")
        val FACTORY_FIRST_NAME = stringPreferencesKey("factory_master_first_name")
        val FACTORY_OFFSET = longPreferencesKey("factory_master_offset")
        val FACTORY_PUBLIC = booleanPreferencesKey("factory_public_mode")
        val FACTORY_MAX_PER_USER = longPreferencesKey("factory_max_per_user")
        val FACTORY_FS_ENABLED = booleanPreferencesKey("factory_fs_enabled")
        val FACTORY_FS_CHANNEL = stringPreferencesKey("factory_fs_channel")
        val FACTORY_FS_URL = stringPreferencesKey("factory_fs_url")
        val FACTORY_WELCOME = stringPreferencesKey("factory_welcome_text")
    }

    val prefsFlow: Flow<BotPreferences> = context.guardDataStore.data.map { p ->
        BotPreferences(
            botToken = p[Keys.BOT_TOKEN].orEmpty(),
            ownerId = p[Keys.OWNER_ID] ?: 0L,
            botId = p[Keys.BOT_ID] ?: 0L,
            botUsername = p[Keys.BOT_USERNAME].orEmpty(),
            botFirstName = p[Keys.BOT_FIRST_NAME].orEmpty(),
            isConfigured = p[Keys.IS_CONFIGURED] ?: false,
            isRunning = p[Keys.IS_RUNNING] ?: false,
            lastUpdateOffset = p[Keys.LAST_OFFSET] ?: 0L,
            isDarkTheme = p[Keys.IS_DARK_THEME] ?: true,
            autoStartOnBoot = p[Keys.AUTO_START_BOOT] ?: true,
            welcomeDefaultChannelUrl = p[Keys.CHANNEL_URL].orEmpty(),
            globalForceSubEnabled = p[Keys.GLOBAL_FS_ENABLED] ?: false,
            globalForceSubChannel = p[Keys.GLOBAL_FS_CHANNEL].orEmpty(),
            globalForceSubUrl = p[Keys.GLOBAL_FS_URL].orEmpty(),
            userStoppedExplicitly = p[Keys.USER_STOPPED] ?: false,
            factoryEnabled = p[Keys.FACTORY_ENABLED] ?: true,
            factoryMasterToken = p[Keys.FACTORY_TOKEN].orEmpty(),
            factoryMasterBotId = p[Keys.FACTORY_BOT_ID] ?: 0L,
            factoryMasterUsername = p[Keys.FACTORY_USERNAME].orEmpty(),
            factoryMasterFirstName = p[Keys.FACTORY_FIRST_NAME].orEmpty(),
            factoryMasterOffset = p[Keys.FACTORY_OFFSET] ?: 0L,
            factoryPublicMode = p[Keys.FACTORY_PUBLIC] ?: true,
            factoryMaxBotsPerUser = (p[Keys.FACTORY_MAX_PER_USER] ?: 3L).toInt(),
            factoryForceSubEnabled = p[Keys.FACTORY_FS_ENABLED] ?: false,
            factoryForceSubChannel = p[Keys.FACTORY_FS_CHANNEL].orEmpty(),
            factoryForceSubUrl = p[Keys.FACTORY_FS_URL].orEmpty(),
            factoryWelcomeText = p[Keys.FACTORY_WELCOME]
                ?: "أهلاً بك في مصنع البوتات الشامل! اختر من الأزرار لصنع وإدارة بوتاتك الحقيقية."
        )
    }

    suspend fun getSnapshot(): BotPreferences = prefsFlow.first()

    suspend fun saveBotSetup(
        token: String,
        ownerId: Long,
        botId: Long,
        botUsername: String,
        botFirstName: String
    ) {
        context.guardDataStore.edit { p ->
            p[Keys.BOT_TOKEN] = token.trim()
            p[Keys.OWNER_ID] = ownerId
            p[Keys.BOT_ID] = botId
            p[Keys.BOT_USERNAME] = botUsername
            p[Keys.BOT_FIRST_NAME] = botFirstName
            p[Keys.IS_CONFIGURED] = true
            p[Keys.USER_STOPPED] = false
        }
    }

    suspend fun setRunning(running: Boolean) {
        context.guardDataStore.edit { it[Keys.IS_RUNNING] = running }
    }

    suspend fun setUserStoppedExplicitly(stopped: Boolean) {
        context.guardDataStore.edit { it[Keys.USER_STOPPED] = stopped }
    }

    suspend fun setOffset(offset: Long) {
        context.guardDataStore.edit { it[Keys.LAST_OFFSET] = offset }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.guardDataStore.edit { it[Keys.IS_DARK_THEME] = dark }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.guardDataStore.edit { it[Keys.AUTO_START_BOOT] = enabled }
    }

    suspend fun setDefaultChannelUrl(url: String) {
        context.guardDataStore.edit { it[Keys.CHANNEL_URL] = url.trim() }
    }

    suspend fun saveGlobalForceSub(enabled: Boolean, channel: String, inviteUrl: String) {
        context.guardDataStore.edit { p ->
            p[Keys.GLOBAL_FS_ENABLED] = enabled
            p[Keys.GLOBAL_FS_CHANNEL] = channel.trim()
            p[Keys.GLOBAL_FS_URL] = inviteUrl.trim()
        }
    }

    suspend fun saveFactoryMaster(token: String, botId: Long, username: String, firstName: String) {
        context.guardDataStore.edit { p ->
            p[Keys.FACTORY_TOKEN] = token.trim()
            p[Keys.FACTORY_BOT_ID] = botId
            p[Keys.FACTORY_USERNAME] = username
            p[Keys.FACTORY_FIRST_NAME] = firstName
            p[Keys.FACTORY_ENABLED] = true
            p[Keys.USER_STOPPED] = false
        }
    }

    suspend fun clearFactoryMaster() {
        context.guardDataStore.edit { p ->
            p[Keys.FACTORY_TOKEN] = ""
            p[Keys.FACTORY_BOT_ID] = 0L
            p[Keys.FACTORY_USERNAME] = ""
            p[Keys.FACTORY_FIRST_NAME] = ""
            p[Keys.FACTORY_OFFSET] = 0L
        }
    }

    suspend fun setFactoryOffset(offset: Long) {
        context.guardDataStore.edit { it[Keys.FACTORY_OFFSET] = offset }
    }

    suspend fun setFactoryEnabled(enabled: Boolean) {
        context.guardDataStore.edit { it[Keys.FACTORY_ENABLED] = enabled }
    }

    suspend fun setFactoryPublicMode(publicMode: Boolean) {
        context.guardDataStore.edit { it[Keys.FACTORY_PUBLIC] = publicMode }
    }

    suspend fun setFactoryMaxBotsPerUser(max: Int) {
        context.guardDataStore.edit { it[Keys.FACTORY_MAX_PER_USER] = max.coerceIn(1, 50).toLong() }
    }

    suspend fun saveFactoryForceSub(enabled: Boolean, channel: String, url: String) {
        context.guardDataStore.edit { p ->
            p[Keys.FACTORY_FS_ENABLED] = enabled
            p[Keys.FACTORY_FS_CHANNEL] = channel.trim()
            p[Keys.FACTORY_FS_URL] = url.trim()
        }
    }

    suspend fun clearBotCredentials() {
        context.guardDataStore.edit { p ->
            p[Keys.BOT_TOKEN] = ""
            p[Keys.BOT_ID] = 0L
            p[Keys.BOT_USERNAME] = ""
            p[Keys.BOT_FIRST_NAME] = ""
            p[Keys.IS_CONFIGURED] = false
            p[Keys.IS_RUNNING] = false
            p[Keys.USER_STOPPED] = true
            p[Keys.LAST_OFFSET] = 0L
        }
    }
}
