package pl.st1rex.blackbox.ui.navigation

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.StateFlow
import pl.st1rex.blackbox.tracking.recording.RecordingState

/** Observes confirmed foreground changes only. Android handles feedback preferences and hardware support. */
@Composable
internal fun SessionHaptics(states: StateFlow<RecordingState>) {
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    LaunchedEffect(owner, view, states) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var previous = states.value
            var recorded = previous == RecordingState.Recording
            states.collect { current ->
                val feedback = when {
                    previous == RecordingState.Starting && current == RecordingState.Recording ->
                        HapticFeedbackConstants.CLOCK_TICK
                    recorded && previous == RecordingState.Stopping && current == RecordingState.Idle ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                        else HapticFeedbackConstants.VIRTUAL_KEY
                    else -> null
                }
                if (current != RecordingState.Stopping) recorded = current == RecordingState.Recording
                previous = current
                if (feedback != null && view.isShown && view.isHapticFeedbackEnabled) {
                    view.performHapticFeedback(feedback)
                }
            }
        }
    }
}
