package pl.st1rex.blackbox.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID
import pl.st1rex.blackbox.tracking.gps.GpsSample

@Entity(tableName = "trips", indices = [Index("startedAtUtcMs"), Index("endedAtUtcMs")])
data class TripEntity(
    @PrimaryKey val id: UUID,
    val startedAtUtcMs: Long,
    val endedAtUtcMs: Long? = null,
)

/** A monotonic timestamp identifies one GPS fix within a single trip. */
@Entity(
    tableName = "gps_samples",
    primaryKeys = ["tripId", "elapsedRealtimeNs"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
)
data class GpsSampleEntity(
    val tripId: UUID,
    @Embedded val sample: GpsSample,
)

@Entity(
    tableName = "events",
    indices = [Index("tripId", "timestampUtcMs")],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
)
data class EventEntity(
    @PrimaryKey val id: UUID,
    val tripId: UUID,
    val timestampUtcMs: Long,
    val type: String,
)
