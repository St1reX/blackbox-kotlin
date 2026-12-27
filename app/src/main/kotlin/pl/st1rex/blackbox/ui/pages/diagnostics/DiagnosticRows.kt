package pl.st1rex.blackbox.ui.pages.diagnostics

import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.motion.MOTION_HZ
import pl.st1rex.blackbox.tracking.resources.DeviceResources
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.SatinGroup
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.powerLabel
import pl.st1rex.blackbox.ui.components.versionLabel

/** Shows device information independently of the current GPS fix. */
@Composable
internal fun DeviceRows(resources: DeviceResources?) {
    SatinGroup {
        SatinRow(Symbol.BATTERY, stringResource(R.string.diag_charge),
            resources?.batteryPercent?.let { stringResource(R.string.battery_level, it) } ?: "—")
        RowDivider()
        SatinRow(Symbol.PULSE, stringResource(R.string.diag_temperature),
            resources?.temperatureCelsius?.let { stringResource(R.string.battery_temperature, it) } ?: "—")
        RowDivider()
        SatinRow(Symbol.BATTERY, stringResource(R.string.diag_power), powerLabel(resources?.power))
        RowDivider()
        SatinRow(Symbol.PHONE, Build.MODEL, stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT))
        RowDivider()
        SatinRow(Symbol.INFO, stringResource(R.string.app_name), versionLabel())
    }
    SensorRows()
}

/** Reports hardware availability and delivered event rates without starting a second listener. */
@Composable
private fun SensorRows() {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val state by app.recorder.motion.collectAsStateWithLifecycle()
    val manager = remember(app) { app.getSystemService(SensorManager::class.java) }
    /** Keeps unavailable hardware distinct from a disabled sensor stream. */
    @Composable
    fun sensor(type: Int, label: Int, hz: Double?) {
        val name = remember(manager, type) { manager?.getDefaultSensor(type)?.name }
        val value = when {
            name == null -> R.string.sensor_missing
            state.failed -> R.string.motion_failed
            !state.enabled -> R.string.motion_off
            else -> R.string.sensor_idle
        }
        SatinRow(
            Symbol.PULSE, stringResource(label),
            value = hz?.let { stringResource(R.string.gps_hz, it) } ?: stringResource(value),
            note = name?.let { stringResource(R.string.sensor_rate, MOTION_HZ, it) },
        )
    }
    SatinGroup {
        sensor(Sensor.TYPE_ACCELEROMETER, R.string.sensor_accel, state.accelerationHz)
        RowDivider()
        sensor(Sensor.TYPE_GYROSCOPE, R.string.sensor_gyro, state.rotationHz)
    }
}

/** Preserves reported measurement uncertainties and converts both speed fields to km/h. */
@Composable
internal fun FixRows(fix: GpsReading.Fix) {
    val sample = fix.sample
    /** Shows a missing field as unknown rather than zero. */
    @Composable
    fun measurement(value: Number?, uncertainty: Number?, unit: String): String = when {
        value == null -> "—"
        uncertainty == null -> stringResource(R.string.gps_value, value.toDouble(), unit)
        else -> stringResource(R.string.gps_value_accuracy, value.toDouble(), uncertainty.toDouble(), unit)
    }
    SatinGroup {
        SatinRow(Symbol.PIN, stringResource(R.string.diag_position),
            stringResource(R.string.gps_coordinates, sample.latitudeDegrees, sample.longitudeDegrees))
        RowDivider()
        SatinRow(Symbol.GPS, stringResource(R.string.gps_accuracy), measurement(sample.horizontalAccuracyMeters, null, "m"))
        RowDivider()
        SatinRow(Symbol.DIAL, stringResource(R.string.chart_speed),
            measurement(sample.speedMps?.times(3.6), sample.speedAccuracyMps?.times(3.6), stringResource(R.string.speed_unit)))
        RowDivider()
        SatinRow(Symbol.MOUNTAIN, stringResource(R.string.gps_altitude), measurement(sample.altitudeMeters, sample.verticalAccuracyMeters, "m"))
        RowDivider()
        SatinRow(Symbol.ROUTE, stringResource(R.string.gps_bearing), measurement(sample.bearingDegrees, sample.bearingAccuracyDegrees, "°"))
        RowDivider()
        SatinRow(Symbol.TIME, "UTC", Instant.ofEpochMilli(sample.timestampUtcMs).toString())
        RowDivider()
        SatinRow(Symbol.PULSE, stringResource(R.string.diag_requested), stringResource(R.string.gps_rate, fix.requestedHz))
    }
}
