package pl.st1rex.blackbox.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.SpeedDial
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TrendChart
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val demoTrend = listOf(
    42, 43, 46, 45, 50, 57, 55, 60, 67, 68, 66, 70, 76, 80, 77,
    79, 74, 65, 63, 56, 49, 50, 45, 38, 40, 35, 41, 47, 49, 54,
    63, 61, 70, 72, 81, 83, 91, 94, 92, 98, 96, 93, 86, 85, 78,
    76, 67, 64, 69, 66, 70, 78, 76, 81, 88, 85, 90, 92, 89, 87,
)
private val normalizedTrend = demoTrend.map { it / 120f }

/** Keeps demo readings local to the screen and the GPS setting tied to the device. */
@Composable
fun DashboardScreen(status: GpsStatus) {
    var demo by rememberSaveable { mutableStateOf(false) }
    val gap = RikkaTheme.spacing
    val colors = RikkaTheme.colors
    Column(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(gap.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap.lg, Alignment.CenterVertically),
    ) {
        val panel = Modifier.widthIn(max = 520.dp).fillMaxWidth()
        DashboardHeader(status, panel)
        BasicText(
            stringResource(if (demo) R.string.demo else R.string.empty),
            style = RikkaTheme.typography.muted.copy(color = if (demo) colors.primary else colors.onMuted),
        )
        SpeedReading(if (demo) demoTrend.last() else null)
        TripMetrics(demo, panel)
        InstrumentCard(panel) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricLabel(Symbol.PULSE, stringResource(R.string.speed))
                BasicText(
                    stringResource(R.string.period),
                    style = RikkaTheme.typography.small.copy(color = colors.onMuted),
                )
            }
            TrendChart(if (demo) normalizedTrend else emptyList())
        }
        ActionButton(
            label = stringResource(if (demo) R.string.hide_demo else R.string.show_demo),
            onClick = { demo = !demo },
            modifier = panel,
        )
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
            when (status) {
                GpsStatus.CHECKING -> StatusLight(stringResource(R.string.gps_checking), colors.onMuted)
                GpsStatus.ENABLED -> StatusLight(stringResource(R.string.gps_enabled), colors.success)
                GpsStatus.DISABLED -> StatusLight(stringResource(R.string.gps_disabled), colors.warning)
            }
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
                    if (demo) "24,81 km" else "— km",
                    style = RikkaTheme.typography.h2.copy(color = colors.onSurface),
                )
            }
            InstrumentCard(Modifier.weight(1f)) {
                MetricLabel(Symbol.CLOCK, stringResource(R.string.duration))
                BasicText(
                    if (demo) "00:28:42" else "—:—:—",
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
