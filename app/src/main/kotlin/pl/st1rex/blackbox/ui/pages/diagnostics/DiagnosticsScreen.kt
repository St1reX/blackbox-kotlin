package pl.st1rex.blackbox.ui.pages.diagnostics

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.local.StorageCounts
import pl.st1rex.blackbox.tracking.GpsRate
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

/** Shows the actual provider setting and fresh readings independently of demo mode. */
@Composable
fun DiagnosticsScreen(
    status: GpsStatus,
    reading: GpsReading?,
    rate: GpsRate,
    satellites: Flow<GnssReport>,
    recording: RecordingState,
    resources: DeviceResources?,
    counts: Flow<StorageCounts>,
    onSetup: () -> Unit,
) {
    ScreenContent(stringResource(R.string.diagnostics)) {
        GnssCard(status, reading, satellites)
        RecorderCard(recording, resources)
        InfoCard(
            Build.MODEL,
            stringResource(R.string.android_version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
        )
        val hz = (reading as? GpsReading.Fix)?.measuredHz
        val measured = hz?.let { stringResource(R.string.gps_hz, it) } ?: "—"
        InfoCard(
            stringResource(R.string.gps_source),
            stringResource(R.string.gps_frequency, rate.hz, measured) + "\n" + stringResource(R.string.gps_note),
        ) {
            GpsIndicator(status)
            GpsReadingLabel(reading)
        }
        if (reading is GpsReading.Fix) GpsSampleCard(reading.sample)
        StorageCard(counts)
        ActionButton(stringResource(R.string.device_setup), onSetup, Modifier.fillMaxWidth())
    }
}

/** Shows persisted totals only, keeping a failed read distinct from an empty database. */
@Composable
private fun StorageCard(counts: Flow<StorageCounts>) {
    val results = remember(counts) {
        counts.map { Result.success(it) }.catch { emit(Result.failure(it)) }
    }
    val result by results.collectAsStateWithLifecycle(initialValue = null)
    val totals = result?.getOrNull()
    val description = when {
        totals != null -> stringResource(R.string.storage_counts, totals.trips, totals.samples, totals.events)
        result == null -> stringResource(R.string.storage_loading)
        else -> stringResource(R.string.storage_failed)
    }
    InfoCard(stringResource(R.string.storage_title), description)
}
