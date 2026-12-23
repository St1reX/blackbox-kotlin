package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.tracking.recording.RecoveryState
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import pl.st1rex.blackbox.ui.components.StatusLight
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps Stop available during signal loss and prevents repeated commands during transitions. */
@Composable
fun RecordingControls(
    state: RecordingState,
    recovery: RecoveryState,
    status: GpsStatus,
    reading: GpsReading?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
        val colors = RikkaTheme.colors
        when (recovery) {
            RecoveryState.CHECKING -> StatusLight(stringResource(R.string.recovery_checking), colors.onMuted)
            RecoveryState.FAILED -> StatusLight(stringResource(R.string.recovery_failed), colors.destructive)
            RecoveryState.RECOVERED -> {
                if (state is RecordingState.Error) RecordingIndicator(state)
                StatusLight(stringResource(R.string.recovery_done), colors.warning)
            }
            RecoveryState.READY -> RecordingIndicator(state)
        }
        val action = when {
            state == RecordingState.Recording -> R.string.stop_recording
            recovery == RecoveryState.CHECKING -> null
            recovery == RecoveryState.FAILED -> R.string.recovery_retry
            state.active || status == GpsStatus.CHECKING -> null
            status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired -> R.string.device_setup
            else -> R.string.start_recording
        }
        if (action != null) ActionButton(stringResource(action), onAction, Modifier.fillMaxWidth())
    }
}
