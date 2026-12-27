package pl.st1rex.blackbox.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import java.util.UUID

/** One bounded batch in callback order. The sequence survives equal sensor timestamps. */
@Entity(
    tableName = "motion_blocks",
    primaryKeys = ["tripId", "sequence"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class, parentColumns = ["id"], childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal class MotionBlock(
    val tripId: UUID,
    val sequence: Int,
    val payload: ByteArray,
)

/** The four GPS boundaries identify real samples, even if the wall clock changes. */
@Entity(
    tableName = "acceleration_runs",
    primaryKeys = ["tripId", "restNs"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class, parentColumns = ["id"], childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class AccelerationRun(
    val tripId: UUID,
    val startedAtUtcMs: Long,
    val restNs: Long,
    val movingNs: Long,
    val belowNs: Long,
    val finishNs: Long,
    val distanceMeters: Double,
    val worstSpeedErrorMps: Float,
) {
    val lowerSeconds get() = (belowNs - movingNs) / 1e9
    val upperSeconds get() = (finishNs - restNs) / 1e9
    val estimateSeconds get() = (lowerSeconds + upperSeconds) / 2
}
