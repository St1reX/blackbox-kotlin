package pl.st1rex.blackbox.ui.pages.tripdetails

import pl.st1rex.blackbox.domain.analysis.RoutePoint

internal data class ChartPoint(val time: Double, val value: Double, val startsLine: Boolean)

/** Prepares successively coarser views off the UI thread, sharing their extrema. */
internal class ChartSeries(points: List<RoutePoint>, val altitude: Boolean) {
    private val levels = mutableListOf<List<ChartPoint>>()
    val low: Double
    val high: Double
    val empty get() = levels.first().isEmpty()

    init {
        val first = points.firstOrNull()?.elapsedNs ?: 0L
        val span = ((points.lastOrNull()?.elapsedNs ?: first) - first).coerceAtLeast(1)
        var start = true
        val samples = points.mapNotNull { point ->
            val value = measurement(point)
            if (value == null || point.segmentSpeedMps == null) start = true
            if (value == null) return@mapNotNull null
            val sample = ChartPoint((point.elapsedNs - first).toDouble() / span, value, start)
            start = false
            sample
        }
        low = samples.minOfOrNull { it.value } ?: 0.0
        high = samples.maxOfOrNull { it.value } ?: 0.0
        levels.add(samples)
        var buckets = 400
        while (buckets * 4 < samples.size) buckets *= 4
        while (buckets >= 400 && levels.last().size > 1600) {
            val reduced = reduce(levels.last(), buckets)
            if (reduced.size < levels.last().size) levels.add(reduced)
            buckets /= 4
        }
    }

    /** Converts the actual fix to the chart unit without inventing missing values. */
    fun measurement(point: RoutePoint): Double? =
        if (altitude) point.altitudeMeters else point.speedMps?.times(3.6)

    /** Keeps first, last and both extremes in time order within each continuous bucket. */
    private fun reduce(samples: List<ChartPoint>, buckets: Int): List<ChartPoint> = buildList {
        var i = 0
        while (i < samples.size) {
            val first = i
            var min = i
            var max = i
            val bucket = (samples[i].time * buckets).toInt()
            i++
            while (i < samples.size && !samples[i].startsLine && (samples[i].time * buckets).toInt() == bucket) {
                if (samples[i].value < samples[min].value) min = i
                if (samples[i].value > samples[max].value) max = i
                i++
            }
            add(samples[first])
            val early = minOf(min, max)
            val late = maxOf(min, max)
            if (early > first && early < i - 1) add(samples[early])
            if (late > early && late < i - 1) add(samples[late])
            if (i - 1 > first) add(samples[i - 1])
        }
    }

    /** Includes one neighbour at each edge so clipped lines reach the viewport boundary. */
    fun visible(window: TimeWindow): List<ChartPoint> {
        val samples = levels.firstOrNull { it.size * window.width <= 2400 } ?: levels.last()
        val left = samples.binarySearchBy(window.start) { it.time }
        val right = samples.binarySearchBy(window.end) { it.time }
        val from = if (left >= 0) left else (-left - 2).coerceAtLeast(0)
        val until = if (right >= 0) right + 1 else (-right).coerceAtMost(samples.size)
        return samples.subList(from, until)
    }
}
