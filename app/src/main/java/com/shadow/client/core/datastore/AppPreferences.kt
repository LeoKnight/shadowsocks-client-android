package com.shadow.client.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.shadow.client.core.model.RoutingMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shadow_prefs")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    // Selected server ID
    private val selectedServerIdKey = longPreferencesKey("selected_server_id")
    val selectedServerId: Flow<Long> = dataStore.data.map { it[selectedServerIdKey] ?: -1L }
    suspend fun setSelectedServerId(id: Long) {
        dataStore.edit { it[selectedServerIdKey] = id }
    }

    // Routing mode
    private val routingModeKey = stringPreferencesKey("routing_mode")
    val routingMode: Flow<RoutingMode> = dataStore.data.map {
        try { RoutingMode.valueOf(it[routingModeKey] ?: RoutingMode.BYPASS_CHINA.name) }
        catch (_: Exception) { RoutingMode.BYPASS_CHINA }
    }
    suspend fun setRoutingMode(mode: RoutingMode) {
        dataStore.edit { it[routingModeKey] = mode.name }
    }

    // Auto connect on boot
    private val autoConnectKey = booleanPreferencesKey("auto_connect")
    val autoConnect: Flow<Boolean> = dataStore.data.map { it[autoConnectKey] ?: false }
    suspend fun setAutoConnect(enabled: Boolean) {
        dataStore.edit { it[autoConnectKey] = enabled }
    }

    // Theme mode: system, light, dark
    private val themeModeKey = stringPreferencesKey("theme_mode")
    val themeMode: Flow<String> = dataStore.data.map { it[themeModeKey] ?: "system" }
    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[themeModeKey] = mode }
    }

    // Dynamic color
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    val dynamicColor: Flow<Boolean> = dataStore.data.map { it[dynamicColorKey] ?: true }
    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[dynamicColorKey] = enabled }
    }

    // DNS server
    private val dnsServerKey = stringPreferencesKey("dns_server")
    val dnsServer: Flow<String> = dataStore.data.map { it[dnsServerKey] ?: "tls://8.8.8.8" }
    suspend fun setDnsServer(dns: String) {
        dataStore.edit { it[dnsServerKey] = dns }
    }

    // Bypass LAN
    private val bypassLanKey = booleanPreferencesKey("bypass_lan")
    val bypassLan: Flow<Boolean> = dataStore.data.map { it[bypassLanKey] ?: true }
    suspend fun setBypassLan(enabled: Boolean) {
        dataStore.edit { it[bypassLanKey] = enabled }
    }

    // IPv6
    private val ipv6EnabledKey = booleanPreferencesKey("ipv6_enabled")
    val ipv6Enabled: Flow<Boolean> = dataStore.data.map { it[ipv6EnabledKey] ?: false }
    suspend fun setIpv6Enabled(enabled: Boolean) {
        dataStore.edit { it[ipv6EnabledKey] = enabled }
    }

    // Total traffic stats
    private val totalUploadKey = longPreferencesKey("total_upload")
    private val totalDownloadKey = longPreferencesKey("total_download")
    val totalUpload: Flow<Long> = dataStore.data.map { it[totalUploadKey] ?: 0L }
    val totalDownload: Flow<Long> = dataStore.data.map { it[totalDownloadKey] ?: 0L }
    suspend fun addTraffic(upload: Long, download: Long) {
        dataStore.edit {
            it[totalUploadKey] = (it[totalUploadKey] ?: 0L) + upload
            it[totalDownloadKey] = (it[totalDownloadKey] ?: 0L) + download
        }
    }
}
