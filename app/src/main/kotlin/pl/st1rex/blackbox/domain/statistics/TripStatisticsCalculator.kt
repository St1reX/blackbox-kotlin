package pl.st1rex.blackbox.domain.statistics

import kotlin.math.abs
import pl.st1rex.blackbox.domain.statistics.StatisticsConfig as Limits
import pl.st1rex.blackbox.tracking.gps.GpsSample

private const val NS_PER_MS = 1_000_000L

/** Analyses one closed session in monotonic order without modifying the saved fixes. */
object TripStatisticsCalculator {
    /** Uses UTC only for session boundaries and checks it against elapsed time. */
    fun calculate(startUtcMs: Long, endUtcMs: Long, interrupted: Boolean, samples: List<GpsSample>): TripStatistics {
        val totals = TripStatisticsAccumulator()
        val gaps = mutableSetOf<Long>()
        val first = samples.firstOrNull()
        val duration = endUtcMs - startUtcMs
        var inconsistent = duration < 0
        if (first != null) {
            for (sample in samples) {
                val offset = (sample.elapsedRealtimeNs - first.elapsedRealtimeNs) / NS_PER_MS
                val utc = sample.timestampUtcMs
                if (abs(utc - first.timestampUtcMs - offset) > Limits.CLOCK_TOLERANCE_MS ||
                    utc < startUtcMs - Limits.CLOCK_TOLERANCE_MS || utc > endUtcMs + Limits.CLOCK_TOLERANCE_MS ||
                    offset > duration + 1
                ) {
                    inconsistent = true
                }
                if (totals.add(sample)) gaps.add(sample.elapsedRealtimeNs)
            }
        }
        val knownDuration = duration.takeUnless { inconsistent || (interrupted && it == 0L) }
        return totals.finish(knownDuration, gaps, inconsistent)
    }
}
