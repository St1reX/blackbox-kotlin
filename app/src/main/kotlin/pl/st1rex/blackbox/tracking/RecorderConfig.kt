package pl.st1rex.blackbox.tracking

import android.location.LocationManager

/** Shared GPS timing and resource limits for recording. */
object RecorderConfig {
    const val PROVIDER = LocationManager.GPS_PROVIDER
    const val SAMPLE_INTERVAL_MS = 1_000L
    const val FIX_TIMEOUT_MS = 5_000L
    const val QUEUE_CAPACITY = 64
    const val RESOURCE_INTERVAL_MS = 10_000L
    const val MIN_BATTERY_PERCENT = 3
    const val STORAGE_RESERVE_BYTES = 50L * 1024 * 1024
}
