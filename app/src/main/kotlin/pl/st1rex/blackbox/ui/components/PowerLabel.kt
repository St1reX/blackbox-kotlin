package pl.st1rex.blackbox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.resources.PowerState

/** Distinguishes charging from an attached cable on every device status screen. */
@Composable
fun powerLabel(state: PowerState?): String {
    val power = when (state) {
        PowerState.CHARGING -> R.string.power_charging
        PowerState.FULL -> R.string.power_full
        PowerState.CONNECTED -> R.string.power_connected
        PowerState.NOT_CHARGING -> R.string.power_not_charging
        PowerState.BATTERY -> R.string.power_battery
        PowerState.UNKNOWN, null -> R.string.power_unknown
    }
    return stringResource(power)
}
