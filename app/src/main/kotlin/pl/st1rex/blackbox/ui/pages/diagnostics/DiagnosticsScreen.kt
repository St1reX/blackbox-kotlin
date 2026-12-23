package pl.st1rex.blackbox.ui.pages.diagnostics

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.flow.Flow
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GnssReport
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.resources.DeviceResources
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.GpsSampleCard
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.StorageCard
import pl.st1rex.blackbox.ui.components.versionLabel

/** Shows the actual provider setting and fresh readings independently of demo mode. */
@Composable
fun DiagnosticsScreen(
    status: GpsStatus,
    reading: GpsReading?,
    satellites: Flow<GnssReport>,
    recording: RecordingState,
    resources: DeviceResources?,
    onSetup: () -> Unit,
) {
    ScreenContent(stringResource(R.string.diagnostics)) {
        GnssCard(status, reading, satellites)
        RecorderCard(recording, resources)
        WriterCard()
        InfoCard(
            Build.MODEL,
            stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT) + "\n" + versionLabel(),
        )
        val hz = (reading as? GpsReading.Fix)?.measuredHz
        val measured = hz?.let { stringResource(R.string.gps_hz, it) } ?: "—"
        InfoCard(
            stringResource(R.string.gps_source),
            stringResource(R.string.gps_frequency, measured) + "\n" + stringResource(R.string.gps_note),
        ) {
            GpsIndicator(status)
            GpsReadingLabel(reading)
        }
        if (reading is GpsReading.Fix) GpsSampleCard(reading.sample)
        StorageCard(detailed = true)
        ActionButton(stringResource(R.string.device_setup), onSetup, Modifier.fillMaxWidth())
    }
}
