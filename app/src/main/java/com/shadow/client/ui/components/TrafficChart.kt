package com.shadow.client.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shadow.client.core.database.entity.TrafficEntity
import com.shadow.client.core.util.toReadableSize

/**
 * Simple line chart for traffic statistics.
 */
@Composable
fun TrafficChart(
    data: List<TrafficEntity>,
    modifier: Modifier = Modifier,
) {
    if (data.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "暂无流量数据",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val uploadColor = MaterialTheme.colorScheme.primary
    val downloadColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier) {
        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegend(color = uploadColor, label = "上传")
            Spacer(modifier = Modifier.width(24.dp))
            ChartLegend(color = downloadColor, label = "下载")
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Chart
        val reversed = data.reversed() // oldest first
        val maxValue = reversed.maxOf { maxOf(it.uploadBytes, it.downloadBytes) }.coerceAtLeast(1)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val width = size.width
            val height = size.height
            val step = if (reversed.size > 1) width / (reversed.size - 1) else width

            // Draw upload line
            if (reversed.size > 1) {
                val uploadPath = Path()
                reversed.forEachIndexed { index, traffic ->
                    val x = step * index
                    val y = height - (traffic.uploadBytes.toFloat() / maxValue * height)
                    if (index == 0) uploadPath.moveTo(x, y)
                    else uploadPath.lineTo(x, y)
                }
                drawPath(uploadPath, uploadColor, style = Stroke(width = 3f, cap = StrokeCap.Round))

                // Draw download line
                val downloadPath = Path()
                reversed.forEachIndexed { index, traffic ->
                    val x = step * index
                    val y = height - (traffic.downloadBytes.toFloat() / maxValue * height)
                    if (index == 0) downloadPath.moveTo(x, y)
                    else downloadPath.lineTo(x, y)
                }
                drawPath(downloadPath, downloadColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
            } else {
                // Single point, draw a dot
                val x = width / 2
                val uploadY = height - (reversed[0].uploadBytes.toFloat() / maxValue * height)
                val downloadY = height - (reversed[0].downloadBytes.toFloat() / maxValue * height)
                drawCircle(uploadColor, radius = 4f, center = Offset(x, uploadY))
                drawCircle(downloadColor, radius = 4f, center = Offset(x, downloadY))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Summary
        val totalUpload = data.sumOf { it.uploadBytes }
        val totalDownload = data.sumOf { it.downloadBytes }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("总上传", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(totalUpload.toReadableSize(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("总下载", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(totalDownload.toReadableSize(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ChartLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(10.dp)) {
            drawCircle(color)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
