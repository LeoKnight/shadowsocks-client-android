package com.shadow.client.proxy

import com.shadow.client.data.repository.TrafficRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Periodically saves traffic stats to the database.
 */
@Singleton
class TrafficMonitor @Inject constructor(
    private val trafficRepository: TrafficRepository,
    private val singBoxManager: SingBoxManager,
) {
    private var monitorJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private var lastUpload = 0L
    private var lastDownload = 0L

    fun start() {
        stop()
        lastUpload = 0L
        lastDownload = 0L

        monitorJob = scope.launch {
            while (isActive) {
                delay(60_000) // Save every 60 seconds

                val currentUpload = singBoxManager.totalUpload.value
                val currentDownload = singBoxManager.totalDownload.value

                val deltaUpload = currentUpload - lastUpload
                val deltaDownload = currentDownload - lastDownload

                if (deltaUpload > 0 || deltaDownload > 0) {
                    trafficRepository.recordTraffic(deltaUpload, deltaDownload)
                    lastUpload = currentUpload
                    lastDownload = currentDownload
                }
            }
        }
    }

    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
    }
}
