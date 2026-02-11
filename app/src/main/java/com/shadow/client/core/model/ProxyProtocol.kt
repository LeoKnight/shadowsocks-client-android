package com.shadow.client.core.model

enum class ProxyProtocol(val displayName: String, val scheme: String) {
    SHADOWSOCKS("Shadowsocks", "ss"),
    VMESS("VMess", "vmess"),
    VLESS("VLESS", "vless"),
    TROJAN("Trojan", "trojan"),
    HYSTERIA2("Hysteria2", "hysteria2");

    companion object {
        fun fromScheme(scheme: String): ProxyProtocol? = when (scheme.lowercase()) {
            "ss", "shadowsocks" -> SHADOWSOCKS
            "vmess" -> VMESS
            "vless" -> VLESS
            "trojan" -> TROJAN
            "hysteria2", "hy2" -> HYSTERIA2
            else -> null
        }
    }
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING
}

enum class RoutingMode(val displayName: String) {
    GLOBAL_PROXY("全局代理"),
    BYPASS_LAN("绕过局域网"),
    BYPASS_CHINA("绕过中国大陆"),
    CUSTOM("自定义规则")
}
