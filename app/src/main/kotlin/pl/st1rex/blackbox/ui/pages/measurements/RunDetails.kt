package pl.st1rex.blackbox.ui.pages.measurements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.AccelerationRun
import pl.st1rex.blackbox.domain.analysis.GRAVITY_MPS2
import pl.st1rex.blackbox.domain.analysis.MotionSummary
import pl.st1rex.blackbox.domain.statistics.validSpeed
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.TripAction
import pl.st1rex.blackbox.ui.components.formatTripTime
import zed.rainxch.rikkaui.foundation.RikkaTheme

private data class Reading(val time: Long, val value: Float)
private data class MeasurementData(
    val motion: MotionSummary,
    val speed: List<Reading>,
    val runs: List<AccelerationRun>,
    val closed: Boolean,
    val motionFailed: Boolean,
)

/** Shows the exact sampling interval alongside every estimated time. */
@Composable
internal fun RunInterval(run: AccelerationRun) {
    Caption(stringResource(R.string.run_interval, run.lowerSeconds, run.upperSeconds))
}

/** Loads a run's original GPS samples and only displays sensor peaks inside its timing window. */
@Composable
internal fun RunDetails(run: AccelerationRun, repository: TripRepository, active: Boolean, openTrip: (UUID) -> Unit) {
    RowDivider()
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RunInterval(run)
        Caption(stringResource(R.string.run_stats, run.distanceMeters, run.worstSpeedErrorMps))
        MeasurementContent(run.tripId, repository, run, active) { data ->
            val points = data.speed
            if (points.size >= 2) {
                val durationNs = points.last().time - points.first().time
                val measuredHz = (points.size - 1) * 1e9 / durationNs
                Caption(stringResource(R.string.run_gps_average, measuredHz, points.size))
            }
            Caption(stringResource(R.string.run_speed))
            val ceiling = maxOf(run.mode.startKmh, run.mode.finishKmh).toFloat()
            SignalChart(data.speed, run.startBeforeNs, run.finishNs, ceiling, 2_500_000_000L)
            MotionChart(data.motion, run)
            if (data.motionFailed) Caption(stringResource(R.string.motion_failed))
            if (data.closed) TripAction(stringResource(R.string.run_trip)) { openTrip(run.tripId) }
            else Caption(stringResource(R.string.run_active_trip))
        }
    }
}

/** Adds sensor telemetry and timed runs to a trip without changing its GPS timeline. */
@Composable
internal fun TripMeasurements(
    id: UUID,
    repository: TripRepository,
    hasTimeline: Boolean,
    select: (AccelerationRun) -> Unit,
) {
    MeasurementContent(id, repository) { data ->
        if (data.motion.samples > 0 || data.runs.isNotEmpty() || data.motionFailed) {
            InstrumentCard(Modifier.fillMaxWidth()) {
                BasicText(
                    stringResource(R.string.measurements),
                    style = RikkaTheme.typography.h3.copy(color = RikkaTheme.colors.onSurface),
                )
                for (run in data.runs) {
                    Caption(formatTripTime(run.startedAtUtcMs))
                    BasicText(
                        stringResource(R.string.run_title, run.mode.startKmh, run.mode.finishKmh) +
                            "   " + stringResource(R.string.run_value, run.estimateSeconds),
                        style = RikkaTheme.typography.large.copy(color = RikkaTheme.colors.primary),
                    )
                    RunInterval(run)
                    if (hasTimeline) TripAction(stringResource(R.string.run_show)) { select(run) }
                }
                if (data.motion.samples > 0) {
                    Caption(stringResource(R.string.motion_samples, data.motion.samples))
                    MotionChart(data.motion, null)
                }
                if (data.motionFailed) Caption(stringResource(R.string.motion_failed))
            }
        }
    }
}

/** Keeps optional sensor decoding off the UI thread and independent of trip loading. */
@Composable
private fun MeasurementContent(
    id: UUID,
    repository: TripRepository,
    run: AccelerationRun? = null,
    active: Boolean = false,
    content: @Composable (MeasurementData) -> Unit,
) {
    val result by produceState<Result<MeasurementData>?>(null, id, run, active) {
        value = null
        value = try {
            withContext(Dispatchers.Default) {
                val summary = MotionSummary(run?.let { it.startBeforeNs..it.finishNs })
                repository.forEachMotionBlock(id, summary::add)
                val speeds = run?.let { repository.runSamples(it) }.orEmpty().mapNotNull { fix ->
                    fix.validSpeed()?.let { Reading(fix.elapsedRealtimeNs, (it * 3.6).toFloat()) }
                }
                val runs = if (run == null) repository.runsForTrip(id) else emptyList()
                val closed = run == null || repository.read(id) != null
                Result.success(MeasurementData(summary, speeds, runs, closed, repository.motionFailed(id)))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    when {
        result?.isFailure == true -> Caption(stringResource(R.string.storage_failed))
        result == null && run != null -> Caption(stringResource(R.string.storage_loading))
        else -> result?.getOrNull()?.let { content(it) }
    }
}

/** Uses g only at the presentation boundary and labels phone movement explicitly. */
@Composable
private fun MotionChart(summary: MotionSummary, run: AccelerationRun?) {
    val readings = remember(summary) { summary.points.map { Reading(it.timeNs, it.magnitude / GRAVITY_MPS2) } }
    val peak = remember(readings) { readings.maxOfOrNull { it.value } }
    Caption(stringResource(R.string.motion_label))
    if (peak == null) {
        Caption(stringResource(R.string.motion_partial))
    } else {
        BasicText(
            stringResource(R.string.motion_peak, peak),
            style = RikkaTheme.typography.large.copy(color = RikkaTheme.colors.primary),
        )
        SignalChart(readings, run?.startBeforeNs ?: readings.first().time, run?.finishNs ?: readings.last().time, 1f, 450_000_000L)
    }
    Caption(stringResource(R.string.motion_note))
}

/** Plots original times, omitting connecting segments across gaps and disabled sensor periods. */
@Composable
private fun SignalChart(readings: List<Reading>, start: Long, end: Long, minimum: Float, maxStep: Long) {
    val colors = RikkaTheme.colors
    val scale = remember(readings, minimum) { maxOf(minimum, readings.maxOfOrNull { it.value } ?: 0f) }
    Canvas(Modifier.fillMaxWidth().height(78.dp).padding(vertical = 4.dp)) {
        for (i in 0..4) {
            val y = size.height * i / 4
            drawLine(colors.border, Offset(0f, y), Offset(size.width, y))
        }
        var previous: Offset? = null
        var lastTime = 0L
        for (reading in readings) {
            val point = Offset(
                size.width * ((reading.time - start).toDouble() / (end - start).coerceAtLeast(1L)).toFloat(),
                size.height * (1f - reading.value / scale),
            )
            if (previous != null && reading.time - lastTime in 1..maxStep) {
                drawLine(colors.primary, previous, point, 2.dp.toPx())
            } else drawCircle(colors.primary, 1.5.dp.toPx(), point)
            lastTime = reading.time
            previous = point
        }
    }
}
