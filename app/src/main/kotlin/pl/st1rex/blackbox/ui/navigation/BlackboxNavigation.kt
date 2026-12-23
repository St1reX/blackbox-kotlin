package pl.st1rex.blackbox.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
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
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.pages.dashboard.DashboardScreen
import pl.st1rex.blackbox.ui.pages.dashboard.DashboardUiState
import pl.st1rex.blackbox.ui.pages.diagnostics.DiagnosticsScreen
import pl.st1rex.blackbox.ui.pages.history.HistoryScreen
import pl.st1rex.blackbox.ui.pages.settings.SettingsScreen
import pl.st1rex.blackbox.ui.pages.setup.SetupScreen
import pl.st1rex.blackbox.ui.pages.tripdetails.DemoTripScreen
import pl.st1rex.blackbox.ui.pages.tripdetails.TripDetailsScreen
import zed.rainxch.rikkaui.foundation.RikkaTheme

private enum class Tab(val title: Int, val icon: Symbol) {
    DASHBOARD(R.string.dashboard, Symbol.DIAL),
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
    val recording by recorder.state.collectAsStateWithLifecycle()
    val recovery by recorder.recovery.collectAsStateWithLifecycle()
    val toggleDemo = { if (!recorder.state.value.active) demo = !demo }
    val openSetup = { controller.navigate(SETUP) { launchSingleTop = true } }
    val showLive = entry != null &&
        (current == Tab.DIAGNOSTICS.name || (current == Tab.DASHBOARD.name && !demo))
    val status = if (current == Tab.DASHBOARD.name || current == Tab.DIAGNOSTICS.name || current == SETUP) {
        gpsStatus.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED).value
    } else {
        GpsStatus.CHECKING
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
        NavHost(controller, startDestination = Tab.DASHBOARD.name, modifier = Modifier.weight(1f)) {
            composable(Tab.DASHBOARD.name) {
                val live = if (demo) null else dashboard.collectAsStateWithLifecycle(
                    minActiveState = Lifecycle.State.RESUMED,
                ).value
                val action: () -> Unit = when {
                    recording == RecordingState.Recording -> recorder.stopForCurrentSession()
                    recovery == RecoveryState.FAILED -> recorder::recover
                    status != GpsStatus.ENABLED || reading == GpsReading.PermissionRequired -> openSetup
                    else -> { -> if (!demo) recorder.start() }
                }
                DashboardScreen(status, reading, demo, toggleDemo, recording, live, recovery, settings, action)
            }
            composable(Tab.HISTORY.name) {
                HistoryScreen(demo, recording, recovery, toggleDemo, app.trips) { id ->
                    val route = if (id == null) DEMO_DETAILS else "history/trip/$id"
                    controller.navigate(route) { launchSingleTop = true }
                }
            }
            composable(DEMO_DETAILS) {
                DemoTripScreen { controller.navigateUp() }
            }
            composable(
                TRIP_DETAILS,
                enterTransition = { fadeIn(tween(190)) + slideInHorizontally(tween(240)) { it / 12 } },
                popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(190)) { it / 12 } },
            ) { destination ->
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
        if (Tab.entries.any { it.name == current }) {
            TabBar(current) { tab ->
                if (tab.name != current) {
                    controller.navigate(tab.name) {
                        popUpTo(Tab.DASHBOARD.name) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    }
}

/** Marks the active tab visually and exposes its selection to accessibility services. */
@Composable
private fun TabBar(current: String, onSelect: (Tab) -> Unit) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    val shape = RikkaTheme.shapes.full
    Row(
        Modifier.fillMaxWidth().padding(horizontal = gap.md, vertical = gap.sm)
            .background(colors.surface, shape).padding(gap.xs).selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (tab in Tab.entries) {
            val selected = current == tab.name
            val title = stringResource(tab.title)
            val tint = if (selected) colors.primary else colors.onMuted
            Row(
                Modifier.weight(if (selected) 2.4f else 1f).heightIn(min = 48.dp)
                    .clip(shape)
                    .selectable(selected, role = Role.Tab) { onSelect(tab) }
                    .semantics { if (!selected) contentDescription = title }
                    .padding(gap.xs),
                horizontalArrangement = Arrangement.spacedBy(gap.xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InstrumentIcon(tab.icon, tint, Modifier.size(23.dp))
                if (selected) {
                    BasicText(
                        title,
                        style = RikkaTheme.typography.small.copy(color = tint),
                        autoSize = TextAutoSize.StepBased(10.sp, 14.sp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
