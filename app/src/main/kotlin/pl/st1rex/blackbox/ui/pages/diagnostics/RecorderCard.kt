package pl.st1rex.blackbox.ui.pages.diagnostics

import android.text.format.Formatter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.messageId
import pl.st1rex.blackbox.tracking.resources.DeviceResources
import pl.st1rex.blackbox.tracking.resources.PowerState
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.StatusLight
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Displays the same resource snapshot used by the recorder, preserving missing values. */
@Composable
fun RecorderCard(state: RecordingState, resources: DeviceResources?) {
    val context = LocalContext.current
    val power = when (resources?.power) {
        PowerState.CHARGING -> R.string.power_charging
        PowerState.FULL -> R.string.power_full
        PowerState.CONNECTED -> R.string.power_connected
        PowerState.NOT_CHARGING -> R.string.power_not_charging
        PowerState.BATTERY -> R.string.power_battery
        PowerState.UNKNOWN, null -> R.string.power_unknown
    }
    val level = resources?.batteryPercent?.let { stringResource(R.string.battery_level, it) } ?: "—"
    val temperature = resources?.temperatureCelsius?.let { stringResource(R.string.battery_temperature, it) } ?: "—"
    val space = resources?.availableBytes?.let { Formatter.formatFileSize(context, it) } ?: "—"
    val colors = RikkaTheme.colors
    val detail = RikkaTheme.typography.p.copy(color = colors.onMuted)
    InstrumentCard(Modifier.fillMaxWidth()) {
        BasicText(stringResource(R.string.recording), style = RikkaTheme.typography.large.copy(color = colors.onSurface))
        RecordingIndicator(state)
        BasicText(stringResource(power), style = detail)
        BasicText(stringResource(R.string.battery_readings, level, temperature), style = detail)
        BasicText(stringResource(R.string.space_available, space), style = detail)
        val critical = resources?.criticalError
        if (critical != null && critical != (state as? RecordingState.Error)?.reason) {
            StatusLight(stringResource(critical.messageId()), colors.destructive)
        }
    }
}
