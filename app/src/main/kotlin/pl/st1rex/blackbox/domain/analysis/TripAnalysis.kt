package pl.st1rex.blackbox.domain.analysis

import pl.st1rex.blackbox.domain.statistics.TripStatistics

/** A null segment speed breaks the route before this fix. */
internal data class RoutePoint(
    val elapsedNs: Long,
    val utcMs: Long,
    val latitude: Double,
    val longitude: Double,
    val speedMps: Double?,
    val altitudeMeters: Double?,
    val segmentSpeedMps: Double?,
)

internal data class TripStop(val point: RoutePoint, val end: RoutePoint) {
    val durationNs = end.elapsedNs - point.elapsedNs
    val durationMs get() = durationNs / 1_000_000L
}

internal data class TripAnalysis(
    val statistics: TripStatistics,
    val points: List<RoutePoint>,
    val stops: List<TripStop>,
    val sampleCount: Int,
    val lastUtcMs: Long?,
    val lastElapsedNs: Long?,
)
