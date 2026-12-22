package pl.st1rex.blackbox.ui.pages.setup

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager

internal enum class LocationAccess { NONE, APPROXIMATE, PRECISE }

internal data class DeviceAccess(
    val location: LocationAccess,
    val notificationsEnabled: Boolean,
    val needsNotificationPermission: Boolean,
    val backgroundRestricted: Boolean,
    val batteryOptimized: Boolean,
)

/** Reads current system settings without requesting permissions or collecting coordinates. */
internal fun Context.readDeviceAccess(): DeviceAccess {
    val location = when {
        hasPermission(ACCESS_FINE_LOCATION) -> LocationAccess.PRECISE
        hasPermission(ACCESS_COARSE_LOCATION) -> LocationAccess.APPROXIMATE
        else -> LocationAccess.NONE
    }
    val needsNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !hasPermission(POST_NOTIFICATIONS)
    val restricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        getSystemService(ActivityManager::class.java)?.isBackgroundRestricted == true
    val power = getSystemService(PowerManager::class.java)
    return DeviceAccess(
        location = location,
        notificationsEnabled = !needsNotifications &&
            getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true,
        needsNotificationPermission = needsNotifications,
        backgroundRestricted = restricted,
        batteryOptimized = power?.isIgnoringBatteryOptimizations(packageName) == false,
    )
}

/** Checks one runtime grant for this application. */
private fun Context.hasPermission(permission: String): Boolean =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
