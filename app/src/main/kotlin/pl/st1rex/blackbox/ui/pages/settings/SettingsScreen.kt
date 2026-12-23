package pl.st1rex.blackbox.ui.pages.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.GpsRate
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps sampling changes and demo mode unavailable while recording. */
@Composable
fun SettingsScreen(
    demo: Boolean,
    onToggleDemo: (() -> Unit)?,
    rate: GpsRate,
    onRateChange: ((GpsRate) -> Unit)?,
    onSetup: () -> Unit,
) {
    ScreenContent(stringResource(R.string.settings)) {
        ActionButton(stringResource(R.string.device_setup), onSetup, Modifier.fillMaxWidth())
        InfoCard(stringResource(R.string.gps_rate, rate.hz), stringResource(R.string.gps_rate_note)) {
            if (onRateChange == null) {
                BasicText(
                    stringResource(R.string.gps_rate_locked),
                    style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onMuted),
                )
            } else {
                val next = if (rate == GpsRate.STANDARD) GpsRate.EXPERIMENTAL else GpsRate.STANDARD
                ActionButton(stringResource(R.string.gps_rate_select, next.hz), { onRateChange(next) }, Modifier.fillMaxWidth())
            }
        }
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
