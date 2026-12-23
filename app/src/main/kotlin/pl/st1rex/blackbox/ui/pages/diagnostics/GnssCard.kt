package pl.st1rex.blackbox.ui.pages.diagnostics

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GnssReport
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.ui.components.InstrumentCard
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows satellite counts independently of the first position fix. */
@Composable
fun GnssCard(status: GpsStatus, reading: GpsReading?, reports: Flow<GnssReport>) {
    val colors = RikkaTheme.colors
    val report = when {
        status != GpsStatus.ENABLED -> GnssReport.Waiting
        reading == GpsReading.PermissionRequired -> GnssReport.PermissionRequired
        reading == GpsReading.Unavailable -> GnssReport.Unavailable
        else -> reports.collectAsStateWithLifecycle(GnssReport.Waiting, minActiveState = Lifecycle.State.RESUMED).value
    }
    val satellites = report as? GnssReport.Satellites
    InstrumentCard(Modifier.fillMaxWidth()) {
        BasicText(stringResource(R.string.gnss_title), style = RikkaTheme.typography.large.copy(color = colors.onSurface))
        SatelliteCount(stringResource(R.string.gnss_visible), satellites?.visible)
        SatelliteCount(stringResource(R.string.gnss_used), satellites?.used)
        val note = when {
            status == GpsStatus.DISABLED -> stringResource(R.string.gps_disabled)
            status == GpsStatus.CHECKING -> stringResource(R.string.gps_checking)
            report == GnssReport.PermissionRequired -> stringResource(R.string.gps_permission_required)
            report == GnssReport.Unavailable -> stringResource(R.string.gnss_unavailable)
            else -> reportTiming(satellites, reading)
        }
        BasicText(note, style = RikkaTheme.typography.small.copy(color = colors.onMuted))
    }
}

/** Uses a dash until the receiver actually reports a numeric value. */
@Composable
private fun SatelliteCount(label: String, count: Int?) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, Modifier.weight(1f), style = RikkaTheme.typography.p.copy(color = RikkaTheme.colors.onSurface))
        BasicText(count?.toString() ?: "—", style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.primary))
    }
}

/** Measures the age of the receiver report separately from the age of the position. */
@Composable
private fun reportTiming(satellites: GnssReport.Satellites?, reading: GpsReading?): String {
    val clock = remember {
        flow {
            while (true) {
                emit(SystemClock.elapsedRealtime())
                delay(1_000L)
            }
        }
    }
    val tick by clock.collectAsStateWithLifecycle(
        SystemClock.elapsedRealtime(),
        minActiveState = Lifecycle.State.RESUMED,
    )
    val now = remember(tick, satellites, reading) { SystemClock.elapsedRealtime() }
    val reportText = if (satellites == null) {
        stringResource(R.string.gnss_waiting)
    } else {
        stringResource(R.string.gnss_report_age, (now - satellites.receivedMs).coerceAtLeast(0) / 1_000)
    }
    val timing = when (reading) {
        GpsReading.Waiting -> {
            val since = remember { SystemClock.elapsedRealtime() }
            stringResource(R.string.gnss_wait_time, (now - since).coerceAtLeast(0) / 1_000)
        }
        is GpsReading.Fix -> {
            val age = (now - reading.sample.elapsedRealtimeNs / 1_000_000L).coerceAtLeast(0)
            stringResource(R.string.gnss_fix_age, age / 1_000.0)
        }
        else -> return reportText
    }
    return "$reportText\n$timing"
}
