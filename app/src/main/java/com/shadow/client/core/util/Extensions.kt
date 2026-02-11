package com.shadow.client.core.util

import java.text.SimpleDateFormat
import java.util.*

fun Long.toReadableSize(): String {
    if (this <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(this.toDouble()) / Math.log10(1024.0)).toInt()
    val index = digitGroups.coerceIn(0, units.size - 1)
    return String.format("%.1f %s", this / Math.pow(1024.0, index.toDouble()), units[index])
}

fun Long.toSpeedString(): String {
    return "${toReadableSize()}/s"
}

fun Long.toDateString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(this))
}

fun Long.toDateTimeString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(this))
}

fun todayDateString(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date())
}

fun Int.toLatencyColor(): androidx.compose.ui.graphics.Color {
    return when {
        this < 0 -> com.shadow.client.ui.theme.Disconnected
        this < 200 -> com.shadow.client.ui.theme.PingGood
        this < 500 -> com.shadow.client.ui.theme.PingMedium
        else -> com.shadow.client.ui.theme.PingBad
    }
}

fun Int.toLatencyString(): String {
    return if (this < 0) "超时" else "${this}ms"
}
