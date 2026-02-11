package com.shadow.client.core.database.converter

import androidx.room.TypeConverter
import com.shadow.client.core.database.entity.RuleOutbound
import com.shadow.client.core.database.entity.RuleType
import com.shadow.client.core.model.ProxyProtocol

class Converters {

    @TypeConverter
    fun fromProxyProtocol(value: ProxyProtocol): String = value.name

    @TypeConverter
    fun toProxyProtocol(value: String): ProxyProtocol = ProxyProtocol.valueOf(value)

    @TypeConverter
    fun fromRuleType(value: RuleType): String = value.name

    @TypeConverter
    fun toRuleType(value: String): RuleType = RuleType.valueOf(value)

    @TypeConverter
    fun fromRuleOutbound(value: RuleOutbound): String = value.name

    @TypeConverter
    fun toRuleOutbound(value: String): RuleOutbound = RuleOutbound.valueOf(value)
}
