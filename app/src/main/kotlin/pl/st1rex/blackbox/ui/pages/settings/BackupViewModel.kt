package pl.st1rex.blackbox.ui.pages.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.data.backup.RestoreResult

internal sealed interface BackupState {
    data class Running(val restoring: Boolean) : BackupState
    data class Created(val count: Int) : BackupState
    data class Restored(val result: RestoreResult) : BackupState
    data class Failed(val restoring: Boolean) : BackupState
    data object PickerFailed : BackupState
}

/** Retains maintenance status across rotation and serializes document operations. */
internal class BackupViewModel(private val app: BlackboxApplication) : ViewModel() {
    private val status = MutableStateFlow<BackupState?>(null)
    val state = status.asStateFlow()

    /** Clears stale status before a new document is selected. */
    fun prepare() {
        if (status.value !is BackupState.Running) status.value = null
    }

    /** Reports an unavailable document provider separately from invalid backup content. */
    fun pickerFailed() {
        status.value = BackupState.PickerFailed
    }

    /** Blocks manual starts until the archive and optional preference update are complete. */
    fun runBackup(uri: Uri, restoring: Boolean, includeSettings: Boolean = false) {
        if (status.value is BackupState.Running) return
        status.value = BackupState.Running(restoring)
        viewModelScope.launch {
            status.value = try {
                app.recorder.whileIdle {
                    if (restoring) BackupState.Restored(app.backups.restore(uri, includeSettings))
                    else BackupState.Created(app.backups.create(uri))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                BackupState.Failed(restoring)
            }
        }
    }
}
