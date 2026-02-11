package com.shadow.client.data.repository

import com.shadow.client.core.database.dao.RoutingRuleDao
import com.shadow.client.core.database.entity.RoutingRuleEntity
import com.shadow.client.core.database.entity.RuleOutbound
import com.shadow.client.core.database.entity.RuleType
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutingRepository @Inject constructor(
    private val routingRuleDao: RoutingRuleDao
) {
    fun getAllRules(): Flow<List<RoutingRuleEntity>> = routingRuleDao.getAllRules()

    suspend fun getEnabledRules(): List<RoutingRuleEntity> = routingRuleDao.getEnabledRules()

    suspend fun getRuleById(id: Long): RoutingRuleEntity? = routingRuleDao.getRuleById(id)

    suspend fun insertRule(rule: RoutingRuleEntity): Long = routingRuleDao.insertRule(rule)

    suspend fun updateRule(rule: RoutingRuleEntity) = routingRuleDao.updateRule(rule)

    suspend fun deleteRule(rule: RoutingRuleEntity) = routingRuleDao.deleteRule(rule)

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) =
        routingRuleDao.setRuleEnabled(id, enabled)

    suspend fun loadPresetRules(preset: RulePreset) {
        routingRuleDao.deleteAllRules()
        val rules = when (preset) {
            RulePreset.BYPASS_CHINA -> bypassChinaRules()
            RulePreset.BYPASS_LAN -> bypassLanRules()
            RulePreset.GLOBAL_PROXY -> emptyList() // No rules = all proxy
        }
        routingRuleDao.insertRules(rules)
    }

    private fun bypassLanRules(): List<RoutingRuleEntity> = listOf(
        RoutingRuleEntity(name = "局域网 IP", type = RuleType.IP_CIDR, outbound = RuleOutbound.DIRECT, value = "10.0.0.0/8", sortOrder = 0),
        RoutingRuleEntity(name = "局域网 IP", type = RuleType.IP_CIDR, outbound = RuleOutbound.DIRECT, value = "172.16.0.0/12", sortOrder = 1),
        RoutingRuleEntity(name = "局域网 IP", type = RuleType.IP_CIDR, outbound = RuleOutbound.DIRECT, value = "192.168.0.0/16", sortOrder = 2),
        RoutingRuleEntity(name = "本地回环", type = RuleType.IP_CIDR, outbound = RuleOutbound.DIRECT, value = "127.0.0.0/8", sortOrder = 3),
        RoutingRuleEntity(name = "localhost", type = RuleType.DOMAIN, outbound = RuleOutbound.DIRECT, value = "localhost", sortOrder = 4),
    )

    private fun bypassChinaRules(): List<RoutingRuleEntity> = bypassLanRules() + listOf(
        RoutingRuleEntity(name = "中国大陆 IP", type = RuleType.GEOIP, outbound = RuleOutbound.DIRECT, value = "cn", sortOrder = 10),
        RoutingRuleEntity(name = "中国大陆域名", type = RuleType.GEOSITE, outbound = RuleOutbound.DIRECT, value = "cn", sortOrder = 11),
        RoutingRuleEntity(name = "广告拦截", type = RuleType.GEOSITE, outbound = RuleOutbound.BLOCK, value = "category-ads-all", sortOrder = 12),
    )
}

enum class RulePreset(val displayName: String) {
    GLOBAL_PROXY("全局代理"),
    BYPASS_LAN("绕过局域网"),
    BYPASS_CHINA("绕过中国大陆"),
}
