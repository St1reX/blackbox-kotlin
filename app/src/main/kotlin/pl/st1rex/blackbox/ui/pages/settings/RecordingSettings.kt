package pl.st1rex.blackbox.ui.pages.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.data.settings.SettingsRepository
import pl.st1rex.blackbox.ui.components.InfoCard
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Changes manual controls and advisory alerts without exposing critical shutdown limits. */
@Composable
internal fun RecordingSettings(settings: AppSettings, repository: SettingsRepository) {
    InfoCard(stringResource(R.string.recording), stringResource(R.string.recording_note)) {
        ToggleRow(stringResource(R.string.confirm_stop), settings.confirmStop, repository::confirmStop)
        ToggleRow(stringResource(R.string.keep_screen), settings.keepScreenOn, repository::keepScreenOn)
    }
    InfoCard(stringResource(R.string.warning_title), stringResource(R.string.warning_note)) {
        Threshold(
            R.string.battery_warning, R.string.battery_level, AppSettings.batteryOptions,
            settings.batteryWarningPercent, repository::warnAtBattery,
        )
        Threshold(
            R.string.space_warning, R.string.megabytes, AppSettings.storageOptions,
            settings.storageWarningMb, repository::warnAtStorage,
        )
    }
}

/** Exposes the whole setting row as one accessible switch. */
@Composable
private fun ToggleRow(label: String, enabled: Boolean, change: (Boolean) -> Unit) {
    val colors = RikkaTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(enabled, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.md),
    ) {
        BasicText(label, Modifier.weight(1f), style = RikkaTheme.typography.p.copy(color = colors.onSurface))
        BasicText(
            stringResource(if (enabled) R.string.option_on else R.string.option_off),
            style = RikkaTheme.typography.p.copy(color = if (enabled) colors.primary else colors.onMuted),
        )
    }
}

/** Wraps mutually exclusive warning values on narrow displays. */
@Composable
private fun Threshold(label: Int, format: Int, options: List<Int>, selected: Int, change: (Int) -> Unit) {
    val colors = RikkaTheme.colors
    BasicText(stringResource(label), style = RikkaTheme.typography.p.copy(color = colors.onSurface))
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        for (value in options) {
            val active = value == selected
            BasicText(
                stringResource(format, value),
                Modifier.background(if (active) colors.primary else colors.background, RikkaTheme.shapes.md)
                    .selectable(active, role = Role.RadioButton) { change(value) }
                    .padding(14.dp),
                style = RikkaTheme.typography.p.copy(color = if (active) colors.onPrimary else colors.onSurface),
            )
        }
    }
}
