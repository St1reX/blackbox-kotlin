package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

internal val tripDate = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("pl-PL"))
private val tripHour = DateTimeFormatter.ofPattern("HH:mm")
private val laterDay = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

/** Combines the local date, starting locality and time range with the recording status. */
@Composable
internal fun TripHeading(details: TripDetails, place: String?) {
    val trip = details.trip
    val stats = details.analysis.statistics
    val zone = ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(trip.startedAtUtcMs).atZone(zone)
    val hours = tripHours(details)
    val colors = RikkaTheme.colors
    val type = RikkaTheme.typography
    val caption = type.muted.copy(color = colors.onMuted, letterSpacing = 0.sp, lineHeight = 17.sp)
    val gaps = stats.gapMarkersNs.size
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            BasicText(
                tripDate.format(start),
                style = type.large.copy(color = colors.onBackground, fontSize = 19.sp, letterSpacing = (-0.5).sp),
            )
            BasicText(if (place == null) hours else "$place  ·  $hours", style = caption)
        }
        Column(horizontalAlignment = Alignment.End) {
            BasicText(
                stringResource(if (trip.interrupted) R.string.trip_status_interrupted else R.string.trip_status_saved),
                style = type.muted.copy(
                    color = if (trip.interrupted) colors.warning else colors.primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    lineHeight = 24.sp,
                ),
            )
            BasicText(
                if (gaps == 0) stringResource(R.string.trip_no_gaps)
                else pluralStringResource(R.plurals.trip_gap_count, gaps, gaps),
                style = caption,
            )
        }
    }
}

/** Reuses the same rules for incomplete trips and midnight crossings in the export summary. */
@Composable
internal fun tripHours(details: TripDetails): String {
    val trip = details.trip
    val stats = details.analysis.statistics
    val zone = ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(trip.startedAtUtcMs).atZone(zone)
    val endMs = if (trip.interrupted) details.analysis.lastUtcMs else trip.endedAtUtcMs
    val end = endMs?.let { Instant.ofEpochMilli(it).atZone(zone) }
    val startText = tripHour.format(start)
    return if (stats.inconsistentClock || end == null) {
        stringResource(R.string.trip_clock_start, startText)
    } else {
        val endText = if (end.toLocalDate() == start.toLocalDate()) tripHour.format(end) else laterDay.format(end)
        val pattern = if (trip.interrupted) R.string.trip_recovered_times else R.string.trip_times
        stringResource(pattern, startText, endText)
    }
}
