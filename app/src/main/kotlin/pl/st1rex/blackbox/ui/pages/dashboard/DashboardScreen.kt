package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.gps.displaySpeedMps
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.tracking.recording.messageId
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TrendChart
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.powerLabel
import pl.st1rex.blackbox.ui.demo.DemoTrip
import pl.st1rex.blackbox.ui.pages.launch.LaunchIntro
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps synthetic readings separate from the current GPS fix. */
@Composable
fun DashboardScreen(
    status: GpsStatus,
    reading: GpsReading?,
    demo: Boolean,
    onToggleDemo: () -> Unit,
    recording: RecordingState,
    live: DashboardUiState?,
    recovery: RecoveryState,
    settings: AppSettings,
    onRecordingAction: () -> Unit,
) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    val sample = (reading as? GpsReading.Fix)?.sample?.takeUnless { demo }
    val speed = if (demo) DemoTrip.speedKmh else sample?.displaySpeedMps?.let { (it * 3.6).roundToInt() }
    val stopped = !demo && recording == RecordingState.Recording && sample != null &&
        live?.progress?.stoppedAtFixNs == sample.elapsedRealtimeNs
    val warning = live?.resources?.warning
    var details by rememberSaveable(recording) { mutableStateOf(false) }
    if (settings.keepScreenOn && recording == RecordingState.Recording) KeepDashboardAwake()

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = gap.lg), contentAlignment = Alignment.Center) {
        val landscape = maxWidth > maxHeight && maxWidth >= 460.dp
        val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val showChart = maxHeight >= 580.dp * scale && warning == null && recording !is RecordingState.Error
        val showMetrics = maxHeight >= (if (landscape) 300.dp else 410.dp) * scale
        val headerLimit = maxHeight * 0.37f
        val content: @Composable () -> Unit = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.weight(1f)) { LaunchIntro(recording.active) }
                BasicText(
                    if (demo || scale > 1.25f) stringResource(R.string.dashboard_more) else {
                        val battery = live?.resources?.batteryPercent?.let { stringResource(R.string.battery_level, it) }
                        listOfNotNull(battery, stringResource(R.string.dashboard_more)).joinToString("  ·  ")
                    },
                    Modifier.clickable { details = true }.padding(vertical = gap.lg, horizontal = gap.sm),
                    style = RikkaTheme.typography.small.copy(color = colors.primary),
                )
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(gap.xs),
            ) {
                if (demo) StatusLight(stringResource(R.string.demo), colors.primary)
                else SessionStatus(recording, recovery)
                when {
                    demo || status != GpsStatus.ENABLED -> GpsIndicator(status)
                    sample != null && sample.horizontalAccuracyMeters?.let { it.isFinite() && it >= 0 } == true ->
                        StatusLight(stringResource(R.string.dashboard_gps, sample.horizontalAccuracyMeters), colors.success, Symbol.GPS)
                    else -> GpsReadingLabel(reading)
                }
            }
            if (warning != null) StatusLight(stringResource(warning.messageId()), colors.warning)
            if (sample != null && speed == null) StatusLight(stringResource(R.string.dashboard_no_speed), colors.warning)
        }
        val controls: @Composable () -> Unit = {
            val button = Modifier.widthIn(max = 280.dp).fillMaxWidth()
            if (demo) ActionButton(stringResource(R.string.hide_demo), onToggleDemo, button)
            else RecordingControls(recording, recovery, status, reading, settings.confirmStop, onRecordingAction, button)
        }
        if (landscape) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                SpeedDial(speed, stopped, Modifier.weight(1f))
                Column(Modifier.weight(1.2f).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(gap.sm)) {
                        content()
                        if (showMetrics) TripMetrics(live, demo)
                        if (showChart) DashboardChart(reading, live, demo)
                    }
                    controls()
                }
            }
        } else {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap.sm),
            ) {
                Column(Modifier.heightIn(max = headerLimit).verticalScroll(rememberScrollState())) { content() }
                SpeedDial(speed, stopped, Modifier.weight(1f))
                if (showMetrics) TripMetrics(live, demo)
                if (showChart) DashboardChart(reading, live, demo)
                controls()
            }
        }
    }

    if (details) {
        Dialog(onDismissRequest = { details = false }) {
            InstrumentCard(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                TripMetrics(live, demo)
                DashboardChart(reading, live, demo)
                if (!demo && live != null) MeasurementDetails(sample, live)
                if (!recording.active) {
                    ActionButton(stringResource(if (demo) R.string.hide_demo else R.string.show_demo), {
                        details = false
                        onToggleDemo()
                    }, Modifier.fillMaxWidth())
                }
                ActionButton(stringResource(R.string.dashboard_close), { details = false }, Modifier.fillMaxWidth(), inverse = true)
            }
        }
    }
}

/** Uses the latest preview window even while a lost fix leaves a gap at the right edge. */
@Composable
private fun DashboardChart(reading: GpsReading?, live: DashboardUiState?, demo: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        MetricLabel(Symbol.CHART, stringResource(R.string.speed_window))
        if (demo) TrendChart(DemoTrip.trend)
        else if (live != null) {
            val points = when (reading) {
                is GpsReading.Fix -> reading.history
                is GpsReading.Lost -> reading.history
                else -> emptyList()
            }
            SpeedHistoryChart(points, live.nowMs)
        }
    }
}

/** Keeps power, course, altitude and saved sample counts accessible at every screen size. */
@Composable
private fun MeasurementDetails(sample: GpsSample?, live: DashboardUiState) {
    val progress = live.progress
    val resources = live.resources
    val level = resources?.batteryPercent?.let { stringResource(R.string.battery_level, it) } ?: "—"
    BasicText(
        stringResource(R.string.dashboard_power, level, powerLabel(resources?.power)),
        style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onMuted),
    )
    BasicText(
        stringResource(
            R.string.dashboard_details,
            sample?.altitudeMeters?.takeIf { it.isFinite() }?.let { stringResource(R.string.gps_value, it, "m") } ?: "—",
            bearingLabel(sample),
            sample?.horizontalAccuracyMeters?.takeIf { it.isFinite() && it >= 0f }
                ?.let { stringResource(R.string.accuracy_meters, it) } ?: "—",
            progress?.savedSamples?.toString() ?: "—",
        ),
        style = RikkaTheme.typography.p.copy(color = RikkaTheme.colors.onSurface),
    )
}

private val compass = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

/** Maps GPS course to the nearest compass sector, including the wrap at north. */
@Composable
private fun bearingLabel(sample: GpsSample?): String {
    val degrees = sample?.bearingDegrees?.takeIf { it in 0f..360f } ?: return "—"
    return stringResource(R.string.dashboard_bearing, degrees.roundToInt() % 360, compass[(degrees / 45).roundToInt() % 8])
}

/** Lays out elapsed time and committed distance on a shared baseline. */
@Composable
private fun TripMetrics(live: DashboardUiState?, demo: Boolean) {
    val progress = live?.progress
    val distance = if (demo) DemoTrip.distance else distanceLabel(progress?.distanceMeters)
    val time = if (demo) DemoTrip.duration else if (progress != null) {
        formatDuration(live.nowMs - progress.startedElapsedMs)
    } else "—:—:—"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            MetricLabel(Symbol.ROUTE, stringResource(R.string.distance))
            MetricValue(distance)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            MetricLabel(Symbol.CLOCK, stringResource(R.string.session_time))
            MetricValue(time)
        }
    }
}

/** Fits long sessions in their own column without displacing the speedometer. */
@Composable
private fun MetricValue(value: String) {
    BasicText(
        value,
        style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onBackground),
        autoSize = TextAutoSize.StepBased(12.sp, 26.sp),
        maxLines = 1,
    )
}

/** Combines an instrument symbol with a muted caption. */
@Composable
private fun MetricLabel(symbol: Symbol, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        InstrumentIcon(symbol)
        BasicText(label, style = RikkaTheme.typography.muted.copy(color = RikkaTheme.colors.onMuted))
    }
}
