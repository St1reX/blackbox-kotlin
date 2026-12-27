package pl.st1rex.blackbox.ui.pages.measurements

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.AccelerationRun
import pl.st1rex.blackbox.domain.analysis.RunFailure
import pl.st1rex.blackbox.domain.analysis.RunMode
import pl.st1rex.blackbox.domain.analysis.RunState
import pl.st1rex.blackbox.domain.statistics.validSpeed
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.recording.Recorder
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.GpsReadingLabel
import pl.st1rex.blackbox.ui.components.GravityMeter
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.SatinGroup
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.components.formatTripTime
import pl.st1rex.blackbox.ui.components.satinSelect
import pl.st1rex.blackbox.ui.components.speedLabel
import pl.st1rex.blackbox.ui.pages.dashboard.KeepDashboardAwake
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps manual timing in the recorder so navigation and rotation cannot create another attempt. */
@Composable
internal fun MeasurementsScreen(
    recorder: Recorder,
    repository: TripRepository,
    demo: Boolean,
    keepAwake: Boolean,
    openTrip: (UUID) -> Unit,
) {
    val recording by recorder.state.collectAsStateWithLifecycle()
    val active = recording == RecordingState.Recording
    if (active && keepAwake) KeepDashboardAwake()
    val results = if (demo) null else remember(repository) {
        repository.runs.map { Result.success(it) }.catch { emit(Result.failure(it)) }
    }.collectAsStateWithLifecycle(initialValue = null).value
    val mode by recorder.runMode.collectAsStateWithLifecycle()
    val runs = remember(results, mode) { results?.getOrNull().orEmpty().filter { it.mode == mode } }
    val best = remember(runs) { runs.minByOrNull { it.estimateSeconds } }
    var selected by rememberSaveable(mode) { mutableStateOf<String?>(null) }
    TripList(stringResource(R.string.measurements)) {
        item("timer") { TimingCard(recorder, mode, active, demo) }
        if (demo) return@TripList
        item("scores") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Score(R.string.run_record, best, Modifier.weight(1f))
                Score(R.string.run_last, runs.firstOrNull(), Modifier.weight(1f))
            }
        }
        item("history") {
            BasicText(
                stringResource(R.string.run_history, mode.startKmh, mode.finishKmh, runs.size),
                style = RikkaTheme.typography.h3.copy(color = RikkaTheme.colors.onBackground),
            )
        }
        if (runs.isEmpty()) {
            item {
                Caption(stringResource(when {
                    results == null -> R.string.storage_loading
                    results.isFailure -> R.string.storage_failed
                    else -> R.string.run_no_results
                }))
            }
        }
        items(runs, key = { it.key }) { run ->
            val expanded = selected == run.key
            SatinGroup {
                SatinRow(
                    Symbol.STOPWATCH, stringResource(R.string.run_value, run.estimateSeconds),
                    value = if (best == run) stringResource(R.string.run_record)
                        else stringResource(R.string.run_delta, run.estimateSeconds - checkNotNull(best).estimateSeconds),
                    note = formatTripTime(run.startedAtUtcMs),
                ) { selected = if (expanded) null else run.key }
                if (expanded) RunDetails(run, repository, active, openTrip)
            }
        }
        item { Caption(stringResource(R.string.run_uncertainty)) }
    }
}

private val AccelerationRun.key get() = "$tripId/$startBeforeNs"

/** Presents a single comparable estimate, never hundredths of a second. */
@Composable
private fun Score(label: Int, run: AccelerationRun?, modifier: Modifier) {
    InstrumentCard(modifier) {
        Caption(stringResource(label))
        BasicText(
            run?.let { stringResource(R.string.run_value, it.estimateSeconds) } ?: "—",
            style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.primary),
            maxLines = 1, autoSize = TextAutoSize.StepBased(13.sp, 26.sp),
        )
    }
}

/** Combines one-shot commands with GPS quality, measured speed and a separate phone motion indicator. */
@Composable
private fun TimingCard(recorder: Recorder, mode: RunMode, active: Boolean, demo: Boolean) {
    val state by recorder.run.collectAsStateWithLifecycle()
    val reading by recorder.reading.collectAsStateWithLifecycle()
    val fix = reading as? GpsReading.Fix
    val speed = fix?.sample?.validSpeed()
    val colors = RikkaTheme.colors
    val tint = when (state) {
        RunState.Ready, is RunState.Finished -> colors.success
        is RunState.Rejected -> colors.warning
        else -> colors.primary
    }
    ModeSelector(mode, !state.locked, recorder::selectRunMode)
    InstrumentCard(Modifier.fillMaxWidth()) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(
                stringResource(R.string.run_title, mode.startKmh, mode.finishKmh),
                style = RikkaTheme.typography.h3.copy(color = colors.onSurface),
            )
            val accuracy = fix?.sample?.horizontalAccuracyMeters
            if (accuracy != null) Caption(stringResource(R.string.dashboard_gps, accuracy))
            else if (active) GpsReadingLabel(reading)
        }
        if (active && fix != null) {
            val measured = fix.measuredHz?.let { stringResource(R.string.gps_hz, it) } ?: "—"
            Caption(stringResource(R.string.run_gps_rate, fix.requestedHz, measured))
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Stopwatch(state)
            val finished = state as? RunState.Finished
            if (finished != null) RunInterval(finished.result)
            val status = when {
                demo -> stringResource(R.string.run_demo)
                !active -> stringResource(R.string.run_idle)
                state == RunState.Ready && mode.braking -> stringResource(R.string.run_ready_brake)
                state == RunState.Ready && mode.startKmh > 0 -> stringResource(R.string.run_ready_cross, mode.startKmh)
                state == RunState.Waiting && mode.braking -> stringResource(R.string.run_wait_brake)
                state == RunState.Waiting && mode.startKmh > 0 -> stringResource(R.string.run_wait_below, mode.startKmh)
                else -> stringResource(state.label())
            }
            StatusLight(status, tint)
            SpeedStrip(speed, mode, state)
            if (active) GravityMeter()
        }
        SatinAction(
            stringResource(if (state.armed) R.string.run_cancel else R.string.run_arm),
            primary = !state.armed,
            enabled = active && !demo && state != RunState.Saving && (state.armed || fix != null),
            symbol = Symbol.STOPWATCH,
        ) {
            if (state.armed) recorder.cancelRun() else recorder.armRun()
        }
        if (!state.armed) Caption(stringResource(R.string.run_hint))
    }
}

/** Keeps all ranges visible, wrapping into two rows for narrow screens and large fonts. */
@Composable
private fun ModeSelector(mode: RunMode, enabled: Boolean, select: (RunMode) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        val columns = if (maxWidth < 276.dp * LocalDensity.current.fontScale) 2 else 4
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in RunMode.entries.chunked(columns)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (option in row) {
                        ModeButton(option, option == mode, enabled, Modifier.weight(1f)) { select(option) }
                    }
                }
            }
        }
    }
}

/** Uses the full cell for selection while keeping the speed pair on one line. */
@Composable
private fun ModeButton(option: RunMode, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = RikkaTheme.colors
    Box(
        modifier.heightIn(min = 48.dp)
            .background(if (selected) colors.primary else colors.surface, RoundedCornerShape(14.dp))
            .satinSelect(selected, Role.RadioButton, enabled, onClick).padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            stringResource(R.string.run_range, option.startKmh, option.finishKmh),
            style = RikkaTheme.typography.small.copy(color = if (selected) colors.onPrimary else colors.onMuted),
            maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 14.sp),
        )
    }
}

/** Refreshes only the visible timer while GPS boundaries remain immutable. */
@Composable
private fun Stopwatch(state: RunState) {
    val time by produceState(0.0, state) {
        if (state is RunState.Running) {
            while (true) {
                value = (SystemClock.elapsedRealtimeNanos() - state.originNs).coerceAtLeast(0L) / 1e9
                delay(100)
            }
        }
    }
    val text = when (state) {
        is RunState.Running -> stringResource(R.string.run_clock, time)
        is RunState.Finished -> stringResource(R.string.run_clock, state.result.estimateSeconds)
        RunState.Saving -> "…"
        else -> stringResource(R.string.run_clock, 0.0)
    }
    BasicText(
        text, style = RikkaTheme.typography.h1.copy(color = RikkaTheme.colors.onSurface),
        maxLines = 1, autoSize = TextAutoSize.StepBased(32.sp, 82.sp),
    )
}

/** Fills the scale from the selected start towards the target, including descending speeds. */
@Composable
private fun SpeedStrip(speed: Double?, mode: RunMode, state: RunState) {
    val colors = RikkaTheme.colors
    val progress = when {
        state is RunState.Finished || state == RunState.Saving -> 1.0
        speed == null || state !is RunState.Running -> 0.0
        else -> ((speed - mode.startMps) / (mode.finishMps - mode.startMps)).coerceIn(0.0, 1.0)
    }
    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxWidth().height(19.dp).align(Alignment.TopCenter)) {
            val pitch = size.width / 51f
            for (i in 0..50) {
                val x = pitch * (i + .5f)
                val lit = progress > 0 && progress >= i / 50.0
                drawLine(
                    if (lit) colors.primary else colors.border,
                    Offset(x, size.height * if (i % 5 == 0) .1f else .45f), Offset(x, size.height),
                    pitch * .48f, StrokeCap.Round,
                )
            }
        }
        Caption(mode.startKmh.toString(), Modifier.align(Alignment.BottomStart))
        BasicText(speedLabel(speed), style = RikkaTheme.typography.h2.copy(color = colors.primary))
        Caption(mode.finishKmh.toString(), Modifier.align(Alignment.BottomEnd))
    }
}

/** Keeps rejection reasons visible until a new explicit command. */
private fun RunState.label() = when (this) {
    RunState.Idle -> R.string.run_standby
    RunState.Waiting -> R.string.run_wait
    RunState.Ready -> R.string.run_ready
    is RunState.Running -> R.string.run_timing
    RunState.Saving -> R.string.run_saving
    is RunState.Finished -> R.string.run_done
    is RunState.Rejected -> when (reason) {
        RunFailure.GAP -> R.string.run_bad_gap
        RunFailure.QUALITY -> R.string.run_bad_fix
        RunFailure.JUMP -> R.string.run_bad_jump
        RunFailure.ROLLING -> R.string.run_bad_start
        RunFailure.STOPPED -> R.string.run_bad_stop
        RunFailure.REVERSED -> R.string.run_bad_direction
        RunFailure.TIMEOUT -> R.string.run_bad_timeout
        RunFailure.STORAGE -> R.string.run_bad_save
    }
}
