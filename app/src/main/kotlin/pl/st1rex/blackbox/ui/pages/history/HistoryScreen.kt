package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripAction
import pl.st1rex.blackbox.ui.components.TripIconButton
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.demo.DemoTrip
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the sample trip separate from completed recordings, even during a new trip. */
@Composable
fun HistoryScreen(
    demo: Boolean,
    recording: RecordingState,
    recovery: RecoveryState,
    onToggleDemo: () -> Unit,
    repository: TripRepository,
    onOpenTrip: (UUID?) -> Unit,
) {
    val summaries = remember(repository) { HistorySummaries(repository) }
    var trash by rememberSaveable { mutableStateOf(false) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var pending by remember { mutableStateOf<CompletedTrip?>(null) }
    var deletion by remember { mutableStateOf<Set<UUID>?>(null) }
    val results = remember(repository, recovery) {
        repository.completedTrips.map { Result.success(it) }.catch { emit(Result.failure(it)) }
    }
    val result = if (demo) null else results.collectAsStateWithLifecycle(initialValue = null).value
    val trips = result?.getOrNull()
    val zone = ZoneId.systemDefault()
    val days = remember(trips, trash, zone) {
        trips.orEmpty().filter { it.trashed == trash }.groupBy {
            Instant.ofEpochMilli(it.startedAtUtcMs).atZone(zone).toLocalDate()
        }
    }
    val dates = remember(days) { days.keys.toList() }
    val requested = selectedDay?.let(LocalDate::ofEpochDay)
    val selected = when {
        requested == null -> dates.firstOrNull()
        requested in days -> requested
        else -> dates.minByOrNull { kotlin.math.abs(it.toEpochDay() - requested.toEpochDay()) }
    }
    LaunchedEffect(selected) {
        if (selected != null) selectedDay = selected.toEpochDay()
    }
    val position = rememberSaveable(trash, selectedDay, saver = LazyListState.Saver) { LazyListState() }
    // A temporary loading row must never clamp the restored trip index to zero.
    val ready = !demo && trips != null && recovery != RecoveryState.CHECKING
    val list = if (ready) position else rememberLazyListState()
    pending?.let { trip -> MoveTripDialog(trip, repository) { pending = null } }
    deletion?.let { ids -> EmptyTrashDialog(ids, repository) { deletion = null } }
    TripList(
        title = stringResource(if (trash && !demo) R.string.history_trash else R.string.history),
        state = list,
        actions = {
            if (!demo) {
                val label = if (trash) R.string.return_history else R.string.history_trash
                TripIconButton(if (trash) Symbol.BACK else Symbol.TRASH, stringResource(label)) {
                    trash = !trash
                    selectedDay = null
                }
            }
        },
    ) {
        if (recording.active) item(key = "recording") { RecordingIndicator(recording) }
        if (!demo && recovery == RecoveryState.FAILED) {
            item { StatusLight(stringResource(R.string.recovery_failed), RikkaTheme.colors.destructive) }
        }
        when {
            demo -> item {
                InfoCard(
                    stringResource(R.string.demo_trip),
                    stringResource(R.string.demo_summary, DemoTrip.distance, DemoTrip.duration),
                ) {
                    ActionButton(stringResource(R.string.view_trip), { onOpenTrip(null) }, Modifier.fillMaxWidth())
                }
            }
            recovery == RecoveryState.CHECKING -> item {
                StatusLight(stringResource(R.string.recovery_checking), RikkaTheme.colors.onMuted)
            }
            trips == null -> item {
                val message = if (result == null) R.string.storage_loading else R.string.storage_failed
                InfoCard(stringResource(R.string.storage_title), stringResource(message))
            }
            else -> {
                if (selected != null) {
                    item(key = "dates") {
                        HistoryCalendar(dates, selected) { selectedDay = it.toEpochDay() }
                    }
                    if (trash && !recording.active && recovery != RecoveryState.FAILED) {
                        item(key = "empty-trash") {
                            TripAction(stringResource(R.string.trash_empty_all)) {
                                deletion = days.values.flatten().mapTo(mutableSetOf()) { it.id }
                            }
                        }
                    }
                }
                if (selected == null) {
                    item {
                        val title = if (trash) R.string.history_trash else R.string.no_trips
                        val note = if (trash) R.string.history_trash_empty else R.string.empty_history
                        InfoCard(stringResource(title), stringResource(note))
                    }
                } else {
                    val group = days.getValue(selected)
                    item(key = "day-$selected") {
                        if (trash) {
                            InfoCard(historyDate.format(selected), stringResource(R.string.history_trashed_count, group.size))
                        } else {
                            DayCard(group, summaries)
                        }
                    }
                    itemsIndexed(group, key = { _, trip -> trip.id.toString() }) { index, trip ->
                        HistoryTripCard(
                            trip, zone, index, summaries,
                            onOpen = { onOpenTrip(trip.id) },
                            onMove = { pending = trip },
                        )
                    }
                }
            }
        }
        if (!recording.active) {
            item(key = "demo-toggle") {
                TripAction(stringResource(if (demo) R.string.hide_demo else R.string.show_demo), onClick = onToggleDemo)
            }
        }
    }
}
