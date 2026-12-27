package pl.st1rex.blackbox.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

const val DATABASE_VERSION = 2
internal const val DATABASE_NAME = "blackbox.db"

@Database(
    entities = [TripEntity::class, GpsSampleEntity::class, EventEntity::class, MotionBlock::class, AccelerationRun::class],
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    version = DATABASE_VERSION,
    exportSchema = true,
)
internal abstract class BlackboxDatabase : RoomDatabase() {
    /** Exposes persistence operations to the trip repository. */
    abstract fun trips(): TripDao
}
