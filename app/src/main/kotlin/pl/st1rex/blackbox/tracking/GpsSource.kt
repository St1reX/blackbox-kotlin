package pl.st1rex.blackbox.tracking

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.location.LocationListenerCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

sealed interface GpsReading {
    data object Waiting : GpsReading
    data object PermissionRequired : GpsReading
    data object Unavailable : GpsReading
    data object Lost : GpsReading
    data class Fix(val sample: GpsSample) : GpsReading
}

class GpsSource(private val context: Context) {
    /** Subscribes only while a live consumer exists and expires fixes by their monotonic age. */
    val readings: Flow<GpsReading> = callbackFlow {
        /** Completes a failed subscription so the next collection can retry. */
        fun finish(reason: GpsReading) {
            trySend(reason)
            close()
        }

        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null) {
            finish(GpsReading.Unavailable)
            return@callbackFlow
        }
        if (context.checkSelfPermission(ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            finish(GpsReading.PermissionRequired)
            return@callbackFlow
        }

        var expiry: Job? = null
        var latestNs = -1L
        val listener = object : LocationListenerCompat {
            /** Rejects delayed or out-of-order fixes before replacing the current reading. */
            override fun onLocationChanged(location: Location) {
                val timestamp = location.elapsedRealtimeNanos
                val ageNs = SystemClock.elapsedRealtimeNanos() - timestamp
                val remainingMs = RecorderConfig.FIX_TIMEOUT_MS - ageNs / 1_000_000L
                if (timestamp <= latestNs || ageNs < 0 || remainingMs <= 0) return

                latestNs = timestamp
                expiry?.cancel()
                trySend(GpsReading.Fix(location.toGpsSample()))
                expiry = launch {
                    delay(remainingMs)
                    trySend(GpsReading.Lost)
                }
            }
        }

        try {
            manager.requestLocationUpdates(
                RecorderConfig.PROVIDER,
                RecorderConfig.SAMPLE_INTERVAL_MS,
                0f,
                listener,
                Looper.getMainLooper(),
            )
        } catch (_: SecurityException) {
            finish(GpsReading.PermissionRequired)
            return@callbackFlow
        } catch (_: IllegalArgumentException) {
            finish(GpsReading.Unavailable)
            return@callbackFlow
        }
        awaitClose {
            expiry?.cancel()
            manager.removeUpdates(listener)
        }
    }
}
