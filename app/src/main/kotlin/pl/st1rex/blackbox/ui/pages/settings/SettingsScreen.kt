package pl.st1rex.blackbox.ui.pages.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent

/** Exposes device setup and optional demo mode. */
@Composable
fun SettingsScreen(
    demo: Boolean,
    onToggleDemo: (() -> Unit)?,
    onSetup: () -> Unit,
) {
    ScreenContent(stringResource(R.string.settings)) {
        ActionButton(stringResource(R.string.device_setup), onSetup, Modifier.fillMaxWidth())
        OfflineMapSettings()
        if (onToggleDemo != null) {
            InfoCard(stringResource(R.string.demo_mode), stringResource(R.string.demo_note)) {
                ActionButton(
                    stringResource(if (demo) R.string.hide_demo else R.string.show_demo),
                    onToggleDemo,
                    Modifier.fillMaxWidth(),
                )
            }
        }
        InfoCard(stringResource(R.string.recording), stringResource(R.string.recording_note))
    }
}
