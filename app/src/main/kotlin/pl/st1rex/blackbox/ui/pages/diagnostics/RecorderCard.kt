package pl.st1rex.blackbox.ui.pages.diagnostics

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.Formatter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.tracking.recording.RecordingState
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.RecordingIndicator
import zed.rainxch.rikkaui.foundation.RikkaTheme

private data class ResourcesSnapshot(val plugged: Boolean?, val availableBytes: Long)

/** Samples device conditions only while the diagnostics screen is visible. */
private fun Context.observeResources() = flow {
    val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    while (true) {
        val battery = registerReceiver(null, filter)
        val power = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val plugged = power?.takeIf { it >= 0 }?.let { it != 0 }
        emit(ResourcesSnapshot(plugged, filesDir.usableSpace))
        delay(10_000L)
    }
}.flowOn(Dispatchers.IO)

/** Shows the session and device conditions without using them as recording triggers. */
@Composable
fun RecorderCard(state: RecordingState) {
    val context = LocalContext.current
    val source = remember(context) { context.applicationContext.observeResources() }
    val snapshot by source.collectAsStateWithLifecycle(initialValue = null)
    val power = when (snapshot?.plugged) {
        true -> R.string.power_connected
        false -> R.string.power_battery
        null -> R.string.power_unknown
    }
    val space = snapshot?.let { Formatter.formatFileSize(context, it.availableBytes) } ?: "—"
    val colors = RikkaTheme.colors
    InstrumentCard(Modifier.fillMaxWidth()) {
        BasicText(stringResource(R.string.recording), style = RikkaTheme.typography.large.copy(color = colors.onSurface))
        RecordingIndicator(state)
        BasicText(stringResource(power), style = RikkaTheme.typography.p.copy(color = colors.onMuted))
        BasicText(stringResource(R.string.space_available, space), style = RikkaTheme.typography.p.copy(color = colors.onMuted))
    }
}
