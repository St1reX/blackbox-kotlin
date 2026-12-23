package pl.st1rex.blackbox.tracking.gps

import android.location.Location

/** One unfiltered GPS fix. Missing measurements are distinct from measured zeros. */
data class GpsSample(
    val timestampUtcMs: Long,
    val elapsedRealtimeNs: Long,
    val latitudeDegrees: Double,
    val longitudeDegrees: Double,
    val altitudeMeters: Double?,
    val speedMps: Float?,
    val bearingDegrees: Float?,
    val horizontalAccuracyMeters: Float?,
    val verticalAccuracyMeters: Float?,
    val speedAccuracyMps: Float?,
    val bearingAccuracyDegrees: Float?,
)

/** Keeps the live speedometer and chart consistent without altering the raw measurement. */
internal val GpsSample.displaySpeedMps: Float?
    get() = speedMps?.takeIf { it.isFinite() && it >= 0f }

/** Copies Android's optional fields only when the provider supplied them. */
internal fun Location.toGpsSample() = GpsSample(
    timestampUtcMs = time,
    elapsedRealtimeNs = elapsedRealtimeNanos,
    latitudeDegrees = latitude,
    longitudeDegrees = longitude,
    altitudeMeters = if (hasAltitude()) altitude else null,
    speedMps = if (hasSpeed()) speed else null,
    bearingDegrees = if (hasBearing()) bearing else null,
    horizontalAccuracyMeters = if (hasAccuracy()) accuracy else null,
    verticalAccuracyMeters = if (hasVerticalAccuracy()) verticalAccuracyMeters else null,
    speedAccuracyMps = if (hasSpeedAccuracy()) speedAccuracyMetersPerSecond else null,
    bearingAccuracyDegrees = if (hasBearingAccuracy()) bearingAccuracyDegrees else null,
)
