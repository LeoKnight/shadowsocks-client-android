package com.shadow.client.proxy

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Binder
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.shadow.client.MainActivity
import com.shadow.client.ShadowApp
import com.shadow.client.core.model.ConnectionState
import com.shadow.client.core.util.toReadableSize
import com.shadow.client.core.util.toSpeedString
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class ShadowVpnService : VpnService() {

    companion object {
        private const val TAG = "ShadowVpnService"
        private const val VPN_MTU = 9000
        private const val NOTIFICATION_ID = 1

        const val ACTION_START = "com.shadow.client.START_VPN"
        const val ACTION_STOP = "com.shadow.client.STOP_VPN"
        const val EXTRA_CONFIG = "config_json"

        // Static state for UI binding
        private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
        val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

        private val _uploadSpeed = MutableStateFlow(0L)
        val uploadSpeed: StateFlow<Long> = _uploadSpeed.asStateFlow()

        private val _downloadSpeed = MutableStateFlow(0L)
        val downloadSpeed: StateFlow<Long> = _downloadSpeed.asStateFlow()

        private val _totalUpload = MutableStateFlow(0L)
        val totalUpload: StateFlow<Long> = _totalUpload.asStateFlow()

        private val _totalDownload = MutableStateFlow(0L)
        val totalDownload: StateFlow<Long> = _totalDownload.asStateFlow()
    }

    @Inject
    lateinit var singBoxManager: SingBoxManager

    private var vpnInterface: ParcelFileDescriptor? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var trafficJob: Job? = null

    inner class LocalBinder : Binder() {
        fun getService(): ShadowVpnService = this@ShadowVpnService
    }

    private val binder = LocalBinder()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val configJson = intent.getStringExtra(EXTRA_CONFIG)
                if (configJson != null) {
                    startVpn(configJson)
                }
            }
            ACTION_STOP -> stopVpn()
        }
        return START_STICKY
    }

    private fun startVpn(configJson: String) {
        serviceScope.launch {
            try {
                _connectionState.value = ConnectionState.CONNECTING

                // Start foreground service
                startForeground(NOTIFICATION_ID, createNotification("正在连接..."))

                // Establish VPN interface
                vpnInterface = establishVpn()
                if (vpnInterface == null) {
                    Log.e(TAG, "Failed to establish VPN interface")
                    _connectionState.value = ConnectionState.DISCONNECTED
                    stopSelf()
                    return@launch
                }

                // Start sing-box core
                val result = singBoxManager.start(configJson)
                if (result.isSuccess) {
                    _connectionState.value = ConnectionState.CONNECTED
                    updateNotification("已连接")
                    startTrafficMonitor()
                    Log.i(TAG, "VPN connected successfully")
                } else {
                    Log.e(TAG, "Failed to start sing-box: ${result.exceptionOrNull()?.message}")
                    _connectionState.value = ConnectionState.DISCONNECTED
                    vpnInterface?.close()
                    vpnInterface = null
                    stopSelf()
                }
            } catch (e: Exception) {
                Log.e(TAG, "VPN start failed", e)
                _connectionState.value = ConnectionState.DISCONNECTED
                stopSelf()
            }
        }
    }

    private fun stopVpn() {
        serviceScope.launch {
            try {
                _connectionState.value = ConnectionState.DISCONNECTING
                trafficJob?.cancel()

                singBoxManager.stop()

                vpnInterface?.close()
                vpnInterface = null

                _connectionState.value = ConnectionState.DISCONNECTED
                _uploadSpeed.value = 0
                _downloadSpeed.value = 0

                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            } catch (e: Exception) {
                Log.e(TAG, "VPN stop failed", e)
                _connectionState.value = ConnectionState.DISCONNECTED
                stopSelf()
            }
        }
    }

    private fun establishVpn(): ParcelFileDescriptor? {
        return try {
            Builder()
                .setSession("Shadow Client")
                .setMtu(VPN_MTU)
                .addAddress("172.19.0.1", 30)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .addDnsServer("8.8.8.8")
                .addDisallowedApplication(packageName) // Don't proxy ourselves
                .establish()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to establish VPN interface", e)
            null
        }
    }

    private fun startTrafficMonitor() {
        trafficJob = serviceScope.launch {
            var lastUpload = 0L
            var lastDownload = 0L

            while (isActive) {
                delay(1000)

                val currentUpload = singBoxManager.totalUpload.value
                val currentDownload = singBoxManager.totalDownload.value

                _uploadSpeed.value = currentUpload - lastUpload
                _downloadSpeed.value = currentDownload - lastDownload
                _totalUpload.value = currentUpload
                _totalDownload.value = currentDownload

                lastUpload = currentUpload
                lastDownload = currentDownload

                // Update notification with speed
                if (_connectionState.value == ConnectionState.CONNECTED) {
                    val upSpeed = _uploadSpeed.value.toSpeedString()
                    val downSpeed = _downloadSpeed.value.toSpeedString()
                    updateNotification("↑ $upSpeed  ↓ $downSpeed")
                }
            }
        }
    }

    private fun createNotification(content: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ShadowApp.CHANNEL_VPN)
            .setContentTitle("Shadow Client")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification(content: String) {
        val notification = createNotification(content)
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
