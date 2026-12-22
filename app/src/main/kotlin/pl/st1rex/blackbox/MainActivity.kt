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
import pl.st1rex.blackbox.tracking.GpsStatusSource
import pl.st1rex.blackbox.ui.LaunchIntro
import pl.st1rex.blackbox.ui.dashboard.DashboardScreen
import pl.st1rex.blackbox.ui.dashboard.DashboardViewModel
import pl.st1rex.blackbox.ui.theme.BlackboxTheme

class MainActivity : ComponentActivity() {
    private val dashboard: DashboardViewModel by viewModels {
        viewModelFactory {
            initializer {
                DashboardViewModel(GpsStatusSource(applicationContext).isEnabled)
            }
        }
    }

    /** Binds the dashboard to the activity lifecycle and applies the app theme. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BlackboxTheme {
                var showIntro by remember { mutableStateOf(savedInstanceState == null) }
                if (showIntro) {
                    LaunchIntro { showIntro = false }
                } else {
                    val state by dashboard.uiState.collectAsStateWithLifecycle()
                    DashboardScreen(state)
                }
            }
        }
    }
}
