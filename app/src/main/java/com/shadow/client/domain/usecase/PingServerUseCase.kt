package com.shadow.client.domain.usecase

import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.data.repository.ServerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tests latency to proxy servers via TCP handshake.
 */
@Singleton
class PingServerUseCase @Inject constructor(
    private val serverRepository: ServerRepository
) {
    /**
     * Ping a single server and update its latency in the database.
     * Returns the latency in ms, or -1 if failed.
     */
    suspend fun ping(server: ServerEntity): Int = withContext(Dispatchers.IO) {
        try {
            val socket = Socket()
            val startTime = System.currentTimeMillis()

            socket.connect(
                InetSocketAddress(server.host, server.port),
                5000 // 5 second timeout
            )

            val latency = (System.currentTimeMillis() - startTime).toInt()
            socket.close()

            // Update in database
            serverRepository.updateLatency(server.id, latency)
            latency
        } catch (e: Exception) {
            serverRepository.updateLatency(server.id, -1)
            -1
        }
    }

    /**
     * Ping all servers and update their latencies.
     * Returns a map of server ID to latency.
     */
    suspend fun pingAll(servers: List<ServerEntity>): Map<Long, Int> {
        val results = mutableMapOf<Long, Int>()
        for (server in servers) {
            results[server.id] = ping(server)
        }
        return results
    }
}
