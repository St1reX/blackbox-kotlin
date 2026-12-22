package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.ui.components.ActionButton
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps Stop available during signal loss and prevents repeated commands during transitions. */
@Composable
fun RecordingControls(
    state: RecordingState,
    status: GpsStatus,
    reading: GpsReading?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = when (state) {
        RecordingState.IDLE, RecordingState.RECORDING -> null
        RecordingState.STARTING -> R.string.recording_starting
        RecordingState.STOPPING -> R.string.recording_stopping
        RecordingState.NEEDS_SETUP -> R.string.recording_needs_setup
        RecordingState.START_FAILED -> R.string.recording_start_failed
        RecordingState.WRITE_FAILED -> R.string.recording_write_failed
        RecordingState.INTERRUPTED -> R.string.recording_interrupted
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm)) {
        if (message != null) {
            val tint = if (state.active) RikkaTheme.colors.onMuted else RikkaTheme.colors.warning
            BasicText(stringResource(message), style = RikkaTheme.typography.small.copy(color = tint))
        }
        val action = when {
            state == RecordingState.RECORDING -> R.string.stop_recording
            state.active || status == GpsStatus.CHECKING -> null
            status == GpsStatus.DISABLED || reading == GpsReading.PermissionRequired -> R.string.device_setup
            else -> R.string.start_recording
        }
        if (action != null) ActionButton(stringResource(action), onAction, Modifier.fillMaxWidth())
    }
}
