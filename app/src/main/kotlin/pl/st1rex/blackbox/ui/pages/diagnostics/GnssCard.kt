package pl.st1rex.blackbox.ui.pages.diagnostics

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GnssReport
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.OrbitRing

/** Keeps one receiver subscription during animated changes of the selected panel. */
@Composable
internal fun currentReport(status: GpsStatus, reading: GpsReading?, reports: Flow<GnssReport>): GnssReport =
    when {
        status != GpsStatus.ENABLED -> GnssReport.Waiting
        reading == GpsReading.PermissionRequired -> GnssReport.PermissionRequired
        reading == GpsReading.Unavailable -> GnssReport.Unavailable
        else -> reports.collectAsStateWithLifecycle(GnssReport.Waiting, minActiveState = Lifecycle.State.RESUMED).value
    }

/** Shows satellite counts independently of the first position fix. */
@Composable
internal fun GnssCard(status: GpsStatus, reading: GpsReading?, report: GnssReport, detailed: Boolean) {
    val satellites = report as? GnssReport.Satellites
    val measured = (reading as? GpsReading.Fix)?.measuredHz
    Column(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (status == GpsStatus.ENABLED) GpsReadingLabel(reading) else GpsIndicator(status)
            }
            Caption(measured?.let { stringResource(R.string.gps_hz, it) } ?: "— Hz")
        }
        OrbitRing(
            value = satellites?.used?.toString() ?: "—",
            fraction = satellites?.takeIf { it.visible > 0 }?.let { it.used.toFloat() / it.visible },
            caption = stringResource(R.string.diag_satellites),
            total = satellites?.visible?.toString() ?: "—",
            animateArc = true,
        )
        val note = when {
            status == GpsStatus.DISABLED -> stringResource(R.string.gps_disabled)
            status == GpsStatus.CHECKING -> stringResource(R.string.gps_checking)
            report == GnssReport.PermissionRequired -> stringResource(R.string.gps_permission_required)
            report == GnssReport.Unavailable -> stringResource(R.string.gnss_unavailable)
            detailed || satellites == null -> reportTiming(satellites, reading)
            else -> null
        }
        if (note != null) Caption(note, centered = true)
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
    return "$reportText   ·   $timing"
}
