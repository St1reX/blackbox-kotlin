package pl.st1rex.blackbox.ui.diagnostics

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.dashboard.GpsIndicator
import pl.st1rex.blackbox.ui.dashboard.GpsStatus

/** Displays device information without requesting location access. */
@Composable
fun DiagnosticsScreen(status: GpsStatus) {
    ScreenContent(stringResource(R.string.diagnostics)) {
        InfoCard(
            Build.MODEL,
            stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
        )
        InfoCard(stringResource(R.string.gps_source), stringResource(R.string.gps_note)) {
            GpsIndicator(status)
        }
    }
}
