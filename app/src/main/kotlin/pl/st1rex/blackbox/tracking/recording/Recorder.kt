package pl.st1rex.blackbox.tracking.recording

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.st1rex.blackbox.tracking.RecorderConfig
import pl.st1rex.blackbox.tracking.gps.GpsReading

data class SessionProgress(val startedElapsedMs: Long, val savedSamples: Long = 0)

enum class RecordingState(val active: Boolean) {
    IDLE(false), STARTING(true), RECORDING(true), STOPPING(true),
    NEEDS_SETUP(false), START_FAILED(false), WRITE_FAILED(false), INTERRUPTED(false),
}

/** Process-local bridge between the foreground service and recreated activities. */
class Recorder(private val context: Context) {
    private val current = MutableStateFlow(RecordingState.IDLE)
    val state = current.asStateFlow()
    internal val latest = MutableStateFlow<GpsReading>(GpsReading.Waiting)
    val reading = latest.asStateFlow()
    private val session = MutableStateFlow<SessionProgress?>(null)
    val progress = session.asStateFlow()

    /** Publishes only progress acknowledged by the database writer. */
    internal fun report(progress: SessionProgress) {
        session.value = progress
    }

    /** Requests a location service only in response to a visible user action. */
    fun start() {
        if (current.value.active) return
        val manager = context.getSystemService(LocationManager::class.java)
        if (context.checkSelfPermission(ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
            manager?.isProviderEnabled(RecorderConfig.PROVIDER) != true
        ) {
            update(RecordingState.NEEDS_SETUP)
            return
        }
        update(RecordingState.STARTING)
        try {
            val service = context.startForegroundService(
                Intent(context, RecordingService::class.java).setAction(RecordingService.START),
            )
            if (service == null) update(RecordingState.START_FAILED)
        } catch (_: SecurityException) {
            update(RecordingState.NEEDS_SETUP)
        } catch (_: IllegalStateException) {
            update(RecordingState.START_FAILED)
        }
    }

    /** Routes the dashboard stop through the same command as the notification. */
    fun stop() {
        if (current.value != RecordingState.RECORDING) return
        context.startService(Intent(context, RecordingService::class.java).setAction(RecordingService.STOP))
    }

    /** Clears transient fixes when ownership returns to the preview. */
    internal fun update(state: RecordingState) {
        if (!state.active) {
            latest.value = GpsReading.Waiting
            session.value = null
        }
        current.value = state
    }
}
