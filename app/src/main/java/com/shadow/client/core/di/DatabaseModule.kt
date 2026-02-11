package com.shadow.client.core.di

import android.content.Context
import androidx.room.Room
import com.shadow.client.core.database.AppDatabase
import com.shadow.client.core.database.dao.RoutingRuleDao
import com.shadow.client.core.database.dao.ServerDao
import com.shadow.client.core.database.dao.SubscriptionDao
import com.shadow.client.core.database.dao.TrafficDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    fun provideServerDao(database: AppDatabase): ServerDao = database.serverDao()

    @Provides
    fun provideSubscriptionDao(database: AppDatabase): SubscriptionDao = database.subscriptionDao()

    @Provides
    fun provideRoutingRuleDao(database: AppDatabase): RoutingRuleDao = database.routingRuleDao()

    @Provides
    fun provideTrafficDao(database: AppDatabase): TrafficDao = database.trafficDao()
}
