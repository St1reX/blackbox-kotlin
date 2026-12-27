package pl.st1rex.blackbox.domain.analysis

import java.util.UUID
import pl.st1rex.blackbox.data.local.AccelerationRun
import pl.st1rex.blackbox.domain.statistics.StatisticsConfig
import pl.st1rex.blackbox.domain.statistics.segmentBetween
import pl.st1rex.blackbox.domain.statistics.validPosition
import pl.st1rex.blackbox.domain.statistics.validSpeed
import pl.st1rex.blackbox.tracking.gps.GpsSample

internal enum class RunFailure { GAP, QUALITY, JUMP, ROLLING, STOPPED, TIMEOUT, STORAGE }

internal sealed interface RunState {
    data object Idle : RunState
    data object Waiting : RunState
    data object Ready : RunState
    data class Running(val originNs: Long) : RunState
    data object Saving : RunState
    data class Finished(val result: AccelerationRun) : RunState
    data class Rejected(val reason: RunFailure) : RunState

    val armed get() = this == Waiting || this == Ready || this is Running
}

private const val STABLE_NS = 3_000_000_000L
private const val MAX_STEP_NS = 2_500_000_000L
private const val MAX_RUN_NS = 120_000_000_000L
internal const val TARGET_MPS = 100.0 / 3.6

/** The phone can slide independently of the car, so only GPS can determine timing boundaries. */
internal class AccelerationTimer(private val armedNs: Long) {
    private var previous: GpsSample? = null
    private var stationarySince: Long? = null
    private var rest: GpsSample? = null
    private var movingNs = 0L
    private var distance = 0.0
    private var worstError = 0f

    /** Requires a fresh stationary interval after each manual arm and rejects discontinuous runs. */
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
        if (movingNs == 0L && speed <= StatisticsConfig.STOP_MPS) {
            val since = stationarySince ?: time
            stationarySince = since
            if (time - since < STABLE_NS) return RunState.Waiting
            rest = sample
            worstError = error
            distance = 0.0
            return RunState.Ready
        }
        val start = rest ?: return RunState.Rejected(RunFailure.ROLLING)
        if (speed <= StatisticsConfig.STOP_MPS) return RunState.Rejected(RunFailure.STOPPED)
        if (time - start.elapsedRealtimeNs > MAX_RUN_NS) return RunState.Rejected(RunFailure.TIMEOUT)
        worstError = maxOf(worstError, error)
        distance += checkNotNull(segment).meters
        val origin = start.elapsedRealtimeNs
        if (movingNs == 0L) {
            // Tolerate a low-speed transition without counting a rolling start as stationary.
            if (time - origin > MAX_STEP_NS) return RunState.Rejected(RunFailure.ROLLING)
            if (speed < StatisticsConfig.START_MPS) return RunState.Ready
            movingNs = time
        }
        if (speed < TARGET_MPS) return RunState.Running(origin + (movingNs - origin) / 2)
        if (time == movingNs) return RunState.Rejected(RunFailure.JUMP)
        return RunState.Finished(
            AccelerationRun(
                id, start.timestampUtcMs, origin, movingNs, checkNotNull(before).elapsedRealtimeNs,
                time, distance, worstError,
            ),
        )
    }
}
