package pl.st1rex.blackbox.ui.pages.settings

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.StatusLight
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Imports one document without requesting access to the rest of the device storage. */
@Composable
internal fun OfflineMapSettings() {
    val context = LocalContext.current
    val app = context.applicationContext as BlackboxApplication
    val maps = app.maps
    val archive by maps.archive.collectAsStateWithLifecycle()
    val recording by app.recorder.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(0L) }
    var failed by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    /** Serializes file actions and reports errors without touching trip storage. */
    fun change(action: suspend () -> Unit) {
        if (busy || app.recorder.state.value.active) return
        busy = true
        copied = 0L
        failed = false
        confirm = false
        scope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) change { maps.install(uri) { copied = it } }
    }
    val description = archive?.let {
        stringResource(R.string.map_installed, Formatter.formatFileSize(context, it.length()))
    } ?: stringResource(R.string.map_import_note)
    InfoCard(stringResource(R.string.map_settings), description) {
        val colors = RikkaTheme.colors
        if (failed) StatusLight(stringResource(R.string.map_file_error), colors.destructive)
        when {
            busy -> StatusLight(
                stringResource(R.string.map_busy, Formatter.formatFileSize(context, copied)),
                colors.primary,
            )
            recording.active -> StatusLight(stringResource(R.string.map_locked), colors.onMuted)
            confirm -> {
                ActionButton(stringResource(R.string.history_cancel), { confirm = false }, Modifier.fillMaxWidth())
                ActionButton(stringResource(R.string.map_confirm), { change { maps.remove() } }, Modifier.fillMaxWidth())
            }
            else -> {
                val label = if (archive == null) R.string.map_import else R.string.map_replace
                ActionButton(stringResource(label), { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
                if (archive != null) {
                    ActionButton(stringResource(R.string.map_remove), { confirm = true }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
