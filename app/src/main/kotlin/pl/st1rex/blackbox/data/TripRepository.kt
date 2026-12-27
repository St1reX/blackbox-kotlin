package pl.st1rex.blackbox.data

import androidx.room.withTransaction
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import pl.st1rex.blackbox.data.local.AccelerationRun
import pl.st1rex.blackbox.data.local.BlackboxDatabase
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.data.local.EventEntity
import pl.st1rex.blackbox.data.local.GpsSampleEntity
import pl.st1rex.blackbox.data.local.MotionBlock
import pl.st1rex.blackbox.data.local.StorageCounts
import pl.st1rex.blackbox.data.local.TripEntity
import pl.st1rex.blackbox.tracking.gps.GpsSample

private const val INTERRUPTION = "recording_interrupted"
private const val TRASH = "trip_trashed"
private const val MOTION_FAILURE = "motion_interrupted"
private const val PAGE_SIZE = 512

class TripRepository internal constructor(private val database: BlackboxDatabase) {
    private val dao = database.trips()
    val completedTrips = dao.observeCompletedTrips(INTERRUPTION, TRASH).distinctUntilChanged()
    internal val runs = dao.observeRuns(TRASH, INTERRUPTION).distinctUntilChanged()

    /** Commits sensor batches only while this trip is open. */
    internal suspend fun appendMotion(block: MotionBlock) = database.withTransaction {
        check(checkNotNull(dao.trip(block.tripId)).endedAtUtcMs == null)
        dao.insertMotion(listOf(block))
    }

    /** Replays sensor events in bounded pages without retaining a full trip in memory. */
    internal suspend fun forEachMotionBlock(id: UUID, consume: (ByteArray) -> Unit) {
        var after = -1
        while (true) {
            val page = dao.motionPage(id, after)
            if (page.isEmpty()) return
            page.forEach { consume(it.payload) }
            after = page.last().sequence
        }
    }

    /** Loads speed points within the original timing boundaries. */
    internal suspend fun runSamples(run: AccelerationRun) =
        dao.runSamples(run.tripId, run.startBeforeNs, run.finishNs).map { it.sample }

    /** Reads results for one trip, including when inspecting its trash entry. */
    internal suspend fun runsForTrip(id: UUID) = dao.runs(id)

    /** Separates optional sensor loss from a failed GPS session. */
    internal suspend fun motionFailed(id: UUID) = dao.events(id).any { it.type == MOTION_FAILURE }

    /** Reads diagnostic counters on demand instead of counting every time a sample arrives. */
    suspend fun counts(): StorageCounts = dao.counts(INTERRUPTION, TRASH)

    /** Deletes exactly the confirmed closed trips or rolls back the entire operation. */
    internal suspend fun emptyTrash(ids: Set<UUID>) = database.withTransaction {
        require(ids.isNotEmpty())
        check(dao.openTrips().isEmpty())
        for (id in ids) {
            check(dao.events(id).any { it.type == TRASH })
            dao.deleteSamples(id)
            dao.deleteEvents(id)
            check(dao.deleteClosedTrip(id) == 1)
        }
    }

    /** Changes history visibility atomically without deleting telemetry or interruption events. */
    suspend fun setTrashed(id: UUID, trashed: Boolean) = database.withTransaction {
        check(dao.trip(id)?.endedAtUtcMs != null) { "Only closed trips can be moved" }
        if (trashed) {
            if (dao.events(id).none { it.type == TRASH }) {
                val marker = EventEntity(UUID.randomUUID(), id, System.currentTimeMillis(), TRASH)
                check(dao.insertEvent(marker) != -1L)
            }
        } else {
            dao.removeTrashMarker(id, TRASH)
        }
    }

    /** Reads immutable fixes in small batches without holding a transaction across analysis. */
    internal suspend fun forEachSample(id: UUID, consume: (GpsSample) -> Unit) {
        var after = Long.MIN_VALUE
        do {
            val page = dao.samplePage(id, after, PAGE_SIZE)
            for (row in page) consume(row.sample)
            after = page.lastOrNull()?.sample?.elapsedRealtimeNs ?: break
        } while (page.size == PAGE_SIZE)
    }

    /** Seals orphaned sessions atomically while the recorder is idle. Safe to repeat after process death. */
    internal suspend fun recoverInterruptedTrips(): Boolean = database.withTransaction {
        val unfinished = dao.openTrips()
        for (trip in unfinished) {
            val lastFix = dao.lastFixTime(trip.id)
            val end = maxOf(lastFix ?: trip.startedAtUtcMs, trip.startedAtUtcMs)
            closeSession(trip.id, end, interrupted = true)
        }
        unfinished.isNotEmpty()
    }

    /** Starts a single session. Callers must reuse the same UUID and time on retry. */
    suspend fun start(id: UUID, startedAtUtcMs: Long) = database.withTransaction {
        val existing = dao.trip(id)
        if (existing != null) {
            check(existing.startedAtUtcMs == startedAtUtcMs && existing.endedAtUtcMs == null) {
                "Trip ID conflict or session already closed"
            }
            return@withTransaction
        }
        check(dao.openTrips().isEmpty()) { "Another trip is still open" }
        dao.insertTrip(TripEntity(id, startedAtUtcMs))
    }

    /** Saves a timed result only after all its GPS boundaries have been committed. */
    internal suspend fun saveRun(run: AccelerationRun) = database.withTransaction {
        check(checkNotNull(dao.trip(run.tripId)).endedAtUtcMs == null)
        dao.insertRun(run)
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
    suspend fun finish(
        id: UUID,
        endedAtUtcMs: Long,
        interrupted: Boolean,
        motionFailed: Boolean = false,
    ) = database.withTransaction {
        closeSession(id, endedAtUtcMs, interrupted, motionFailed)
    }

    /** Adds the incomplete marker exactly once in the same transaction as the first close. */
    private suspend fun closeSession(id: UUID, endedAtUtcMs: Long, interrupted: Boolean, motionFailed: Boolean = false) {
        if (dao.closeTrip(id, endedAtUtcMs) == 0) {
            check(dao.trip(id)?.endedAtUtcMs == endedAtUtcMs) { "Unknown trip or conflicting end time" }
            return
        }
        if (motionFailed) {
            check(dao.insertEvent(EventEntity(UUID.randomUUID(), id, endedAtUtcMs, MOTION_FAILURE)) != -1L)
        }
        if (interrupted) {
            val event = EventEntity(UUID.randomUUID(), id, endedAtUtcMs, INTERRUPTION)
            check(dao.insertEvent(event) != -1L)
        }
    }

    /** Reads closed session metadata without retaining its raw fixes. */
    suspend fun read(id: UUID): CompletedTrip? = database.withTransaction {
        val trip = dao.trip(id) ?: return@withTransaction null
        val end = trip.endedAtUtcMs ?: return@withTransaction null
        val events = dao.events(id)
        CompletedTrip(id, trip.startedAtUtcMs, end, events.any { it.type == INTERRUPTION }, events.any { it.type == TRASH })
    }
}
