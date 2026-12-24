package pl.st1rex.blackbox.ui.pages.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.ModalCancel
import pl.st1rex.blackbox.ui.components.ModalTitle
import pl.st1rex.blackbox.ui.components.Notice
import pl.st1rex.blackbox.ui.components.PanelTitle
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.SatinGroup
import pl.st1rex.blackbox.ui.components.SatinModal
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.storageReport

/** Offers only local documents and requests separate consent for restoring preferences. */
@Composable
internal fun ColumnScope.BackupSettings(back: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val model = viewModel<BackupViewModel> { BackupViewModel(app) }
    val state by model.state.collectAsStateWithLifecycle()
    val recording by app.recorder.state.collectAsStateWithLifecycle()
    val recovery by app.recorder.recovery.collectAsStateWithLifecycle()
    val available = !recording.active && (recovery == RecoveryState.READY || recovery == RecoveryState.RECOVERED)
    var opening by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val restore = opening
        opening = null
        if (result.resultCode == Activity.RESULT_OK && restore != null) {
            val uri = result.data?.data
            when {
                uri == null -> model.pickerFailed()
                restore -> selected = uri
                else -> model.runBackup(uri, restoring = false)
            }
        }
    }

    /** Creates a fresh ZIP or selects an existing local archive without broad storage access. */
    fun choose(restore: Boolean) {
        if (opening != null) return
        opening = restore
        model.prepare()
        val action = if (restore) Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_CREATE_DOCUMENT
        val intent = Intent(action).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/zip")
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
        if (!restore) intent.putExtra(Intent.EXTRA_TITLE, "BLACKBOX_${LocalDate.now()}.zip")
        try {
            picker.launch(intent)
        } catch (_: ActivityNotFoundException) {
            opening = null
            model.pickerFailed()
        } catch (_: SecurityException) {
            opening = null
            model.pickerFailed()
        }
    }

    val status = state
    val restored = (status as? BackupState.Restored)?.result
    if (status is BackupState.Created || restored != null) {
        DisposableEffect(model) {
            onDispose { model.prepare() }
        }
        val summary = if (status is BackupState.Created) stringResource(R.string.backup_created, status.count)
            else with(requireNotNull(restored)) { stringResource(R.string.restore_done, added, skipped) }
        val partial = restored?.settingsFailed == true
        MaintenanceResult(
            if (partial) stringResource(R.string.restore_partial) else stringResource(R.string.backup_result),
            if (partial) summary + "\n" + stringResource(R.string.restore_settings_failed) else summary,
            partial, back,
        )
        return
    }
    val totals = storageReport(true)?.getOrNull()?.counts
    SatinGroup {
        SatinRow(Symbol.ROUTE, stringResource(R.string.zip_trips), totals?.trips?.toString() ?: "—")
        RowDivider()
        SatinRow(Symbol.PIN, stringResource(R.string.saved_samples), totals?.samples?.toString() ?: "—")
        RowDivider()
        SatinRow(Symbol.SLIDERS, stringResource(R.string.settings), stringResource(R.string.option_on))
        RowDivider()
        SatinRow(Symbol.MAP, stringResource(R.string.map_settings), stringResource(R.string.option_off))
    }
    Notice(stringResource(R.string.backup_note))
    if (!available) Notice(stringResource(R.string.backup_idle))
    val enabled = available && opening == null && state !is BackupState.Running
    SatinAction(stringResource(R.string.backup_create), enabled = enabled) { choose(false) }
    SatinAction(stringResource(R.string.backup_restore), primary = false, enabled = enabled) { choose(true) }
    if (status !is BackupState.Running) {
        SatinModal(selected, { selected = null }, sheet = true) { uri ->
            InstrumentIcon(Symbol.ZIP)
            PanelTitle(stringResource(R.string.backup_restore))
            Caption(stringResource(R.string.restore_note))
            Column {
                SatinAction(stringResource(R.string.restore_data), enabled = available) {
                    if (selected == null) return@SatinAction
                    selected = null
                    model.runBackup(uri, restoring = true)
                }
                SatinAction(stringResource(R.string.restore_all), primary = false, enabled = available) {
                    if (selected == null) return@SatinAction
                    selected = null
                    model.runBackup(uri, restoring = true, includeSettings = true)
                }
                ModalCancel(stringResource(R.string.history_cancel)) { selected = null }
            }
        }
    }
    SatinModal(status as? BackupState.Running, onDismiss = null) { running ->
        InstrumentIcon(Symbol.ZIP)
        ModalTitle(stringResource(R.string.backup_title))
        Caption(stringResource(if (running.restoring) R.string.restore_busy else R.string.backup_busy), centered = true)
    }
    when (status) {
        is BackupState.Failed -> Notice(stringResource(if (status.restoring) R.string.restore_failed else R.string.backup_failed), true)
        BackupState.PickerFailed -> Notice(stringResource(R.string.export_picker_failed), true)
        else -> Unit
    }
}
