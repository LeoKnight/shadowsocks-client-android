package com.shadow.client.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val url: String,
    val lastUpdated: Long = 0,
    val autoUpdate: Boolean = true,
    val updateIntervalHours: Int = 24,
    val serverCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)
