package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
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
fun RecordingControls(
    state: RecordingState,
    recovery: RecoveryState,
    status: GpsStatus,
    reading: GpsReading?,
    confirmStop: Boolean,
    live: DashboardUiState?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
        val action = when {
            state == RecordingState.Recording -> R.string.dashboard_stop
            state == RecordingState.Starting -> R.string.dashboard_starting
            state == RecordingState.Stopping -> R.string.dashboard_stopping
            recovery == RecoveryState.CHECKING -> null
            recovery == RecoveryState.FAILED -> R.string.recovery_retry
            status == GpsStatus.CHECKING -> null
            status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired -> R.string.device_setup
            else -> R.string.dashboard_start
        }
        var confirming by remember(state, confirmStop) { mutableStateOf(false) }
        if (action != null) {
            ActionButton(
                stringResource(action),
                { if (state == RecordingState.Recording && confirmStop) confirming = true else onAction() },
                Modifier.fillMaxWidth(),
                enabled = !state.active || state == RecordingState.Recording,
                inverse = state == RecordingState.Recording,
            )
        }
        StopConfirmation(confirming, live, onDismiss = { confirming = false }) {
            if (confirming) {
                confirming = false
                onAction()
            }
        }
    }
}

/** Keeps current totals visible while the user decides and never defers STOP to an animation. */
@Composable
private fun StopConfirmation(
    visible: Boolean,
    live: DashboardUiState?,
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
