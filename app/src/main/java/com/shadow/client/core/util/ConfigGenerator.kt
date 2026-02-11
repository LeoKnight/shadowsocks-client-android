package com.shadow.client.core.util

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.shadow.client.core.database.entity.RoutingRuleEntity
import com.shadow.client.core.database.entity.RuleOutbound
import com.shadow.client.core.database.entity.RuleType
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.model.ProxyProtocol
import com.shadow.client.core.model.RoutingMode

/**
 * Generates sing-box JSON configuration from server and routing settings.
 */
object ConfigGenerator {

    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun generate(
        server: ServerEntity,
        routingMode: RoutingMode = RoutingMode.BYPASS_CHINA,
        customRules: List<RoutingRuleEntity> = emptyList(),
        dnsServer: String = "tls://8.8.8.8",
        bypassLan: Boolean = true,
        ipv6: Boolean = false,
    ): String {
        val config = JsonObject()

        // Log
        config.add("log", JsonObject().apply {
            addProperty("level", "info")
            addProperty("timestamp", true)
        })

        // DNS
        config.add("dns", buildDns(dnsServer, routingMode))

        // Inbounds
        config.add("inbounds", buildInbounds(ipv6))

        // Outbounds
        config.add("outbounds", buildOutbounds(server))

        // Route
        config.add("route", buildRoute(routingMode, customRules, bypassLan))

        // Experimental
        config.add("experimental", JsonObject().apply {
            add("clash_api", JsonObject().apply {
                addProperty("external_controller", "127.0.0.1:9090")
            })
        })

        return gson.toJson(config)
    }

    private fun buildDns(dnsServer: String, routingMode: RoutingMode): JsonObject {
        return JsonObject().apply {
            val servers = JsonArray()

            // Remote DNS
            servers.add(JsonObject().apply {
                addProperty("tag", "remote-dns")
                addProperty("address", dnsServer)
                addProperty("detour", "proxy")
            })

            // Local DNS for China
            if (routingMode == RoutingMode.BYPASS_CHINA) {
                servers.add(JsonObject().apply {
                    addProperty("tag", "local-dns")
                    addProperty("address", "223.5.5.5")
                    addProperty("detour", "direct")
                })
            }

            // Block DNS
            servers.add(JsonObject().apply {
                addProperty("tag", "block-dns")
                addProperty("address", "rcode://success")
            })

            add("servers", servers)

            // DNS rules
            val rules = JsonArray()
            if (routingMode == RoutingMode.BYPASS_CHINA) {
                rules.add(JsonObject().apply {
                    add("geosite", JsonArray().apply { add("cn") })
                    addProperty("server", "local-dns")
                })
            }
            rules.add(JsonObject().apply {
                add("geosite", JsonArray().apply { add("category-ads-all") })
                addProperty("server", "block-dns")
                addProperty("disable_cache", true)
            })
            add("rules", rules)

            addProperty("strategy", "prefer_ipv4")
        }
    }

    private fun buildInbounds(ipv6: Boolean): JsonArray {
        return JsonArray().apply {
            add(JsonObject().apply {
                addProperty("type", "tun")
                addProperty("tag", "tun-in")
                addProperty("interface_name", "tun0")
                add("inet4_address", JsonArray().apply { add("172.19.0.1/30") })
                if (ipv6) {
                    add("inet6_address", JsonArray().apply { add("fdfe:dcba:9876::1/126") })
                }
                addProperty("mtu", 9000)
                addProperty("auto_route", true)
                addProperty("strict_route", true)
                addProperty("stack", "system")
                addProperty("sniff", true)
                addProperty("sniff_override_destination", false)
            })
        }
    }

    private fun buildOutbounds(server: ServerEntity): JsonArray {
        return JsonArray().apply {
            // Proxy outbound
            add(buildProxyOutbound(server))

            // Direct outbound
            add(JsonObject().apply {
                addProperty("type", "direct")
                addProperty("tag", "direct")
            })

            // Block outbound
            add(JsonObject().apply {
                addProperty("type", "block")
                addProperty("tag", "block")
            })

            // DNS outbound
            add(JsonObject().apply {
                addProperty("type", "dns")
                addProperty("tag", "dns-out")
            })
        }
    }

    private fun buildProxyOutbound(server: ServerEntity): JsonObject {
        return JsonObject().apply {
            addProperty("tag", "proxy")

            when (server.protocol) {
                ProxyProtocol.SHADOWSOCKS -> {
                    addProperty("type", "shadowsocks")
                    addProperty("server", server.host)
                    addProperty("server_port", server.port)
                    addProperty("method", server.method)
                    addProperty("password", server.password)

                    if (server.plugin.isNotEmpty()) {
                        addProperty("plugin", server.plugin)
                        addProperty("plugin_opts", server.pluginOpts)
                    }
                }

                ProxyProtocol.VMESS -> {
                    addProperty("type", "vmess")
                    addProperty("server", server.host)
                    addProperty("server_port", server.port)
                    addProperty("uuid", server.uuid)
                    addProperty("alter_id", server.alterId)
                    addProperty("security", server.encryption.ifEmpty { "auto" })

                    addTransport(this, server)
                    addTls(this, server)
                }

                ProxyProtocol.VLESS -> {
                    addProperty("type", "vless")
                    addProperty("server", server.host)
                    addProperty("server_port", server.port)
                    addProperty("uuid", server.uuid)
                    if (server.flow.isNotEmpty()) {
                        addProperty("flow", server.flow)
                    }

                    addTransport(this, server)
                    addTls(this, server)
                }

                ProxyProtocol.TROJAN -> {
                    addProperty("type", "trojan")
                    addProperty("server", server.host)
                    addProperty("server_port", server.port)
                    addProperty("password", server.password)

                    addTransport(this, server)
                    addTls(this, server)
                }

                ProxyProtocol.HYSTERIA2 -> {
                    addProperty("type", "hysteria2")
                    addProperty("server", server.host)
                    addProperty("server_port", server.port)
                    addProperty("password", server.password)

                    if (server.uploadMbps > 0) {
                        addProperty("up_mbps", server.uploadMbps)
                    }
                    if (server.downloadMbps > 0) {
                        addProperty("down_mbps", server.downloadMbps)
                    }

                    if (server.obfs.isNotEmpty()) {
                        add("obfs", JsonObject().apply {
                            addProperty("type", server.obfs)
                            addProperty("password", server.obfsPassword)
                        })
                    }

                    add("tls", JsonObject().apply {
                        addProperty("enabled", true)
                        if (server.sni.isNotEmpty()) {
                            addProperty("server_name", server.sni)
                        }
                        addProperty("insecure", server.allowInsecure)
                    })
                }
            }
        }
    }

    private fun addTransport(obj: JsonObject, server: ServerEntity) {
        when (server.network) {
            "ws" -> {
                obj.add("transport", JsonObject().apply {
                    addProperty("type", "ws")
                    if (server.wsPath.isNotEmpty()) addProperty("path", server.wsPath)
                    if (server.wsHost.isNotEmpty()) {
                        add("headers", JsonObject().apply {
                            addProperty("Host", server.wsHost)
                        })
                    }
                })
            }
            "grpc" -> {
                obj.add("transport", JsonObject().apply {
                    addProperty("type", "grpc")
                    if (server.grpcServiceName.isNotEmpty()) {
                        addProperty("service_name", server.grpcServiceName)
                    }
                })
            }
            "http" -> {
                obj.add("transport", JsonObject().apply {
                    addProperty("type", "http")
                    if (server.httpPath.isNotEmpty()) addProperty("path", server.httpPath)
                    if (server.httpHost.isNotEmpty()) {
                        add("host", JsonArray().apply { add(server.httpHost) })
                    }
                })
            }
            "quic" -> {
                obj.add("transport", JsonObject().apply {
                    addProperty("type", "quic")
                })
            }
        }
    }

    private fun addTls(obj: JsonObject, server: ServerEntity) {
        val security = server.security.ifEmpty { return }
        if (security == "none") return

        obj.add("tls", JsonObject().apply {
            addProperty("enabled", true)

            if (server.sni.isNotEmpty()) {
                addProperty("server_name", server.sni)
            }

            if (security == "reality") {
                add("reality", JsonObject().apply {
                    addProperty("enabled", true)
                    if (server.realityPublicKey.isNotEmpty()) {
                        addProperty("public_key", server.realityPublicKey)
                    }
                    if (server.realityShortId.isNotEmpty()) {
                        addProperty("short_id", server.realityShortId)
                    }
                })
                addProperty("insecure", false)
            } else {
                addProperty("insecure", server.allowInsecure)
            }

            if (server.fingerprint.isNotEmpty()) {
                add("utls", JsonObject().apply {
                    addProperty("enabled", true)
                    addProperty("fingerprint", server.fingerprint)
                })
            }

            if (server.alpn.isNotEmpty()) {
                add("alpn", JsonArray().apply {
                    server.alpn.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        .forEach { add(it) }
                })
            }
        })
    }

    private fun buildRoute(
        routingMode: RoutingMode,
        customRules: List<RoutingRuleEntity>,
        bypassLan: Boolean
    ): JsonObject {
        return JsonObject().apply {
            val rules = JsonArray()

            // DNS hijack
            rules.add(JsonObject().apply {
                addProperty("protocol", "dns")
                addProperty("outbound", "dns-out")
            })

            // Bypass LAN
            if (bypassLan) {
                rules.add(JsonObject().apply {
                    add("ip_cidr", JsonArray().apply {
                        add("10.0.0.0/8")
                        add("172.16.0.0/12")
                        add("192.168.0.0/16")
                        add("127.0.0.0/8")
                        add("fc00::/7")
                    })
                    addProperty("outbound", "direct")
                })
            }

            when (routingMode) {
                RoutingMode.BYPASS_CHINA -> {
                    rules.add(JsonObject().apply {
                        add("geoip", JsonArray().apply { add("cn") })
                        addProperty("outbound", "direct")
                    })
                    rules.add(JsonObject().apply {
                        add("geosite", JsonArray().apply { add("cn") })
                        addProperty("outbound", "direct")
                    })
                    rules.add(JsonObject().apply {
                        add("geosite", JsonArray().apply { add("category-ads-all") })
                        addProperty("outbound", "block")
                    })
                }
                RoutingMode.BYPASS_LAN -> {
                    // LAN rules already added above
                }
                RoutingMode.GLOBAL_PROXY -> {
                    // No additional rules
                }
                RoutingMode.CUSTOM -> {
                    customRules.filter { it.enabled }.forEach { rule ->
                        rules.add(buildCustomRule(rule))
                    }
                }
            }

            add("rules", rules)
            addProperty("auto_detect_interface", true)
            addProperty("final", "proxy")
        }
    }

    private fun buildCustomRule(rule: RoutingRuleEntity): JsonObject {
        val outbound = when (rule.outbound) {
            RuleOutbound.PROXY -> "proxy"
            RuleOutbound.DIRECT -> "direct"
            RuleOutbound.BLOCK -> "block"
        }

        return JsonObject().apply {
            when (rule.type) {
                RuleType.DOMAIN -> add("domain", JsonArray().apply { add(rule.value) })
                RuleType.DOMAIN_SUFFIX -> add("domain_suffix", JsonArray().apply { add(rule.value) })
                RuleType.DOMAIN_KEYWORD -> add("domain_keyword", JsonArray().apply { add(rule.value) })
                RuleType.DOMAIN_REGEX -> add("domain_regex", JsonArray().apply { add(rule.value) })
                RuleType.IP_CIDR -> add("ip_cidr", JsonArray().apply { add(rule.value) })
                RuleType.GEOIP -> add("geoip", JsonArray().apply { add(rule.value) })
                RuleType.GEOSITE -> add("geosite", JsonArray().apply { add(rule.value) })
                RuleType.PROCESS_NAME -> add("process_name", JsonArray().apply { add(rule.value) })
                RuleType.PORT -> addProperty("port", rule.value.toIntOrNull() ?: 0)
            }
            addProperty("outbound", outbound)
        }
    }
}
