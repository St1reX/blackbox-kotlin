package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.components.formatTripTime
import pl.st1rex.blackbox.ui.components.tripDurationLabel
import pl.st1rex.blackbox.ui.demo.DemoTrip
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the sample trip separate from completed recordings, even during a new trip. */
@Composable
fun HistoryScreen(
    demo: Boolean,
    recording: RecordingState,
    recovery: RecoveryState,
    onToggleDemo: () -> Unit,
    completed: Flow<List<CompletedTrip>>,
    onOpenTrip: (UUID?) -> Unit,
) {
    val results = remember(completed, recovery) {
        completed.map { Result.success(it) }.catch { emit(Result.failure(it)) }
    }
    val result by results.collectAsStateWithLifecycle(initialValue = null)
    val trips = result?.getOrNull()
    TripList(stringResource(R.string.history)) {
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
            trips.isEmpty() -> item {
                InfoCard(stringResource(R.string.no_trips), stringResource(R.string.empty_history))
            }
            else -> items(trips, key = { it.id.toString() }) { trip ->
                val duration = tripDurationLabel(trip.endedAtUtcMs - trip.startedAtUtcMs, trip.interrupted)
                InfoCard(formatTripTime(trip.startedAtUtcMs), duration) {
                    if (trip.interrupted) {
                        StatusLight(stringResource(R.string.trip_incomplete), RikkaTheme.colors.warning)
                    }
                    ActionButton(stringResource(R.string.view_trip), { onOpenTrip(trip.id) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
