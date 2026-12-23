package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.SpeedHistory
import pl.st1rex.blackbox.tracking.gps.SpeedPoint
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Plots the last minute in monotonic time without connecting missing speeds or signal outages. */
@Composable
fun SpeedHistoryChart(points: List<SpeedPoint>, nowMs: Long) {
    val colors = RikkaTheme.colors
    val end = maxOf(nowMs * 1_000_000L, points.lastOrNull()?.elapsedNs ?: 0L)
    val start = end - SpeedHistory.WINDOW_NS
    val peak = points.maxOfOrNull { if (it.elapsedNs >= start) it.speedMps ?: 0f else 0f } ?: 0f
    val ceiling = maxOf(20, ceil(peak * 3.6 / 20).toInt() * 20)
    BasicText(
        stringResource(R.string.speed_range, 0, ceiling),
        style = RikkaTheme.typography.small.copy(color = colors.onMuted),
    )
    Canvas(Modifier.fillMaxWidth().height(80.dp).padding(vertical = 3.dp)) {
        for (line in 0..4) {
            val y = line * size.height / 4
            drawLine(colors.border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        var previous: Offset? = null
        for (point in points) {
            if (point.elapsedNs < start) continue
            val speed = point.speedMps
            if (speed == null) {
                previous = null
                continue
            }
            val current = Offset(
                size.width * (point.elapsedNs - start).toFloat() / SpeedHistory.WINDOW_NS,
                size.height * (1f - speed * 3.6f / ceiling),
            )
            val last = previous
            if (last == null || point.breakBefore) {
                drawCircle(colors.primary, 2.dp.toPx(), current)
            } else {
                drawLine(colors.primary, last, current, 2.dp.toPx())
            }
            previous = current
        }
    }
}
