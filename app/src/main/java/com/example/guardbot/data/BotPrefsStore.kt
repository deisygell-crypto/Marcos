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
    val userStoppedExplicitly: Boolean = false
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
            userStoppedExplicitly = p[Keys.USER_STOPPED] ?: false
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
