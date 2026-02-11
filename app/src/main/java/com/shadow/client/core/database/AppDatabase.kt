package com.shadow.client.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.shadow.client.core.database.converter.Converters
import com.shadow.client.core.database.dao.RoutingRuleDao
import com.shadow.client.core.database.dao.ServerDao
import com.shadow.client.core.database.dao.SubscriptionDao
import com.shadow.client.core.database.dao.TrafficDao
import com.shadow.client.core.database.entity.RoutingRuleEntity
import com.shadow.client.core.database.entity.ServerEntity
import com.shadow.client.core.database.entity.SubscriptionEntity
import com.shadow.client.core.database.entity.TrafficEntity

@Database(
    entities = [
        ServerEntity::class,
        SubscriptionEntity::class,
        RoutingRuleEntity::class,
        TrafficEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun routingRuleDao(): RoutingRuleDao
    abstract fun trafficDao(): TrafficDao

    companion object {
        const val DATABASE_NAME = "shadow_client.db"
    }
}
