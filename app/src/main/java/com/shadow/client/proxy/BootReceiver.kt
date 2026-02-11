package com.shadow.client.proxy

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.shadow.client.core.datastore.AppPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var appPreferences: AppPreferences

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON") {
            return
        }

        val autoConnect = runBlocking { appPreferences.autoConnect.first() }
        if (!autoConnect) {
            Log.i("BootReceiver", "Auto-connect disabled, skipping")
            return
        }

        Log.i("BootReceiver", "Boot completed, auto-connect enabled - starting VPN")
        // The actual connection will be initiated when the user opens the app
        // or can be handled via a WorkManager one-time task
    }
}
