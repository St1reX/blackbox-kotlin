package pl.st1rex.blackbox.tracking

import android.location.LocationManager

/** Shared GPS provider, requested sampling interval and live reading expiry. */
object RecorderConfig {
    const val PROVIDER = LocationManager.GPS_PROVIDER
    const val SAMPLE_INTERVAL_MS = 1_000L
    const val FIX_TIMEOUT_MS = 5 * SAMPLE_INTERVAL_MS
}
