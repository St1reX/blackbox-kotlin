package pl.st1rex.blackbox.domain.statistics

/** Null means insufficient evidence. Gap markers identify the first fix after each break begins. */
data class TripStatistics(
    val durationMs: Long?,
    val movingMs: Long?,
    val stoppedMs: Long?,
    val unknownMs: Long?,
    val distanceMeters: Double?,
    val averageSpeedMps: Double?,
    val movingAverageSpeedMps: Double?,
    val maxSpeedMps: Double?,
    val gapMarkersNs: Set<Long>,
    val inconsistentClock: Boolean,
)
