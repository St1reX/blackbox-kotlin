package pl.st1rex.blackbox.ui.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.StatusLight
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Reports the system provider setting independently of the preview mode. */
@Composable
fun GpsIndicator(status: GpsStatus) {
    val colors = RikkaTheme.colors
    when (status) {
        GpsStatus.CHECKING -> StatusLight(stringResource(R.string.gps_checking), colors.onMuted)
        GpsStatus.ENABLED -> StatusLight(stringResource(R.string.gps_enabled), colors.success)
        GpsStatus.DISABLED -> StatusLight(stringResource(R.string.gps_disabled), colors.warning)
    }
}
