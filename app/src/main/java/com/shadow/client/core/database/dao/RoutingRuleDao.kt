package com.shadow.client.core.database.dao

import androidx.room.*
import com.shadow.client.core.database.entity.RoutingRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutingRuleDao {

    @Query("SELECT * FROM routing_rules ORDER BY sortOrder ASC")
    fun getAllRules(): Flow<List<RoutingRuleEntity>>

    @Query("SELECT * FROM routing_rules WHERE enabled = 1 ORDER BY sortOrder ASC")
    suspend fun getEnabledRules(): List<RoutingRuleEntity>

    @Query("SELECT * FROM routing_rules WHERE id = :id")
    suspend fun getRuleById(id: Long): RoutingRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: RoutingRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<RoutingRuleEntity>)

    @Update
    suspend fun updateRule(rule: RoutingRuleEntity)

    @Delete
    suspend fun deleteRule(rule: RoutingRuleEntity)

    @Query("DELETE FROM routing_rules")
    suspend fun deleteAllRules()

    @Query("UPDATE routing_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)
}
