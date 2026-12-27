package pl.st1rex.blackbox.tracking.gps

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.location.LocationListenerCompat
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.tracking.RecorderConfig

sealed interface GpsReading {
    data object Waiting : GpsReading
    data object PermissionRequired : GpsReading
    data object Unavailable : GpsReading
    data class Stale(val history: List<SpeedPoint>) : GpsReading
    data class Lost(val history: List<SpeedPoint>) : GpsReading
    data class Fix(
        val sample: GpsSample,
        val history: List<SpeedPoint>,
        val requestedHz: Int,
        val measuredHz: Double?,
    ) : GpsReading
}

class GpsSource(private val context: Context, private val settings: StateFlow<AppSettings>) {
    /** Runs a screen-bound preview only when the recorder does not own GPS. */
    val readings: Flow<GpsReading> = callbackFlow {
        val subscription = subscribe(this, onReading = { trySend(it) })
        if (subscription == null) close()
        awaitClose { subscription?.close() }
    }

    /** Delivers raw samples before applying the age and ordering rules of the display. */
    fun subscribe(
        scope: CoroutineScope,
        onReading: (GpsReading) -> Unit,
        onSample: (GpsSample) -> Unit = {},
        highRate: Flow<Boolean>? = null,
    ): Closeable? {
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null) {
            onReading(GpsReading.Unavailable)
            return null
        }
        if (context.checkSelfPermission(ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            onReading(GpsReading.PermissionRequired)
            return null
        }

        var expiry: Job? = null
        val history = SpeedHistory()
        var recent = emptyList<SpeedPoint>()
        var latestNs = -1L
        var closed = false
        val listener = object : LocationListenerCompat {
            /** Keeps stale or out-of-order fixes out of the speedometer only. */
            override fun onLocationChanged(location: Location) {
                if (closed) return
                val sample = location.toGpsSample()
                onSample(sample)
                val timestamp = sample.elapsedRealtimeNs
                val ageNs = SystemClock.elapsedRealtimeNanos() - timestamp
                val remainingMs = RecorderConfig.FIX_TIMEOUT_MS - ageNs / 1_000_000L
                if (closed || timestamp <= latestNs || ageNs < 0 || remainingMs <= 0) return

                latestNs = timestamp
                expiry?.cancel()
                val fix = history.append(sample)
                recent = fix.history
                onReading(fix)
                expiry = scope.launch {
                    delay(remainingMs)
                    history.interrupt()
                    // Re-evaluate only an expired fix, without restarting GPS on preference changes.
                    settings.map { it.gpsLossSeconds }.distinctUntilChanged().collectLatest { seconds ->
                        val remaining = seconds * 1_000L - (SystemClock.elapsedRealtimeNanos() - timestamp) / 1_000_000L
                        if (remaining > 0) {
                            onReading(GpsReading.Stale(fix.history))
                            delay(remaining)
                        }
                        if (!closed && latestNs == timestamp) onReading(GpsReading.Lost(fix.history))
                    }
                }
            }

            /** Clears the last reading without ending a trip during a GPS outage. */
            override fun onProviderDisabled(provider: String) {
                if (closed) return
                expiry?.cancel()
                history.interrupt()
                onReading(GpsReading.Lost(recent))
            }
        }

        /** Update the same listener/provider pair without dropping the previous registration first. */
        fun request(hz: Int): GpsReading? = try {
            manager.requestLocationUpdates(RecorderConfig.PROVIDER, 1_000L / hz, 0f, listener, Looper.getMainLooper())
            null
        } catch (_: SecurityException) {
            GpsReading.PermissionRequired
        } catch (_: IllegalArgumentException) {
            GpsReading.Unavailable
        }

        request(RecorderConfig.GPS_HZ)?.let { error ->
            onReading(error)
            return null
        }
        val rateJob = highRate?.let { rates ->
            scope.launch {
                rates.distinctUntilChanged().collect { fast ->
                    val hz = if (fast) RecorderConfig.RUN_GPS_HZ else RecorderConfig.GPS_HZ
                    if (closed || hz == history.requestedHz) return@collect
                    val error = request(hz)
                    if (error == null) {
                        history.changeRate(hz, SystemClock.elapsedRealtimeNanos())?.let(onReading)
                    } else if (!fast || error == GpsReading.PermissionRequired) {
                        history.interrupt()
                        onReading(error)
                    }
                    // A rejected optional fast request leaves the original GPS stream in place.
                }
            }
        }
        return Closeable {
            closed = true
            rateJob?.cancel()
            expiry?.cancel()
            try {
                manager.removeUpdates(listener)
            } catch (_: SecurityException) {
                // Revoked location access must not interrupt draining the storage queue.
            }
        }
    }
}
