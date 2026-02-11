package com.shadow.client

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ShadowApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        val vpnChannel = NotificationChannel(
            CHANNEL_VPN,
            "VPN 连接",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "VPN 连接状态通知"
            setShowBadge(false)
        }

        val updateChannel = NotificationChannel(
            CHANNEL_UPDATE,
            "订阅更新",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "订阅自动更新通知"
        }

        manager.createNotificationChannel(vpnChannel)
        manager.createNotificationChannel(updateChannel)
    }

    companion object {
        const val CHANNEL_VPN = "vpn_channel"
        const val CHANNEL_UPDATE = "update_channel"
    }
}
