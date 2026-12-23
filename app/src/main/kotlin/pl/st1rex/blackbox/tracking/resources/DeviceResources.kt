package pl.st1rex.blackbox.tracking.resources

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.tracking.RecorderConfig
import pl.st1rex.blackbox.tracking.recording.RecordingError

enum class PowerState { BATTERY, CONNECTED, NOT_CHARGING, CHARGING, FULL, UNKNOWN }

enum class ResourceWarning { BATTERY, STORAGE, BOTH }

data class DeviceResources(
    val power: PowerState,
    val batteryPercent: Int?,
    val temperatureCelsius: Double?,
    val overheated: Boolean,
    val availableBytes: Long?,
    val warning: ResourceWarning? = null,
) {
    private val draining = power == PowerState.BATTERY || power == PowerState.NOT_CHARGING
    val criticalError = when {
        overheated -> RecordingError.OVERHEATED
        availableBytes != null && availableBytes <= RecorderConfig.STORAGE_RESERVE_BYTES ->
            RecordingError.LOW_STORAGE
        batteryPercent != null && batteryPercent <= RecorderConfig.MIN_BATTERY_PERCENT && draining -> RecordingError.LOW_BATTERY
        else -> null
    }
    /** Keeps configurable warnings separate from immutable recording safeguards. */
    fun withWarnings(settings: AppSettings): DeviceResources {
        val lowBattery = draining && batteryPercent != null && batteryPercent <= settings.batteryWarningPercent
        val lowSpace = availableBytes != null && availableBytes <= settings.storageWarningMb * 1_000_000L
        val alert = when {
            criticalError != null -> null
            lowBattery && lowSpace -> ResourceWarning.BOTH
            lowBattery -> ResourceWarning.BATTERY
            lowSpace -> ResourceWarning.STORAGE
            else -> null
        }
        return copy(warning = alert)
    }
}

/** Samples the app volume and sticky battery report without keeping a broadcast receiver registered. */
internal fun Context.observeResources() = flow {
    val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    while (true) {
        val battery = try {
            registerReceiver(null, filter)
        } catch (_: SecurityException) {
            null
        }
        val bytes = try {
            filesDir.usableSpace
        } catch (_: SecurityException) {
            null
        }
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 0) ?: 0
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val percent = if (scale > 0 && level in 0..scale) (level * 100L / scale).toInt() else null
        val temperature = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeUnless { it == Int.MIN_VALUE }?.div(10.0)
        emit(
            DeviceResources(
                power = battery?.powerState() ?: PowerState.UNKNOWN,
                batteryPercent = percent,
                temperatureCelsius = temperature,
                overheated = battery?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0) == BatteryManager.BATTERY_HEALTH_OVERHEAT,
                availableBytes = bytes,
            ),
        )
        delay(RecorderConfig.RESOURCE_INTERVAL_MS)
    }
}.flowOn(Dispatchers.IO)

/** Distinguishes an attached cable from a battery that is actually charging. */
private fun Intent.powerState(): PowerState {
    val plugged = getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
    if (plugged == 0) return PowerState.BATTERY
    return when (getIntExtra(BatteryManager.EXTRA_STATUS, 0)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> PowerState.CHARGING
        BatteryManager.BATTERY_STATUS_FULL -> PowerState.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING,
        BatteryManager.BATTERY_STATUS_DISCHARGING -> PowerState.NOT_CHARGING
        else -> if (plugged > 0) PowerState.CONNECTED else PowerState.UNKNOWN
    }
}
