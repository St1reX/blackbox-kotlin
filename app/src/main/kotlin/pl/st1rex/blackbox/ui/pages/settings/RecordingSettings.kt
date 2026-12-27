package pl.st1rex.blackbox.ui.pages.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.data.settings.SettingsRepository
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.SatinGroup
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.satinSelect
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Summarizes the advisory thresholds without changing critical stop limits. */
internal fun warningSummary(settings: AppSettings) = "${settings.batteryWarningPercent}% · ${settings.storageWarningMb} MB"

/** Keeps trip settings separate from temporary measurement overrides. */
@Composable
internal fun RecordingSettings(settings: AppSettings, repository: SettingsRepository) {
    SatinGroup {
        SatinRow(Symbol.RECORD, stringResource(R.string.confirm_stop), checked = settings.confirmStop) {
            repository.confirmStop(!settings.confirmStop)
        }
        RowDivider()
        SatinRow(Symbol.PHONE, stringResource(R.string.keep_screen), checked = settings.keepScreenOn) {
            repository.keepScreenOn(!settings.keepScreenOn)
        }
        RowDivider()
        SatinRow(
            Symbol.PULSE, stringResource(R.string.motion_record), note = stringResource(R.string.motion_setting),
            checked = settings.recordMotion,
        ) { repository.recordMotion(!settings.recordMotion) }
    }
    Caption(stringResource(R.string.recording_note))
    Threshold(stringResource(R.string.gps_loss_timeout), AppSettings.gpsLossOptions,
        settings.gpsLossSeconds, repository::warnAfterGpsLoss)
    Caption(stringResource(R.string.gps_loss_note), Modifier.padding(top = 8.dp))
}

/** Presents only the supported alert values. */
@Composable
internal fun AlertSettings(settings: AppSettings, repository: SettingsRepository) {
    Caption(stringResource(R.string.warning_note))
    Threshold(stringResource(R.string.battery_warning), AppSettings.batteryOptions, settings.batteryWarningPercent, repository::warnAtBattery)
    Threshold(stringResource(R.string.space_mb), AppSettings.storageOptions, settings.storageWarningMb, repository::warnAtStorage)
}

/** Lets large text wrap to another row while keeping each choice tappable. */
@Composable
private fun Threshold(title: String, options: List<Int>, selected: Int, change: (Int) -> Unit) {
    val colors = RikkaTheme.colors
    Caption(title, Modifier.padding(top = 20.dp, bottom = 8.dp))
    FlowRow(
        Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(17.dp)).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (value in options) {
            val active = value == selected
            val fill by animateColorAsState(if (active) colors.secondary else Color.Transparent, tween(SatinMotion.RESPONSE), label = "Threshold")
            Box(
                Modifier.widthIn(min = 48.dp).weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                    .background(fill).satinSelect(active, role = Role.RadioButton) { change(value) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(value.toString(), style = RikkaTheme.typography.small.copy(color = if (active) colors.onSurface else colors.onMuted))
            }
        }
    }
}
