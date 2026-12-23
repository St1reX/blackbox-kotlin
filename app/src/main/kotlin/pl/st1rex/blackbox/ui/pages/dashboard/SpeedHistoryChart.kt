package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.SpeedHistory
import pl.st1rex.blackbox.tracking.gps.SpeedPoint
import pl.st1rex.blackbox.ui.components.TelemetryPlot
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Plots the last minute in monotonic time without connecting missing speeds or signal outages. */
@Composable
fun SpeedHistoryChart(points: List<SpeedPoint>, nowMs: Long) {
    val colors = RikkaTheme.colors
    val end = maxOf(nowMs * 1_000_000L, points.lastOrNull()?.elapsedNs ?: 0L)
    val start = end - SpeedHistory.WINDOW_NS
    val peak = points.asSequence().filter { it.elapsedNs >= start }.mapNotNull { it.speedMps }.maxOrNull()
    val ceiling = maxOf(20, ceil((peak ?: 0f) * 3.6 / 20).toInt() * 20)
    val label = stringResource(R.string.speed_window)
    val range = if (peak == null) stringResource(R.string.chart_empty) else stringResource(R.string.speed_range, 0, ceiling)
    Canvas(
        Modifier.fillMaxWidth().height(80.dp).padding(vertical = 3.dp)
            .semantics { contentDescription = "$label · $range" },
    ) {
        if (peak == null) return@Canvas
        val plot = TelemetryPlot(size.height)
        for (point in points) {
            if (point.elapsedNs < start) continue
            val speed = point.speedMps
            if (speed == null) {
                plot.endSegment()
                continue
            }
            val current = Offset(
                size.width * (point.elapsedNs - start).toFloat() / SpeedHistory.WINDOW_NS,
                size.height * (1f - speed * 3.6f / ceiling),
            )
            plot.add(current, point.breakBefore)
        }
        plot.draw(this, colors.primary)
    }
}
