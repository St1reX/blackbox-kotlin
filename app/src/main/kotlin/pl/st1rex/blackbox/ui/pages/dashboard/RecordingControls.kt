package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.ModalCancel
import pl.st1rex.blackbox.ui.components.ModalTitle
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.SatinModal
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.satinClick
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Separates session state from independent provider and resource warnings. */
@Composable
internal fun SessionStatus(state: RecordingState, recovery: RecoveryState) {
    val colors = RikkaTheme.colors
    var previous by remember { mutableStateOf(state) }
    SideEffect { previous = state }
    when {
        state == RecordingState.Recording -> RecordingLight(accent = previous != RecordingState.Recording)
        state.active -> RecordingIndicator(state)
        recovery == RecoveryState.CHECKING -> StatusLight(stringResource(R.string.recovery_checking), colors.onMuted)
        recovery == RecoveryState.FAILED -> StatusLight(stringResource(R.string.recovery_failed), colors.destructive)
        state is RecordingState.Error -> RecordingIndicator(state)
        recovery == RecoveryState.RECOVERED -> StatusLight(stringResource(R.string.recovery_done), colors.warning)
        else -> StatusLight(stringResource(R.string.dashboard_preview), colors.onMuted, Symbol.RECORD)
    }
}

/** Keeps Stop available during signal loss and prevents repeated commands during transitions. */
@Composable
internal fun RecordingControls(
    state: RecordingState,
    recovery: RecoveryState,
    status: GpsStatus,
    needsSetup: Boolean,
    demo: Boolean,
    confirmStop: Boolean,
    dashboard: StateFlow<DashboardUiState>,
    onAction: () -> Unit,
) {
    val action = when {
        state == RecordingState.Recording -> R.string.dashboard_stop
        state == RecordingState.Starting -> R.string.dashboard_starting
        state == RecordingState.Stopping -> R.string.dashboard_stopping
        demo -> R.string.demo_short
        recovery == RecoveryState.CHECKING -> R.string.recovery_checking
        recovery == RecoveryState.FAILED -> R.string.recovery_retry
        status == GpsStatus.CHECKING -> R.string.gps_checking
        needsSetup -> R.string.device_setup
        else -> R.string.dashboard_start
    }
    val label = when (action) {
        R.string.dashboard_start, R.string.dashboard_stop -> stringResource(action)
        R.string.device_setup -> stringResource(R.string.orbit_setup)
        R.string.recovery_retry -> stringResource(R.string.orbit_retry)
        R.string.demo_short -> stringResource(R.string.orbit_demo)
        else -> "…"
    }
    val enabled = action == R.string.dashboard_start || action == R.string.dashboard_stop ||
        action == R.string.device_setup || action == R.string.recovery_retry
    var confirming by remember(state, confirmStop) { mutableStateOf(false) }
    val description = stringResource(action)
    val colors = RikkaTheme.colors
    val accent by animateFloatAsState(
        if (action == R.string.dashboard_start) 1f else 0f, tween(SatinMotion.RESPONSE), label = "Orbit start",
    )
    // Cancel an in-flight press if the command changes under the finger.
    key(action) {
        Box(
            Modifier.size(56.dp).satinClick(enabled) {
                if (state == RecordingState.Recording && confirmStop) confirming = true else onAction()
            }.drawWithCache {
                val radius = size.minDimension / 2 - 2.dp.toPx()
                val face = Offset(size.width / 2, size.height / 2 - 2.dp.toPx())
                val glow = Brush.radialGradient(
                    listOf(Color(0xFFEFE9FF), Color(0xFFC4AFFF), Color(0xFFA28AFA), Color(0xFF8485EE)),
                    center = Offset(size.width * .35f, 0f), radius = size.width,
                )
                onDrawBehind {
                    drawCircle(if (enabled) Color(0xFF615391) else colors.muted, radius, face + Offset(0f, 3.dp.toPx()))
                    drawCircle(if (enabled) colors.inverseSurface else colors.surface, radius, face)
                    if (enabled) drawCircle(glow, radius, face, alpha = accent)
                }
            }.padding(start = 6.dp, end = 6.dp, bottom = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                label, Modifier.clearAndSetSemantics { contentDescription = description },
                style = RikkaTheme.typography.small.copy(
                    color = if (enabled) colors.onInverseSurface else colors.onMuted, fontWeight = FontWeight.Bold,
                ),
                autoSize = TextAutoSize.StepBased(8.sp, 13.sp), maxLines = 1,
            )
        }
    }
    StopConfirmation(confirming, dashboard, onDismiss = { confirming = false }) {
        if (confirming) {
            confirming = false
            onAction()
        }
    }
}

/** Keeps current totals visible while the user decides and never defers STOP to an animation. */
@Composable
private fun StopConfirmation(
    visible: Boolean,
    dashboard: StateFlow<DashboardUiState>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    SatinModal(Unit.takeIf { visible }, onDismiss) {
        RecordingLight()
        ModalTitle(stringResource(R.string.stop_question))
        Box(
            Modifier.fillMaxWidth().background(RikkaTheme.colors.background.copy(alpha = 0.48f), RoundedCornerShape(17.dp))
                .padding(vertical = 14.dp),
        ) {
            val live by dashboard.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
            TripMetrics(live, demo = false)
        }
        Caption(stringResource(R.string.stop_note), centered = true)
        Column {
            ActionButton(stringResource(R.string.stop_confirm), onConfirm, Modifier.fillMaxWidth())
            ModalCancel(stringResource(R.string.stop_cancel), onDismiss)
        }
    }
}

/** Restores the host view's original flag when leaving the dashboard or pausing the activity. */
@Composable
internal fun KeepDashboardAwake() {
    val view = LocalView.current
    LifecycleResumeEffect(view) {
        val original = view.keepScreenOn
        view.keepScreenOn = true
        onPauseOrDispose { view.keepScreenOn = original }
    }
}
