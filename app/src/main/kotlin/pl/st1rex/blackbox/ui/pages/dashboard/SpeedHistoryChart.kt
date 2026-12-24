package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.RecorderConfig
import pl.st1rex.blackbox.tracking.gps.SpeedHistory
import pl.st1rex.blackbox.tracking.gps.SpeedPoint
import pl.st1rex.blackbox.ui.components.TelemetryPlot
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Slides a cached path under the viewport, revealing only segments between received fixes. */
@Composable
fun SpeedHistoryChart(points: List<SpeedPoint>, nowMs: Long) {
    val ink = RikkaTheme.colors.primary
    val last = points.lastOrNull()
    val previous = points.getOrNull(points.lastIndex - 1)
    val latest = last?.elapsedNs ?: 0L
    val now = nowMs * 1_000_000L
    val fresh = now - latest < 2 * RecorderConfig.SAMPLE_INTERVAL_MS * 1_000_000L
    val end = if (fresh) latest else now
    val start = end - SpeedHistory.WINDOW_NS
    val origin = remember(points.isEmpty()) { end }
    val target = (end - origin) / 1_000_000f
    val connected = fresh && last?.speedMps != null && !last.breakBefore && previous?.speedMps != null
    val maxLag = RecorderConfig.SAMPLE_INTERVAL_MS * 1.5f
    val edge = animateFloatAsState(
        target,
        if (connected) tween(RecorderConfig.SAMPLE_INTERVAL_MS.toInt(), easing = LinearEasing) else snap(),
        label = "Live speed window",
    )
    val peak = remember(points, start) {
        points.asSequence().filter { it.elapsedNs >= start }.mapNotNull { it.speedMps }.maxOrNull()
    }
    val ceiling = maxOf(20, ceil((peak ?: 0f) * 3.6 / 20).toInt() * 20)
    val label = stringResource(R.string.speed_window)
    val range = if (peak == null) stringResource(R.string.chart_empty) else stringResource(R.string.speed_range, 0, ceiling)
    Spacer(
        Modifier.fillMaxWidth().height(80.dp).padding(vertical = 3.dp)
            .semantics { contentDescription = "$label · $range" }
            .drawWithCache {
                val plot = TelemetryPlot(size.height)
                val widthPerMs = size.width / (SpeedHistory.WINDOW_NS / 1_000_000f)
                for (point in points) {
                    val speed = point.speedMps
                    if (speed == null) {
                        plot.endSegment()
                        continue
                    }
                    val x = size.width * (point.elapsedNs - start).toFloat() / SpeedHistory.WINDOW_NS
                    val y = size.height * (1f - speed * 3.6f / ceiling)
                    plot.add(Offset(x, y), point.breakBefore)
                }
                plot.endSegment()
                onDrawBehind {
                    if (peak == null) return@onDrawBehind
                    val lag = if (connected) (target - edge.value).coerceIn(0f, maxLag) else 0f
                    clipRect {
                        translate(left = lag * widthPerMs) { plot.draw(this, ink) }
                    }
                }
            },
    )
}
