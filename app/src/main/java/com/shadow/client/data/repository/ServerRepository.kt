package com.shadow.client.data.repository

import com.shadow.client.core.database.dao.ServerDao
import com.shadow.client.core.database.entity.ServerEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerRepository @Inject constructor(
    private val serverDao: ServerDao
) {
    fun getAllServers(): Flow<List<ServerEntity>> = serverDao.getAllServers()

    fun getSelectedServer(): Flow<ServerEntity?> = serverDao.getSelectedServer()

    fun getServersBySubscription(subscriptionId: Long): Flow<List<ServerEntity>> =
        serverDao.getServersBySubscription(subscriptionId)

    suspend fun getServerById(id: Long): ServerEntity? = serverDao.getServerById(id)

    suspend fun insertServer(server: ServerEntity): Long = serverDao.insertServer(server)

    suspend fun insertServers(servers: List<ServerEntity>): List<Long> =
        serverDao.insertServers(servers)

    suspend fun updateServer(server: ServerEntity) = serverDao.updateServer(server)

    suspend fun deleteServer(server: ServerEntity) = serverDao.deleteServer(server)

    suspend fun deleteServerById(id: Long) = serverDao.deleteServerById(id)

    suspend fun deleteServersBySubscription(subscriptionId: Long) =
        serverDao.deleteServersBySubscription(subscriptionId)

    suspend fun selectServer(id: Long) = serverDao.selectServerExclusive(id)

    suspend fun updateLatency(id: Long, latency: Int) = serverDao.updateLatency(id, latency)

    suspend fun getServerCount(): Int = serverDao.getServerCount()
}
