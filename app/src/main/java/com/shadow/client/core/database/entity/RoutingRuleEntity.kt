package com.shadow.client.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routing_rules")
data class RoutingRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: RuleType,
    val outbound: RuleOutbound,
    val value: String, // domain, IP CIDR, process name, etc.
    val enabled: Boolean = true,
    val sortOrder: Int = 0,
)

enum class RuleType(val displayName: String) {
    DOMAIN("域名"),
    DOMAIN_SUFFIX("域名后缀"),
    DOMAIN_KEYWORD("域名关键字"),
    DOMAIN_REGEX("域名正则"),
    IP_CIDR("IP CIDR"),
    GEOIP("GeoIP"),
    GEOSITE("GeoSite"),
    PROCESS_NAME("进程名"),
    PORT("端口"),
}

enum class RuleOutbound(val displayName: String) {
    PROXY("代理"),
    DIRECT("直连"),
    BLOCK("拦截"),
}
