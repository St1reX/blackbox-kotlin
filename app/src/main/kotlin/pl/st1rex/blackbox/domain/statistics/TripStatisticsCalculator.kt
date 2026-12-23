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

/** Analyses one closed session in monotonic order without modifying the saved fixes. */
object TripStatisticsCalculator {
    /** Uses UTC only for session boundaries and checks it against elapsed time. */
    fun calculate(startUtcMs: Long, endUtcMs: Long, interrupted: Boolean, samples: List<GpsSample>): TripStatistics {
        val totals = MotionTotals()
        val gaps = mutableSetOf<Long>()
        val first = samples.firstOrNull()
        val duration = endUtcMs - startUtcMs
        var inconsistent = duration < 0
        var inGap = false
        if (first != null) {
            for ((index, sample) in samples.withIndex()) {
                val offset = (sample.elapsedRealtimeNs - first.elapsedRealtimeNs) / NS_PER_MS
                val utc = sample.timestampUtcMs
                if (abs(utc - first.timestampUtcMs - offset) > Limits.CLOCK_TOLERANCE_MS ||
                    utc < startUtcMs - Limits.CLOCK_TOLERANCE_MS || utc > endUtcMs + Limits.CLOCK_TOLERANCE_MS ||
                    offset > duration + 1
                ) {
                    inconsistent = true
                }
                if (index == 0) continue
                val previous = samples[index - 1]
                val elapsed = sample.elapsedRealtimeNs - previous.elapsedRealtimeNs
                val segment = segmentBetween(previous, sample, elapsed)
                if (segment == null) {
                    if (!inGap) gaps.add(sample.elapsedRealtimeNs)
                    totals.breakContinuity()
                } else {
                    totals.record(elapsed, segment)
                }
                inGap = segment == null
            }
        }
        val knownDuration = duration.takeUnless { inconsistent || (interrupted && it == 0L) }
        return totals.summary(knownDuration, gaps, inconsistent)
    }
}

private data class Segment(val meters: Double, val speedMps: Double, val peakMps: Double?)

/** Rejects unreliable endpoints and jumps before classifying a single interval. */
private fun segmentBetween(a: GpsSample, b: GpsSample, elapsedNs: Long): Segment? {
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
private fun GpsSample.validPosition(): Boolean =
    latitudeDegrees in -90.0..90.0 && longitudeDegrees in -180.0..180.0 &&
        (horizontalAccuracyMeters == null || horizontalAccuracyMeters.toDouble() in 0.0..Limits.MAX_POSITION_ERROR_METERS)

/** Keeps a measured zero distinct from a missing or inaccurate speed. */
private fun GpsSample.validSpeed(): Double? {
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
private class MotionTotals {
    private var motion = Motion.UNKNOWN
    private var pendingNs = 0L
    private var pendingMeters = 0.0
    private var movingNs = 0L
    private var stoppedNs = 0L
    private var distance = 0.0
    private var peak: Double? = null

    /** Keeps brief slowdowns in the preceding motion state before a gap. */
    fun breakContinuity() {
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
    fun record(ns: Long, segment: Segment) {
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
    fun summary(duration: Long?, gaps: Set<Long>, inconsistent: Boolean): TripStatistics {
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
            distanceMeters = distance.takeIf { observed },
            averageSpeedMps = if (observed) distance * 1e9 / observedNs else null,
            movingAverageSpeedMps = if (movingNs > 0) distance * 1e9 / movingNs else null,
            maxSpeedMps = peak,
            gapMarkersNs = gaps,
            inconsistentClock = inconsistent,
        )
    }
}
