package com.shadow.client.ui.screen.routing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadow.client.core.database.entity.RuleOutbound
import com.shadow.client.core.database.entity.RuleType
import com.shadow.client.core.model.RoutingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutingScreen(
    viewModel: RoutingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.showAddRuleDialog) {
        AddRuleDialog(
            onDismiss = { viewModel.hideAddRuleDialog() },
            onConfirm = { name, type, outbound, value ->
                viewModel.addRule(name, type, outbound, value)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("分流规则") })
        },
        floatingActionButton = {
            if (state.routingMode == RoutingMode.CUSTOM) {
                FloatingActionButton(onClick = { viewModel.showAddRuleDialog() }) {
                    Icon(Icons.Filled.Add, contentDescription = "添加规则")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Routing mode selector
            item {
                Text(
                    text = "分流模式",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RoutingMode.entries.forEach { mode ->
                        Card(
                            onClick = { viewModel.setRoutingMode(mode) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (state.routingMode == mode) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = state.routingMode == mode,
                                    onClick = { viewModel.setRoutingMode(mode) },
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = mode.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = when (mode) {
                                            RoutingMode.GLOBAL_PROXY -> "所有流量通过代理"
                                            RoutingMode.BYPASS_LAN -> "绕过局域网地址"
                                            RoutingMode.BYPASS_CHINA -> "中国大陆 IP 和域名直连"
                                            RoutingMode.CUSTOM -> "自定义分流规则"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Custom rules list
            if (state.routingMode == RoutingMode.CUSTOM || state.customRules.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "自定义规则 (${state.customRules.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                items(state.customRules, key = { it.id }) { rule ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { viewModel.toggleRule(rule.id, it) },
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "${rule.type.displayName}: ${rule.value} → ${rule.outbound.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.deleteRule(rule) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "删除",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: RuleType, outbound: RuleOutbound, value: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(RuleType.DOMAIN_SUFFIX) }
    var selectedOutbound by remember { mutableStateOf(RuleOutbound.PROXY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加规则") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                // Rule type
                Text("规则类型", style = MaterialTheme.typography.labelMedium)
                var typeExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = it }) {
                    OutlinedTextField(
                        value = selectedType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        RuleType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.displayName) },
                                onClick = {
                                    selectedType = type
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("值") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            when (selectedType) {
                                RuleType.DOMAIN -> "example.com"
                                RuleType.DOMAIN_SUFFIX -> "google.com"
                                RuleType.DOMAIN_KEYWORD -> "google"
                                RuleType.IP_CIDR -> "192.168.0.0/16"
                                RuleType.GEOIP -> "cn"
                                RuleType.GEOSITE -> "cn"
                                RuleType.PROCESS_NAME -> "com.app.name"
                                RuleType.PORT -> "443"
                                else -> ""
                            }
                        )
                    }
                )

                // Outbound
                Text("出站方式", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RuleOutbound.entries.forEachIndexed { index, outbound ->
                        SegmentedButton(
                            selected = selectedOutbound == outbound,
                            onClick = { selectedOutbound = outbound },
                            shape = SegmentedButtonDefaults.itemShape(index, RuleOutbound.entries.size),
                        ) {
                            Text(outbound.displayName)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, selectedType, selectedOutbound, value) },
                enabled = name.isNotBlank() && value.isNotBlank(),
            ) {
                Text("添加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
