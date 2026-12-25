package com.example.pyhost.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pyHostDataStore: DataStore<Preferences> by preferencesDataStore(name = "pyhost_prefs")

data class UserPrefs(
    val isDarkTheme: Boolean = true,
    val wakeLockEnabled: Boolean = true,
    val wifiLockEnabled: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val keepScreenOn: Boolean = false,
    val terminalFontSizeSp: Int = 12,
    val forceIpv4: Boolean = true,
    val proxyEnabled: Boolean = false,
    val proxyUrl: String = "",
    val telegramApiBaseUrl: String = ""
)

class PrefsStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val WAKE_LOCK = booleanPreferencesKey("wake_lock")
        val WIFI_LOCK = booleanPreferencesKey("wifi_lock")
        val AUTO_BOOT = booleanPreferencesKey("auto_boot")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val TERM_FONT = intPreferencesKey("terminal_font_size")
        val FORCE_IPV4 = booleanPreferencesKey("force_ipv4")
        val PROXY_ENABLED = booleanPreferencesKey("proxy_enabled")
        val PROXY_URL = stringPreferencesKey("proxy_url")
        val TG_API_BASE = stringPreferencesKey("tg_api_base_url")
    }

    val prefsFlow: Flow<UserPrefs> = context.pyHostDataStore.data.map { prefs ->
        UserPrefs(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            wakeLockEnabled = prefs[Keys.WAKE_LOCK] ?: true,
            wifiLockEnabled = prefs[Keys.WIFI_LOCK] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_BOOT] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            terminalFontSizeSp = prefs[Keys.TERM_FONT] ?: 12,
            forceIpv4 = prefs[Keys.FORCE_IPV4] ?: true,
            proxyEnabled = prefs[Keys.PROXY_ENABLED] ?: false,
            proxyUrl = prefs[Keys.PROXY_URL].orEmpty(),
            telegramApiBaseUrl = prefs[Keys.TG_API_BASE].orEmpty()
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.pyHostDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setWakeLock(enabled: Boolean) {
        context.pyHostDataStore.edit { it[Keys.WAKE_LOCK] = enabled }
    }

    suspend fun setWifiLock(enabled: Boolean) {
        context.pyHostDataStore.edit { it[Keys.WIFI_LOCK] = enabled }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.pyHostDataStore.edit { it[Keys.AUTO_BOOT] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.pyHostDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setTerminalFontSize(sizeSp: Int) {
        context.pyHostDataStore.edit { it[Keys.TERM_FONT] = sizeSp.coerceIn(10, 18) }
    }

    suspend fun setForceIpv4(enabled: Boolean) {
        context.pyHostDataStore.edit { it[Keys.FORCE_IPV4] = enabled }
    }

    suspend fun setNetworkBypass(
        proxyEnabled: Boolean,
        proxyUrl: String,
        telegramApiBaseUrl: String,
        forceIpv4: Boolean
    ) {
        context.pyHostDataStore.edit {
            it[Keys.PROXY_ENABLED] = proxyEnabled
            it[Keys.PROXY_URL] = proxyUrl.trim()
            it[Keys.TG_API_BASE] = telegramApiBaseUrl.trim().trimEnd('/')
            it[Keys.FORCE_IPV4] = forceIpv4
        }
    }
}
