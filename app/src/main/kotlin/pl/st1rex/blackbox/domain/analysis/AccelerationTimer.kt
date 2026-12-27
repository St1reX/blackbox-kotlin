package pl.st1rex.blackbox.domain.analysis

import java.util.UUID
import pl.st1rex.blackbox.data.local.AccelerationRun
import pl.st1rex.blackbox.domain.statistics.StatisticsConfig
import pl.st1rex.blackbox.domain.statistics.segmentBetween
import pl.st1rex.blackbox.domain.statistics.validPosition
import pl.st1rex.blackbox.domain.statistics.validSpeed
import pl.st1rex.blackbox.tracking.gps.GpsSample

internal enum class RunFailure { GAP, QUALITY, JUMP, ROLLING, STOPPED, REVERSED, TIMEOUT, STORAGE }

internal sealed interface RunState {
    data object Idle : RunState
    data object Waiting : RunState
    data object Ready : RunState
    data class Running(val originNs: Long) : RunState
    data object Saving : RunState
    data class Finished(val result: AccelerationRun) : RunState
    data class Rejected(val reason: RunFailure) : RunState

    val armed get() = this == Waiting || this == Ready || this is Running
    val locked get() = armed || this == Saving
}

private const val STABLE_NS = 3_000_000_000L
private const val MAX_STEP_NS = 2_500_000_000L
private const val MAX_RUN_NS = 120_000_000_000L
private const val REVERSE_TOLERANCE_MPS = 3.0 / 3.6

/** The phone can slide independently of the car, so only GPS can determine timing boundaries. */
internal class AccelerationTimer(private val armedNs: Long, private val mode: RunMode) {
    private var previous: GpsSample? = null
    private var stationarySince: Long? = null
    private var startBefore: GpsSample? = null
    private var startAfterNs = 0L
    private var distance = 0.0
    private var worstError = 0f

    /** Brackets both crossings with committed GPS fixes and rejects discontinuous attempts. */
    fun accept(id: UUID, sample: GpsSample): RunState {
        val time = sample.elapsedRealtimeNs
        if (time < armedNs) return if (previous == null) RunState.Waiting else RunState.Rejected(RunFailure.GAP)
        val speed = sample.validSpeed()
        val error = sample.speedAccuracyMps
        val before = previous
        val step = time - (before?.elapsedRealtimeNs ?: time)
        if (before != null && step !in 1..MAX_STEP_NS) return RunState.Rejected(RunFailure.GAP)
        if (!sample.validPosition() || sample.horizontalAccuracyMeters == null || speed == null ||
            error == null || error > 1.5f
        ) return RunState.Rejected(RunFailure.QUALITY)
        val segment = before?.let { segmentBetween(it, sample, step) }
        if (before != null && segment == null) return RunState.Rejected(RunFailure.JUMP)
        previous = sample
        val stopped = speed <= StatisticsConfig.STOP_MPS.toFloat()
        if (startAfterNs == 0L) {
            if (mode == RunMode.ZERO_TO_100) {
                if (stopped) {
                    val since = stationarySince ?: time
                    stationarySince = since
                    if (time - since < STABLE_NS) return RunState.Waiting
                    return readyAt(sample, error)
                }
                val rest = startBefore ?: return RunState.Rejected(RunFailure.ROLLING)
                if (time - rest.elapsedRealtimeNs > MAX_STEP_NS) return RunState.Rejected(RunFailure.ROLLING)
                // Include the low-speed transition in the uncertainty interval.
                if (speed >= StatisticsConfig.START_MPS.toFloat()) startAfterNs = time
            } else {
                // A braking pass must first reach 100 from below or already be above it.
                val approach = if (mode.braking) speed >= mode.startMps else speed < mode.startMps
                if (approach) return readyAt(sample, error)
                if (startBefore == null) return RunState.Waiting
                startAfterNs = time
            }
        }
        val start = checkNotNull(startBefore)
        val origin = start.elapsedRealtimeNs
        if (time - origin > MAX_RUN_NS) return RunState.Rejected(RunFailure.TIMEOUT)
        worstError = maxOf(worstError, error)
        distance += checkNotNull(segment).meters
        if (startAfterNs == 0L) return RunState.Ready
        if (!mode.braking && stopped) return RunState.Rejected(RunFailure.STOPPED)
        val progress = if (mode.braking) mode.startMps - speed else speed - mode.startMps
        if (progress < -REVERSE_TOLERANCE_MPS) return RunState.Rejected(RunFailure.REVERSED)
        val finished = if (mode.braking) stopped else speed >= mode.finishMps
        if (!finished) {
            return RunState.Running(origin + (startAfterNs - origin) / 2)
        }
        if (time == startAfterNs) return RunState.Rejected(RunFailure.JUMP)
        return RunState.Finished(
            AccelerationRun(
                id, start.timestampUtcMs, origin, startAfterNs, checkNotNull(before).elapsedRealtimeNs,
                time, distance, worstError, mode,
            ),
        )
    }

    /** Excludes the approach from the run by retaining only its last valid sample. */
    private fun readyAt(sample: GpsSample, error: Float): RunState {
        startBefore = sample
        worstError = error
        distance = 0.0
        return RunState.Ready
    }
}
