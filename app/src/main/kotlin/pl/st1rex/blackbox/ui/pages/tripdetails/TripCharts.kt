package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.domain.analysis.RoutePoint
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.formatDuration
import zed.rainxch.rikkaui.foundation.RikkaTheme

internal data class ChartPoint(val x: Float, val value: Double, val startsLine: Boolean)

/** Preserves extrema in chronological order and starts a fresh bucket after each gap. */
internal fun reduceSeries(points: List<RoutePoint>, altitude: Boolean): List<ChartPoint> {
    if (points.isEmpty()) return emptyList()
    val first = points.first().elapsedNs
    val span = (points.last().elapsedNs - first).coerceAtLeast(1)
    val result = mutableListOf<ChartPoint>()
    val bucket = mutableListOf<ChartPoint>()
    var start = true

    /** Emits up to four representative points per horizontal interval. */
    fun flush() {
        if (bucket.isEmpty()) return
        val selected = listOf(bucket.first(), bucket.minBy { it.value }, bucket.maxBy { it.value }, bucket.last())
        result.addAll(selected.distinct().sortedBy { it.x })
        bucket.clear()
    }

    for (point in points) {
        val value = if (altitude) point.altitudeMeters else point.speedMps?.times(3.6)
        if (value == null || point.segmentSpeedMps == null) {
            flush()
            start = true
        }
        if (value == null) continue
        val x = (point.elapsedNs - first).toFloat() / span
        if (bucket.isNotEmpty() && (x * 400).toInt() != (bucket.first().x * 400).toInt()) flush()
        bucket.add(ChartPoint(x, value, start))
        start = false
    }
    flush()
    return result
}

/** Uses a common elapsed-time axis and leaves missing measurements blank. */
@Composable
internal fun TripChart(series: List<ChartPoint>, spanMs: Long, altitude: Boolean) {
    val colors = RikkaTheme.colors
    val caption = RikkaTheme.typography.small.copy(color = colors.onMuted)
    InstrumentCard(Modifier.fillMaxWidth()) {
        val title = if (altitude) R.string.gps_altitude else R.string.speed
        BasicText(stringResource(title), style = RikkaTheme.typography.large.copy(color = colors.onSurface))
        if (series.isEmpty()) {
            BasicText(stringResource(R.string.chart_empty), style = caption)
            return@InstrumentCard
        }
        val low = series.minOf { it.value }
        val high = series.maxOf { it.value }
        val bottom = if (altitude) low else 0.0
        val unit = if (altitude) "m" else stringResource(R.string.speed_unit)
        BasicText(stringResource(R.string.chart_range, low, high, unit), style = caption)
        Canvas(Modifier.fillMaxWidth().height(116.dp)) {
            val inset = 3.dp.toPx()
            val height = size.height - 2 * inset
            for (i in 0..4) {
                val y = inset + i * height / 4
                drawLine(colors.border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            var previous: Offset? = null
            for (point in series) {
                val ratio = if (bottom == high) 0.5f else ((point.value - bottom) / (high - bottom)).toFloat()
                val current = Offset(point.x * size.width, inset + (1f - ratio) * height)
                val last = previous
                if (last == null || point.startsLine) drawCircle(colors.primary, 2.dp.toPx(), current)
                else drawLine(colors.primary, last, current, 2.dp.toPx())
                previous = current
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(formatDuration(0), style = caption)
            BasicText(formatDuration(spanMs), style = caption)
        }
    }
}
