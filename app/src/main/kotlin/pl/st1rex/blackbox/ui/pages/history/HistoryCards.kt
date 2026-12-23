package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.speedLabel
import pl.st1rex.blackbox.ui.components.tripDurationLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

internal val historyDate = DateTimeFormatter.ofPattern("dd.MM.yyyy")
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

/** Labels incomplete daily coverage and keeps missing totals distinct from zero. */
@Composable
internal fun DayCard(date: LocalDate, trips: List<CompletedTrip>, summaries: HistorySummaries) {
    val result = summaryResult(trips) { summaries.day(trips) }
    val totals = result?.getOrNull()
    val description = when {
        result == null -> stringResource(R.string.storage_loading)
        totals == null -> stringResource(R.string.storage_failed)
        else -> stringResource(
            R.string.history_day_summary,
            distanceLabel(totals.meters),
            totals.durationMs?.let(::formatDuration) ?: "—",
        )
    }
    InfoCard(stringResource(R.string.history_day, historyDate.format(date), trips.size), description) {
        if (totals?.partial == true) {
            StatusLight(stringResource(R.string.history_partial), RikkaTheme.colors.warning)
        }
    }
}

/** Shows local time boundaries without presenting a recovered end as a manual stop. */
@Composable
internal fun HistoryTripCard(
    trip: CompletedTrip,
    zone: ZoneId,
    summaries: HistorySummaries,
    onOpen: () -> Unit,
    onMove: () -> Unit,
) {
    val result = summaryResult(trip.id) { summaries.trip(trip) }
    val stats = result?.getOrNull()
    val start = Instant.ofEpochMilli(trip.startedAtUtcMs).atZone(zone)
    val end = Instant.ofEpochMilli(trip.endedAtUtcMs).atZone(zone)
    val endLabel = when {
        trip.interrupted || stats?.inconsistentClock == true -> "—"
        start.toLocalDate() == end.toLocalDate() -> time.format(end)
        else -> nextDay.format(end)
    }
    val description = when {
        result == null -> stringResource(R.string.storage_loading)
        stats == null -> stringResource(R.string.storage_failed)
        else -> stringResource(
            R.string.history_trip_summary,
            distanceLabel(stats.distanceMeters),
            tripDurationLabel(stats.durationMs, trip.interrupted),
            speedLabel(stats.averageSpeedMps),
            speedLabel(stats.maxSpeedMps),
        )
    }
    InfoCard("${time.format(start)} – $endLabel", description) {
        if (trip.interrupted) StatusLight(stringResource(R.string.trip_incomplete), RikkaTheme.colors.warning)
        if (stats?.inconsistentClock == true) {
            StatusLight(stringResource(R.string.trip_clock_warning), RikkaTheme.colors.warning)
        }
        ActionButton(stringResource(R.string.view_trip), onOpen, Modifier.fillMaxWidth())
        HistoryAction(stringResource(if (trip.trashed) R.string.restore_trip else R.string.remove_trip), onMove)
    }
}
