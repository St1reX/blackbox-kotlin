package pl.st1rex.blackbox.ui.pages.settings

import android.content.ActivityNotFoundException
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.maps.MapSource
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.Notice
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.SatinChoice
import pl.st1rex.blackbox.ui.components.Symbol

/** Keeps the network option explicit and the offline archive independent of the selection. */
@Composable
internal fun ColumnScope.MapSettings(selected: MapSource, back: () -> Unit) {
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
    var result by remember { mutableStateOf<Int?>(null) }

    /** Serializes file actions and reports errors without touching trip storage. */
    fun change(success: Int, action: suspend () -> Unit) {
        if (busy || app.recorder.state.value.active) return
        busy = true
        copied = 0L
        failed = false
        confirm = false
        scope.launch {
            try {
                action()
                result = success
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
        if (uri != null) change(R.string.map_imported) { maps.install(uri) { copied = it } }
    }
    result?.let {
        MaintenanceResult(stringResource(it), null, false, back)
        return
    }
    val size = archive?.let { Formatter.formatFileSize(context, it.length()) }
    val enabled = !busy && !recording.active
    if (recording.active) Notice(stringResource(R.string.map_locked))
    Column(Modifier.selectableGroup()) {
        for (option in MapSource.entries) {
            val (icon, label, note) = when (option) {
                MapSource.LOCAL -> Triple(Symbol.MAP, "PMTiles",
                    if (size == null) stringResource(R.string.map_missing) else stringResource(R.string.map_installed, size))
                MapSource.OPEN_FREE_MAP -> Triple(Symbol.GPS, "OpenFreeMap", stringResource(R.string.map_network))
                MapSource.NONE -> Triple(Symbol.ROUTE, stringResource(R.string.map_route_only), stringResource(R.string.map_none))
            }
            SatinChoice(icon, label, note, selected == option, enabled) {
                confirm = false
                failed = false
                app.settings.selectMap(option)
            }
        }
    }
    if (selected == MapSource.OPEN_FREE_MAP) Notice(stringResource(R.string.map_privacy))
    if (failed) Notice(stringResource(R.string.map_file_error), error = true)
    if (archive == null && selected == MapSource.LOCAL) Caption(stringResource(R.string.map_import_note))
    Spacer(Modifier.weight(1f))
    when {
        busy -> Notice(stringResource(R.string.map_busy, Formatter.formatFileSize(context, copied)))
        !enabled -> return
        confirm -> {
            Notice(stringResource(R.string.map_remove_note))
            SatinAction(stringResource(R.string.map_confirm)) { change(R.string.map_removed) { maps.remove() } }
            SatinAction(stringResource(R.string.history_cancel), primary = false) { confirm = false }
        }
        else -> {
            SatinAction(stringResource(if (archive == null) R.string.map_import else R.string.map_replace)) {
                try {
                    picker.launch(arrayOf("*/*"))
                } catch (_: ActivityNotFoundException) {
                    failed = true
                } catch (_: SecurityException) {
                    failed = true
                }
            }
            if (archive != null) SatinAction(stringResource(R.string.map_remove), primary = false) { confirm = true }
        }
    }
    Spacer(Modifier.height(12.dp))
}
