package pl.st1rex.blackbox.data

import androidx.room.withTransaction
import java.util.UUID
import pl.st1rex.blackbox.data.local.BlackboxDatabase
import pl.st1rex.blackbox.data.local.EventEntity
import pl.st1rex.blackbox.data.local.GpsSampleEntity
import pl.st1rex.blackbox.data.local.TripEntity
import pl.st1rex.blackbox.tracking.gps.GpsSample

data class TripSnapshot(
    val trip: TripEntity,
    val samples: List<GpsSample>,
    val events: List<EventEntity>,
)

class TripRepository internal constructor(private val database: BlackboxDatabase) {
    private val dao = database.trips()
    val counts = dao.observeCounts()
    val completedTrips = dao.observeCompletedTrips()

    /** Seals an interrupted session at its last durable fix before a new explicit start. */
    suspend fun closeInterruptedTrip() = database.withTransaction {
        val trip = dao.openTrip() ?: return@withTransaction
        val end = maxOf(dao.lastFixTime(trip.id) ?: trip.startedAtUtcMs, trip.startedAtUtcMs)
        val interruption = EventEntity(UUID.randomUUID(), trip.id, end, "recording_interrupted")
        check(dao.insertEvent(interruption) != -1L)
        check(dao.closeTrip(trip.id, end) == 1)
    }

    /** Starts a single session. Callers must reuse the same UUID and time on retry. */
    suspend fun start(id: UUID, startedAtUtcMs: Long) = database.withTransaction {
        val existing = dao.trip(id)
        if (existing != null) {
            check(existing.startedAtUtcMs == startedAtUtcMs) { "Trip ID conflict" }
            return@withTransaction
        }
        check(dao.openTrip() == null) { "Another trip is still open" }
        dao.insertTrip(TripEntity(id, startedAtUtcMs))
    }

    /** Returns the number of newly committed fixes, excluding identical retries. */
    suspend fun append(
        id: UUID,
        samples: List<GpsSample>,
        events: List<EventEntity> = emptyList(),
    ): Int = database.withTransaction {
        val trip = checkNotNull(dao.trip(id)) { "Unknown trip" }
        val open = trip.endedAtUtcMs == null
        var inserted = 0
        for (sample in samples) {
            val row = GpsSampleEntity(id, sample)
            if (!open || dao.insertSample(row) == -1L) {
                check(dao.sample(id, sample.elapsedRealtimeNs) == row) { "Conflicting fix or closed trip" }
            } else {
                inserted++
            }
        }
        for (event in events) {
            require(event.tripId == id) { "Event belongs to another trip" }
            if (!open || dao.insertEvent(event) == -1L) {
                check(dao.event(event.id) == event) { "Conflicting event or closed trip" }
            }
        }
        inserted
    }

    /** Preserves the first end timestamp and rejects contradictory retries. */
    suspend fun finish(id: UUID, endedAtUtcMs: Long) = database.withTransaction {
        if (dao.closeTrip(id, endedAtUtcMs) == 0) {
            check(dao.trip(id)?.endedAtUtcMs == endedAtUtcMs) { "Unknown trip or conflicting end time" }
        }
    }

    /** Reads the session and both child collections from the same database snapshot. */
    suspend fun read(id: UUID): TripSnapshot? = database.withTransaction {
        val trip = dao.trip(id)?.takeIf { it.endedAtUtcMs != null } ?: return@withTransaction null
        TripSnapshot(trip, dao.samples(id).map { it.sample }, dao.events(id))
    }
}
