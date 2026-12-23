package pl.st1rex.blackbox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Reports the system provider setting independently of the preview mode. */
@Composable
fun GpsIndicator(status: GpsStatus) {
    val colors = RikkaTheme.colors
    when (status) {
        GpsStatus.CHECKING -> StatusLight(stringResource(R.string.gps_checking), colors.onMuted, Symbol.GPS)
        GpsStatus.ENABLED -> StatusLight(stringResource(R.string.gps_enabled), colors.success, Symbol.GPS)
        GpsStatus.DISABLED -> StatusLight(stringResource(R.string.gps_disabled), colors.warning, Symbol.GPS)
    }
}
