package pl.st1rex.blackbox.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pl.st1rex.blackbox.tracking.gps.GnssReport
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsStatus

class GpsViewModel(
    gpsEnabled: Flow<Boolean>,
    readings: Flow<GpsReading>,
    val satellites: Flow<GnssReport>,
) : ViewModel() {
    val reading = readings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
        initialValue = GpsReading.Waiting,
    )

    val uiState: StateFlow<GpsStatus> = gpsEnabled
        .map { enabled -> if (enabled) GpsStatus.ENABLED else GpsStatus.DISABLED }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
            initialValue = GpsStatus.CHECKING,
        )
}
