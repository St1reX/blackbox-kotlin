package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.gps.displaySpeedMps
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.tracking.recording.messageId
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.GravityMeter
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TrendChart
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.demo.DemoTrip
import pl.st1rex.blackbox.ui.pages.launch.BrandHeader
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps synthetic readings separate from the current GPS fix. */
@Composable
fun DashboardScreen(
    status: GpsStatus,
    reading: GpsReading?,
    demo: Boolean,
    recording: RecordingState,
    live: DashboardUiState?,
    recovery: RecoveryState,
    settings: AppSettings,
) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    val sample = (reading as? GpsReading.Fix)?.sample?.takeUnless { demo }
    val speed = if (demo) DemoTrip.speedKmh else sample?.displaySpeedMps?.let { (it * 3.6).roundToInt() }
    val stopped = !demo && recording == RecordingState.Recording && sample != null &&
        live?.progress?.stoppedAtFixNs == sample.elapsedRealtimeNs
    val warning = live?.resources?.warning
    if (settings.keepScreenOn && recording == RecordingState.Recording) KeepDashboardAwake()

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = gap.lg), contentAlignment = Alignment.Center) {
        val landscape = maxWidth > maxHeight && maxWidth >= 460.dp
        val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val showChart = maxHeight >= 580.dp * scale && warning == null && recording !is RecordingState.Error
        val showMetrics = maxHeight >= (if (landscape) 300.dp else 410.dp) * scale
        val menuGap = when {
            showChart -> 24.dp
            showMetrics -> 12.dp
            else -> 0.dp
        }
        val headerLimit = maxHeight * 0.37f
        val breathingRoom = if (maxHeight >= 580.dp) gap.md else gap.xs
        val content: @Composable () -> Unit = {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                BrandHeader()
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(top = breathingRoom),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(gap.xs),
            ) {
                if (demo) StatusLight(stringResource(R.string.demo), colors.primary)
                else SessionStatus(recording, recovery)
                when {
                    demo || status != GpsStatus.ENABLED -> GpsIndicator(status)
                    sample != null && sample.horizontalAccuracyMeters?.let { it.isFinite() && it >= 0 } == true ->
                        StatusLight(stringResource(R.string.dashboard_gps, sample.horizontalAccuracyMeters), colors.success, Symbol.GPS)
                    else -> GpsReadingLabel(reading ?: GpsReading.Waiting)
                }
            }
            if (warning != null) StatusLight(stringResource(warning.messageId()), colors.warning)
            if (sample != null && speed == null) StatusLight(stringResource(R.string.dashboard_no_speed), colors.warning)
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
                }
            }
        } else {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxSize().padding(bottom = menuGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap.sm),
            ) {
                Column(Modifier.heightIn(max = headerLimit).verticalScroll(rememberScrollState())) { content() }
                SpeedDial(speed, stopped, Modifier.weight(1f))
                if (showMetrics) TripMetrics(live, demo)
                if (showChart) DashboardChart(reading, live, demo)
            }
        }
    }
}

/** Uses the latest preview window even while a lost fix leaves a gap at the right edge. */
@Composable
private fun DashboardChart(reading: GpsReading?, live: DashboardUiState?, demo: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        if (demo) {
            SpeedChartFrame(DemoTrip.trendCeiling) {
                TrendChart(DemoTrip.trend, Modifier.fillMaxSize(), grid = false)
            }
        } else if (live != null) {
            val points = when (reading) {
                is GpsReading.Fix -> reading.history
                is GpsReading.Stale -> reading.history
                is GpsReading.Lost -> reading.history
                else -> emptyList()
            }
            val pager = rememberPagerState { 2 }
            HorizontalPager(pager, Modifier.fillMaxWidth()) { page ->
                if (page == 0) SpeedHistoryChart(points, live.nowMs) else GravityMeter()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
                for (page in 0..1) PageDot(pager.currentPage == page)
            }
        }
    }
}

/** Indicates the two horizontal instrument pages below the dial. */
@Composable
private fun PageDot(active: Boolean) {
    val colors = RikkaTheme.colors
    Box(Modifier.size(if (active) 14.dp else 5.dp, 5.dp).background(if (active) colors.primary else colors.border, CircleShape))
}

/** Lays out elapsed time and committed distance on a shared baseline. */
@Composable
internal fun TripMetrics(live: DashboardUiState?, demo: Boolean) {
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
