package pl.st1rex.blackbox.ui.pages.settings

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.data.settings.SettingsRepository
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.StorageCard
import pl.st1rex.blackbox.ui.components.versionLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Groups persistent preferences separately from temporary demo mode and device information. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    repository: SettingsRepository,
    demo: Boolean,
    onToggleDemo: (() -> Unit)?,
    onSetup: () -> Unit,
) {
    ScreenContent(stringResource(R.string.settings)) {
        ActionButton(stringResource(R.string.device_setup), onSetup, Modifier.fillMaxWidth())
        val failed by repository.failed.collectAsStateWithLifecycle()
        if (failed) StatusLight(stringResource(R.string.settings_failed), RikkaTheme.colors.destructive)
        if (settings.setupShown != null) {
            RecordingSettings(settings, repository)
            MapSettings(settings.mapSource)
        }
        StorageCard(detailed = false)
        BackupSettings()
        if (onToggleDemo != null) {
            InfoCard(stringResource(R.string.demo_mode), stringResource(R.string.demo_note)) {
                ActionButton(
                    stringResource(if (demo) R.string.hide_demo else R.string.show_demo),
                    onToggleDemo,
                    Modifier.fillMaxWidth(),
                )
            }
        }
        val system = stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT)
        InfoCard(stringResource(R.string.about_app), versionLabel() + "\n" + system)
        InfoCard(stringResource(R.string.libraries), stringResource(R.string.licenses))
    }
}
