package com.shadow.client.ui.screen.server

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadow.client.core.model.ProxyProtocol

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerEditScreen(
    onNavigateBack: () -> Unit,
    viewModel: ServerViewModel = hiltViewModel(),
) {
    val state by viewModel.editState.collectAsStateWithLifecycle()
    val server = state.server

    LaunchedEffect(state.savedSuccessfully) {
        if (state.savedSuccessfully) onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditing) "编辑节点" else "添加节点") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.saveServer() },
                        enabled = server.name.isNotBlank() && server.host.isNotBlank()
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = "保存")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Protocol selector
            Text("协议", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ProxyProtocol.entries.forEachIndexed { index, protocol ->
                    SegmentedButton(
                        selected = server.protocol == protocol,
                        onClick = {
                            viewModel.updateEditField { it.copy(protocol = protocol) }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ProxyProtocol.entries.size
                        ),
                    ) {
                        Text(protocol.displayName, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Basic fields
            OutlinedTextField(
                value = server.name,
                onValueChange = { viewModel.updateEditField { s -> s.copy(name = it) } },
                label = { Text("名称") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = server.host,
                    onValueChange = { viewModel.updateEditField { s -> s.copy(host = it) } },
                    label = { Text("地址") },
                    modifier = Modifier.weight(2f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = server.port.toString(),
                    onValueChange = {
                        val port = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                        viewModel.updateEditField { s -> s.copy(port = port) }
                    },
                    label = { Text("端口") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            // Protocol-specific fields
            when (server.protocol) {
                ProxyProtocol.SHADOWSOCKS -> ShadowsocksFields(server, viewModel)
                ProxyProtocol.VMESS -> VMessFields(server, viewModel)
                ProxyProtocol.VLESS -> VLessFields(server, viewModel)
                ProxyProtocol.TROJAN -> TrojanFields(server, viewModel)
                ProxyProtocol.HYSTERIA2 -> Hysteria2Fields(server, viewModel)
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun ShadowsocksFields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    val methods = listOf(
        "aes-256-gcm", "aes-128-gcm", "chacha20-ietf-poly1305",
        "2022-blake3-aes-256-gcm", "2022-blake3-aes-128-gcm", "2022-blake3-chacha20-poly1305",
        "xchacha20-ietf-poly1305", "none"
    )
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = server.method.ifEmpty { "选择加密方式" },
            onValueChange = {},
            readOnly = true,
            label = { Text("加密方式") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            methods.forEach { method ->
                DropdownMenuItem(
                    text = { Text(method) },
                    onClick = {
                        viewModel.updateEditField { it.copy(method = method) }
                        expanded = false
                    }
                )
            }
        }
    }

    OutlinedTextField(
        value = server.password,
        onValueChange = { viewModel.updateEditField { s -> s.copy(password = it) } },
        label = { Text("密码") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
    )

    OutlinedTextField(
        value = server.plugin,
        onValueChange = { viewModel.updateEditField { s -> s.copy(plugin = it) } },
        label = { Text("插件（可选）") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    if (server.plugin.isNotEmpty()) {
        OutlinedTextField(
            value = server.pluginOpts,
            onValueChange = { viewModel.updateEditField { s -> s.copy(pluginOpts = it) } },
            label = { Text("插件参数") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
    }
}

@Composable
private fun VMessFields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    OutlinedTextField(
        value = server.uuid,
        onValueChange = { viewModel.updateEditField { s -> s.copy(uuid = it) } },
        label = { Text("UUID") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    OutlinedTextField(
        value = server.alterId.toString(),
        onValueChange = {
            val aid = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
            viewModel.updateEditField { s -> s.copy(alterId = aid) }
        },
        label = { Text("Alter ID") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )

    TransportFields(server, viewModel)
    TlsFields(server, viewModel)
}

@Composable
private fun VLessFields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    OutlinedTextField(
        value = server.uuid,
        onValueChange = { viewModel.updateEditField { s -> s.copy(uuid = it) } },
        label = { Text("UUID") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    OutlinedTextField(
        value = server.flow,
        onValueChange = { viewModel.updateEditField { s -> s.copy(flow = it) } },
        label = { Text("Flow (如 xtls-rprx-vision)") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    TransportFields(server, viewModel)
    TlsFields(server, viewModel)
}

@Composable
private fun TrojanFields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    OutlinedTextField(
        value = server.password,
        onValueChange = { viewModel.updateEditField { s -> s.copy(password = it) } },
        label = { Text("密码") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
    )

    TransportFields(server, viewModel)
    TlsFields(server, viewModel)
}

@Composable
private fun Hysteria2Fields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    OutlinedTextField(
        value = server.password,
        onValueChange = { viewModel.updateEditField { s -> s.copy(password = it) } },
        label = { Text("认证密码") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
    )

    OutlinedTextField(
        value = server.sni,
        onValueChange = { viewModel.updateEditField { s -> s.copy(sni = it) } },
        label = { Text("SNI") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    OutlinedTextField(
        value = server.obfs,
        onValueChange = { viewModel.updateEditField { s -> s.copy(obfs = it) } },
        label = { Text("混淆类型（如 salamander）") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )

    if (server.obfs.isNotEmpty()) {
        OutlinedTextField(
            value = server.obfsPassword,
            onValueChange = { viewModel.updateEditField { s -> s.copy(obfsPassword = it) } },
            label = { Text("混淆密码") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = if (server.uploadMbps > 0) server.uploadMbps.toString() else "",
            onValueChange = {
                val v = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                viewModel.updateEditField { s -> s.copy(uploadMbps = v) }
            },
            label = { Text("上行 Mbps") },
            modifier = Modifier.weight(1f),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(
            value = if (server.downloadMbps > 0) server.downloadMbps.toString() else "",
            onValueChange = {
                val v = it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                viewModel.updateEditField { s -> s.copy(downloadMbps = v) }
            },
            label = { Text("下行 Mbps") },
            modifier = Modifier.weight(1f),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("允许不安全连接", modifier = Modifier.weight(1f))
        Switch(
            checked = server.allowInsecure,
            onCheckedChange = { viewModel.updateEditField { s -> s.copy(allowInsecure = it) } }
        )
    }
}

@Composable
private fun TransportFields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    val networks = listOf("tcp", "ws", "grpc", "http", "quic")
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = server.network,
            onValueChange = {},
            readOnly = true,
            label = { Text("传输协议") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            networks.forEach { network ->
                DropdownMenuItem(
                    text = { Text(network) },
                    onClick = {
                        viewModel.updateEditField { it.copy(network = network) }
                        expanded = false
                    }
                )
            }
        }
    }

    when (server.network) {
        "ws" -> {
            OutlinedTextField(
                value = server.wsPath,
                onValueChange = { viewModel.updateEditField { s -> s.copy(wsPath = it) } },
                label = { Text("WebSocket Path") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = server.wsHost,
                onValueChange = { viewModel.updateEditField { s -> s.copy(wsHost = it) } },
                label = { Text("WebSocket Host") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        "grpc" -> {
            OutlinedTextField(
                value = server.grpcServiceName,
                onValueChange = { viewModel.updateEditField { s -> s.copy(grpcServiceName = it) } },
                label = { Text("gRPC Service Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        "http" -> {
            OutlinedTextField(
                value = server.httpPath,
                onValueChange = { viewModel.updateEditField { s -> s.copy(httpPath = it) } },
                label = { Text("HTTP Path") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = server.httpHost,
                onValueChange = { viewModel.updateEditField { s -> s.copy(httpHost = it) } },
                label = { Text("HTTP Host") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }
}

@Composable
private fun TlsFields(server: com.shadow.client.core.database.entity.ServerEntity, viewModel: ServerViewModel) {
    val securities = listOf("none", "tls", "reality")
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = server.security.ifEmpty { "none" },
            onValueChange = {},
            readOnly = true,
            label = { Text("安全层") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            securities.forEach { sec ->
                DropdownMenuItem(
                    text = { Text(sec) },
                    onClick = {
                        viewModel.updateEditField { it.copy(security = sec) }
                        expanded = false
                    }
                )
            }
        }
    }

    if (server.security == "tls" || server.security == "reality") {
        OutlinedTextField(
            value = server.sni,
            onValueChange = { viewModel.updateEditField { s -> s.copy(sni = it) } },
            label = { Text("SNI") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = server.fingerprint,
            onValueChange = { viewModel.updateEditField { s -> s.copy(fingerprint = it) } },
            label = { Text("Fingerprint") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = server.alpn,
            onValueChange = { viewModel.updateEditField { s -> s.copy(alpn = it) } },
            label = { Text("ALPN (逗号分隔)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
    }

    if (server.security == "reality") {
        OutlinedTextField(
            value = server.realityPublicKey,
            onValueChange = { viewModel.updateEditField { s -> s.copy(realityPublicKey = it) } },
            label = { Text("Reality Public Key") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = server.realityShortId,
            onValueChange = { viewModel.updateEditField { s -> s.copy(realityShortId = it) } },
            label = { Text("Reality Short ID") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
    }

    if (server.security == "tls") {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("允许不安全连接", modifier = Modifier.weight(1f))
            Switch(
                checked = server.allowInsecure,
                onCheckedChange = { viewModel.updateEditField { s -> s.copy(allowInsecure = it) } }
            )
        }
    }
}
