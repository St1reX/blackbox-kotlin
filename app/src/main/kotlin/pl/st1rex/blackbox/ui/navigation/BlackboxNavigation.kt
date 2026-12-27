package pl.st1rex.blackbox.ui.navigation

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.pm.PackageManager
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GnssReport
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.pages.dashboard.DashboardScreen
import pl.st1rex.blackbox.ui.pages.dashboard.DashboardUiState
import pl.st1rex.blackbox.ui.pages.dashboard.RecordingControls
import pl.st1rex.blackbox.ui.pages.diagnostics.DiagnosticsScreen
import pl.st1rex.blackbox.ui.pages.history.HistoryScreen
import pl.st1rex.blackbox.ui.pages.measurements.MeasurementsScreen
import pl.st1rex.blackbox.ui.pages.settings.SettingsScreen
import pl.st1rex.blackbox.ui.pages.setup.SetupScreen
import pl.st1rex.blackbox.ui.pages.tripdetails.DemoTripScreen
import pl.st1rex.blackbox.ui.pages.tripdetails.TripDetailsScreen
import zed.rainxch.rikkaui.foundation.RikkaTheme

internal enum class Tab(val title: Int, val icon: Symbol) {
    DASHBOARD(R.string.dashboard, Symbol.DIAL),
    MEASUREMENTS(R.string.measurements, Symbol.STOPWATCH),
    HISTORY(R.string.history, Symbol.HISTORY),
    DIAGNOSTICS(R.string.diagnostics, Symbol.PULSE),
    SETTINGS(R.string.settings, Symbol.SLIDERS),
}

private const val DEMO_DETAILS = "history/demo"
private const val TRIP_DETAILS = "history/trip/{tripId}"
private const val SETUP = "setup"

/** Shares preview mode across tabs and keeps trip details on the history back stack. */
@Composable
fun BlackboxNavigation(
    gpsStatus: StateFlow<GpsStatus>,
    readings: StateFlow<GpsReading>,
    satellites: Flow<GnssReport>,
    dashboard: StateFlow<DashboardUiState>,
) {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val current = entry?.destination?.route ?: Tab.DASHBOARD.name
    var demo by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val app = context.applicationContext as BlackboxApplication
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val recorder = app.recorder
    SessionHaptics(recorder.state)
    val recording by recorder.state.collectAsStateWithLifecycle()
    val recovery by recorder.recovery.collectAsStateWithLifecycle()
    val toggleDemo = { if (!recorder.state.value.active) demo = !demo }
    val openSetup = { controller.navigate(SETUP) { launchSingleTop = true } }
    val showLive = entry != null &&
        (current == Tab.DIAGNOSTICS.name || (current == Tab.DASHBOARD.name && !demo))
    val status by gpsStatus.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    var precise by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        precise = context.checkSelfPermission(ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val reading = if (showLive && status == GpsStatus.ENABLED) {
        val source = if (recording.active) recorder.reading else readings
        source.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED).value
    } else {
        null
    }

    LaunchedEffect(controller, settings.setupShown) {
        if (settings.setupShown == false) {
            openSetup()
            app.settings.markSetupShown()
        }
    }

    Column(Modifier.fillMaxSize().background(RikkaTheme.colors.background).safeDrawingPadding()) {
        val offset = with(LocalDensity.current) { 16.dp.roundToPx() }
        NavHost(
            controller, startDestination = Tab.DASHBOARD.name, modifier = Modifier.weight(1f),
            enterTransition = {
                SatinMotion.enter(tabDirection(initialState.destination.route, targetState.destination.route, 1) * offset)
            },
            exitTransition = {
                SatinMotion.exit(tabDirection(initialState.destination.route, targetState.destination.route, 1) * offset)
            },
            popEnterTransition = {
                SatinMotion.enter(tabDirection(initialState.destination.route, targetState.destination.route, -1) * offset)
            },
            popExitTransition = {
                SatinMotion.exit(tabDirection(initialState.destination.route, targetState.destination.route, -1) * offset)
            },
        ) {
            composable(Tab.DASHBOARD.name) {
                val live = if (demo) null else dashboard.collectAsStateWithLifecycle(
                    minActiveState = Lifecycle.State.RESUMED,
                ).value
                DashboardScreen(status, reading, demo, recording, live, recovery, settings)
            }
            composable(Tab.MEASUREMENTS.name) {
                MeasurementsScreen(recorder, app.trips, demo, settings.keepScreenOn) { id ->
                    controller.navigate("history/trip/$id") { launchSingleTop = true }
                }
            }
            composable(Tab.HISTORY.name) {
                HistoryScreen(demo, recording, recovery, app.trips) { id ->
                    val route = if (id == null) DEMO_DETAILS else "history/trip/$id"
                    controller.navigate(route) { launchSingleTop = true }
                }
            }
            composable(DEMO_DETAILS) {
                DemoTripScreen { controller.navigateUp() }
            }
            composable(TRIP_DETAILS) { destination ->
                val id = UUID.fromString(destination.arguments?.getString("tripId"))
                TripDetailsScreen(id, app.trips) { controller.navigateUp() }
            }
            composable(Tab.DIAGNOSTICS.name) {
                val resources by recorder.resources.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
                DiagnosticsScreen(status, reading, satellites, recording, resources, openSetup)
            }
            composable(Tab.SETTINGS.name) {
                SettingsScreen(
                    settings = settings,
                    repository = app.settings,
                    demo = demo,
                    onToggleDemo = if (recording.active) null else toggleDemo,
                    onSetup = openSetup,
                )
            }
            composable(SETUP) {
                val fromDashboard = controller.previousBackStackEntry?.destination?.route == Tab.DASHBOARD.name
                SetupScreen(status, fromDashboard) { controller.navigateUp() }
            }
        }
        val selected = Tab.entries.firstOrNull { it.name == current }
        if (selected != null) {
            val view = LocalView.current
            BottomBar(selected, onSelect = { tab ->
                if (tab != selected && controller.currentDestination?.route == selected.name) {
                    controller.navigate(tab.name) {
                        popUpTo(Tab.DASHBOARD.name) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                    if (controller.currentDestination?.route == tab.name && view.isShown && view.isHapticFeedbackEnabled) {
                        val tick = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK
                        else HapticFeedbackConstants.CLOCK_TICK
                        view.performHapticFeedback(tick)
                    }
                }
            }) { diameter ->
                val needsSetup = !precise || status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired
                val action: () -> Unit = when {
                    recording == RecordingState.Recording -> recorder.stopForCurrentSession()
                    recovery == RecoveryState.FAILED -> recorder::recover
                    needsSetup -> openSetup
                    else -> { -> if (!demo && status == GpsStatus.ENABLED) recorder.start() }
                }
                RecordingControls(
                    recording, recovery, status, needsSetup, demo, settings.confirmStop, dashboard, diameter, action,
                )
            }
        }
    }
}

/** Follows the fixed left-to-right order, with secondary screens at the More end. */
private fun tabDirection(from: String?, to: String?, fallback: Int): Int {
    val start = Tab.entries.indexOfFirst { it.name == from }
    val end = Tab.entries.indexOfFirst { it.name == to }
    return if (start < 0 || end < 0) fallback else end.compareTo(start)
}
