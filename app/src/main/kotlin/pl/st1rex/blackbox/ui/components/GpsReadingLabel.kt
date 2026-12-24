package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Distinguishes the availability of fresh data from the GPS switch itself. */
@Composable
fun GpsReadingLabel(reading: GpsReading?) {
    val colors = RikkaTheme.colors
    val (label, tint) = when (reading) {
        null -> R.string.empty to colors.onMuted
        GpsReading.Waiting, is GpsReading.Stale -> R.string.gps_waiting to colors.onMuted
        GpsReading.PermissionRequired -> R.string.gps_permission_required to colors.warning
        GpsReading.Unavailable -> R.string.gps_unavailable to colors.destructive
        is GpsReading.Lost -> R.string.gps_lost to colors.warning
        is GpsReading.Fix -> R.string.gps_live to colors.success
    }
    BasicText(stringResource(label), style = RikkaTheme.typography.muted.copy(color = tint))
}
