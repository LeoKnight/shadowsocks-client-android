package com.shadow.client.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "traffic_records")
data class TrafficEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // yyyy-MM-dd
    val uploadBytes: Long = 0,
    val downloadBytes: Long = 0,
    val serverId: Long? = null,
)
