package pl.st1rex.blackbox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.recording.RecordingError
import pl.st1rex.blackbox.tracking.recording.RecordingState
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Displays a recorder phase or a specific failure independently of the GPS indicator. */
@Composable
fun RecordingIndicator(state: RecordingState) {
    val colors = RikkaTheme.colors
    val (label, tint) = when (state) {
        RecordingState.Idle -> R.string.recording_idle to colors.onMuted
        RecordingState.Starting -> R.string.recording_starting to colors.primary
        RecordingState.Recording -> R.string.recording_background to colors.success
        RecordingState.Stopping -> R.string.recording_stopping to colors.primary
        is RecordingState.Error -> {
            val message = when (state.reason) {
                RecordingError.NEEDS_SETUP -> R.string.recording_needs_setup
                RecordingError.START_FAILED -> R.string.recording_start_failed
                RecordingError.WRITE_FAILED -> R.string.recording_write_failed
                RecordingError.INTERRUPTED -> R.string.recording_interrupted
            }
            message to colors.destructive
        }
    }
    StatusLight(stringResource(label), tint)
}
