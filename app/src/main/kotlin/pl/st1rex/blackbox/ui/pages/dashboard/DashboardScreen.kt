package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val gap = RikkaTheme.spacing
    val colors = RikkaTheme.colors
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState()).padding(gap.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap.lg, Alignment.CenterVertically),
    ) {
        val panel = Modifier.widthIn(max = 520.dp).fillMaxWidth()
        DashboardHeader(status, panel)
        if (demo) {
            BasicText(stringResource(R.string.demo), style = RikkaTheme.typography.muted.copy(color = colors.primary))
            SpeedReading(DemoTrip.speedKmh)
            TripMetrics(DemoTrip.distance, DemoTrip.duration, panel)
            InstrumentCard(panel) {
                MetricLabel(Symbol.PULSE, stringResource(R.string.speed_window))
                TrendChart(DemoTrip.trend)
            }
        } else {
            if (settings.keepScreenOn && recording == RecordingState.Recording) KeepDashboardAwake()
            RecordingControls(recording, recovery, status, reading, settings.confirmStop, onRecordingAction, panel)
            live?.resources?.warning?.let { StatusLight(stringResource(it.messageId()), colors.warning) }
            if (live != null) LiveTelemetry(reading, live, panel)
        }
        if (!recording.active) {
            ActionButton(
                label = stringResource(if (demo) R.string.hide_demo else R.string.show_demo),
                onClick = onToggleDemo,
                modifier = panel,
            )
        }
    }
}

/** Displays fresh GPS immediately, independently of the committed session counters. */
@Composable
private fun LiveTelemetry(reading: GpsReading?, live: DashboardUiState, panel: Modifier) {
    val sample = (reading as? GpsReading.Fix)?.sample
    val points = when (reading) {
        is GpsReading.Fix -> reading.history
        is GpsReading.Lost -> reading.history
        else -> emptyList()
    }
    val progress = live.progress
    val resources = live.resources
    val level = resources?.batteryPercent?.let { stringResource(R.string.battery_level, it) } ?: "—"
    GpsReadingLabel(reading)
    BasicText(
        stringResource(R.string.dashboard_power, level, powerLabel(resources?.power)),
        style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onMuted),
    )
    SpeedReading(sample?.displaySpeedMps?.let { (it * 3.6).roundToInt() })
    TripMetrics(
        distanceLabel(progress?.distanceMeters),
        progress?.let { formatDuration(live.nowMs - it.startedElapsedMs) } ?: "—:—:—",
        panel,
    )
    InstrumentCard(panel) {
        MetricLabel(Symbol.PULSE, stringResource(R.string.speed_window))
        SpeedHistoryChart(points, live.nowMs)
    }
    InstrumentCard(panel) {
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
}

private val compass = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

/** Maps GPS course to the nearest compass sector, including the wrap at north. */
@Composable
private fun bearingLabel(sample: GpsSample?): String {
    val degrees = sample?.bearingDegrees?.takeIf { it in 0f..360f } ?: return "—"
    return stringResource(R.string.dashboard_bearing, degrees.roundToInt() % 360, compass[(degrees / 45).roundToInt() % 8])
}

/** Shows the device GPS setting even when demo readings are selected. */
@Composable
private fun DashboardHeader(status: GpsStatus, modifier: Modifier) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(gap.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap.sm)) {
            InstrumentIcon(Symbol.BRAND)
            BasicText(
                stringResource(R.string.app_name),
                style = RikkaTheme.typography.h3.copy(color = colors.onBackground),
            )
        }
        Box(Modifier.padding(vertical = gap.xs)) {
            GpsIndicator(status)
        }
    }
}

/** Keeps a missing speed distinct from a measured zero. */
@Composable
private fun SpeedReading(speed: Int?) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    val missingSpeed = stringResource(R.string.gps_line, stringResource(R.string.speed), stringResource(R.string.chart_empty))
    Box(Modifier.widthIn(max = 360.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
        SpeedDial(speed)
        Column(
            Modifier.fillMaxWidth(0.52f).padding(top = gap.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                speed?.toString() ?: "—",
                modifier = if (speed == null) Modifier.semantics { contentDescription = missingSpeed } else Modifier,
                style = RikkaTheme.typography.h1.copy(color = if (speed == null) colors.onMuted else colors.onBackground),
                autoSize = TextAutoSize.StepBased(24.sp, 96.sp),
                maxLines = 1,
            )
            BasicText(
                stringResource(R.string.speed_unit),
                style = RikkaTheme.typography.p.copy(color = colors.onMuted),
            )
        }
    }
}

/** Stacks readings when two columns would crowd the numbers. */
@Composable
private fun TripMetrics(distance: String, duration: String, modifier: Modifier) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    BoxWithConstraints(modifier) {
        val stack = maxWidth < 308.dp * LocalDensity.current.fontScale
        FlowRow(
            maxItemsInEachRow = if (stack) 1 else 2,
            horizontalArrangement = Arrangement.spacedBy(gap.md),
            verticalArrangement = Arrangement.spacedBy(gap.md),
        ) {
            InstrumentCard(Modifier.weight(1f)) {
                MetricLabel(Symbol.ROUTE, stringResource(R.string.distance))
                BasicText(
                    distance,
                    style = RikkaTheme.typography.h2.copy(color = colors.onSurface),
                )
            }
            InstrumentCard(Modifier.weight(1f)) {
                MetricLabel(Symbol.CLOCK, stringResource(R.string.session_time))
                BasicText(
                    duration,
                    style = RikkaTheme.typography.h2.copy(color = colors.onSurface),
                )
            }
        }
    }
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
