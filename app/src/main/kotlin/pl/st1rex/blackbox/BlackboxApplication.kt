package pl.st1rex.blackbox

import android.app.Application
import androidx.room.Room
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.BlackboxDatabase

class BlackboxApplication : Application() {
    /** Shares one database across screens and the recorder for the process lifetime. */
    val trips: TripRepository by lazy {
        val database = Room.databaseBuilder(this, BlackboxDatabase::class.java, "blackbox.db").build()
        TripRepository(database)
    }
}
