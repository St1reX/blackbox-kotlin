package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.Symbol
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Separates session state from independent provider and resource warnings. */
@Composable
internal fun SessionStatus(state: RecordingState, recovery: RecoveryState) {
    val colors = RikkaTheme.colors
    when {
        state == RecordingState.Recording ->
            StatusLight(stringResource(R.string.dashboard_recording), colors.primary, Symbol.RECORD)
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
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
        val action = when {
            state == RecordingState.Recording -> R.string.dashboard_stop
            recovery == RecoveryState.CHECKING -> null
            recovery == RecoveryState.FAILED -> R.string.recovery_retry
            state.active || status == GpsStatus.CHECKING -> null
            status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired -> R.string.device_setup
            else -> R.string.dashboard_start
        }
        var confirming by remember(state, confirmStop) { mutableStateOf(false) }
        if (action != null) {
            ActionButton(stringResource(action), {
                if (state == RecordingState.Recording && confirmStop) confirming = true else onAction()
            }, Modifier.fillMaxWidth(), inverse = state == RecordingState.Recording)
        }
        if (confirming) {
            Dialog(onDismissRequest = { confirming = false }) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    InfoCard(stringResource(R.string.stop_question), stringResource(R.string.stop_note)) {
                        ActionButton(stringResource(R.string.stop_cancel), { confirming = false }, Modifier.fillMaxWidth())
                        ActionButton(stringResource(R.string.stop_confirm), {
                            confirming = false
                            onAction()
                        }, Modifier.fillMaxWidth())
                    }
                }
            }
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
