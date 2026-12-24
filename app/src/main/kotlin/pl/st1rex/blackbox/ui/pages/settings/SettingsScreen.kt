package pl.st1rex.blackbox.ui.pages.settings

import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.st1rex.blackbox.BuildConfig
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.maps.MapSource
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.data.settings.SettingsRepository
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.DetailTransition
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Notice
import pl.st1rex.blackbox.ui.components.PanelTitle
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.SatinGroup
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.StorageCard
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.storageReport
import pl.st1rex.blackbox.ui.components.versionLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

private enum class Section(val title: Int) {
    HOME(R.string.settings), RECORD(R.string.recording), ALERTS(R.string.warning_title),
    MAP(R.string.map_settings), ZIP(R.string.backup_title), STORAGE(R.string.local_data), ABOUT(R.string.about_app),
}

/** Keeps the settings index compact and restores the previous section on Back. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    repository: SettingsRepository,
    demo: Boolean,
    onToggleDemo: (() -> Unit)?,
    onSetup: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(Section.HOME) }
    val failed by repository.failed.collectAsStateWithLifecycle()
    val back = { page = Section.HOME }
    BackHandler(page != Section.HOME, back)
    DetailTransition(page, Section.HOME) { section ->
        ScreenContent(stringResource(section.title), back = if (section == Section.HOME) null else back) {
            if (failed) {
                Notice(stringResource(R.string.settings_failed), error = true)
                SatinAction(stringResource(R.string.settings_retry), onClick = repository::retryRead)
                if (section == Section.HOME) {
                    SatinRow(Symbol.DATABASE, stringResource(R.string.local_data)) { page = Section.STORAGE }
                    return@ScreenContent
                }
            }
            when (section) {
                Section.HOME -> SettingsIndex(settings, demo, onToggleDemo, onSetup) { page = it }
                Section.RECORD -> RecordingSettings(settings, repository)
                Section.ALERTS -> AlertSettings(settings, repository)
                Section.MAP -> MapSettings(settings.mapSource, back)
                Section.ZIP -> BackupSettings(back)
                Section.STORAGE -> StorageCard()
                Section.ABOUT -> {
                    SatinGroup {
                        SatinRow(Symbol.INFO, stringResource(R.string.app_name), versionLabel())
                        RowDivider()
                        SatinRow(Symbol.PHONE, Build.MODEL, stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT))
                    }
                    Caption(stringResource(R.string.place_privacy), Modifier.padding(vertical = 8.dp))
                    Caption(stringResource(R.string.libraries), Modifier.padding(vertical = 8.dp))
                    Caption(stringResource(R.string.licenses))
                }
            }
        }
    }
}

/** Keeps the result visible until acknowledged and flags partially restored settings. */
@Composable
internal fun ColumnScope.MaintenanceResult(title: String, detail: String?, warning: Boolean, done: () -> Unit) {
    val colors = RikkaTheme.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(64.dp).background(colors.secondary, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            InstrumentIcon(if (warning) Symbol.ALERT else Symbol.CHECK,
                if (warning) colors.warning else colors.success, Modifier.size(30.dp))
        }
        Spacer(Modifier.size(16.dp))
        PanelTitle(title)
        if (detail != null) Caption(detail, Modifier.padding(top = 10.dp), centered = true)
    }
    Spacer(Modifier.weight(1f))
    SatinAction(stringResource(R.string.action_done), onClick = done)
}

/** Groups recording, local data and device preferences in the same order as the Satyna preview. */
@Composable
private fun SettingsIndex(
    settings: AppSettings,
    demo: Boolean,
    onToggleDemo: (() -> Unit)?,
    onSetup: () -> Unit,
    open: (Section) -> Unit,
) {
    val free = storageReport(false)?.getOrNull()?.freeBytes?.let { Formatter.formatFileSize(LocalContext.current, it) }
    val loaded = settings.setupShown != null
    if (loaded) {
        SatinGroup {
            SatinRow(Symbol.RECORD, stringResource(R.string.recording), "STOP") { open(Section.RECORD) }
            RowDivider()
            SatinRow(Symbol.BELL, stringResource(R.string.warning_title), warningSummary(settings)) { open(Section.ALERTS) }
        }
    }
    SatinGroup {
        if (loaded) {
            val label = when (settings.mapSource) {
                MapSource.LOCAL -> "PMTiles"
                MapSource.OPEN_FREE_MAP -> "OpenFreeMap"
                MapSource.NONE -> stringResource(R.string.map_route_only)
            }
            SatinRow(Symbol.MAP, stringResource(R.string.map_short), label) { open(Section.MAP) }
            RowDivider()
        }
        SatinRow(Symbol.ZIP, stringResource(R.string.zip_short), "ZIP") { open(Section.ZIP) }
        RowDivider()
        SatinRow(Symbol.DATABASE, stringResource(R.string.local_data), free?.let { stringResource(R.string.storage_free, it) } ?: "—") {
            open(Section.STORAGE)
        }
    }
    SatinGroup {
        SatinRow(Symbol.SHIELD, stringResource(R.string.setup_title), action = onSetup)
        RowDivider()
        if (onToggleDemo != null) {
            SatinRow(Symbol.PULSE, stringResource(R.string.demo_short), checked = demo, action = onToggleDemo)
            RowDivider()
        }
        SatinRow(Symbol.INFO, stringResource(R.string.about_app), BuildConfig.VERSION_NAME) { open(Section.ABOUT) }
    }
}
