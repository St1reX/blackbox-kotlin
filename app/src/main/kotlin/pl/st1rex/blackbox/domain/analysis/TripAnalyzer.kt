package pl.st1rex.blackbox.domain.analysis

import pl.st1rex.blackbox.domain.statistics.TripStatisticsCalculator
import pl.st1rex.blackbox.domain.statistics.validPosition
import pl.st1rex.blackbox.domain.statistics.validSpeed
import pl.st1rex.blackbox.tracking.gps.GpsSample

/** Builds presentation data and statistics from the same ordered pass over the trip. */
internal class TripAnalyzer(start: Long, end: Long, interrupted: Boolean) {
    private val points = mutableListOf<RoutePoint>()
    private val stops = mutableListOf<TripStop>()
    private var count = 0
    private var lastTime: Long? = null
    private var lastElapsedNs: Long? = null
    private val calculator = TripStatisticsCalculator(start, end, interrupted, true) { from, to ->
        val index = points.binarySearchBy(from) { it.elapsedNs }
        val last = points.binarySearchBy(to) { it.elapsedNs }
        if (index >= 0 && last >= index) stops.add(TripStop(points[index], points[last]))
    }

    /** Retains only drawable fixes and never reconnects a rejected segment. */
    fun add(sample: GpsSample) {
        count++
        lastTime = sample.timestampUtcMs
        lastElapsedNs = sample.elapsedRealtimeNs
        val speed = calculator.add(sample)
        if (!sample.validPosition()) return
        points.add(
            RoutePoint(
                sample.elapsedRealtimeNs, sample.timestampUtcMs, sample.latitudeDegrees, sample.longitudeDegrees,
                sample.validSpeed(), sample.altitudeMeters?.takeIf { it.isFinite() }, speed,
            ),
        )
    }

    /** Discards isolated jumps when there is a continuous route to display. */
    fun finish(): TripAnalysis {
        val statistics = calculator.finish()
        val route = points.filterIndexed { index, point ->
            point.segmentSpeedMps != null || points.getOrNull(index + 1)?.segmentSpeedMps != null
        }
        return TripAnalysis(statistics, route.ifEmpty { points }, stops, count, lastTime, lastElapsedNs)
    }
}
