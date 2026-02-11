package com.shadow.client.data.repository

import com.shadow.client.core.database.dao.TrafficDao
import com.shadow.client.core.database.entity.TrafficEntity
import com.shadow.client.core.util.todayDateString
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrafficRepository @Inject constructor(
    private val trafficDao: TrafficDao
) {
    fun getRecentTraffic(days: Int = 30): Flow<List<TrafficEntity>> =
        trafficDao.getRecentTraffic(days)

    suspend fun getTotalUpload(): Long = trafficDao.getTotalUpload() ?: 0L

    suspend fun getTotalDownload(): Long = trafficDao.getTotalDownload() ?: 0L

    suspend fun recordTraffic(uploadBytes: Long, downloadBytes: Long) {
        val today = todayDateString()
        val existing = trafficDao.getTrafficByDate(today)
        if (existing == null) {
            trafficDao.insertTraffic(
                TrafficEntity(
                    date = today,
                    uploadBytes = uploadBytes,
                    downloadBytes = downloadBytes,
                )
            )
        } else {
            trafficDao.addUpload(today, uploadBytes)
            trafficDao.addDownload(today, downloadBytes)
        }
    }
}
