package pl.st1rex.blackbox.tracking.gps

import pl.st1rex.blackbox.tracking.RecorderConfig

data class SpeedPoint(val elapsedNs: Long, val speedMps: Float?, val breakBefore: Boolean)

/** Keeps a bounded, subscription-local window even when no screen is collecting fixes. */
internal class SpeedHistory {
    private val points = ArrayDeque<SpeedPoint>()
    private val timestamps = ArrayDeque<Long>()
    private var lastFix: GpsReading.Fix? = null
    private var rateSinceNs = 0L
    var requestedHz = RecorderConfig.GPS_HZ
        private set

    /** Restart only the rate estimate, excluding fixes queued before this request. */
    fun changeRate(hz: Int, sinceNs: Long): GpsReading.Fix? {
        requestedHz = hz
        rateSinceNs = sinceNs
        timestamps.clear()
        lastFix = lastFix?.copy(requestedHz = hz, measuredHz = null)
        return lastFix
    }

    /** Starts a new line and rate estimate after signal loss. */
    fun interrupt() {
        lastFix = null
        timestamps.clear()
    }

    /** Estimates delivered Hz over up to five seconds of actual fix timestamps. */
    fun append(sample: GpsSample): GpsReading.Fix {
        val now = sample.elapsedRealtimeNs
        val last = lastFix?.sample?.elapsedRealtimeNs
        if (last != null && now - last >= RecorderConfig.FIX_TIMEOUT_MS * 1_000_000L) interrupt()
        // Keep a neighbour just beyond the left edge while the plotted minute scrolls.
        while (points.size >= MAX_POINTS || (points.size > 1 && now - points[1].elapsedNs > WINDOW_NS)) {
            points.removeFirst()
        }
        points.addLast(SpeedPoint(now, sample.displaySpeedMps, lastFix == null))
        if (now >= rateSinceNs) timestamps.addLast(now)
        while (timestamps.size > 1 && (timestamps.size > MAX_POINTS || now - timestamps.first() > 5_000_000_000L)) {
            timestamps.removeFirst()
        }
        val hz = if (timestamps.size >= 2) (timestamps.size - 1) * 1e9 / (now - timestamps.first()) else null
        return GpsReading.Fix(sample, points.toList(), requestedHz, hz).also { lastFix = it }
    }

    companion object {
        const val WINDOW_NS = 60_000_000_000L
        private const val MAX_POINTS = 60 * RecorderConfig.RUN_GPS_HZ + 64
    }
}
