package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripIconButton
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.placeLabel
import pl.st1rex.blackbox.ui.components.satinClick
import pl.st1rex.blackbox.ui.components.speedLabel
import pl.st1rex.blackbox.ui.components.tripDurationLabel
import pl.st1rex.blackbox.ui.theme.instrumentSpectrum
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val time = DateTimeFormatter.ofPattern("HH:mm:ss")
private val nextDay = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")

/** Loads statistics only while the corresponding lazy list item is composed. */
@Composable
private fun <T> summaryResult(key: Any, load: suspend () -> T): Result<T>? {
    val result by produceState<Result<T>?>(null, key) {
        value = null
        value = try {
            Result.success(load())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    return result
}

/** Shows totals and measured distance shares for the selected day. */
@Composable
internal fun DayCard(trips: List<CompletedTrip>, summaries: HistorySummaries) {
    val result = summaryResult(trips) { summaries.day(trips) }
    val totals = result?.getOrNull()
    val colors = RikkaTheme.colors
    val type = RikkaTheme.typography
    val gap = RikkaTheme.spacing
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap.sm)) {
        BasicText(
            stringResource(R.string.history_day_summary),
            style = type.small.copy(color = colors.onMuted),
        )
        val distance = when {
            result == null -> "…"
            totals == null -> stringResource(R.string.storage_failed)
            else -> distanceLabel(totals.meters)
        }
        Crossfade(distance, animationSpec = tween(SatinMotion.RESPONSE), label = "Daily distance") { text ->
            BasicText(
                text,
                style = type.h2.copy(color = colors.onBackground),
                autoSize = TextAutoSize.StepBased(18.sp, 48.sp),
                maxLines = 1,
            )
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val duration = totals?.durationMs?.let(::formatDuration) ?: "—"
            BasicText(stringResource(R.string.history_day_time, duration), style = type.small.copy(color = colors.onSurface))
            BasicText(stringResource(R.string.history_day, trips.size), style = type.small.copy(color = colors.onMuted))
        }
        if (totals != null && (totals.meters ?: 0.0) > 0) {
            DistanceStrip(totals)
        }
        if (totals?.partial == true) {
            StatusLight(stringResource(R.string.history_partial), colors.warning, Symbol.ALERT)
        }
    }
}

/** Scales only measured distances and preserves trip order, including missing entries. */
@Composable
private fun DistanceStrip(summary: DaySummary) {
    val total = summary.meters ?: return
    val reveal = remember(summary) { Animatable(0f) }
    LaunchedEffect(reveal) { reveal.animateTo(1f, tween(SatinMotion.REVEAL)) }
    val description = stringResource(R.string.history_distribution)
    Canvas(Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription = description }) {
        clipRect(right = size.width * reveal.value) {
            var meters = 0.0
            summary.distances.forEachIndexed { index, distance ->
                if (distance == null || distance <= 0.0) return@forEachIndexed
                val left = (meters / total).toFloat() * size.width
                meters += distance
                val width = (distance / total).toFloat() * size.width
                val inset = minOf(1.dp.toPx(), width * 0.05f)
                drawRoundRect(
                    instrumentSpectrum[index % instrumentSpectrum.size],
                    Offset(left + inset, 0f), Size(width - 2 * inset, size.height), CornerRadius(size.height / 2),
                )
            }
        }
    }
}

/** Opens details from the timeline row while keeping trash actions independently accessible. */
@Composable
internal fun HistoryTripCard(
    trip: CompletedTrip,
    zone: ZoneId,
    index: Int,
    summaries: HistorySummaries,
    onOpen: () -> Unit,
    onMove: () -> Unit,
) {
    val result = summaryResult(trip.id) { summaries.trip(trip) }
    val summary = result?.getOrNull()
    val stats = summary?.stats
    val colors = RikkaTheme.colors
    val type = RikkaTheme.typography
    val gap = RikkaTheme.spacing
    val start = Instant.ofEpochMilli(trip.startedAtUtcMs).atZone(zone)
    val end = Instant.ofEpochMilli(trip.endedAtUtcMs).atZone(zone)
    val endLabel = when {
        trip.interrupted || stats?.inconsistentClock == true -> "—"
        start.toLocalDate() == end.toLocalDate() -> time.format(end)
        else -> nextDay.format(end)
    }
    val departure = placeLabel(summary?.takeIf { it.arrival != null }?.departure)
    val arrival = placeLabel(summary?.arrival)
    val hours = "${time.format(start)} – $endLabel"
    val route = if (departure != null || arrival != null) {
        stringResource(R.string.route_places, departure ?: "—", arrival ?: "—")
    } else null
    val open = stringResource(R.string.view_trip)
    val interrupted = trip.interrupted || (summary?.gaps ?: 0) > 0
    Row(
        Modifier.fillMaxWidth().drawBehind {
            drawLine(colors.borderSubtle, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx())
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).satinClick(label = open, onClick = onOpen)
                .padding(vertical = gap.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap.sm),
        ) {
            TimelineMark(interrupted, index)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap.xs)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText(route ?: hours, style = type.small.copy(color = colors.onSurface))
                    BasicText(distanceLabel(stats?.distanceMeters), style = type.large.copy(color = colors.onSurface))
                }
                if (route != null) BasicText(hours, style = type.muted.copy(color = colors.onMuted))
                BasicText(
                    when {
                        result == null -> stringResource(R.string.storage_loading)
                        stats == null -> stringResource(R.string.storage_failed)
                        else -> tripDurationLabel(stats.durationMs, trip.interrupted)
                    },
                    style = type.small.copy(color = colors.onMuted),
                )
                BasicText(
                    stringResource(R.string.history_trip_summary, speedLabel(stats?.averageSpeedMps), speedLabel(stats?.maxSpeedMps)),
                    style = type.small.copy(color = colors.onMuted),
                )
                if (trip.interrupted) StatusLight(stringResource(R.string.trip_incomplete), colors.warning, Symbol.ALERT)
                if (summary != null && !summary.hasSamples) StatusLight(stringResource(R.string.no_fixes), colors.warning)
                if (summary != null && summary.gaps > 0) {
                    StatusLight(stringResource(R.string.trip_gaps, summary.gaps), colors.warning, Symbol.ALERT)
                }
                if (stats?.inconsistentClock == true) {
                    StatusLight(stringResource(R.string.trip_clock_warning), colors.warning, Symbol.ALERT)
                }
            }
        }
        TripIconButton(
            if (trip.trashed) Symbol.RESTORE else Symbol.TRASH,
            stringResource(if (trip.trashed) R.string.restore_trip else R.string.remove_trip),
            onMove,
        )
    }
}

/** Breaks the timeline mark for incomplete recordings or gaps in the route. */
@Composable
private fun TimelineMark(broken: Boolean, index: Int) {
    val color = if (broken) RikkaTheme.colors.warning else instrumentSpectrum[index % instrumentSpectrum.size]
    Canvas(Modifier.size(14.dp, 44.dp)) {
        val r = 3.5.dp.toPx()
        val top = Offset(center.x, r)
        val bottom = Offset(center.x, size.height - r)
        val gap = if (broken) 4.dp.toPx() else 0f
        drawLine(color, top, Offset(center.x, center.y - gap), 1.dp.toPx())
        drawLine(color, Offset(center.x, center.y + gap), Offset(center.x, size.height - 2 * r), 1.dp.toPx())
        drawCircle(color, r, top)
        drawCircle(color, r, bottom, style = Stroke(1.5.dp.toPx()))
    }
}
