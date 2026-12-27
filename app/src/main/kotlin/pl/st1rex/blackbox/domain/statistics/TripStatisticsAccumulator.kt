package pl.st1rex.blackbox.domain.statistics

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import pl.st1rex.blackbox.domain.statistics.StatisticsConfig as Limits
import pl.st1rex.blackbox.tracking.gps.GpsSample

private const val EARTH_RADIUS_METERS = 6_371_008.8
private const val NS_PER_MS = 1_000_000L

internal data class Segment(val meters: Double, val speedMps: Double, val peakMps: Double?)

/** Rejects unreliable endpoints and jumps before classifying a single interval. */
internal fun segmentBetween(a: GpsSample, b: GpsSample, elapsedNs: Long): Segment? {
    if (elapsedNs <= 0 || elapsedNs >= Limits.GAP_NS || !a.validPosition() || !b.validPosition()) return null
    val seconds = elapsedNs / 1e9
    val meters = distanceMeters(a, b)
    if (meters > Limits.MAX_SPEED_MPS * seconds) return null
    val positionError = (a.horizontalAccuracyMeters ?: 0f) + (b.horizontalAccuracyMeters ?: 0f)
    val from = a.validSpeed()
    val to = b.validSpeed()
    val speedChange = Limits.MAX_ACCELERATION_MPS2 * seconds
    if (from != null && to != null) {
        val tolerance = (a.speedAccuracyMps ?: 0f) + (b.speedAccuracyMps ?: 0f)
        if (abs(to - from) > speedChange + tolerance) return null
        val mean = (from + to) / 2
        if (abs(meters - mean * seconds) > positionError + (tolerance + speedChange / 2) * seconds) return null
        return Segment(meters, mean, maxOf(from, to))
    }
    // A displacement inside the accuracy radius cannot establish motion or a stop.
    if (a.horizontalAccuracyMeters == null || b.horizontalAccuracyMeters == null ||
        meters - positionError < Limits.START_MPS * seconds
    ) return null
    val measured = from ?: to
    if (measured != null) {
        val uncertainty = if (from != null) a.speedAccuracyMps else b.speedAccuracyMps
        val margin = positionError + ((uncertainty ?: 0f) + speedChange / 2) * seconds
        if (abs(meters - measured * seconds) > margin) return null
    }
    return Segment(meters, meters / seconds, measured)
}

/** Checks geographic bounds and any reported horizontal uncertainty. */
internal fun GpsSample.validPosition(): Boolean =
    latitudeDegrees in -90.0..90.0 && longitudeDegrees in -180.0..180.0 &&
        (horizontalAccuracyMeters == null || horizontalAccuracyMeters.toDouble() in 0.0..Limits.MAX_POSITION_ERROR_METERS)

/** Keeps a measured zero distinct from a missing or inaccurate speed. */
internal fun GpsSample.validSpeed(): Double? {
    if (speedAccuracyMps != null && speedAccuracyMps.toDouble() !in 0.0..Limits.MAX_SPEED_ERROR_MPS) return null
    return speedMps?.toDouble()?.takeIf { it in 0.0..Limits.MAX_SPEED_MPS }
}

/** Computes horizontal great-circle distance using the haversine formula. */
private fun distanceMeters(a: GpsSample, b: GpsSample): Double {
    val latA = Math.toRadians(a.latitudeDegrees)
    val latB = Math.toRadians(b.latitudeDegrees)
    val dy = sin((latB - latA) / 2)
    val dx = sin(Math.toRadians(b.longitudeDegrees - a.longitudeDegrees) / 2)
    val h = dy * dy + cos(latA) * cos(latB) * dx * dx
    return 2 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

private enum class Motion { UNKNOWN, MOVING, STOPPED }

/** Tracks hysteresis and delays assigning low-speed intervals until a stop is confirmed. */
class TripStatisticsAccumulator(private val onStop: ((Long, Long) -> Unit)? = null) {
    private var previous: GpsSample? = null
    private var inGap = false
    internal var segmentSpeedMps: Double? = null
        private set
    private var stopStart: Long? = null
    private var motion = Motion.UNKNOWN
    private var pendingNs = 0L
    private var pendingMeters = 0.0
    private var movingNs = 0L
    private var stoppedNs = 0L
    private var distance = 0.0
    private var peak: Double? = null

    // Pending low-speed distance is held back until motion resumes or a stop is confirmed.
    val distanceMeters: Double? get() = distance.takeIf { movingNs + stoppedNs > 0 }

    // Expose confirmation only for the latest ordered fix, even after a late write.
    internal val stoppedAtFixNs: Long?
        get() = previous?.elapsedRealtimeNs?.takeIf { motion == Motion.STOPPED }

    /** Consumes ordered fixes once and returns true only at the start of a new gap. */
    fun add(sample: GpsSample): Boolean {
        segmentSpeedMps = null
        val last = previous
        if (last != null && sample.elapsedRealtimeNs <= last.elapsedRealtimeNs) return false
        previous = sample
        if (last == null) return false
        val elapsed = sample.elapsedRealtimeNs - last.elapsedRealtimeNs
        val segment = segmentBetween(last, sample, elapsed)
        segmentSpeedMps = segment?.speedMps
        val newGap = segment == null && !inGap
        inGap = segment == null
        if (segment == null) {
            endStop(last.elapsedRealtimeNs)
            breakContinuity()
        } else {
            val before = motion
            val pending = pendingNs
            record(elapsed, segment)
            if (before != Motion.STOPPED && motion == Motion.STOPPED) {
                stopStart = last.elapsedRealtimeNs - pending
            }
            if (before == Motion.STOPPED && motion != Motion.STOPPED) endStop(last.elapsedRealtimeNs)
        }
        return newGap
    }

    /** Reports the full stationary interval including its confirmation period. */
    private fun endStop(end: Long) {
        stopStart?.let { onStop?.invoke(it, end) }
        stopStart = null
    }

    /** Keeps brief slowdowns in the preceding motion state before a gap. */
    private fun breakContinuity() {
        finishPending()
        motion = Motion.UNKNOWN
    }

    /** Includes a brief slowdown only when motion was already established. */
    private fun finishPending() {
        if (motion == Motion.MOVING) {
            movingNs += pendingNs
            distance += pendingMeters
        }
        pendingNs = 0
        pendingMeters = 0.0
    }

    /** Backdates confirmed stops and excludes stationary GPS drift from distance. */
    private fun record(ns: Long, segment: Segment) {
        segment.peakMps?.let { peak = maxOf(peak ?: it, it) }
        if (segment.speedMps <= Limits.STOP_MPS && motion != Motion.STOPPED) {
            pendingNs += ns
            pendingMeters += segment.meters
            if (pendingNs >= Limits.STOP_CONFIRMATION_NS) {
                stoppedNs += pendingNs
                pendingNs = 0
                pendingMeters = 0.0
                motion = Motion.STOPPED
            }
            return
        }
        finishPending()
        if (segment.speedMps >= Limits.START_MPS) motion = Motion.MOVING
        when (motion) {
            Motion.MOVING -> {
                movingNs += ns
                distance += segment.meters
            }
            Motion.STOPPED -> stoppedNs += ns
            Motion.UNKNOWN -> Unit
        }
    }

    /** Computes averages over classified time only, including stops in the overall average. */
    internal fun finish(duration: Long?, gaps: Set<Long>, inconsistent: Boolean): TripStatistics {
        previous?.let { endStop(it.elapsedRealtimeNs) }
        finishPending()
        val observedNs = movingNs + stoppedNs
        val observed = observedNs > 0
        val moving = movingNs / NS_PER_MS
        val stopped = stoppedNs / NS_PER_MS
        return TripStatistics(
            durationMs = duration,
            movingMs = moving.takeIf { observed },
            stoppedMs = stopped.takeIf { observed },
            unknownMs = duration?.let { (it - moving - stopped).coerceAtLeast(0) },
            distanceMeters = distanceMeters,
            averageSpeedMps = if (observed) distance * 1e9 / observedNs else null,
            movingAverageSpeedMps = if (movingNs > 0) distance * 1e9 / movingNs else null,
            maxSpeedMps = peak,
            gapMarkersNs = gaps,
            inconsistentClock = inconsistent,
        )
    }
}
