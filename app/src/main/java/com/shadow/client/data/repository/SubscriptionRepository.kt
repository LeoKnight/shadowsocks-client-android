package com.shadow.client.data.repository

import android.util.Base64
import com.shadow.client.core.database.dao.ServerDao
import com.shadow.client.core.database.dao.SubscriptionDao
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.database.entity.SubscriptionEntity
import com.shadow.client.core.util.LinkParser
import com.shadow.client.data.remote.SubscriptionApi
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionRepository @Inject constructor(
    private val subscriptionDao: SubscriptionDao,
    private val serverDao: ServerDao,
    private val subscriptionApi: SubscriptionApi,
) {
    fun getAllSubscriptions(): Flow<List<SubscriptionEntity>> =
        subscriptionDao.getAllSubscriptions()

    suspend fun getSubscriptionById(id: Long): SubscriptionEntity? =
        subscriptionDao.getSubscriptionById(id)

    suspend fun insertSubscription(subscription: SubscriptionEntity): Long =
        subscriptionDao.insertSubscription(subscription)

    suspend fun updateSubscription(subscription: SubscriptionEntity) =
        subscriptionDao.updateSubscription(subscription)

    suspend fun deleteSubscription(id: Long) {
        serverDao.deleteServersBySubscription(id)
        subscriptionDao.deleteSubscriptionById(id)
    }

    suspend fun syncSubscription(subscriptionId: Long): Result<Int> {
        return try {
            val subscription = subscriptionDao.getSubscriptionById(subscriptionId)
                ?: return Result.failure(Exception("订阅不存在"))

            val response = subscriptionApi.fetchSubscription(subscription.url)
            if (!response.isSuccessful) {
                return Result.failure(Exception("HTTP ${response.code()}"))
            }

            val body = response.body()?.string()
                ?: return Result.failure(Exception("空响应"))

            // Try Base64 decode first
            val content = try {
                val decoded = Base64.decode(body.trim(), Base64.DEFAULT)
                String(decoded)
            } catch (e: Exception) {
                body // Already plain text
            }

            val servers = LinkParser.parseMultiple(content)
            if (servers.isEmpty()) {
                return Result.failure(Exception("未解析到有效节点"))
            }

            // Delete old servers for this subscription
            serverDao.deleteServersBySubscription(subscriptionId)

            // Insert new servers
            val serversWithSub = servers.mapIndexed { index, server ->
                server.copy(
                    subscriptionId = subscriptionId,
                    sortOrder = index
                )
            }
            serverDao.insertServers(serversWithSub)

            // Update subscription metadata
            subscriptionDao.updateSubscriptionStatus(
                id = subscriptionId,
                timestamp = System.currentTimeMillis(),
                count = serversWithSub.size
            )

            Result.success(serversWithSub.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAutoUpdateSubscriptions(): List<SubscriptionEntity> =
        subscriptionDao.getAutoUpdateSubscriptions()
}
