package pl.st1rex.blackbox.ui.pages.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard

/** Offers only local documents and requests separate consent for restoring preferences. */
@Composable
internal fun BackupSettings() {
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

    InfoCard(stringResource(R.string.backup_title), stringResource(R.string.backup_note)) {
        val enabled = available && opening == null
        ActionButton(stringResource(R.string.backup_create), { choose(false) }, Modifier.fillMaxWidth(), enabled)
        ActionButton(stringResource(R.string.backup_restore), { choose(true) }, Modifier.fillMaxWidth(), enabled)
        if (!available) {
            InfoCard(stringResource(R.string.backup_unavailable), stringResource(R.string.backup_idle))
        }
    }
    selected?.let { uri ->
        Dialog(onDismissRequest = { selected = null }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                InfoCard(stringResource(R.string.backup_restore), stringResource(R.string.restore_note)) {
                    ActionButton(stringResource(R.string.history_cancel), { selected = null }, Modifier.fillMaxWidth())
                    ActionButton(stringResource(R.string.restore_data), {
                        selected = null
                        model.runBackup(uri, restoring = true)
                    }, Modifier.fillMaxWidth())
                    ActionButton(stringResource(R.string.restore_all), {
                        selected = null
                        model.runBackup(uri, restoring = true, includeSettings = true)
                    }, Modifier.fillMaxWidth())
                }
            }
        }
    }
    state?.let { status ->
        val message = when (status) {
            is BackupState.Running -> stringResource(if (status.restoring) R.string.restore_busy else R.string.backup_busy)
            is BackupState.Created -> stringResource(R.string.backup_created, status.count)
            is BackupState.Restored -> with(status.result) {
                stringResource(R.string.restore_done, added, skipped) +
                    if (settingsFailed) "\n" + stringResource(R.string.restore_settings_failed) else ""
            }
            is BackupState.Failed -> stringResource(if (status.restoring) R.string.restore_failed else R.string.backup_failed)
            BackupState.PickerFailed -> stringResource(R.string.export_picker_failed)
        }
        if (status is BackupState.Running) {
            Dialog(onDismissRequest = {}, properties = DialogProperties(false, false)) {
                InfoCard(stringResource(R.string.backup_title), message)
            }
        } else {
            InfoCard(stringResource(R.string.backup_result), message)
        }
    }
}
