package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.formatTripTime
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps secondary history actions visually distinct from opening trip details. */
@Composable
internal fun HistoryAction(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = RikkaTheme.spacing.md),
        style = RikkaTheme.typography.p.copy(color = RikkaTheme.colors.primary),
    )
}

/** Offers only dates that have completed trips in the current folder. */
@Composable
internal fun DateFilter(dates: List<LocalDate>, selected: LocalDate?, onSelect: (LocalDate?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val all = stringResource(R.string.history_all_dates)
    HistoryAction(stringResource(R.string.history_date, selected?.let(historyDate::format) ?: all)) { open = true }
    if (open) {
        Dialog(onDismissRequest = { open = false }) {
            InstrumentCard(Modifier.fillMaxWidth()) {
                HistoryAction(all) {
                    open = false
                    onSelect(null)
                }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(dates, key = { it.toEpochDay() }) { date ->
                        HistoryAction(historyDate.format(date)) {
                            open = false
                            onSelect(date)
                        }
                    }
                }
            }
        }
    }
}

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
                    HistoryAction(stringResource(R.string.history_cancel), onDismiss)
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
