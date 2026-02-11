package com.shadow.client.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shadow.client.core.database.dao.ServerDao
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.datastore.AppPreferences
import com.shadow.client.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: String = "system",
    val dynamicColor: Boolean = true,
    val autoConnect: Boolean = false,
    val dnsServer: String = "tls://8.8.8.8",
    val bypassLan: Boolean = true,
    val ipv6Enabled: Boolean = false,
    val totalUpload: Long = 0,
    val totalDownload: Long = 0,
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val serverRepository: ServerRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val gson = Gson()

    init {
        viewModelScope.launch {
            appPreferences.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            appPreferences.dynamicColor.collect { enabled ->
                _uiState.update { it.copy(dynamicColor = enabled) }
            }
        }
        viewModelScope.launch {
            appPreferences.autoConnect.collect { enabled ->
                _uiState.update { it.copy(autoConnect = enabled) }
            }
        }
        viewModelScope.launch {
            appPreferences.dnsServer.collect { dns ->
                _uiState.update { it.copy(dnsServer = dns) }
            }
        }
        viewModelScope.launch {
            appPreferences.bypassLan.collect { enabled ->
                _uiState.update { it.copy(bypassLan = enabled) }
            }
        }
        viewModelScope.launch {
            appPreferences.ipv6Enabled.collect { enabled ->
                _uiState.update { it.copy(ipv6Enabled = enabled) }
            }
        }
        viewModelScope.launch {
            appPreferences.totalUpload.collect { total ->
                _uiState.update { it.copy(totalUpload = total) }
            }
        }
        viewModelScope.launch {
            appPreferences.totalDownload.collect { total ->
                _uiState.update { it.copy(totalDownload = total) }
            }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { appPreferences.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setDynamicColor(enabled) }
    }

    fun setAutoConnect(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setAutoConnect(enabled) }
    }

    fun setDnsServer(dns: String) {
        viewModelScope.launch { appPreferences.setDnsServer(dns) }
    }

    fun setBypassLan(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setBypassLan(enabled) }
    }

    fun setIpv6Enabled(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setIpv6Enabled(enabled) }
    }

    fun exportConfig(uri: Uri) {
        viewModelScope.launch {
            try {
                val servers = serverRepository.getAllServers().first()
                val json = gson.toJson(servers)
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(json.toByteArray())
                }
                _uiState.update { it.copy(message = "导出成功，共 ${servers.size} 个节点") }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "导出失败: ${e.message}") }
            }
        }
    }

    fun importConfig(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader().readText()
                } ?: throw Exception("无法读取文件")

                val type = object : TypeToken<List<ServerEntity>>() {}.type
                val servers: List<ServerEntity> = gson.fromJson(json, type)
                serverRepository.insertServers(servers.map { it.copy(id = 0) })
                _uiState.update { it.copy(message = "导入成功，共 ${servers.size} 个节点") }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "导入失败: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
