package pl.st1rex.blackbox

import android.app.Application
import androidx.room.Room
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.backup.BackupRepository
import pl.st1rex.blackbox.data.local.BlackboxDatabase
import pl.st1rex.blackbox.data.local.DATABASE_NAME
import pl.st1rex.blackbox.data.maps.MapRepository
import pl.st1rex.blackbox.data.maps.PlaceNames
import pl.st1rex.blackbox.data.settings.SettingsRepository
import pl.st1rex.blackbox.tracking.gps.GpsSource
import pl.st1rex.blackbox.tracking.recording.Recorder

class BlackboxApplication : Application() {
    val settings by lazy { SettingsRepository(this) }
    val recorder by lazy { Recorder(this, settings.state) { trips.recoverInterruptedTrips() } }
    val gps by lazy { GpsSource(this, settings.state) }
    internal val places by lazy { PlaceNames(this) }
    val maps by lazy { MapRepository(this) }

    /** Check for orphaned sessions once per process, never on an activity recreation. */
    override fun onCreate() {
        super.onCreate()
        recorder.recover()
    }

    private val database by lazy { Room.databaseBuilder(this, BlackboxDatabase::class.java, DATABASE_NAME).build() }
    val trips by lazy { TripRepository(database) }
    internal val backups by lazy { BackupRepository(this, database, settings) }
}
