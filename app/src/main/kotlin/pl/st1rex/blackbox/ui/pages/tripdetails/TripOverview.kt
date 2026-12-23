package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.domain.statistics.TripStatistics
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.speedLabel
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the main measurements close to the map, stacking them for large type. */
@Composable
internal fun TripOverview(stats: TripStatistics, interrupted: Boolean) {
    val timeLabel = if (interrupted) R.string.trip_to_last else R.string.session_time
    val duration = stats.durationMs?.takeIf { it >= 0 && (!interrupted || it > 0) }
    val facts = listOf(
        R.string.trip_distance_label to distanceLabel(stats.distanceMeters),
        timeLabel to (duration?.let(::formatDuration) ?: "—"),
        R.string.trip_average to speedLabel(stats.averageSpeedMps),
        R.string.trip_maximum to speedLabel(stats.maxSpeedMps),
    )
    TripFacts(facts)
}

/** Applies identical value sizing to the real and simulated trip summaries. */
@Composable
internal fun TripFacts(facts: List<Pair<Int, String>>) {
    val gap = RikkaTheme.spacing
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        FlowRow(
            Modifier.fillMaxWidth(),
            maxItemsInEachRow = if (maxWidth < 300.dp * LocalDensity.current.fontScale) 1 else 2,
            horizontalArrangement = Arrangement.spacedBy(gap.md),
            verticalArrangement = Arrangement.spacedBy(gap.lg),
        ) {
            for ((label, value) in facts) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap.xs)) {
                    BasicText(stringResource(label), style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onMuted))
                    BasicText(
                        value,
                        style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onBackground),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(14.sp, 26.sp),
                    )
                }
            }
        }
    }
}

/** Separates unclassified time from confirmed stops and moving time. */
@Composable
internal fun TripBreakdown(stats: TripStatistics) {
    val type = RikkaTheme.typography
    val colors = RikkaTheme.colors
    val rows = listOf(
        R.string.trip_moving to (stats.movingMs?.let(::formatDuration) ?: "—"),
        R.string.trip_stopped to (stats.stoppedMs?.let(::formatDuration) ?: "—"),
        R.string.trip_unknown to (stats.unknownMs?.let(::formatDuration) ?: "—"),
        R.string.trip_moving_average to speedLabel(stats.movingAverageSpeedMps),
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.md)) {
        BasicText(stringResource(R.string.trip_statistics), style = type.large.copy(color = colors.onBackground))
        for ((label, value) in rows) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText(stringResource(label), style = type.p.copy(color = colors.onMuted))
                BasicText(value, style = type.p.copy(color = colors.onBackground))
            }
        }
    }
}
