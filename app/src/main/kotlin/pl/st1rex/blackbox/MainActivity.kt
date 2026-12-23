package pl.st1rex.blackbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.st1rex.blackbox.tracking.gps.GnssStatusSource
import pl.st1rex.blackbox.tracking.gps.GpsSource
import pl.st1rex.blackbox.tracking.gps.GpsStatusSource
import pl.st1rex.blackbox.ui.navigation.BlackboxNavigation
import pl.st1rex.blackbox.ui.navigation.GpsViewModel
import pl.st1rex.blackbox.ui.pages.launch.LaunchIntro
import pl.st1rex.blackbox.ui.theme.BlackboxTheme

class MainActivity : ComponentActivity() {
    private val gps: GpsViewModel by viewModels {
        viewModelFactory {
            initializer {
                GpsViewModel(
                    GpsStatusSource(applicationContext).isEnabled,
                    GpsSource(applicationContext).readings,
                    GnssStatusSource(applicationContext).reports,
                )
            }
        }
    }

    /** Opens the navigation host after the launch animation. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BlackboxTheme {
                var showIntro by remember { mutableStateOf(savedInstanceState == null) }
                if (showIntro) {
                    LaunchIntro { showIntro = false }
                } else {
                    val state by gps.uiState.collectAsStateWithLifecycle()
                    BlackboxNavigation(state, gps.reading, gps.satellites)
                }
            }
        }
    }
}
