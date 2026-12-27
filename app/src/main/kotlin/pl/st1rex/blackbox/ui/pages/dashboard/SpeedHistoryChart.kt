package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val intervalMs = previous?.let { ((latest - it.elapsedNs) / 1_000_000L).coerceIn(1L, RecorderConfig.SAMPLE_INTERVAL_MS) }
        ?: RecorderConfig.SAMPLE_INTERVAL_MS
    val maxLag = intervalMs * 1.5f
    val edge = animateFloatAsState(
        target,
        if (connected) tween(intervalMs.toInt(), easing = LinearEasing) else snap(),
        label = "Live speed window",
    )
    val peak = remember(points, start) {
        points.asSequence().filter { it.elapsedNs >= start }.mapNotNull { it.speedMps }.maxOrNull()
    }
    val ceiling = maxOf(20, ceil((peak ?: 0f) * 3.6 / 20).toInt() * 20)
    SpeedChartFrame(ceiling.takeIf { peak != null }) {
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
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
                    val lag = if (connected) (target - edge.value).coerceIn(0f, maxLag) else 0f
                    clipRect {
                        translate(left = lag * widthPerMs) { plot.draw(this, ink) }
                    }
                }
            },
        )
    }
}

/** Keeps a stationary speed scale and quarter-minute grid outside the moving plot. */
@Composable
internal fun SpeedChartFrame(ceiling: Int?, plot: @Composable () -> Unit) {
    val label = stringResource(R.string.speed_window)
    val range = if (ceiling == null) stringResource(R.string.chart_empty) else stringResource(R.string.speed_range, 0, ceiling)
    val muted = RikkaTheme.colors.onMuted
    Row(
        Modifier.fillMaxWidth().height(100.dp).clearAndSetSemantics { contentDescription = "$label · $range" },
    ) {
        if (ceiling == null) return@Row
        Column(Modifier.width(36.dp).padding(end = 6.dp), horizontalAlignment = Alignment.End) {
            for (step in 2 downTo 0) {
                val value = ceiling * step / 2
                Box(Modifier.height(16.dp), contentAlignment = Alignment.CenterEnd) {
                    BasicText(
                        value.toString(), style = RikkaTheme.typography.muted.copy(color = muted, lineHeight = 12.sp),
                        autoSize = TextAutoSize.StepBased(8.sp, 11.sp), maxLines = 1,
                    )
                }
                if (step > 0) Box(Modifier.weight(1f), contentAlignment = Alignment.TopEnd) {
                    if (step == 2) BasicText(
                        stringResource(R.string.speed_unit),
                        style = RikkaTheme.typography.muted.copy(color = muted, lineHeight = 11.sp),
                        autoSize = TextAutoSize.StepBased(7.sp, 10.sp), maxLines = 1,
                    )
                }
            }
        }
        Box(
            Modifier.weight(1f).padding(vertical = 8.dp).fillMaxSize().drawBehind {
                val stroke = .75.dp.toPx()
                for (tick in 0..4) {
                    val y = size.height * tick / 4
                    val ink = muted.copy(alpha = if (tick % 2 == 0) .19f else .09f)
                    drawLine(ink, Offset(0f, y), Offset(size.width, y), stroke)
                }
                for (tick in 1..3) {
                    val x = size.width * tick / 4
                    drawLine(muted.copy(alpha = .09f), Offset(x, 0f), Offset(x, size.height), stroke)
                }
            },
        ) { plot() }
    }
}
