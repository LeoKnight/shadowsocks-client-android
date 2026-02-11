package com.shadow.client.core.database.dao

import androidx.room.*
import com.shadow.client.core.database.entity.TrafficEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrafficDao {

    @Query("SELECT * FROM traffic_records ORDER BY date DESC LIMIT :limit")
    fun getRecentTraffic(limit: Int = 30): Flow<List<TrafficEntity>>

    @Query("SELECT * FROM traffic_records WHERE date = :date LIMIT 1")
    suspend fun getTrafficByDate(date: String): TrafficEntity?

    @Query("SELECT SUM(uploadBytes) as totalUpload FROM traffic_records")
    suspend fun getTotalUpload(): Long?

    @Query("SELECT SUM(downloadBytes) as totalDownload FROM traffic_records")
    suspend fun getTotalDownload(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTraffic(traffic: TrafficEntity)

    @Query("UPDATE traffic_records SET uploadBytes = uploadBytes + :bytes WHERE date = :date")
    suspend fun addUpload(date: String, bytes: Long)

    @Query("UPDATE traffic_records SET downloadBytes = downloadBytes + :bytes WHERE date = :date")
    suspend fun addDownload(date: String, bytes: Long)

    @Query("DELETE FROM traffic_records WHERE date < :beforeDate")
    suspend fun deleteOldRecords(beforeDate: String)
}
