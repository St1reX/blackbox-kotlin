package pl.st1rex.blackbox.ui.pages.diagnostics

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.GpsReading
import pl.st1rex.blackbox.tracking.GpsStatus
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent

/** Shows the actual provider setting and fresh readings independently of demo mode. */
@Composable
fun DiagnosticsScreen(status: GpsStatus, reading: GpsReading?, onSetup: () -> Unit) {
    ScreenContent(stringResource(R.string.diagnostics)) {
        InfoCard(
            Build.MODEL,
            stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
        )
        InfoCard(stringResource(R.string.gps_source), stringResource(R.string.gps_note)) {
            GpsIndicator(status)
            GpsReadingLabel(reading)
        }
        if (reading is GpsReading.Fix) GpsSampleCard(reading.sample)
        ActionButton(stringResource(R.string.device_setup), onSetup, Modifier.fillMaxWidth())
    }
}
