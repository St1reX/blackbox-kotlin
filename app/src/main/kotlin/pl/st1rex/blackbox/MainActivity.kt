package pl.st1rex.blackbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.st1rex.blackbox.tracking.GpsStatusSource
import pl.st1rex.blackbox.ui.dashboard.DashboardScreen
import pl.st1rex.blackbox.ui.dashboard.DashboardViewModel
import zed.rainxch.rikkaui.foundation.RikkaPalettes
import zed.rainxch.rikkaui.foundation.RikkaTheme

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
            RikkaTheme(colors = RikkaPalettes.ZincDark) {
                val state by dashboard.uiState.collectAsStateWithLifecycle()
                DashboardScreen(state)
            }
        }
    }
}
