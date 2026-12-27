package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.pages.measurements.TripMeasurements
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows the route, trip statistics, export action and optional stop catalogue. */
@Composable
fun TripDetailsScreen(id: UUID, repository: TripRepository, onBack: () -> Unit) {
    val model = viewModel<TripDetailsViewModel>(key = id.toString()) { TripDetailsViewModel(id, repository) }
    val result by model.state.collectAsStateWithLifecycle()
    var stops by rememberSaveable(id) { mutableStateOf(false) }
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
            item {
                val message = if (analysis.sampleCount == 0) R.string.no_fixes else R.string.map_no_points
                InfoCard(stringResource(R.string.map_title), stringResource(message))
            }
        }
        item(key = "summary") { TripOverview(statistics, trip.interrupted) }
        item(key = "breakdown") { TripBreakdown(statistics) }
        item(key = "measurements") {
            TripMeasurements(id, repository, timeline != null) { run ->
                timeline?.selectRun(run.startBeforeNs, run.finishNs)
                scope.launch { list.animateScrollToItem(routeIndex) }
            }
        }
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
    }
}
