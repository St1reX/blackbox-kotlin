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
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.TripSnapshot
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsSampleCard
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.components.formatTripTime
import pl.st1rex.blackbox.ui.components.tripDurationLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Loads one closed session by ID, including its raw GPS fixes in acquisition order. */
@Composable
fun TripDetailsScreen(id: UUID, repository: TripRepository, onBack: () -> Unit) {
    val result by produceState<Result<TripSnapshot?>?>(null, id, repository) {
        value = try {
            Result.success(repository.read(id))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val snapshot = result?.getOrNull()
    TripList(stringResource(R.string.trip_details)) {
        item {
            ActionButton(stringResource(R.string.return_history), onBack, Modifier.fillMaxWidth())
        }
        if (snapshot == null) {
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
        if (snapshot.interrupted) {
            item { StatusLight(stringResource(R.string.trip_incomplete), RikkaTheme.colors.warning) }
        }
        item {
            val start = snapshot.trip.startedAtUtcMs
            val end = checkNotNull(snapshot.trip.endedAtUtcMs)
            InfoCard(
                tripDurationLabel(start, end, snapshot.interrupted),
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
        item {
            val count = snapshot.samples.size
            InfoCard(
                stringResource(R.string.saved_samples),
                if (count == 0) stringResource(R.string.no_fixes) else count.toString(),
            )
        }
        items(snapshot.samples, key = { it.elapsedRealtimeNs }) { sample ->
            GpsSampleCard(sample)
        }
    }
}
