package pl.st1rex.blackbox.ui.pages.diagnostics

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.time.Instant
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.ui.components.InstrumentCard
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Rounds values for display while preserving the original sample. */
@Composable
fun GpsSampleCard(sample: GpsSample) {
    val colors = RikkaTheme.colors
    InstrumentCard(Modifier.fillMaxWidth()) {
        BasicText(
            stringResource(R.string.gps_coordinates, sample.latitudeDegrees, sample.longitudeDegrees),
            style = RikkaTheme.typography.large.copy(color = colors.onSurface),
        )
        Measurement(R.string.gps_accuracy, sample.horizontalAccuracyMeters, null, "m")
        Measurement(R.string.gps_altitude, sample.altitudeMeters, sample.verticalAccuracyMeters, "m")
        Measurement(R.string.speed, sample.speedMps, sample.speedAccuracyMps, "m/s")
        Measurement(R.string.gps_bearing, sample.bearingDegrees, sample.bearingAccuracyDegrees, "°")
        BasicText(
            stringResource(R.string.gps_time, Instant.ofEpochMilli(sample.timestampUtcMs).toString()),
            style = RikkaTheme.typography.small.copy(color = colors.onMuted),
        )
    }
}

/** Adds uncertainty only when reported and leaves missing measurements blank. */
@Composable
private fun Measurement(label: Int, value: Number?, accuracy: Float?, unit: String) {
    val display = when {
        value == null -> "—"
        accuracy == null -> stringResource(R.string.gps_value, value.toDouble(), unit)
        else -> stringResource(R.string.gps_value_accuracy, value.toDouble(), accuracy, unit)
    }
    BasicText(
        stringResource(R.string.gps_line, stringResource(label), display),
        style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onSurface),
    )
}
