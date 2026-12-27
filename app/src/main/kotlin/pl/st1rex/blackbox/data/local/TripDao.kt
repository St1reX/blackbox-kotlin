package pl.st1rex.blackbox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import java.util.UUID
import kotlinx.coroutines.flow.Flow

data class StorageCounts(
    val trips: Long,
    val samples: Long,
    val events: Long,
    val interrupted: Long,
    val trashed: Long,
)

data class CompletedTrip(
    val id: UUID,
    val startedAtUtcMs: Long,
    val endedAtUtcMs: Long,
    val interrupted: Boolean,
    val trashed: Boolean,
)

@Dao
internal interface TripDao {
    /** Stores a compact batch independently of the GPS queue. */
    @Insert
    suspend fun insertMotion(blocks: List<MotionBlock>)

    /** Streams raw motion in recorded order, including for backup and replay. */
    @Query("SELECT * FROM motion_blocks WHERE tripId = :id AND sequence > :after ORDER BY sequence LIMIT 128")
    suspend fun motionPage(id: UUID, after: Int): List<MotionBlock>

    /** Persists a single manually armed run. */
    @Insert
    suspend fun insertRun(run: AccelerationRun)

    /** Includes runs from the current trip but never from trash or interrupted trips. */
    @Query(
        """SELECT r.* FROM acceleration_runs r
           WHERE NOT EXISTS (SELECT 1 FROM events e WHERE e.tripId = r.tripId AND e.type IN (:trash, :interruption))
           ORDER BY r.startedAtUtcMs DESC, r.restNs DESC""",
    )
    fun observeRuns(trash: String, interruption: String): Flow<List<AccelerationRun>>

    /** Includes all results in a trip backup, regardless of history visibility. */
    @Query("SELECT * FROM acceleration_runs WHERE tripId = :id ORDER BY restNs")
    suspend fun runs(id: UUID): List<AccelerationRun>

    /** Fetches just the timed portion of a trip for the result chart. */
    @Query("SELECT * FROM gps_samples WHERE tripId = :id AND elapsedRealtimeNs BETWEEN :start AND :end ORDER BY elapsedRealtimeNs")
    suspend fun runSamples(id: UUID, start: Long, end: Long): List<GpsSampleEntity>

    /** Reports all counters from one consistent SQLite snapshot. */
    @Query(
        """SELECT (SELECT COUNT(*) FROM trips) AS trips,
                  (SELECT COUNT(*) FROM gps_samples) AS samples,
                  (SELECT COUNT(*) FROM events) AS events,
                  (SELECT COUNT(DISTINCT tripId) FROM events WHERE type = :interruption) AS interrupted,
                  (SELECT COUNT(DISTINCT tripId) FROM events WHERE type = :trash) AS trashed""",
    )
    suspend fun counts(interruption: String, trash: String): StorageCounts

    /** Marks interrupted sessions without loading their samples or duplicating list rows. */
    @Query(
        """SELECT t.id, t.startedAtUtcMs, t.endedAtUtcMs,
                  EXISTS(SELECT 1 FROM events e WHERE e.tripId = t.id AND e.type = :interruption) AS interrupted,
                  EXISTS(SELECT 1 FROM events e WHERE e.tripId = t.id AND e.type = :trash) AS trashed
           FROM trips t WHERE t.endedAtUtcMs IS NOT NULL
           ORDER BY t.startedAtUtcMs DESC, t.id""",
    )
    fun observeCompletedTrips(interruption: String, trash: String): Flow<List<CompletedTrip>>

    /** Removes only the visibility marker when restoring a trip. */
    @Query("DELETE FROM events WHERE tripId = :id AND type = :marker")
    suspend fun removeTrashMarker(id: UUID, marker: String)

    /** Finds unfinished sessions without relying on the device clock after a reboot. */
    @Query("SELECT * FROM trips WHERE endedAtUtcMs IS NULL")
    suspend fun openTrips(): List<TripEntity>

    /** Lists all session headers, including trips marked as trashed. */
    @Query("SELECT * FROM trips ORDER BY startedAtUtcMs, id")
    suspend fun allTrips(): List<TripEntity>

    /** Supplies a checked row count for a backup record. */
    @Query("SELECT COUNT(*) FROM gps_samples WHERE tripId = :id")
    suspend fun sampleCount(id: UUID): Int

    /** Rejects the entire restore transaction on any duplicate sample. */
    @Insert
    suspend fun restoreSamples(rows: List<GpsSampleEntity>)

    /** Deletes fixes only after the repository validates the trash selection. */
    @Query("DELETE FROM gps_samples WHERE tripId = :id")
    suspend fun deleteSamples(id: UUID)

    /** Removes dependent events before the closed session itself. */
    @Query("DELETE FROM events WHERE tripId = :id")
    suspend fun deleteEvents(id: UUID)

    /** Never deletes an open session. */
    @Query("DELETE FROM trips WHERE id = :id AND endedAtUtcMs IS NOT NULL")
    suspend fun deleteClosedTrip(id: UUID): Int

    /** Looks up a trip by its stable identifier. */
    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun trip(id: UUID): TripEntity?

    /** Creates a trip without replacing any existing record. */
    @Insert
    suspend fun insertTrip(trip: TripEntity)

    /** Finds the last durable fix without loading the interrupted trip into memory. */
    @Query("SELECT timestampUtcMs FROM gps_samples WHERE tripId = :id ORDER BY elapsedRealtimeNs DESC LIMIT 1")
    suspend fun lastFixTime(id: UUID): Long?

    /** Closes only the requested active session. */
    @Query("UPDATE trips SET endedAtUtcMs = :endUtcMs WHERE id = :id AND endedAtUtcMs IS NULL")
    suspend fun closeTrip(id: UUID, endUtcMs: Long): Int

    /** Returns -1 on conflict so the repository can verify an exact retry. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSample(row: GpsSampleEntity): Long

    /** Reads one fix for conflict detection. */
    @Query("SELECT * FROM gps_samples WHERE tripId = :id AND elapsedRealtimeNs = :elapsedNs")
    suspend fun sample(id: UUID, elapsedNs: Long): GpsSampleEntity?

    /** Streams a closed trip in bounded pages using its composite primary key. */
    @Query(
        """SELECT * FROM gps_samples WHERE tripId = :id AND elapsedRealtimeNs > :afterNs
           ORDER BY elapsedRealtimeNs LIMIT :pageSize""",
    )
    suspend fun samplePage(id: UUID, afterNs: Long, pageSize: Int): List<GpsSampleEntity>

    /** Leaves an existing event untouched when its ID is reused. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: EventEntity): Long

    /** Reads one event to verify a retry. */
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun event(id: UUID): EventEntity?

    /** Uses the event ID to break ties between simultaneous events. */
    @Query("SELECT * FROM events WHERE tripId = :id ORDER BY timestampUtcMs, id")
    suspend fun events(id: UUID): List<EventEntity>
}
