package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.ModalCancel
import pl.st1rex.blackbox.ui.components.ModalTitle
import pl.st1rex.blackbox.ui.components.SatinModal
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.formatTripTime
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the write lock with the exact selection until its dialog leaves the screen. */
private class HistoryDecision<T>(val item: T) {
    var saving by mutableStateOf(false)
}

/** Confirms one UUID and allows retrying failed writes without duplicating markers. */
@Composable
internal fun MoveTripDialog(trip: CompletedTrip?, repository: TripRepository, onDismiss: () -> Unit) {
    val decision = remember(trip) { trip?.let { HistoryDecision(it) } }
    SatinModal(decision, onDismiss = { if (decision?.saving == false) onDismiss() }) { request ->
        val selected = request.item
        val action = stringResource(if (selected.trashed) R.string.restore_trip else R.string.remove_trip)
        val note = if (selected.trashed) R.string.restore_trip_note else R.string.remove_trip_note
        InstrumentIcon(if (selected.trashed) Symbol.RESTORE else Symbol.TRASH)
        Caption(formatTripTime(selected.startedAtUtcMs), centered = true)
        ConfirmHistoryChange(
            request,
            action, stringResource(note), action, stringResource(R.string.history_move_failed), onDismiss,
        ) { repository.setTrashed(selected.id, !selected.trashed) }
    }
}

/** Freezes the confirmed selection, including days hidden by the history filter. */
@Composable
internal fun EmptyTrashDialog(ids: Set<UUID>?, repository: TripRepository, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val decision = remember(ids) { ids?.let { HistoryDecision(it) } }
    SatinModal(decision, onDismiss = { if (decision?.saving == false) onDismiss() }) { request ->
        val selected = request.item
        InstrumentIcon(Symbol.ALERT, RikkaTheme.colors.destructive)
        ConfirmHistoryChange(
            request,
            stringResource(R.string.trash_confirm), stringResource(R.string.trash_warning, selected.size),
            stringResource(R.string.trash_delete), stringResource(R.string.trash_failed), onDismiss, destructive = true,
        ) { app.recorder.whileIdle { repository.emptyTrash(selected) } }
    }
}

/** Prevents duplicate writes while a confirmed history change is pending. */
@Composable
private fun ConfirmHistoryChange(
    request: HistoryDecision<*>,
    title: String,
    note: String,
    action: String,
    failure: String,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    save: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    ModalTitle(title)
    Caption(note, centered = true)
    if (failed) StatusLight(failure, RikkaTheme.colors.destructive)
    if (request.saving) {
        StatusLight(stringResource(R.string.history_saving), RikkaTheme.colors.onMuted)
    } else {
        Column {
            ActionButton(action, {
                if (request.saving) return@ActionButton
                request.saving = true
                failed = false
                scope.launch {
                    try {
                        save()
                        onDismiss()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        request.saving = false
                        failed = true
                    }
                }
            }, Modifier.fillMaxWidth(), destructive = destructive)
            ModalCancel(stringResource(R.string.history_cancel)) { if (!request.saving) onDismiss() }
        }
    }
}
