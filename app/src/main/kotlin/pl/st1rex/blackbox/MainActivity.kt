package pl.st1rex.blackbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.st1rex.blackbox.tracking.gps.GnssStatusSource
import pl.st1rex.blackbox.tracking.gps.GpsStatusSource
import pl.st1rex.blackbox.ui.navigation.BlackboxNavigation
import pl.st1rex.blackbox.ui.navigation.GpsViewModel
import pl.st1rex.blackbox.ui.pages.dashboard.DashboardViewModel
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

    /** Exposes navigation and session controls from the first frame. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BlackboxTheme {
                BlackboxNavigation(gps.uiState, gps.reading, gps.satellites, dashboard.state)
            }
        }
    }
}
