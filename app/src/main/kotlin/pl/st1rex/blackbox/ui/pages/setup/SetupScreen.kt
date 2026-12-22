package pl.st1rex.blackbox.ui.pages.setup

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.GpsIndicator
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent

/** Refreshes grants after system dialogs and every return from Android settings. */
@Composable
fun SetupScreen(status: GpsStatus, onClose: () -> Unit) {
    val context = LocalContext.current
    var access by remember(context) { mutableStateOf(context.readDeviceAccess()) }
    LifecycleResumeEffect(context) {
        access = context.readDeviceAccess()
        onPauseOrDispose { }
    }

    ScreenContent(stringResource(R.string.device_setup)) {
        LocationCard(access.location) { access = context.readDeviceAccess() }
        InfoCard(stringResource(R.string.gps_source), stringResource(R.string.gps_setup_note)) {
            GpsIndicator(status)
            if (status == GpsStatus.DISABLED) {
                SetupAction(R.string.open_gps) {
                    context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
            }
        }
        NotificationCard(access) { access = context.readDeviceAccess() }
        BackgroundCard(access)
        SetupAction(R.string.close_setup, onClose)
    }
}

/** Requests both accuracy levels together and offers settings after a refusal. */
@Composable
private fun LocationCard(location: LocationAccess, onResult: () -> Unit) {
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        requested = true
        onResult()
    }
    val message = when (location) {
        LocationAccess.NONE -> R.string.location_missing
        LocationAccess.APPROXIMATE -> R.string.location_approximate
        LocationAccess.PRECISE -> R.string.location_precise
    }
    InfoCard(stringResource(R.string.location_permission), stringResource(message)) {
        if (location != LocationAccess.PRECISE) {
            if (requested) {
                SetupAction(R.string.open_app_settings) { context.openSettings() }
            } else {
                SetupAction(R.string.request_location) {
                    launcher.launch(arrayOf(ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION))
                }
            }
        }
    }
}

/** Distinguishes the Android 13 runtime prompt from disabled app notifications. */
@Composable
private fun NotificationCard(access: DeviceAccess, onResult: () -> Unit) {
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requested = true
        onResult()
    }
    val message = if (access.notificationsEnabled) R.string.notifications_on else R.string.notifications_off
    InfoCard(stringResource(R.string.notifications), stringResource(message)) {
        if (access.needsNotificationPermission && !requested) {
            SetupAction(R.string.request_notifications) { launcher.launch(POST_NOTIFICATIONS) }
        } else if (!access.notificationsEnabled) {
            SetupAction(R.string.open_notifications) {
                context.openSettings(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
    }
}

/** Separates explicit background restrictions from standard battery optimization. */
@Composable
private fun BackgroundCard(access: DeviceAccess) {
    val context = LocalContext.current
    val message = when {
        access.backgroundRestricted -> R.string.background_restricted
        access.batteryOptimized -> R.string.background_optimized
        else -> R.string.background_unrestricted
    }
    InfoCard(stringResource(R.string.background), stringResource(message)) {
        if (access.backgroundRestricted || access.batteryOptimized) {
            SetupAction(R.string.open_app_settings) { context.openSettings() }
        }
    }
}

/** Keeps the checklist actions aligned across cards. */
@Composable
private fun SetupAction(label: Int, onClick: () -> Unit) {
    ActionButton(stringResource(label), onClick, Modifier.fillMaxWidth())
}

/** Falls back to app details when a manufacturer omits a specific settings screen. */
private fun Context.openSettings(target: Intent? = null) {
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    try {
        startActivity(target ?: details)
    } catch (_: ActivityNotFoundException) {
        if (target != null) openSettings() else showSettingsHelp()
    } catch (_: SecurityException) {
        showSettingsHelp()
    }
}

/** Provides a manual path on devices that block settings shortcuts. */
private fun Context.showSettingsHelp() {
    Toast.makeText(this, R.string.settings_help, Toast.LENGTH_LONG).show()
}
