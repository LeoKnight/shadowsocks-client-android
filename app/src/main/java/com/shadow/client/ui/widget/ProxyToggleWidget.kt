package com.shadow.client.ui.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.shadow.client.core.model.ConnectionState
import com.shadow.client.proxy.ShadowVpnService

class ProxyToggleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val isConnected = ShadowVpnService.connectionState.value == ConnectionState.CONNECTED
        val serverName = "Shadow Client"

        provideContent {
            WidgetContent(isConnected = isConnected, serverName = serverName)
        }
    }

    @Composable
    private fun WidgetContent(isConnected: Boolean, serverName: String) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(16.dp)
                .clickable(actionRunCallback<ToggleAction>()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Status icon
            Text(
                text = if (isConnected) "🟢" else "⚪",
                style = TextStyle(fontSize = androidx.compose.ui.unit.TextUnit.Unspecified),
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            Text(
                text = if (isConnected) "已连接" else "未连接",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                ),
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = serverName,
                style = TextStyle(
                    fontWeight = FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
    }
}

class ToggleAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val currentState = ShadowVpnService.connectionState.value
        val action = if (currentState == ConnectionState.CONNECTED) {
            ShadowVpnService.ACTION_STOP
        } else {
            ShadowVpnService.ACTION_START
        }

        val intent = Intent(context, ShadowVpnService::class.java).apply {
            this.action = action
        }

        if (currentState != ConnectionState.CONNECTED) {
            // Can't start VPN from widget without permission, open app instead
            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } else {
            context.startService(intent)
        }

        // Update widget
        ProxyToggleWidget().update(context, glanceId)
    }
}

class ProxyToggleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProxyToggleWidget()
}
