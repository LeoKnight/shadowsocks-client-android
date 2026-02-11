package com.shadow.client.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shadow.client.core.model.ProxyProtocol

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int,
    val protocol: ProxyProtocol,

    // Common
    val password: String = "",
    val uuid: String = "",

    // Shadowsocks
    val method: String = "", // aes-256-gcm, chacha20-ietf-poly1305, etc.
    val plugin: String = "",
    val pluginOpts: String = "",

    // VMess / VLESS
    val alterId: Int = 0,
    val encryption: String = "", // auto, none, aes-128-gcm, etc.
    val flow: String = "", // xtls-rprx-vision for VLESS

    // Transport
    val network: String = "tcp", // tcp, ws, grpc, http, quic
    val security: String = "", // tls, reality, none
    val sni: String = "",
    val fingerprint: String = "",
    val alpn: String = "",
    val allowInsecure: Boolean = false,

    // WebSocket
    val wsPath: String = "",
    val wsHost: String = "",

    // gRPC
    val grpcServiceName: String = "",

    // HTTP
    val httpPath: String = "",
    val httpHost: String = "",

    // Reality
    val realityPublicKey: String = "",
    val realityShortId: String = "",

    // Hysteria2
    val obfs: String = "", // salamander
    val obfsPassword: String = "",
    val uploadMbps: Int = 0,
    val downloadMbps: Int = 0,

    // Metadata
    val subscriptionId: Long? = null,
    val latency: Int = -1, // ms, -1 = not tested
    val sortOrder: Int = 0,
    val isSelected: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
