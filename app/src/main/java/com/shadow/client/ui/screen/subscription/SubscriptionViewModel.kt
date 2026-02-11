package com.shadow.client.ui.screen.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.client.core.database.entity.SubscriptionEntity
import com.shadow.client.data.repository.SubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionUiState(
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val isLoading: Boolean = true,
    val isSyncing: Set<Long> = emptySet(),
    val message: String? = null,
    val showAddDialog: Boolean = false,
)

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val subscriptionRepository: SubscriptionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionUiState())
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            subscriptionRepository.getAllSubscriptions().collect { subs ->
                _uiState.update { it.copy(subscriptions = subs, isLoading = false) }
            }
        }
    }

    fun addSubscription(name: String, url: String) {
        viewModelScope.launch {
            val sub = SubscriptionEntity(name = name, url = url)
            val id = subscriptionRepository.insertSubscription(sub)
            _uiState.update { it.copy(showAddDialog = false) }
            syncSubscription(id)
        }
    }

    fun syncSubscription(subscriptionId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = it.isSyncing + subscriptionId) }

            val result = subscriptionRepository.syncSubscription(subscriptionId)
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isSyncing = it.isSyncing - subscriptionId,
                            message = "更新成功，共 $count 个节点"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSyncing = it.isSyncing - subscriptionId,
                            message = "更新失败: ${error.message}"
                        )
                    }
                }
            )
        }
    }

    fun syncAllSubscriptions() {
        viewModelScope.launch {
            val subs = _uiState.value.subscriptions
            subs.forEach { sub ->
                syncSubscription(sub.id)
            }
        }
    }

    fun deleteSubscription(id: Long) {
        viewModelScope.launch {
            subscriptionRepository.deleteSubscription(id)
        }
    }

    fun showAddDialog() {
        _uiState.update { it.copy(showAddDialog = true) }
    }

    fun hideAddDialog() {
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
