package pl.st1rex.blackbox.tracking

import android.location.LocationManager

/** Shared choice of location provider for status checks and future recording. */
object RecorderConfig {
    const val PROVIDER = LocationManager.GPS_PROVIDER
}
