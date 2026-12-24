package pl.st1rex.blackbox.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.data.maps.PlaceCell

/** Cancels outstanding lookups when the visible screen or its requested cell changes. */
@Composable
internal fun placeLabel(cell: PlaceCell?): String? {
    if (cell == null) return null
    val app = LocalContext.current.applicationContext as BlackboxApplication
    return key(cell) {
        val names = remember { app.places.name(cell) }
        names.collectAsStateWithLifecycle(initialValue = null, minActiveState = Lifecycle.State.RESUMED).value
    }
}
