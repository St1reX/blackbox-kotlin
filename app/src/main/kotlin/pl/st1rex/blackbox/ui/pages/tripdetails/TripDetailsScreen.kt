package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.GpsSampleCard
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripList
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows the route and analysis before optionally loading individual GPS pages. */
@Composable
fun TripDetailsScreen(id: UUID, repository: TripRepository, onBack: () -> Unit) {
    val model = viewModel<TripDetailsViewModel>(key = id.toString()) { TripDetailsViewModel(id, repository) }
    val result by model.state.collectAsStateWithLifecycle()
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
    val timeline = details?.analysis?.points?.takeIf { it.isNotEmpty() }?.let { points ->
        rememberSaveable(id, saver = TripTimeline.saver(points)) { TripTimeline(points) }
    }
    val list = rememberLazyListState()
    val displayedList = if (details == null) rememberLazyListState() else list
    val scope = rememberCoroutineScope()
    var place by rememberSaveable(id) { mutableStateOf<String?>(null) }
    val export = rememberTripExport(id, model, details, place)
    TripList(
        title = stringResource(R.string.trip_details),
        state = displayedList,
        onBack = onBack,
        heading = if (details == null) null else ({ TripHeading(details, place) }),
    ) {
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
        if (statistics.inconsistentClock) {
            item { StatusLight(stringResource(R.string.trip_clock_warning), RikkaTheme.colors.warning, Symbol.ALERT) }
        }
        val routeIndex = if (statistics.inconsistentClock) 2 else 1
        if (timeline != null) {
            item(key = "route") { TripMap(details, timeline) { place = it } }
        } else {
            item { InfoCard(stringResource(R.string.map_title), stringResource(R.string.map_no_points)) }
        }
        item(key = "summary") { TripOverview(statistics, trip.interrupted) }
        item(key = "breakdown") { TripBreakdown(statistics) }
        if (analysis.sampleCount > 0) {
            item(key = "export") {
                SatinAction(stringResource(R.string.export_title), symbol = Symbol.EXPORT, onClick = export)
            }
        }
        if (timeline != null && details.catalog.isNotEmpty()) {
            item {
                val label = if (stops) R.string.hide_stops else R.string.show_stops
                ActionButton(stringResource(label, details.catalog.size), { stops = !stops }, Modifier.fillMaxWidth())
            }
            if (stops) {
                item { Caption(stringResource(R.string.stop_catalog_note)) }
                itemsIndexed(details.catalog, key = { _, stop -> "stop-${stop.point.elapsedNs}" }) { index, stop ->
                    StopCard(index + 1, stop, statistics.inconsistentClock) {
                        timeline.selectStop(stop.point)
                        scope.launch { list.animateScrollToItem(routeIndex) }
                    }
                }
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
