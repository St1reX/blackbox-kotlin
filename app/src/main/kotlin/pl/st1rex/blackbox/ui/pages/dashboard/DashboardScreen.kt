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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TrendChart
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
        if (!demo) {
            RecordingControls(recording, status, reading, onRecordingAction, panel)
        }
        if (demo) {
            BasicText(stringResource(R.string.demo), style = RikkaTheme.typography.muted.copy(color = colors.primary))
        } else {
            GpsReadingLabel(reading)
        }
        val sample = (reading as? GpsReading.Fix)?.sample
        val speedMps = sample?.speedMps?.takeIf { it.isFinite() && it >= 0f }
        SpeedReading(if (demo) DemoTrip.speedKmh else speedMps?.let { (it * 3.6).roundToInt() })
        TripMetrics(demo, panel)
        InstrumentCard(panel) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricLabel(Symbol.PULSE, stringResource(if (demo) R.string.speed else R.string.gps_accuracy))
                if (demo) {
                    BasicText(
                        stringResource(R.string.period),
                        style = RikkaTheme.typography.small.copy(color = colors.onMuted),
                    )
                }
            }
            if (demo) {
                TrendChart(DemoTrip.trend)
            } else {
                BasicText(
                    sample?.horizontalAccuracyMeters?.let { stringResource(R.string.accuracy_meters, it) } ?: "—",
                    style = RikkaTheme.typography.h2.copy(color = colors.onSurface),
                )
            }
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
    Box(Modifier.widthIn(max = 360.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
        SpeedDial(speed)
        Column(
            Modifier.fillMaxWidth(0.52f).padding(top = gap.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                speed?.toString() ?: "—",
                style = RikkaTheme.typography.h1.copy(color = colors.onBackground),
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
private fun TripMetrics(demo: Boolean, modifier: Modifier) {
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
                    if (demo) DemoTrip.distance else "— km",
                    style = RikkaTheme.typography.h2.copy(color = colors.onSurface),
                )
            }
            InstrumentCard(Modifier.weight(1f)) {
                MetricLabel(Symbol.CLOCK, stringResource(R.string.duration))
                BasicText(
                    if (demo) DemoTrip.duration else "—:—:—",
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
