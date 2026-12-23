package pl.st1rex.blackbox.tracking.gps

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.GnssStatusCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

sealed interface GnssReport {
    data object Waiting : GnssReport
    data object Unavailable : GnssReport
    data object PermissionRequired : GnssReport
    data class Satellites(val visible: Int, val used: Int, val receivedMs: Long) : GnssReport
}

class GnssStatusSource(private val context: Context) {
    /** Observes receiver reports without requesting a second stream of location fixes. */
    val reports: Flow<GnssReport> = callbackFlow {
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null || !context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)) {
            trySend(GnssReport.Unavailable)
            close()
            return@callbackFlow
        }
        if (context.checkSelfPermission(ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            trySend(GnssReport.PermissionRequired)
            close()
            return@callbackFlow
        }

        val callback = object : GnssStatusCompat.Callback() {
            /** Counts each satellite once even if the chipset reports multiple carrier bands. */
            override fun onSatelliteStatusChanged(status: GnssStatusCompat) {
                val visible = mutableSetOf<Pair<Int, Int>>()
                val used = mutableSetOf<Pair<Int, Int>>()
                for (index in 0 until status.satelliteCount) {
                    val satellite = status.getConstellationType(index) to status.getSvid(index)
                    visible.add(satellite)
                    if (status.usedInFix(index)) used.add(satellite)
                }
                trySend(GnssReport.Satellites(visible.size, used.size, SystemClock.elapsedRealtime()))
            }

            /** Discards the previous report when the receiver stops. */
            override fun onStopped() {
                trySend(GnssReport.Waiting)
            }
        }

        trySend(GnssReport.Waiting)
        val registered = try {
            LocationManagerCompat.registerGnssStatusCallback(manager, ContextCompat.getMainExecutor(context), callback)
        } catch (_: SecurityException) {
            trySend(GnssReport.PermissionRequired)
            close()
            return@callbackFlow
        }
        if (!registered) {
            trySend(GnssReport.Unavailable)
            close()
            return@callbackFlow
        }
        awaitClose { LocationManagerCompat.unregisterGnssStatusCallback(manager, callback) }
    }.conflate()
}
