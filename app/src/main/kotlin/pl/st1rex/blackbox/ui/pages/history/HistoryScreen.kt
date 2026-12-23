package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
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
    val selected = selectedDay?.let(LocalDate::ofEpochDay)?.takeIf { it in days }
    LaunchedEffect(days, selectedDay, trips != null) {
        if (trips != null && selected == null) selectedDay = null
    }
    pending?.let { trip -> MoveTripDialog(trip, repository) { pending = null } }
    deletion?.let { ids -> EmptyTrashDialog(ids, repository) { deletion = null } }
    TripList(stringResource(if (trash && !demo) R.string.history_trash else R.string.history)) {
        if (!recording.active) {
            item {
                ActionButton(
                    stringResource(if (demo) R.string.hide_demo else R.string.show_demo),
                    onToggleDemo,
                    Modifier.fillMaxWidth(),
                )
            }
        } else {
            item { RecordingIndicator(recording) }
        }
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
                item {
                    HistoryAction(stringResource(if (trash) R.string.return_history else R.string.history_trash)) {
                        trash = !trash
                        selectedDay = null
                    }
                    if (days.isNotEmpty()) {
                        if (trash && !recording.active && recovery != RecoveryState.FAILED) {
                            HistoryAction(stringResource(R.string.trash_empty_all)) {
                                deletion = days.values.flatten().mapTo(mutableSetOf()) { it.id }
                            }
                        }
                        DateFilter(days.keys.toList(), selected) { selectedDay = it?.toEpochDay() }
                    }
                }
                when {
                    days.isEmpty() -> item {
                        val title = if (trash) R.string.history_trash else R.string.no_trips
                        val note = if (trash) R.string.history_trash_empty else R.string.empty_history
                        InfoCard(stringResource(title), stringResource(note))
                    }
                    else -> for ((date, group) in days) {
                        if (selected != null && selected != date) continue
                        item(key = "day-$date") {
                            if (trash) {
                                InfoCard(historyDate.format(date), stringResource(R.string.history_trashed_count, group.size))
                            } else {
                                DayCard(date, group, summaries)
                            }
                        }
                        items(group, key = { it.id.toString() }) { trip ->
                            HistoryTripCard(
                                trip, zone, summaries,
                                onOpen = { onOpenTrip(trip.id) },
                                onMove = { pending = trip },
                            )
                        }
                    }
                }
            }
        }
    }
}
