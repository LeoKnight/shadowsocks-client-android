package com.shadow.client.ui.screen.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadow.client.core.util.toReadableSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToLogs: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDnsDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportConfig(it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importConfig(it) }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    if (showDnsDialog) {
        DnsDialog(
            currentDns = state.dnsServer,
            onDismiss = { showDnsDialog = false },
            onConfirm = { dns ->
                viewModel.setDnsServer(dns)
                showDnsDialog = false
            }
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // --- 外观 ---
            SettingsCategory("外观")

            // Theme
            SettingsItem(
                title = "主题",
                subtitle = when (state.themeMode) {
                    "light" -> "浅色"
                    "dark" -> "深色"
                    else -> "跟随系统"
                },
                icon = Icons.Filled.Palette,
            ) {
                val modes = listOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色")
                var expanded by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { expanded = true }) {
                        Text(
                            when (state.themeMode) {
                                "light" -> "浅色"
                                "dark" -> "深色"
                                else -> "跟随系统"
                            }
                        )
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        modes.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    viewModel.setThemeMode(key)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Dynamic Color
            SwitchSettingsItem(
                title = "动态颜色",
                subtitle = "使用系统壁纸主题色",
                icon = Icons.Filled.ColorLens,
                checked = state.dynamicColor,
                onCheckedChange = { viewModel.setDynamicColor(it) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // --- 网络 ---
            SettingsCategory("网络")

            SettingsItem(
                title = "DNS 服务器",
                subtitle = state.dnsServer,
                icon = Icons.Filled.Dns,
                onClick = { showDnsDialog = true }
            )

            SwitchSettingsItem(
                title = "绕过局域网",
                subtitle = "局域网地址直连",
                icon = Icons.Filled.Lan,
                checked = state.bypassLan,
                onCheckedChange = { viewModel.setBypassLan(it) }
            )

            SwitchSettingsItem(
                title = "IPv6",
                subtitle = "启用 IPv6 支持",
                icon = Icons.Filled.Language,
                checked = state.ipv6Enabled,
                onCheckedChange = { viewModel.setIpv6Enabled(it) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // --- 通用 ---
            SettingsCategory("通用")

            SwitchSettingsItem(
                title = "开机自启",
                subtitle = "设备重启后自动连接",
                icon = Icons.Filled.PowerSettingsNew,
                checked = state.autoConnect,
                onCheckedChange = { viewModel.setAutoConnect(it) }
            )

            SettingsItem(
                title = "连接日志",
                subtitle = "查看运行日志",
                icon = Icons.Filled.Article,
                onClick = onNavigateToLogs,
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // --- 数据 ---
            SettingsCategory("数据")

            SettingsItem(
                title = "累计流量",
                subtitle = "↑ ${state.totalUpload.toReadableSize()}  ↓ ${state.totalDownload.toReadableSize()}",
                icon = Icons.Filled.DataUsage,
            )

            SettingsItem(
                title = "导出配置",
                subtitle = "备份节点到 JSON 文件",
                icon = Icons.Filled.Upload,
                onClick = { exportLauncher.launch("shadow_client_backup.json") }
            )

            SettingsItem(
                title = "导入配置",
                subtitle = "从 JSON 文件恢复节点",
                icon = Icons.Filled.Download,
                onClick = { importLauncher.launch(arrayOf("application/json")) }
            )

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // --- 关于 ---
            SettingsCategory("关于")

            SettingsItem(
                title = "Shadow Client",
                subtitle = "版本 1.0.0 • 基于 sing-box",
                icon = Icons.Filled.Info,
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SwitchSettingsItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsItem(
        title = title,
        subtitle = subtitle,
        icon = icon,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    )
}

@Composable
private fun DnsDialog(
    currentDns: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var dns by remember { mutableStateOf(currentDns) }

    val presets = listOf(
        "tls://8.8.8.8" to "Google (DoT)",
        "tls://1.1.1.1" to "Cloudflare (DoT)",
        "https://dns.google/dns-query" to "Google (DoH)",
        "https://cloudflare-dns.com/dns-query" to "Cloudflare (DoH)",
        "223.5.5.5" to "阿里 DNS",
        "119.29.29.29" to "腾讯 DNS",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("DNS 服务器") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dns,
                    onValueChange = { dns = it },
                    label = { Text("自定义 DNS") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Text("快速选择", style = MaterialTheme.typography.labelMedium)

                presets.forEach { (value, label) ->
                    TextButton(
                        onClick = { dns = value },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "$label ($value)",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(dns) }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
