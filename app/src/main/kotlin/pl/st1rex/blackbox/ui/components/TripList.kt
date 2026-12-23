package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Composes only visible trip or sample cards and keeps the heading in the scroll area. */
@Composable
fun TripList(title: String, content: LazyListScope.() -> Unit) {
    val gap = RikkaTheme.spacing.lg
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 552.dp).fillMaxSize(),
            contentPadding = PaddingValues(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            item {
                BasicText(title, style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onBackground))
            }
            content()
        }
    }
}

private val dateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm:ss")

/** Converts measured or derived speed to km/h while preserving missing values. */
@Composable
fun speedLabel(mps: Double?): String =
    mps?.let { stringResource(R.string.trip_speed_kmh, it * 3.6) } ?: "—"

/** Uses the same distance precision throughout the trip UI. */
@Composable
fun distanceLabel(meters: Double?): String =
    meters?.let { stringResource(R.string.trip_distance_km, it / 1_000) } ?: "—"

/** Converts stored UTC timestamps to the current device time zone for display. */
fun formatTripTime(utcMs: Long): String =
    dateTime.format(Instant.ofEpochMilli(utcMs).atZone(ZoneId.systemDefault()))

/** Never presents a recovered trip's last sample as a manual stop time. */
@Composable
fun tripDurationLabel(durationMs: Long?, interrupted: Boolean): String {
    if (durationMs == null || durationMs < 0 || (interrupted && durationMs == 0L)) {
        return stringResource(R.string.trip_duration_unknown)
    }
    val label = if (interrupted) R.string.trip_partial_duration else R.string.trip_duration
    return stringResource(label, formatDuration(durationMs))
}

/** Preserves hours beyond a day and flags inconsistent wall-clock timestamps. */
fun formatDuration(milliseconds: Long): String {
    if (milliseconds < 0) return "—"
    val seconds = milliseconds / 1_000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
