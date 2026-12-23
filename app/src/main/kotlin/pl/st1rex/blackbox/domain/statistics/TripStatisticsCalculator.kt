package pl.st1rex.blackbox.domain.statistics

import kotlin.math.abs
import pl.st1rex.blackbox.domain.statistics.StatisticsConfig as Limits
import pl.st1rex.blackbox.tracking.gps.GpsSample

private const val NS_PER_MS = 1_000_000L

/** Analyses ordered fixes from either a detailed snapshot or a paged history read. */
class TripStatisticsCalculator(
    private val startUtcMs: Long,
    private val endUtcMs: Long,
    private val interrupted: Boolean,
    collectGapMarkers: Boolean,
    onStop: ((Long, Long) -> Unit)? = null,
) {
    private val totals = TripStatisticsAccumulator(onStop)
    private val gaps = if (collectGapMarkers) mutableSetOf<Long>() else null
    private val duration = endUtcMs - startUtcMs
    private var first: GpsSample? = null
    private var inconsistent = duration < 0

    // History needs coverage information without retaining individual marker timestamps.
    internal val hasSamples: Boolean get() = first != null
    internal var gapCount: Int = 0
        private set

    /** Checks the clock across pages and returns the accepted segment speed or null for a break. */
    fun add(sample: GpsSample): Double? {
        val reference = first ?: sample.also { first = it }
        val offset = (sample.elapsedRealtimeNs - reference.elapsedRealtimeNs) / NS_PER_MS
        val utc = sample.timestampUtcMs
        if (abs(utc - reference.timestampUtcMs - offset) > Limits.CLOCK_TOLERANCE_MS ||
            utc < startUtcMs - Limits.CLOCK_TOLERANCE_MS || utc > endUtcMs + Limits.CLOCK_TOLERANCE_MS ||
            offset > duration + 1
        ) {
            inconsistent = true
        }
        if (totals.add(sample)) {
            gapCount++
            gaps?.add(sample.elapsedRealtimeNs)
        }
        return totals.segmentSpeedMps
    }

    /** Resolves pending motion once all samples have been consumed. */
    fun finish(): TripStatistics {
        val knownDuration = duration.takeUnless { inconsistent || (interrupted && it == 0L) }
        return totals.finish(knownDuration, gaps.orEmpty(), inconsistent)
    }
}
