package pl.st1rex.blackbox.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import java.util.UUID
import pl.st1rex.blackbox.domain.analysis.RunMode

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

/** Keep the v2 column names for the GPS fixes bracketing each threshold in either direction. */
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
    @ColumnInfo(name = "restNs") val startBeforeNs: Long,
    @ColumnInfo(name = "movingNs") val startAfterNs: Long,
    @ColumnInfo(name = "belowNs") val finishBeforeNs: Long,
    val finishNs: Long,
    val distanceMeters: Double,
    val worstSpeedErrorMps: Float,
    @ColumnInfo(defaultValue = "'ZERO_TO_100'") val mode: RunMode,
) {
    val lowerSeconds get() = (finishBeforeNs - startAfterNs) / 1e9
    val upperSeconds get() = (finishNs - startBeforeNs) / 1e9
    val estimateSeconds get() = (lowerSeconds + upperSeconds) / 2
}
