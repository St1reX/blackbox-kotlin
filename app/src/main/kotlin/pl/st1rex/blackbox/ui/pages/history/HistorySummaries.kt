package pl.st1rex.blackbox.ui.pages.history

import android.util.LruCache
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.domain.statistics.TripStatistics
import pl.st1rex.blackbox.domain.statistics.TripStatisticsCalculator

internal data class DaySummary(val meters: Double?, val durationMs: Long?, val partial: Boolean)

/** Shares compact results between visible rows and daily totals without caching raw fixes. */
internal class HistorySummaries(private val repository: TripRepository) {
    private val cache = LruCache<UUID, TripStatistics>(256)
    private val lock = Mutex()

    /** Serializes cache misses so a long trip is only scanned once for concurrent requests. */
    suspend fun trip(trip: CompletedTrip): TripStatistics = withContext(Dispatchers.Default) {
        lock.withLock {
            cache.get(trip.id)?.let { return@withLock it }
            val calculator = TripStatisticsCalculator(
                trip.startedAtUtcMs, trip.endedAtUtcMs, trip.interrupted, collectGapMarkers = false,
            )
            repository.forEachSample(trip.id) { calculator.add(it) }
            calculator.finish().also { cache.put(trip.id, it) }
        }
    }

    /** Sums known values only and flags days with missing coverage or interrupted trips. */
    suspend fun day(trips: List<CompletedTrip>): DaySummary {
        val summaries = trips.map { trip(it) }
        val meters = summaries.mapNotNull { it.distanceMeters }
        val durations = summaries.mapNotNull { it.durationMs }
        return DaySummary(
            meters.takeIf { it.isNotEmpty() }?.sum(),
            durations.takeIf { it.isNotEmpty() }?.sum(),
            trips.any { it.interrupted } || summaries.any {
                it.distanceMeters == null || it.durationMs == null || (it.unknownMs ?: 0) >= 1_000
            },
        )
    }
}
