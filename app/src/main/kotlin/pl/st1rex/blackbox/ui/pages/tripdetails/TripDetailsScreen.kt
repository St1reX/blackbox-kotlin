package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.TripSnapshot
import pl.st1rex.blackbox.domain.statistics.TripStatistics
import pl.st1rex.blackbox.domain.statistics.TripStatisticsCalculator
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsSampleCard
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.formatTripTime
import pl.st1rex.blackbox.ui.components.tripDurationLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

private data class TripDetails(val snapshot: TripSnapshot, val statistics: TripStatistics)

/** Loads one closed session and analyses it off the main thread after the read transaction. */
@Composable
fun TripDetailsScreen(id: UUID, repository: TripRepository, onBack: () -> Unit) {
    val result by produceState<Result<TripDetails?>?>(null, id, repository) {
        value = null
        value = try {
            val details = withContext(Dispatchers.Default) {
                val snapshot = repository.read(id) ?: return@withContext null
                val statistics = TripStatisticsCalculator.calculate(
                    snapshot.trip.startedAtUtcMs,
                    checkNotNull(snapshot.trip.endedAtUtcMs),
                    snapshot.interrupted,
                    snapshot.samples,
                )
                TripDetails(snapshot, statistics)
            }
            Result.success(details)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val details = result?.getOrNull()
    TripList(stringResource(R.string.trip_details)) {
        item {
            ActionButton(stringResource(R.string.return_history), onBack, Modifier.fillMaxWidth())
        }
        if (details == null) {
            item {
                val message = when {
                    result == null -> R.string.storage_loading
                    result?.isFailure == true -> R.string.storage_failed
                    else -> R.string.trip_missing
                }
                InfoCard(stringResource(R.string.storage_title), stringResource(message))
            }
            return@TripList
        }
        val (snapshot, statistics) = details
        if (snapshot.interrupted) {
            item { StatusLight(stringResource(R.string.trip_incomplete), RikkaTheme.colors.warning) }
        }
        if (statistics.inconsistentClock) {
            item { StatusLight(stringResource(R.string.trip_clock_warning), RikkaTheme.colors.warning) }
        }
        item {
            val start = snapshot.trip.startedAtUtcMs
            val end = checkNotNull(snapshot.trip.endedAtUtcMs)
            InfoCard(
                tripDurationLabel(statistics.durationMs, snapshot.interrupted),
                when {
                    !snapshot.interrupted -> stringResource(R.string.trip_times, formatTripTime(start), formatTripTime(end))
                    snapshot.samples.isEmpty() -> stringResource(R.string.trip_start_only, formatTripTime(start))
                    else -> stringResource(
                        R.string.trip_recovered_times,
                        formatTripTime(start),
                        formatTripTime(snapshot.samples.last().timestampUtcMs),
                    )
                },
            )
        }
        item { StatisticsCard(statistics) }
        item {
            val count = snapshot.samples.size
            InfoCard(
                stringResource(R.string.saved_samples),
                if (count == 0) stringResource(R.string.no_fixes) else count.toString(),
            )
        }
        items(snapshot.samples, key = { it.elapsedRealtimeNs }) { sample ->
            if (sample.elapsedRealtimeNs in statistics.gapMarkersNs) {
                StatusLight(stringResource(R.string.trip_gap), RikkaTheme.colors.warning)
            }
            GpsSampleCard(sample)
        }
    }
}

/** Formats calculated SI values only at the presentation boundary. */
@Composable
private fun StatisticsCard(statistics: TripStatistics) {
    val metrics = stringResource(
        R.string.trip_metrics,
        statistics.distanceMeters?.let { stringResource(R.string.trip_distance_km, it / 1_000) } ?: "—",
        statistics.movingMs?.let(::formatDuration) ?: "—",
        statistics.stoppedMs?.let(::formatDuration) ?: "—",
        statistics.unknownMs?.let(::formatDuration) ?: "—",
        statistics.gapMarkersNs.size,
    )
    val speeds = stringResource(
        R.string.trip_speeds,
        speedLabel(statistics.averageSpeedMps),
        speedLabel(statistics.movingAverageSpeedMps),
        speedLabel(statistics.maxSpeedMps),
    )
    InfoCard(stringResource(R.string.trip_statistics), "$metrics\n$speeds")
}

/** Converts measured or derived speed to km/h while preserving missing values. */
@Composable
private fun speedLabel(mps: Double?): String =
    mps?.let { stringResource(R.string.trip_speed_kmh, it * 3.6) } ?: "—"
