package com.example.netpulse.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.netPulseDataStore by preferencesDataStore(name = "netpulse_prefs")

data class NetPulsePrefs(
    val proxyPort: Int = 8888,
    val sslDecryptionEnabled: Boolean = true,
    val blockQuicUdp443: Boolean = true,
    val captureDnsQueries: Boolean = true,
    val captureTlsSni: Boolean = true,
    val breakpointsMasterEnabled: Boolean = true,
    val rewriteMasterEnabled: Boolean = true,
    val filterAllApps: Boolean = true,
    val selectedAppPackages: Set<String> = emptySet(),
    val sslBypassHosts: String = "", // comma-separated hosts
    val darkTheme: Boolean = true,
    val captureLanClients: Boolean = true
) {
    fun bypassHostList(): List<String> =
        sslBypassHosts.split(",", "\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }
}

class NetPulsePrefsStore(private val context: Context) {
    private object Keys {
        val PROXY_PORT = intPreferencesKey("proxy_port")
        val SSL_DECRYPT = booleanPreferencesKey("ssl_decrypt")
        val BLOCK_QUIC = booleanPreferencesKey("block_quic_udp443")
        val CAPTURE_DNS = booleanPreferencesKey("capture_dns")
        val CAPTURE_SNI = booleanPreferencesKey("capture_tls_sni")
        val BP_MASTER = booleanPreferencesKey("breakpoints_master")
        val RW_MASTER = booleanPreferencesKey("rewrite_master")
        val FILTER_ALL_APPS = booleanPreferencesKey("filter_all_apps")
        val SELECTED_APPS = stringSetPreferencesKey("selected_app_packages")
        val SSL_BYPASS = stringPreferencesKey("ssl_bypass_hosts")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val CAPTURE_LAN = booleanPreferencesKey("capture_lan")
    }

    val prefsFlow: Flow<NetPulsePrefs> = context.netPulseDataStore.data.map { p ->
        NetPulsePrefs(
            proxyPort = (p[Keys.PROXY_PORT] ?: 8888).coerceIn(1024, 65535),
            sslDecryptionEnabled = p[Keys.SSL_DECRYPT] ?: true,
            blockQuicUdp443 = p[Keys.BLOCK_QUIC] ?: true,
            captureDnsQueries = p[Keys.CAPTURE_DNS] ?: true,
            captureTlsSni = p[Keys.CAPTURE_SNI] ?: true,
            breakpointsMasterEnabled = p[Keys.BP_MASTER] ?: true,
            rewriteMasterEnabled = p[Keys.RW_MASTER] ?: true,
            filterAllApps = p[Keys.FILTER_ALL_APPS] ?: true,
            selectedAppPackages = p[Keys.SELECTED_APPS] ?: emptySet(),
            sslBypassHosts = p[Keys.SSL_BYPASS].orEmpty(),
            darkTheme = p[Keys.DARK_THEME] ?: true,
            captureLanClients = p[Keys.CAPTURE_LAN] ?: true
        )
    }

    suspend fun getSnapshot(): NetPulsePrefs = prefsFlow.first()

    suspend fun setProxyPort(port: Int) {
        context.netPulseDataStore.edit { it[Keys.PROXY_PORT] = port.coerceIn(1024, 65535) }
    }

    suspend fun setSslDecryption(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.SSL_DECRYPT] = enabled }
    }

    suspend fun setBlockQuic(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.BLOCK_QUIC] = enabled }
    }

    suspend fun setCaptureDns(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.CAPTURE_DNS] = enabled }
    }

    suspend fun setCaptureSni(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.CAPTURE_SNI] = enabled }
    }

    suspend fun setBreakpointsMaster(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.BP_MASTER] = enabled }
    }

    suspend fun setRewriteMaster(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.RW_MASTER] = enabled }
    }

    suspend fun setAppFilter(allApps: Boolean, packages: Set<String>) {
        context.netPulseDataStore.edit {
            it[Keys.FILTER_ALL_APPS] = allApps
            it[Keys.SELECTED_APPS] = packages
        }
    }

    suspend fun setSslBypassHosts(raw: String) {
        context.netPulseDataStore.edit { it[Keys.SSL_BYPASS] = raw }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.netPulseDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setCaptureLan(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.CAPTURE_LAN] = enabled }
    }
}
