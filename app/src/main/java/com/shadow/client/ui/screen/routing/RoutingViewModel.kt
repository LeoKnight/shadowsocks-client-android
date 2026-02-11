package com.shadow.client.ui.screen.routing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.client.core.database.entity.RoutingRuleEntity
import com.shadow.client.core.database.entity.RuleOutbound
import com.shadow.client.core.database.entity.RuleType
import com.shadow.client.core.datastore.AppPreferences
import com.shadow.client.core.model.RoutingMode
import com.shadow.client.data.repository.RoutingRepository
import com.shadow.client.data.repository.RulePreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoutingUiState(
    val routingMode: RoutingMode = RoutingMode.BYPASS_CHINA,
    val customRules: List<RoutingRuleEntity> = emptyList(),
    val showAddRuleDialog: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class RoutingViewModel @Inject constructor(
    private val routingRepository: RoutingRepository,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutingUiState())
    val uiState: StateFlow<RoutingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appPreferences.routingMode.collect { mode ->
                _uiState.update { it.copy(routingMode = mode) }
            }
        }

        viewModelScope.launch {
            routingRepository.getAllRules().collect { rules ->
                _uiState.update { it.copy(customRules = rules) }
            }
        }
    }

    fun setRoutingMode(mode: RoutingMode) {
        viewModelScope.launch {
            appPreferences.setRoutingMode(mode)
            // Load preset rules if applicable
            when (mode) {
                RoutingMode.BYPASS_CHINA -> routingRepository.loadPresetRules(RulePreset.BYPASS_CHINA)
                RoutingMode.BYPASS_LAN -> routingRepository.loadPresetRules(RulePreset.BYPASS_LAN)
                RoutingMode.GLOBAL_PROXY -> routingRepository.loadPresetRules(RulePreset.GLOBAL_PROXY)
                RoutingMode.CUSTOM -> {} // Keep existing custom rules
            }
        }
    }

    fun addRule(name: String, type: RuleType, outbound: RuleOutbound, value: String) {
        viewModelScope.launch {
            routingRepository.insertRule(
                RoutingRuleEntity(
                    name = name,
                    type = type,
                    outbound = outbound,
                    value = value,
                )
            )
            _uiState.update { it.copy(showAddRuleDialog = false) }
        }
    }

    fun deleteRule(rule: RoutingRuleEntity) {
        viewModelScope.launch {
            routingRepository.deleteRule(rule)
        }
    }

    fun toggleRule(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            routingRepository.setRuleEnabled(id, enabled)
        }
    }

    fun showAddRuleDialog() {
        _uiState.update { it.copy(showAddRuleDialog = true) }
    }

    fun hideAddRuleDialog() {
        _uiState.update { it.copy(showAddRuleDialog = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
