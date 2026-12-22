package pl.st1rex.blackbox.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class GpsStatus { CHECKING, ENABLED, DISABLED }

class DashboardViewModel(gpsEnabled: Flow<Boolean>) : ViewModel() {
    val uiState: StateFlow<GpsStatus> = gpsEnabled
        .map { enabled -> if (enabled) GpsStatus.ENABLED else GpsStatus.DISABLED }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            initialValue = GpsStatus.CHECKING,
        )
}
