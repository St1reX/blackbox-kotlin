package pl.st1rex.blackbox.tracking

import android.location.LocationManager

/** Shared GPS timing and resource limits for recording. */
object RecorderConfig {
    const val PROVIDER = LocationManager.GPS_PROVIDER
    const val FIX_TIMEOUT_MS = 5_000L
    const val RESOURCE_INTERVAL_MS = 10_000L
    const val MIN_BATTERY_PERCENT = 3
    const val STORAGE_RESERVE_BYTES = 50L * 1024 * 1024
}

enum class GpsRate(val hz: Int) {
    STANDARD(1), EXPERIMENTAL(4);

    val intervalMs = 1_000L / hz
}
