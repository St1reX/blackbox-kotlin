package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.satinClick
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val startFace = Brush.linearGradient(listOf(Color(0xFFE1D5FF), Color(0xFFB49AFF), Color(0xFF9295FF)))
private val stopFace = Brush.linearGradient(listOf(Color(0xFFFFCED0), Color(0xFFFF929D)))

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
    diameter: Dp,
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
        R.string.device_setup -> stringResource(R.string.recorder_setup)
        R.string.recovery_retry -> stringResource(R.string.recorder_retry)
        R.string.demo_short -> stringResource(R.string.recorder_demo)
        else -> "…"
    }
    val enabled = action == R.string.dashboard_start || action == R.string.dashboard_stop ||
        action == R.string.device_setup || action == R.string.recovery_retry
    var confirming by remember(state, confirmStop) { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        RecorderStatus(action, state is RecordingState.Error)
        // Cancel an in-flight press if the command changes under the finger.
        key(action) {
            RecorderButton(action, label, enabled, diameter) {
                if (state == RecordingState.Recording && confirmStop) confirming = true else onAction()
            }
        }
    }
    StopConfirmation(confirming, dashboard, onDismiss = { confirming = false }) {
        if (confirming) {
            confirming = false
            onAction()
        }
    }
}

/** Describes the actual recorder state even when the dashboard is off screen. */
@Composable
private fun RecorderStatus(action: Int, failed: Boolean) {
    val colors = RikkaTheme.colors
    val (message, light) = when (action) {
        R.string.dashboard_stop -> R.string.recorder_active to colors.destructive
        R.string.dashboard_start -> if (failed) {
            R.string.recorder_error to colors.destructive
        } else {
            R.string.recorder_ready to colors.success
        }
        R.string.recovery_checking -> R.string.recorder_checking to colors.onMuted
        R.string.recovery_retry, R.string.device_setup -> action to colors.warning
        else -> action to colors.onMuted
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Spacer(Modifier.size(6.dp).background(light, CircleShape))
        BasicText(
            stringResource(message), maxLines = 1, autoSize = TextAutoSize.StepBased(9.sp, 12.sp),
            style = RikkaTheme.typography.muted.copy(color = colors.onMuted, letterSpacing = 0.sp),
        )
    }
}

/** Distinguishes recording from standby by shape, label and color on a raised circular key. */
@Composable
private fun RecorderButton(action: Int, label: String, enabled: Boolean, diameter: Dp, onClick: () -> Unit) {
    val colors = RikkaTheme.colors
    val stop = action == R.string.dashboard_stop
    val description = stringResource(action)
    val ink = if (enabled) colors.onPrimary else colors.onMuted
    val minimum = with(LocalDensity.current) { 9.dp.toSp().value.coerceAtMost(9f).sp }
    val face = if (enabled) {
        Modifier.background(if (stop) stopFace else startFace, CircleShape)
    } else {
        Modifier.background(colors.muted, CircleShape)
    }
    Box(
        Modifier.background(colors.background, CircleShape).padding(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.size(diameter).satinClick(enabled, onClick = onClick).then(face).padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            if (stop || action == R.string.dashboard_start) {
                Spacer(Modifier.size(15.dp).background(ink, if (stop) RoundedCornerShape(3.dp) else CircleShape))
            }
            BasicText(
                label, Modifier.clearAndSetSemantics { contentDescription = description },
                style = RikkaTheme.typography.muted.copy(color = ink, fontWeight = FontWeight.Bold),
                autoSize = TextAutoSize.StepBased(minimum, 12.sp), maxLines = 1,
            )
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
