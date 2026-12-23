package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID
import kotlinx.coroutines.CancellationException
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.domain.statistics.TripStatistics
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsSampleCard
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.formatTripTime
import pl.st1rex.blackbox.ui.components.speedLabel
import pl.st1rex.blackbox.ui.components.tripDurationLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows the route and analysis before optionally loading individual GPS pages. */
@Composable
fun TripDetailsScreen(id: UUID, repository: TripRepository, onBack: () -> Unit) {
    val model = viewModel<TripDetailsViewModel>(key = id.toString()) { TripDetailsViewModel(id, repository) }
    val result by model.state.collectAsStateWithLifecycle()
    val export = rememberTripExport(id, model)
    var stops by rememberSaveable(id) { mutableStateOf(false) }
    var raw by rememberSaveable(id) { mutableStateOf(false) }
    var pages by remember(id) { mutableStateOf(listOf(Long.MIN_VALUE)) }
    val page by produceState<Result<List<GpsSample>>?>(null, raw, pages, id) {
        value = null
        if (raw) {
            value = try {
                Result.success(repository.rawPage(id, pages.last()))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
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
        val trip = details.trip
        val analysis = details.analysis
        val statistics = analysis.statistics
        if (trip.interrupted) {
            item { StatusLight(stringResource(R.string.trip_incomplete), RikkaTheme.colors.warning) }
        }
        if (statistics.inconsistentClock) {
            item { StatusLight(stringResource(R.string.trip_clock_warning), RikkaTheme.colors.warning) }
        }
        item {
            val start = trip.startedAtUtcMs
            val end = trip.endedAtUtcMs
            InfoCard(
                tripDurationLabel(statistics.durationMs, trip.interrupted),
                when {
                    !trip.interrupted -> stringResource(R.string.trip_times, formatTripTime(start), formatTripTime(end))
                    analysis.lastUtcMs == null -> stringResource(R.string.trip_start_only, formatTripTime(start))
                    else -> stringResource(
                        R.string.trip_recovered_times,
                        formatTripTime(start),
                        formatTripTime(analysis.lastUtcMs),
                    )
                },
            )
        }
        if (analysis.points.isNotEmpty()) {
            item(key = "route") { TripMap(details.route) }
        } else {
            item { InfoCard(stringResource(R.string.map_title), stringResource(R.string.map_no_points)) }
        }
        item { StatisticsCard(statistics) }
        if (analysis.points.isNotEmpty()) {
            val span = (analysis.points.last().elapsedNs - analysis.points.first().elapsedNs) / 1_000_000L
            item { TripChart(details.speed, span, altitude = false) }
            item { TripChart(details.altitude, span, altitude = true) }
        }
        if (analysis.sampleCount > 0) {
            item(key = "export") {
                TripExportCard(model, analysis.points.isNotEmpty()) { format -> export(format, trip.startedAtUtcMs) }
            }
        }
        if (analysis.stops.isNotEmpty()) {
            item {
                val label = if (stops) R.string.hide_stops else R.string.show_stops
                ActionButton(stringResource(label, analysis.stops.size), { stops = !stops }, Modifier.fillMaxWidth())
            }
            if (stops) items(analysis.stops) { stop ->
                InfoCard(formatTripTime(stop.point.utcMs), stringResource(R.string.stop_length, formatDuration(stop.durationMs)))
            }
        }
        item {
            InfoCard(
                stringResource(R.string.saved_samples),
                if (analysis.sampleCount == 0) stringResource(R.string.no_fixes) else analysis.sampleCount.toString(),
            ) {
                if (analysis.sampleCount > 0) {
                    val label = if (raw) R.string.hide_samples else R.string.show_samples
                    ActionButton(stringResource(label), { raw = !raw }, Modifier.fillMaxWidth())
                }
            }
        }
        if (!raw) return@TripList
        val samples = page?.getOrNull()
        if (samples == null) {
            item {
                val message = if (page == null) R.string.storage_loading else R.string.storage_failed
                InfoCard(stringResource(R.string.saved_samples), stringResource(message))
            }
            return@TripList
        }
        item {
            if (pages.size > 1) {
                ActionButton(stringResource(R.string.previous_samples), { pages = pages.dropLast(1) }, Modifier.fillMaxWidth())
            }
            val last = samples.lastOrNull()
            if (last != null && last.elapsedRealtimeNs != analysis.lastElapsedNs) {
                ActionButton(
                    stringResource(R.string.next_samples, pages.size + 1),
                    { pages = pages + last.elapsedRealtimeNs },
                    Modifier.fillMaxWidth(),
                )
            }
        }
        items(samples, key = { it.elapsedRealtimeNs }) { sample ->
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
        distanceLabel(statistics.distanceMeters),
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
