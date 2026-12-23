package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TripAction
import pl.st1rex.blackbox.ui.components.formatTripTime
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Confirms one UUID and allows retrying failed writes without duplicating markers. */
@Composable
internal fun MoveTripDialog(trip: CompletedTrip, repository: TripRepository, onDismiss: () -> Unit) {
    val action = stringResource(if (trip.trashed) R.string.restore_trip else R.string.remove_trip)
    val note = if (trip.trashed) R.string.restore_trip_note else R.string.remove_trip_note
    ConfirmHistoryChange(
        formatTripTime(trip.startedAtUtcMs), stringResource(note), action,
        stringResource(R.string.history_move_failed), onDismiss,
    ) { repository.setTrashed(trip.id, !trip.trashed) }
}

/** Freezes the confirmed selection, including days hidden by the history filter. */
@Composable
internal fun EmptyTrashDialog(ids: Set<UUID>, repository: TripRepository, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    ConfirmHistoryChange(
        stringResource(R.string.trash_confirm), stringResource(R.string.trash_warning, ids.size),
        stringResource(R.string.trash_delete), stringResource(R.string.trash_failed), onDismiss,
    ) { app.recorder.whileIdle { repository.emptyTrash(ids) } }
}

/** Prevents duplicate writes while a confirmed history change is pending. */
@Composable
private fun ConfirmHistoryChange(
    title: String,
    note: String,
    action: String,
    failure: String,
    onDismiss: () -> Unit,
    save: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { if (!saving) onDismiss() }) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            InfoCard(title, note) {
                if (failed) StatusLight(failure, RikkaTheme.colors.destructive)
                if (saving) {
                    StatusLight(stringResource(R.string.history_saving), RikkaTheme.colors.onMuted)
                } else {
                    TripAction(stringResource(R.string.history_cancel), Modifier.fillMaxWidth(), onDismiss)
                    ActionButton(action, {
                        if (saving) return@ActionButton
                        saving = true
                        failed = false
                        scope.launch {
                            try {
                                save()
                                onDismiss()
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                failed = true
                            } finally {
                                saving = false
                            }
                        }
                    }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
