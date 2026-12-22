package pl.st1rex.blackbox.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TripEntity::class, GpsSampleEntity::class, EventEntity::class],
    version = 1,
    exportSchema = true,
)
internal abstract class BlackboxDatabase : RoomDatabase() {
    /** Exposes persistence operations to the trip repository. */
    abstract fun trips(): TripDao
}
