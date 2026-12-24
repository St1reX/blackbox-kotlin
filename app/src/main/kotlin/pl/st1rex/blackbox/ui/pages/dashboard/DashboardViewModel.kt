package pl.st1rex.blackbox.ui.pages.dashboard

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import pl.st1rex.blackbox.tracking.recording.Recorder

/** Updates the clock and observes shared resources only while the dashboard or stop confirmation is visible. */
class DashboardViewModel(recorder: Recorder) : ViewModel() {
    private val clock = flow {
        while (true) {
            emit(Unit)
            delay(1_000L)
        }
    }

    val state = combine(recorder.progress, recorder.resources, clock) { progress, resources, _ ->
        DashboardUiState(progress, resources, SystemClock.elapsedRealtime())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), DashboardUiState())
}
