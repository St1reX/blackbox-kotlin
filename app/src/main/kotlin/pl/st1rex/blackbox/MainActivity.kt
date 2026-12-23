package pl.st1rex.blackbox

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.st1rex.blackbox.tracking.gps.GnssStatusSource
import pl.st1rex.blackbox.tracking.gps.GpsStatusSource
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.ui.navigation.BlackboxNavigation
import pl.st1rex.blackbox.ui.navigation.GpsViewModel
import pl.st1rex.blackbox.ui.pages.dashboard.DashboardViewModel
import pl.st1rex.blackbox.ui.pages.launch.LaunchIntro
import pl.st1rex.blackbox.ui.theme.BlackboxTheme

class MainActivity : ComponentActivity() {
    private val dashboard: DashboardViewModel by viewModels {
        viewModelFactory {
            initializer { DashboardViewModel((application as BlackboxApplication).recorder) }
        }
    }

    private val gps: GpsViewModel by viewModels {
        viewModelFactory {
            initializer {
                GpsViewModel(
                    GpsStatusSource(applicationContext).isEnabled,
                    (application as BlackboxApplication).gps.readings,
                    GnssStatusSource(applicationContext).reports,
                )
            }
        }
    }

    /** Plays the signature only on a fresh idle launch, never on a restored or active session. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        val recorder = (application as BlackboxApplication).recorder
        val freshLaunch = savedInstanceState == null && recorder.state.value == RecordingState.Idle
        setContent {
            BlackboxTheme {
                var intro by remember { mutableStateOf(freshLaunch) }
                if (intro) {
                    LaunchIntro { intro = false }
                } else {
                    BlackboxNavigation(gps.uiState, gps.reading, gps.satellites, dashboard.state)
                }
            }
        }
    }
}
