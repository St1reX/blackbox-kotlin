package pl.st1rex.blackbox.ui.pages.diagnostics

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GnssReport
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingError
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.messageId
import pl.st1rex.blackbox.tracking.resources.DeviceResources
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.DetailTransition
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Notice
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.StorageCard
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.formatTripTime
import pl.st1rex.blackbox.ui.components.satinClick
import pl.st1rex.blackbox.ui.components.satinGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

private enum class Detail(val title: Int, val icon: Symbol) {
    HOME(R.string.diagnostics, Symbol.PULSE), GPS(R.string.diag_fix, Symbol.GPS),
    WRITER(R.string.diag_recorder, Symbol.RECORD), PHONE(R.string.diag_phone, Symbol.BATTERY),
    MEMORY(R.string.space_warning, Symbol.DATABASE),
}

/** Keeps live receiver information separate from session and storage diagnostics. */
@Composable
fun DiagnosticsScreen(
    status: GpsStatus,
    reading: GpsReading?,
    satellites: Flow<GnssReport>,
    recording: RecordingState,
    resources: DeviceResources?,
    onSetup: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(Detail.HOME) }
    val back = { page = Detail.HOME }
    BackHandler(page != Detail.HOME, back)
    val fix = reading as? GpsReading.Fix
    val report = if (page == Detail.HOME || page == Detail.GPS) currentReport(status, reading, satellites)
        else GnssReport.Waiting
    val error = (recording as? RecordingState.Error)?.reason ?: resources?.criticalError
    DetailTransition(page, Detail.HOME) { detail ->
        val showGnss = detail == Detail.HOME || detail == Detail.GPS
        ScreenContent(stringResource(detail.title), back = if (detail == Detail.HOME) null else back, glow = showGnss) {
            when {
                error != null -> Notice(stringResource(error.messageId()), error = true)
                resources?.warning != null -> Notice(stringResource(resources.warning.messageId()))
                reading is GpsReading.Lost -> Notice(stringResource(R.string.diag_lost))
                status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired ->
                    Notice(stringResource(R.string.recording_needs_setup))
            }
            if (showGnss) GnssCard(status, reading, report, detailed = detail == Detail.GPS)
            when (detail) {
                Detail.HOME -> {
                    val recorder = (LocalContext.current.applicationContext as BlackboxApplication).recorder
                    val progress by recorder.progress.collectAsStateWithLifecycle()
                    val failure by recorder.lastFailure.collectAsStateWithLifecycle()
                    val accuracy = fix?.sample?.horizontalAccuracyMeters?.let { stringResource(R.string.diag_accuracy, it) }
                    val battery = resources?.batteryPercent?.let { stringResource(R.string.battery_level, it) }
                    val temperature = resources?.temperatureCelsius?.let { stringResource(R.string.battery_temperature, it) }
                    val space = resources?.availableBytes?.let { Formatter.formatFileSize(LocalContext.current, it) }
                    val saved = when {
                        recording is RecordingState.Error -> stringResource(R.string.diag_stopped)
                        !recording.active -> stringResource(R.string.diag_idle)
                        else -> progress?.let { stringResource(R.string.diag_samples, it.savedSamples) } ?: "—"
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tile(Detail.GPS, accuracy ?: "—") { page = it }
                        Tile(Detail.WRITER, saved) { page = it }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Tile(Detail.PHONE, listOfNotNull(battery, temperature).joinToString(" · ").ifEmpty { "—" }) { page = it }
                        Tile(Detail.MEMORY, space ?: "—") { page = it }
                    }
                    val issue = failure
                    if (error == null && issue != null) {
                        Caption(
                            stringResource(R.string.last_failure, formatTripTime(issue.timeUtcMs), stringResource(issue.error.messageId())),
                            Modifier.padding(top = 12.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    when (error) {
                        RecordingError.LOW_STORAGE, RecordingError.WRITE_FAILED ->
                            SatinAction(stringResource(R.string.diag_memory)) { page = Detail.MEMORY }
                        RecordingError.LOW_BATTERY, RecordingError.OVERHEATED ->
                            SatinAction(stringResource(R.string.diag_battery)) { page = Detail.PHONE }
                        else -> Unit
                    }
                    SatinAction(stringResource(R.string.device_setup), primary = false, onClick = onSetup)
                }
                Detail.GPS -> {
                    if (fix != null) FixRows(fix)
                    Caption(stringResource(R.string.gps_note))
                    SatinAction(stringResource(R.string.device_setup), primary = false, onClick = onSetup)
                }
                Detail.WRITER -> {
                    if (recording.active) RecordingIndicator(recording)
                    WriterCard()
                }
                Detail.PHONE -> {
                    DeviceRows(resources)
                    SatinAction(stringResource(R.string.device_setup), primary = false, onClick = onSetup)
                }
                Detail.MEMORY -> StorageCard()
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Keeps the icon, value and label in the Orbit tile order. */
@Composable
private fun RowScope.Tile(detail: Detail, value: String, open: (Detail) -> Unit) {
    val colors = RikkaTheme.colors
    Column(
        Modifier.weight(1f).heightIn(min = 101.dp).satinClick { open(detail) }.clip(RoundedCornerShape(19.dp))
            .background(satinGradient).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            InstrumentIcon(detail.icon)
            InstrumentIcon(Symbol.NEXT, colors.onMuted, Modifier.size(15.dp))
        }
        Column {
            BasicText(value, style = RikkaTheme.typography.large.copy(
                color = colors.onSurface, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.4).sp,
            ))
            Caption(stringResource(detail.title))
        }
    }
}
