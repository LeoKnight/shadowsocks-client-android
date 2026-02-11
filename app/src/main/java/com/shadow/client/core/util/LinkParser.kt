package com.shadow.client.core.util

import android.net.Uri
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.model.ProxyProtocol

/**
 * Parses proxy URIs into ServerEntity objects.
 * Supports: ss://, vmess://, vless://, trojan://, hysteria2://, hy2://
 */
object LinkParser {

    private val gson = Gson()

    fun parse(link: String): ServerEntity? {
        val trimmed = link.trim()
        return try {
            when {
                trimmed.startsWith("ss://") -> parseShadowsocks(trimmed)
                trimmed.startsWith("vmess://") -> parseVMess(trimmed)
                trimmed.startsWith("vless://") -> parseVLess(trimmed)
                trimmed.startsWith("trojan://") -> parseTrojan(trimmed)
                trimmed.startsWith("hysteria2://") || trimmed.startsWith("hy2://") -> parseHysteria2(trimmed)
                else -> null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun parseMultiple(content: String): List<ServerEntity> {
        return content.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { parse(it) }
    }

    // --- Shadowsocks ---

    private fun parseShadowsocks(link: String): ServerEntity? {
        // SIP002: ss://BASE64(method:password)@host:port#name
        // Legacy: ss://BASE64(method:password@host:port)#name

        val uri = link.removePrefix("ss://")
        val name = uri.substringAfter("#", "").let { Uri.decode(it) }.ifEmpty { "SS Server" }
        val mainPart = uri.substringBefore("#")

        return if (mainPart.contains("@")) {
            // SIP002 format
            parseSsSip002(mainPart, name)
        } else {
            // Legacy format
            parseSsLegacy(mainPart, name)
        }
    }

    private fun parseSsSip002(mainPart: String, name: String): ServerEntity? {
        val userInfo = mainPart.substringBefore("@")
        val hostPort = mainPart.substringAfter("@").substringBefore("?")
        val queryString = mainPart.substringAfter("?", "")

        val decoded = try {
            base64Decode(userInfo)
        } catch (e: Exception) {
            userInfo // might already be decoded
        }

        val method = decoded.substringBefore(":")
        val password = decoded.substringAfter(":")

        val host = if (hostPort.startsWith("[")) {
            hostPort.substringAfter("[").substringBefore("]")
        } else {
            hostPort.substringBeforeLast(":")
        }
        val port = hostPort.substringAfterLast(":").toIntOrNull() ?: return null

        var plugin = ""
        var pluginOpts = ""
        if (queryString.isNotEmpty()) {
            val params = parseQueryParams(queryString)
            val pluginStr = params["plugin"] ?: ""
            if (pluginStr.contains(";")) {
                plugin = pluginStr.substringBefore(";")
                pluginOpts = pluginStr.substringAfter(";")
            } else {
                plugin = pluginStr
            }
        }

        return ServerEntity(
            name = name,
            host = host,
            port = port,
            protocol = ProxyProtocol.SHADOWSOCKS,
            method = method,
            password = password,
            plugin = plugin,
            pluginOpts = pluginOpts,
        )
    }

    private fun parseSsLegacy(mainPart: String, name: String): ServerEntity? {
        val decoded = base64Decode(mainPart)
        val method = decoded.substringBefore(":")
        val rest = decoded.substringAfter(":")
        val password = rest.substringBeforeLast("@")
        val hostPort = rest.substringAfterLast("@")

        val host = hostPort.substringBeforeLast(":")
        val port = hostPort.substringAfterLast(":").toIntOrNull() ?: return null

        return ServerEntity(
            name = name,
            host = host,
            port = port,
            protocol = ProxyProtocol.SHADOWSOCKS,
            method = method,
            password = password,
        )
    }

    // --- VMess ---

    private fun parseVMess(link: String): ServerEntity? {
        // vmess://BASE64(JSON)
        val encoded = link.removePrefix("vmess://")
        val json = base64Decode(encoded)
        val obj = gson.fromJson(json, JsonObject::class.java)

        val host = obj.get("add")?.asString ?: return null
        val port = obj.get("port")?.let {
            if (it.isJsonPrimitive) {
                it.asString.toIntOrNull()
            } else null
        } ?: return null

        return ServerEntity(
            name = obj.get("ps")?.asString ?: "VMess Server",
            host = host,
            port = port,
            protocol = ProxyProtocol.VMESS,
            uuid = obj.get("id")?.asString ?: "",
            alterId = obj.get("aid")?.asString?.toIntOrNull() ?: 0,
            encryption = obj.get("scy")?.asString ?: "auto",
            network = obj.get("net")?.asString ?: "tcp",
            security = obj.get("tls")?.asString ?: "",
            sni = obj.get("sni")?.asString ?: "",
            wsPath = obj.get("path")?.asString ?: "",
            wsHost = obj.get("host")?.asString ?: "",
            grpcServiceName = obj.get("type")?.asString?.let {
                if (obj.get("net")?.asString == "grpc") obj.get("path")?.asString else null
            } ?: "",
            fingerprint = obj.get("fp")?.asString ?: "",
            alpn = obj.get("alpn")?.asString ?: "",
        )
    }

    // --- VLESS ---

    private fun parseVLess(link: String): ServerEntity? {
        // vless://uuid@host:port?params#name
        val uri = Uri.parse(link)

        val uuid = uri.userInfo ?: return null
        val host = uri.host ?: return null
        val port = uri.port.takeIf { it > 0 } ?: return null
        val name = uri.fragment?.let { Uri.decode(it) } ?: "VLESS Server"

        val params = parseUriParams(uri)

        return ServerEntity(
            name = name,
            host = host,
            port = port,
            protocol = ProxyProtocol.VLESS,
            uuid = uuid,
            encryption = params["encryption"] ?: "none",
            flow = params["flow"] ?: "",
            network = params["type"] ?: "tcp",
            security = params["security"] ?: "",
            sni = params["sni"] ?: "",
            fingerprint = params["fp"] ?: "",
            alpn = params["alpn"] ?: "",
            wsPath = params["path"] ?: "",
            wsHost = params["host"] ?: "",
            grpcServiceName = params["serviceName"] ?: "",
            realityPublicKey = params["pbk"] ?: "",
            realityShortId = params["sid"] ?: "",
            allowInsecure = params["allowInsecure"] == "1",
        )
    }

    // --- Trojan ---

    private fun parseTrojan(link: String): ServerEntity? {
        // trojan://password@host:port?params#name
        val uri = Uri.parse(link)

        val password = uri.userInfo ?: return null
        val host = uri.host ?: return null
        val port = uri.port.takeIf { it > 0 } ?: return null
        val name = uri.fragment?.let { Uri.decode(it) } ?: "Trojan Server"

        val params = parseUriParams(uri)

        return ServerEntity(
            name = name,
            host = host,
            port = port,
            protocol = ProxyProtocol.TROJAN,
            password = password,
            network = params["type"] ?: "tcp",
            security = params["security"] ?: "tls",
            sni = params["sni"] ?: "",
            fingerprint = params["fp"] ?: "",
            alpn = params["alpn"] ?: "",
            wsPath = params["path"] ?: "",
            wsHost = params["host"] ?: "",
            grpcServiceName = params["serviceName"] ?: "",
            allowInsecure = params["allowInsecure"] == "1",
        )
    }

    // --- Hysteria2 ---

    private fun parseHysteria2(link: String): ServerEntity? {
        // hysteria2://auth@host:port?params#name
        // hy2://auth@host:port?params#name
        val normalized = link.replace("hy2://", "hysteria2://")
        val uri = Uri.parse(normalized)

        val auth = uri.userInfo ?: return null
        val host = uri.host ?: return null
        val port = uri.port.takeIf { it > 0 } ?: return null
        val name = uri.fragment?.let { Uri.decode(it) } ?: "Hysteria2 Server"

        val params = parseUriParams(uri)

        return ServerEntity(
            name = name,
            host = host,
            port = port,
            protocol = ProxyProtocol.HYSTERIA2,
            password = auth,
            sni = params["sni"] ?: "",
            obfs = params["obfs"] ?: "",
            obfsPassword = params["obfs-password"] ?: "",
            allowInsecure = params["insecure"] == "1",
            uploadMbps = params["up"]?.filter { it.isDigit() }?.toIntOrNull() ?: 0,
            downloadMbps = params["down"]?.filter { it.isDigit() }?.toIntOrNull() ?: 0,
        )
    }

    // --- Helpers ---

    private fun base64Decode(input: String): String {
        val padded = input.replace("-", "+").replace("_", "/")
        val padding = when (padded.length % 4) {
            2 -> "$padded=="
            3 -> "$padded="
            else -> padded
        }
        return String(Base64.decode(padding, Base64.DEFAULT))
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        return query.split("&").associate { param ->
            val parts = param.split("=", limit = 2)
            val key = Uri.decode(parts[0])
            val value = if (parts.size > 1) Uri.decode(parts[1]) else ""
            key to value
        }
    }

    private fun parseUriParams(uri: Uri): Map<String, String> {
        val map = mutableMapOf<String, String>()
        uri.queryParameterNames.forEach { key ->
            uri.getQueryParameter(key)?.let { value ->
                map[key] = value
            }
        }
        return map
    }
}
