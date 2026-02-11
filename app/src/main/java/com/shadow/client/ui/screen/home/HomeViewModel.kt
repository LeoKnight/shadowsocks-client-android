package com.shadow.client.ui.screen.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.datastore.AppPreferences
import com.shadow.client.core.model.ConnectionState
import com.shadow.client.core.model.RoutingMode
import com.shadow.client.core.util.ConfigGenerator
import com.shadow.client.data.repository.RoutingRepository
import com.shadow.client.data.repository.ServerRepository
import com.shadow.client.proxy.ShadowVpnService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val selectedServer: ServerEntity? = null,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val uploadSpeed: Long = 0,
    val downloadSpeed: Long = 0,
    val totalUpload: Long = 0,
    val totalDownload: Long = 0,
    val routingMode: RoutingMode = RoutingMode.BYPASS_CHINA,
    val serverCount: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val serverRepository: ServerRepository,
    private val routingRepository: RoutingRepository,
    private val appPreferences: AppPreferences,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        // Observe selected server
        viewModelScope.launch {
            serverRepository.getSelectedServer().collect { server ->
                _uiState.update { it.copy(selectedServer = server) }
            }
        }

        // Observe connection state
        viewModelScope.launch {
            ShadowVpnService.connectionState.collect { state ->
                _uiState.update { it.copy(connectionState = state) }
            }
        }

        // Observe traffic
        viewModelScope.launch {
            ShadowVpnService.uploadSpeed.collect { speed ->
                _uiState.update { it.copy(uploadSpeed = speed) }
            }
        }
        viewModelScope.launch {
            ShadowVpnService.downloadSpeed.collect { speed ->
                _uiState.update { it.copy(downloadSpeed = speed) }
            }
        }
        viewModelScope.launch {
            ShadowVpnService.totalUpload.collect { total ->
                _uiState.update { it.copy(totalUpload = total) }
            }
        }
        viewModelScope.launch {
            ShadowVpnService.totalDownload.collect { total ->
                _uiState.update { it.copy(totalDownload = total) }
            }
        }

        // Observe routing mode
        viewModelScope.launch {
            appPreferences.routingMode.collect { mode ->
                _uiState.update { it.copy(routingMode = mode) }
            }
        }

        // Observe server count
        viewModelScope.launch {
            serverRepository.getAllServers().collect { servers ->
                _uiState.update { it.copy(serverCount = servers.size) }
            }
        }
    }

    fun toggleConnection() {
        val state = _uiState.value
        when (state.connectionState) {
            ConnectionState.DISCONNECTED -> connect()
            ConnectionState.CONNECTED -> disconnect()
            else -> {} // Ignore during transitions
        }
    }

    private fun connect() {
        val server = _uiState.value.selectedServer ?: return
        val routingMode = _uiState.value.routingMode

        viewModelScope.launch {
            val customRules = if (routingMode == RoutingMode.CUSTOM) {
                routingRepository.getEnabledRules()
            } else emptyList()

            val dnsServer = appPreferences.dnsServer.first()
            val bypassLan = appPreferences.bypassLan.first()
            val ipv6 = appPreferences.ipv6Enabled.first()

            val configJson = ConfigGenerator.generate(
                server = server,
                routingMode = routingMode,
                customRules = customRules,
                dnsServer = dnsServer,
                bypassLan = bypassLan,
                ipv6 = ipv6,
            )

            val intent = Intent(context, ShadowVpnService::class.java).apply {
                action = ShadowVpnService.ACTION_START
                putExtra(ShadowVpnService.EXTRA_CONFIG, configJson)
            }
            context.startForegroundService(intent)
        }
    }

    private fun disconnect() {
        val intent = Intent(context, ShadowVpnService::class.java).apply {
            action = ShadowVpnService.ACTION_STOP
        }
        context.startService(intent)
    }

    /**
     * Check if VPN permission is granted. Returns the prepare intent if not.
     */
    fun prepareVpn(): Intent? {
        return VpnService.prepare(context)
    }
}
