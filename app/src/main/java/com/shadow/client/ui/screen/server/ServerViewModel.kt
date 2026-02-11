package com.shadow.client.ui.screen.server

import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.model.ProxyProtocol
import com.shadow.client.core.util.LinkParser
import com.shadow.client.data.repository.ServerRepository
import com.shadow.client.domain.usecase.PingServerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerListUiState(
    val servers: List<ServerEntity> = emptyList(),
    val isLoading: Boolean = true,
    val isPinging: Boolean = false,
    val message: String? = null,
)

data class ServerEditUiState(
    val server: ServerEntity = ServerEntity(
        name = "",
        host = "",
        port = 443,
        protocol = ProxyProtocol.SHADOWSOCKS,
    ),
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
)

@HiltViewModel
class ServerViewModel @Inject constructor(
    private val serverRepository: ServerRepository,
    private val pingServerUseCase: PingServerUseCase,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // --- Server List ---

    private val _listState = MutableStateFlow(ServerListUiState())
    val listState: StateFlow<ServerListUiState> = _listState.asStateFlow()

    init {
        viewModelScope.launch {
            serverRepository.getAllServers().collect { servers ->
                _listState.update {
                    it.copy(servers = servers, isLoading = false)
                }
            }
        }
    }

    fun selectServer(id: Long) {
        viewModelScope.launch {
            serverRepository.selectServer(id)
        }
    }

    fun deleteServer(server: ServerEntity) {
        viewModelScope.launch {
            serverRepository.deleteServer(server)
        }
    }

    fun pingAllServers() {
        val servers = _listState.value.servers
        if (servers.isEmpty()) return

        viewModelScope.launch {
            _listState.update { it.copy(isPinging = true) }
            pingServerUseCase.pingAll(servers)
            _listState.update { it.copy(isPinging = false, message = "测速完成") }
        }
    }

    fun pingSingleServer(server: ServerEntity) {
        viewModelScope.launch {
            pingServerUseCase.ping(server)
        }
    }

    fun importFromClipboard() {
        viewModelScope.launch {
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (text.isNullOrBlank()) {
                    _listState.update { it.copy(message = "剪贴板为空") }
                    return@launch
                }

                val servers = LinkParser.parseMultiple(text)
                if (servers.isEmpty()) {
                    _listState.update { it.copy(message = "未找到有效的代理链接") }
                    return@launch
                }

                serverRepository.insertServers(servers)
                _listState.update { it.copy(message = "成功导入 ${servers.size} 个节点") }
            } catch (e: Exception) {
                _listState.update { it.copy(message = "导入失败: ${e.message}") }
            }
        }
    }

    fun clearMessage() {
        _listState.update { it.copy(message = null) }
    }

    // --- Server Edit ---

    private val _editState = MutableStateFlow(ServerEditUiState())
    val editState: StateFlow<ServerEditUiState> = _editState.asStateFlow()

    fun loadServer(serverId: Long) {
        if (serverId <= 0) return
        viewModelScope.launch {
            val server = serverRepository.getServerById(serverId)
            if (server != null) {
                _editState.update {
                    it.copy(server = server, isEditing = true)
                }
            }
        }
    }

    fun updateEditField(transform: (ServerEntity) -> ServerEntity) {
        _editState.update { it.copy(server = transform(it.server)) }
    }

    fun saveServer() {
        viewModelScope.launch {
            val server = _editState.value.server
            if (server.name.isBlank() || server.host.isBlank()) return@launch

            _editState.update { it.copy(isSaving = true) }

            try {
                if (_editState.value.isEditing) {
                    serverRepository.updateServer(server.copy(updatedAt = System.currentTimeMillis()))
                } else {
                    serverRepository.insertServer(server)
                }
                _editState.update { it.copy(isSaving = false, savedSuccessfully = true) }
            } catch (e: Exception) {
                _editState.update { it.copy(isSaving = false) }
            }
        }
    }
}
