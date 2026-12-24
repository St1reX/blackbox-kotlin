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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.OrbitRing
import pl.st1rex.blackbox.ui.components.OrbitSheet
import pl.st1rex.blackbox.ui.components.PanelTitle
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.satinSelect
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Refreshes actual grants on resume, without issuing permission prompts automatically. */
@Composable
fun SetupScreen(status: GpsStatus, fromDashboard: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    var access by remember(context) { mutableStateOf(context.readDeviceAccess()) }
    var locationAsked by rememberSaveable { mutableStateOf(false) }
    var notificationsAsked by rememberSaveable { mutableStateOf(false) }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        locationAsked = true
        access = context.readDeviceAccess()
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAsked = true
        access = context.readDeviceAccess()
    }
    LifecycleResumeEffect(context) {
        access = context.readDeviceAccess()
        onPauseOrDispose { }
    }
    val done = listOf(
        access.location == LocationAccess.PRECISE, status == GpsStatus.ENABLED,
        access.notificationsEnabled, !access.backgroundRestricted,
    )
    val ready = done[0] && done[1]
    val count = done.count { it }
    val labels = listOf(R.string.setup_location, R.string.setup_gps, R.string.notifications, R.string.background)
    val icons = listOf(Symbol.PIN, Symbol.GPS, Symbol.BELL, Symbol.BATTERY)
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val current = selected ?: done.indexOf(false)
    val colors = RikkaTheme.colors
    ScreenContent(stringResource(R.string.setup_title), orbit = true) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            OrbitRing(count.toString(), count / 4f, stringResource(R.string.setup_checked), "4")
            Spacer(Modifier.height(14.dp))
            PanelTitle(stringResource(if (ready) R.string.setup_ready else R.string.setup_first))
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 18.dp)
                    .background(colors.surface, RoundedCornerShape(17.dp)).padding(4.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                labels.forEachIndexed { index, id ->
                    val active = current == index
                    val label = stringResource(id)
                    val fill by animateColorAsState(if (active) colors.secondary else Color.Transparent, tween(SatinMotion.RESPONSE), label = "Step")
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(fill)
                            .semantics { contentDescription = label }
                            .satinSelect(active, role = Role.Tab) { selected = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        Crossfade(done[index], animationSpec = tween(SatinMotion.RESPONSE), label = "Permission state") { granted ->
                            InstrumentIcon(if (granted) Symbol.CHECK else icons[index], if (granted) colors.success else colors.onSurface)
                        }
                    }
                }
            }
        }
        OrbitSheet {
            Column(Modifier.fillMaxWidth().animateContentSize(tween(SatinMotion.PAGE))) {
                PanelTitle(stringResource(labels.getOrNull(current) ?: R.string.setup_complete))
                val message = when (current) {
                    0 -> when (access.location) {
                        LocationAccess.NONE -> R.string.location_missing
                        LocationAccess.APPROXIMATE -> R.string.location_approximate
                        LocationAccess.PRECISE -> R.string.location_precise
                    }
                    1 -> when (status) {
                        GpsStatus.CHECKING -> R.string.gps_checking
                        GpsStatus.DISABLED -> R.string.gps_setup_note
                        GpsStatus.ENABLED -> R.string.gps_enabled
                    }
                    2 -> if (access.notificationsEnabled) R.string.notifications_on else R.string.notifications_off
                    3 -> when {
                        access.backgroundRestricted -> R.string.background_restricted
                        access.batteryOptimized -> R.string.background_optimized
                        else -> R.string.background_unrestricted
                    }
                    else -> R.string.setup_manual
                }
                Caption(stringResource(message), Modifier.padding(top = 6.dp, bottom = 12.dp))
                when {
                    current == 0 && !done[0] -> {
                        SatinAction(stringResource(if (locationAsked) R.string.open_app_settings else R.string.request_location)) {
                            selected = null
                            if (locationAsked) context.openSettings()
                            else location.launch(arrayOf(ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION))
                        }
                    }
                    current == 1 && status == GpsStatus.DISABLED -> SatinAction(stringResource(R.string.open_gps)) {
                        selected = null
                        context.openSettings(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                    current == 2 && !done[2] -> {
                        val request = access.needsNotificationPermission && !notificationsAsked
                        SatinAction(stringResource(if (request) R.string.request_notifications else R.string.open_notifications)) {
                            selected = null
                            if (request) notifications.launch(POST_NOTIFICATIONS)
                            else context.openSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        }
                    }
                    current == 3 && (access.backgroundRestricted || access.batteryOptimized) ->
                        SatinAction(stringResource(R.string.setup_battery)) {
                            selected = null
                            context.openSettings()
                        }
                    current >= 0 && done[current] && count < 4 ->
                        SatinAction(stringResource(R.string.setup_continue)) { selected = null }
                }
            }
            val closeLabel = when {
                !ready -> R.string.setup_later
                fromDashboard -> R.string.setup_dashboard
                else -> R.string.close_setup
            }
            SatinAction(stringResource(closeLabel), primary = current < 0, onClick = onClose)
        }
    }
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
