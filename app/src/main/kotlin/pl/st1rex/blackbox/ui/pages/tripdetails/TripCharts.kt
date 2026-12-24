package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TelemetryPlot
import pl.st1rex.blackbox.ui.components.satinClick
import pl.st1rex.blackbox.ui.components.satinSelect
import pl.st1rex.blackbox.ui.theme.instrumentSpectrum
import pl.st1rex.blackbox.ui.theme.surfaceGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the two synchronized plots together or gives one metric the full Atlas width. */
@Composable
internal fun TripCharts(details: TripDetails, timeline: TripTimeline, atlas: Boolean) {
    var altitude by rememberSaveable { mutableStateOf(details.speed.empty) }
    val panel = if (atlas) Modifier else Modifier.background(surfaceGradient, RoundedCornerShape(20.dp))
    Column(Modifier.fillMaxWidth()) {
        TimeControls(details, timeline)
        Column(panel.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            if (atlas) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric(details.speed, timeline, Modifier.weight(1f), !altitude) { altitude = false }
                    Metric(details.altitude, timeline, Modifier.weight(1f), altitude) { altitude = true }
                }
                Crossfade(altitude, animationSpec = tween(SatinMotion.RESPONSE), label = "Atlas metric") { higher ->
                    Plot(if (higher) details.altitude else details.speed, details.gaps, timeline, atlas = true)
                }
            } else {
                Metric(details.speed, timeline, Modifier.fillMaxWidth())
                Plot(details.speed, details.gaps, timeline)
                Metric(details.altitude, timeline, Modifier.fillMaxWidth())
                Plot(details.altitude, details.gaps, timeline)
            }
            AxisLabels(timeline)
        }
        if (!atlas && timeline.minimum < 1) {
            Box(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Plot(if (details.speed.empty) details.altitude else details.speed, details.gaps, timeline, overview = true)
            }
        }
    }
}

/** Shows the selected time, the current or upcoming gap and a compact zoom control. */
@Composable
private fun TimeControls(details: TripDetails, timeline: TripTimeline) {
    val scope = rememberCoroutineScope()
    val colors = RikkaTheme.colors
    val sample = timeline.point
    val stops = details.analysis.stops
    val index = if (sample == null) -1 else stops.binarySearchBy(sample.elapsedNs) { it.point.elapsedNs }
    val stop = stops.getOrNull(if (index >= 0) index else -index - 2)
    val stopped = sample != null && stop != null && sample.elapsedNs - stop.point.elapsedNs <= stop.durationNs
    val gaps = details.gaps
    val cursor = timeline.cursor
    val next = gaps.binarySearchBy(cursor) { it.end }
    val gapIndex = if (next < 0) -next - 1 else next + 1
    val gap = gaps.getOrNull(gapIndex) ?: gaps.firstOrNull()
    val caption = RikkaTheme.typography.muted.copy(letterSpacing = 0.sp)
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InstrumentIcon(Symbol.TIME, colors.primary, Modifier.size(18.dp))
            BasicText(timeline.label(cursor), style = RikkaTheme.typography.large.copy(
                color = colors.onBackground, fontSize = 23.sp, lineHeight = 28.sp,
            ))
        }
        if (stopped) {
            BasicText(stringResource(R.string.trip_stopped), Modifier.align(Alignment.CenterVertically),
                style = caption.copy(color = colors.success))
        } else if (gap != null) {
            Box(
                Modifier.heightIn(min = 48.dp).satinClick(label = stringResource(R.string.chart_next_gap)) {
                    timeline.interrupt()
                    val target = if (sample == null) gaps.getOrNull(gapIndex + 1) ?: gaps.first() else gap
                    timeline.seek(target.start + target.width / 2)
                }.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    stringResource(R.string.chart_gap, timeline.label(gap.width).removePrefix("0")),
                    style = caption.copy(color = colors.warning),
                )
            }
        }
        if (timeline.minimum < 1) {
            val width = timeline.window.width
            Row(Modifier.align(Alignment.CenterVertically).clip(CircleShape).background(colors.surface)) {
                ZoomButton("−", R.string.chart_zoom_out, width < 1) { timeline.zoom(scope, 0.5) }
                ZoomButton("${(1 / width).roundToInt()}×", R.string.chart_reset, width < 1) {
                    timeline.zoom(scope, width)
                }
                ZoomButton("+", R.string.chart_zoom_in, width > timeline.minimum) { timeline.zoom(scope, 2.0) }
            }
        }
    }
}

/** Keeps the scale centred between the two zoom actions. */
@Composable
private fun ZoomButton(text: String, description: Int, enabled: Boolean, click: () -> Unit) {
    val label = stringResource(description)
    val scale = description == R.string.chart_reset
    Box(
        Modifier.size(42.dp, 44.dp).semantics { contentDescription = label }
            .satinClick(enabled = enabled, onClick = click),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = RikkaTheme.typography.small.copy(
            color = if (enabled && !scale) RikkaTheme.colors.onSurface else RikkaTheme.colors.onMuted,
            fontSize = if (scale) 12.sp else 20.sp,
        ))
    }
}

/** Pairs a compact icon and caption with a prominent reading and a quiet unit. */
@Composable
private fun Metric(
    series: ChartSeries,
    timeline: TripTimeline,
    modifier: Modifier,
    active: Boolean = false,
    select: (() -> Unit)? = null,
) {
    val colors = RikkaTheme.colors
    val title = stringResource(if (series.altitude) R.string.gps_altitude else R.string.chart_speed)
    val value = timeline.point?.let(series::measurement)
    val caption = RikkaTheme.typography.muted.copy(color = colors.onMuted, letterSpacing = 0.sp)
    val label: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            InstrumentIcon(
                if (series.altitude) Symbol.MOUNTAIN else Symbol.DIAL,
                if (series.altitude) instrumentSpectrum.first() else colors.primary,
                Modifier.size(17.dp),
            )
            BasicText(title, style = caption.copy(fontSize = 13.sp))
        }
    }
    val reading: @Composable () -> Unit = {
        if (series.empty) BasicText(stringResource(R.string.chart_empty), style = caption)
        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(value?.roundToInt()?.toString() ?: "—", style = RikkaTheme.typography.large.copy(
                color = colors.onSurface, fontSize = 22.sp, lineHeight = 26.sp,
            ))
            BasicText(if (series.altitude) "m" else stringResource(R.string.speed_unit), style = caption)
        }
    }
    if (select == null) {
        FlowRow(
            modifier.heightIn(min = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.align(Alignment.CenterVertically)) { label() }
            Box(Modifier.align(Alignment.CenterVertically)) { reading() }
        }
    } else {
        val tint by animateColorAsState(if (active) colors.secondary else colors.surface, tween(SatinMotion.RESPONSE), label = "Metric")
        Column(
            modifier.background(tint, RikkaTheme.shapes.lg)
                .satinSelect(active, Role.Tab, onClick = select).padding(10.dp),
        ) {
            label()
            reading()
        }
    }
}

/** Reduces the number of ticks for long journeys and large fonts. */
@Composable
private fun AxisLabels(timeline: TripTimeline) {
    val style = RikkaTheme.typography.muted.copy(color = RikkaTheme.colors.onMuted, fontSize = 11.sp, letterSpacing = 0.sp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val window = timeline.window
        val last = timeline.label(window.end)
        val tickWidth = if (last.length > 5) 62.dp else 40.dp
        val available = maxWidth / (tickWidth * LocalDensity.current.fontScale)
        val count = when {
            timeline.visibleSeconds < 1 -> 0
            available >= 5 && timeline.visibleSeconds >= 4 -> 4
            available >= 3 && timeline.visibleSeconds >= 2 -> 2
            else -> 1
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0..count) {
                BasicText(timeline.label(window.start + i * window.width / count.coerceAtLeast(1)), style = style)
            }
        }
    }
}

/** Caches paths across cursor updates and clips the neighbours of a zoomed interval. */
@Composable
private fun Plot(
    series: ChartSeries,
    gaps: List<TimeWindow>,
    timeline: TripTimeline,
    overview: Boolean = false,
    atlas: Boolean = false,
) {
    val colors = RikkaTheme.colors
    val scope = rememberCoroutineScope()
    val title = stringResource(when {
        overview -> R.string.chart_overview
        series.altitude -> R.string.gps_altitude
        else -> R.string.chart_speed
    })
    val ink = if (series.altitude) instrumentSpectrum.first() else colors.primary
    Box(
        Modifier.fillMaxWidth().height(if (overview) 48.dp else 84.dp)
            .semantics { contentDescription = title }
            .chartGestures(timeline, scope, overview, atlas)
            .drawWithCache {
                val window = if (overview) TimeWindow() else timeline.window
                val inset = 8.dp.toPx()
                val bottom = if (series.altitude) series.low else 0.0
                val plot = TelemetryPlot(size.height - inset)
                /** Uses a stable vertical scale across every zoom level. */
                fun offset(time: Double, value: Double): Offset {
                    val ratio = if (series.high == bottom) 0.5 else (value - bottom) / (series.high - bottom)
                    return Offset(window.position(time).toFloat() * size.width, inset + (1f - ratio.toFloat()) * (size.height - 2 * inset))
                }
                for (p in series.visible(window)) plot.add(offset(p.time, p.value), p.startsLine)
                plot.endSegment()
                val visibleGaps = gaps.filter { it.end >= window.start && it.start <= window.end }
                onDrawBehind {
                    clipRect {
                        if (!overview && !series.empty) {
                            for (i in 0..2) {
                                val y = inset + i * (size.height - 2 * inset) / 2
                                drawLine(colors.border.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                            }
                        }
                        visibleGaps.forEach { gap ->
                            drawRect(colors.warning.copy(alpha = 0.09f),
                                Offset(window.position(gap.start).toFloat() * size.width, 0f),
                                Size((gap.width / window.width * size.width).toFloat().coerceAtLeast(1f), size.height))
                        }
                        plot.draw(this, if (overview) ink.copy(alpha = 0.55f) else ink)
                        val cursor = timeline.cursor
                        val x = (window.position(cursor).toFloat() * size.width).coerceIn(0f, size.width)
                        val color = if (timeline.point == null) colors.warning else colors.onSurface
                        drawLine(color.copy(alpha = 0.72f), Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
                        if (overview) {
                            val start = timeline.window.start.toFloat() * size.width
                            val end = timeline.window.end.toFloat() * size.width
                            val shade = colors.background.copy(alpha = 0.65f)
                            drawRect(shade, size = Size(start, size.height))
                            drawRect(shade, Offset(end, 0f), Size(size.width - end, size.height))
                            val radius = CornerRadius(8.dp.toPx())
                            val top = Offset(start, 3.dp.toPx())
                            val area = Size(end - start, size.height - 6.dp.toPx())
                            drawRoundRect(ink.copy(alpha = 0.1f), top, area, radius)
                            drawRoundRect(ink.copy(alpha = 0.6f), top, area, radius, style = Stroke(1.dp.toPx()))
                            val inset = minOf(5.dp.toPx(), (end - start) / 3)
                            for (edge in listOf(start + inset, end - inset)) {
                                drawLine(ink, Offset(edge, size.height * 0.37f), Offset(edge, size.height * 0.63f), 2.dp.toPx())
                            }
                        } else {
                            timeline.point?.let(series::measurement)?.let { value ->
                                val center = offset(cursor, value)
                                drawCircle(ink.copy(alpha = 0.25f), 9.dp.toPx(), center)
                                drawCircle(colors.onSurface, 5.dp.toPx(), center)
                                drawCircle(ink, 3.dp.toPx(), center)
                            }
                        }
                    }
                }
            },
    ) {
        if (!overview && !series.empty) {
            val unit = if (series.altitude) "m" else stringResource(R.string.speed_unit)
            val style = RikkaTheme.typography.muted.copy(color = colors.onMuted, fontSize = 11.sp, lineHeight = 14.sp)
            val badge = Modifier.background(colors.background.copy(alpha = 0.78f), RoundedCornerShape(5.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
            BasicText("${series.high.roundToInt()} $unit", Modifier.align(Alignment.TopStart).then(badge), style = style)
            if (series.altitude && series.low.roundToInt() != series.high.roundToInt()) {
                BasicText("${series.low.roundToInt()} $unit", Modifier.align(Alignment.BottomStart).then(badge), style = style)
            }
        }
    }
}
