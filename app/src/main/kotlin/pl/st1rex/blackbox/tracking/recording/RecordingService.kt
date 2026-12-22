package pl.st1rex.blackbox.tracking.recording

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import java.io.Closeable
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.tracking.gps.GpsSource

class RecordingService : Service() {
    private val app get() = application as BlackboxApplication
    private val recorder get() = app.recorder
    private val notification by lazy { RecordingNotification(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val samples = Channel<GpsSample>(capacity = 64)
    private var subscription: Closeable? = null
    private var outcome = RecordingState.IDLE
    private var stoppedAtUtcMs: Long? = null

    /** This service receives explicit commands and has no bound clients. */
    override fun onBind(intent: Intent?): IBinder? = null

    /** Never recreates a recording from an empty or replayed system intent. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when {
            intent?.action == START && recorder.state.value == RecordingState.STARTING &&
                subscription == null -> begin()
            intent?.action == STOP && subscription != null -> stopReceiving()
            !recorder.state.value.active -> stopSelf()
        }
        return START_NOT_STICKY
    }

    /** Promotes the service before opening Room or requesting the first fix. */
    private fun begin() {
        outcome = RecordingState.INTERRUPTED
        try {
            ServiceCompat.startForeground(
                this,
                RecordingNotification.ACTIVE_ID,
                notification.ongoing(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } catch (_: SecurityException) {
            finishService(RecordingState.NEEDS_SETUP)
            return
        } catch (_: IllegalStateException) {
            finishService(RecordingState.START_FAILED)
            return
        }

        subscription = GpsSource(this).subscribe(
            scope,
            onReading = { recorder.latest.value = it },
            onSample = { sample ->
                if (samples.trySend(sample).isFailure) {
                    outcome = RecordingState.WRITE_FAILED
                    stopReceiving()
                }
            },
        )
        if (subscription == null) {
            finishService(RecordingState.NEEDS_SETUP)
            return
        }
        scope.launch { recordTrip() }
    }

    /** Serializes raw writes and drains accepted fixes before committing the end time. */
    private suspend fun recordTrip() {
        val id = UUID.randomUUID()
        val started = System.currentTimeMillis()
        var progress = SessionProgress(SystemClock.elapsedRealtime())
        try {
            val trips = app.trips
            trips.closeInterruptedTrip()
            trips.start(id, started)
            recorder.report(progress)
            if (subscription != null) recorder.update(RecordingState.RECORDING)
            for (sample in samples) {
                val inserted = trips.append(id, listOf(sample))
                progress = progress.copy(savedSamples = progress.savedSamples + inserted)
                recorder.report(progress)
            }
            if (outcome == RecordingState.WRITE_FAILED) {
                finishService(RecordingState.WRITE_FAILED)
                return
            }
            trips.finish(id, checkNotNull(stoppedAtUtcMs))
            finishService(RecordingState.IDLE)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the durable prefix and leave an interrupted trip available for recovery.
            finishService(RecordingState.WRITE_FAILED)
        }
    }

    /** Closes the producer first so queued fixes are not cancelled by a normal stop. */
    private fun stopReceiving() {
        if (stoppedAtUtcMs != null) return
        stoppedAtUtcMs = System.currentTimeMillis()
        recorder.update(RecordingState.STOPPING)
        subscription?.close()
        subscription = null
        samples.close()
    }

    /** Retains the result until Android releases this instance. */
    private fun finishService(result: RecordingState) {
        outcome = result
        stopReceiving()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        if (result == RecordingState.WRITE_FAILED) notification.reportWriteFailure()
    }

    /** Releases GPS even if the system destroys the service outside the normal stop path. */
    override fun onDestroy() {
        subscription?.close()
        samples.close()
        scope.cancel()
        recorder.update(outcome)
        super.onDestroy()
    }

    companion object {
        internal const val START = "pl.st1rex.blackbox.START_RECORDING"
        internal const val STOP = "pl.st1rex.blackbox.STOP_RECORDING"
    }
}
