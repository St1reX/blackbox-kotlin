package pl.st1rex.blackbox.ui.pages.settings

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.maps.MapSource
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.StatusLight
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the network option explicit and the offline archive independent of the selection. */
@Composable
internal fun MapSettings() {
    val context = LocalContext.current
    val app = context.applicationContext as BlackboxApplication
    val maps = app.maps
    val selected by maps.source.collectAsStateWithLifecycle()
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
    InstrumentCard(Modifier.fillMaxWidth()) {
        val colors = RikkaTheme.colors
        BasicText(stringResource(R.string.map_settings), style = RikkaTheme.typography.large.copy(color = colors.onSurface))
        BasicText(stringResource(R.string.map_privacy), style = RikkaTheme.typography.small.copy(color = colors.onMuted))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
            for (option in MapSource.entries) {
                val label = when (option) {
                    MapSource.LOCAL -> R.string.map_local
                    MapSource.OPEN_FREE_MAP -> R.string.map_online
                    MapSource.NONE -> R.string.map_none
                }
                val active = option == selected
                val tint = if (active) colors.primary else colors.onMuted
                val shape = RikkaTheme.shapes.md
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .background(if (active) colors.primary.copy(alpha = 0.1f) else colors.surface, shape)
                        .border(1.dp, if (active) tint else colors.border, shape)
                        .selectable(active, enabled = !busy, role = Role.RadioButton) {
                            confirm = false
                            failed = false
                            maps.select(option)
                        }.padding(RikkaTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
                ) {
                    BasicText(if (active) "●" else "○", style = RikkaTheme.typography.p.copy(color = tint))
                    BasicText(stringResource(label), style = RikkaTheme.typography.p.copy(color = tint))
                }
            }
        }
    }
    if (selected != MapSource.LOCAL) return
    InfoCard(stringResource(R.string.map_local), description) {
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
