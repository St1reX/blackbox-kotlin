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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.domain.statistics.TripStatisticsAccumulator
import pl.st1rex.blackbox.tracking.gps.GpsSample

class RecordingService : Service() {
    private val app get() = application as BlackboxApplication
    private val recorder get() = app.recorder
    private val notification by lazy { RecordingNotification(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val samples = Channel<GpsSample>(capacity = 64)
    private var subscription: Closeable? = null
    private var failure: RecordingError? = null
    private var resourceError: RecordingError? = null
    private var ownsSession = false
    private var stoppedAtUtcMs: Long? = null

    /** This service receives explicit commands and has no bound clients. */
    override fun onBind(intent: Intent?): IBinder? = null

    /** Never recreates a recording from an empty or replayed system intent. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when {
            intent?.action == START && recorder.state.value == RecordingState.Starting && !ownsSession -> begin()
            intent?.action == STOP && ownsSession && stoppedAtUtcMs == null -> {
                if (subscription == null) finishService(null) else stopReceiving()
            }
            !recorder.state.value.active -> stopSelf()
        }
        return START_NOT_STICKY
    }

    /** Promotes the service before opening Room or requesting the first fix. */
    private fun begin() {
        ownsSession = true
        failure = RecordingError.INTERRUPTED
        try {
            ServiceCompat.startForeground(
                this,
                RecordingNotification.ACTIVE_ID,
                notification.ongoing(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } catch (_: SecurityException) {
            finishService(RecordingError.NEEDS_SETUP)
            return
        } catch (_: IllegalStateException) {
            finishService(RecordingError.START_FAILED)
            return
        }

        scope.launch {
            recorder.resources.filterNotNull().collect { resources ->
                if (stoppedAtUtcMs != null) return@collect
                val error = resources.criticalError
                when {
                    subscription == null && error != null -> finishService(error)
                    subscription == null -> startGps()
                    error != null -> {
                        resourceError = error
                        stopReceiving()
                    }
                }
            }
        }
    }

    /** Opens the GPS stream only after the initial resource check passes. */
    private fun startGps() {
        subscription = app.gps.subscribe(
            scope,
            onReading = { recorder.latest.value = it },
            onSample = { sample ->
                if (samples.trySend(sample).isFailure) {
                    failure = RecordingError.WRITE_FAILED
                    stopReceiving()
                }
            },
        )
        if (subscription == null) {
            finishService(RecordingError.NEEDS_SETUP)
            return
        }
        scope.launch { recordTrip() }
    }

    /** Serializes raw writes and drains accepted fixes before committing the end time. */
    private suspend fun recordTrip() {
        val id = UUID.randomUUID()
        val started = System.currentTimeMillis()
        var progress = SessionProgress(SystemClock.elapsedRealtime())
        val statistics = TripStatisticsAccumulator()
        try {
            val trips = app.trips
            trips.start(id, started)
            recorder.report(progress)
            recorder.started(::stopReceiving)
            for (sample in samples) {
                val inserted = trips.append(id, listOf(sample))
                if (inserted == 0) continue
                statistics.add(sample)
                progress = progress.copy(
                    savedSamples = progress.savedSamples + inserted,
                    distanceMeters = statistics.distanceMeters,
                )
                recorder.report(progress)
            }
            if (failure == RecordingError.WRITE_FAILED) {
                finishService(RecordingError.WRITE_FAILED)
                return
            }
            trips.finish(id, checkNotNull(stoppedAtUtcMs), interrupted = resourceError != null)
            finishService(resourceError)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the durable prefix and leave an interrupted trip available for recovery.
            finishService(RecordingError.WRITE_FAILED)
        }
    }

    /** Closes the producer first so queued fixes are not cancelled by a normal stop. */
    private fun stopReceiving() {
        if (stoppedAtUtcMs != null) return
        stoppedAtUtcMs = System.currentTimeMillis()
        recorder.stopping()
        subscription?.close()
        subscription = null
        samples.close()
    }

    /** Retains the result until Android releases this instance. */
    private fun finishService(error: RecordingError?) {
        failure = error
        stopReceiving()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        if (error == RecordingError.WRITE_FAILED || error == RecordingError.LOW_STORAGE ||
            error == RecordingError.LOW_BATTERY || error == RecordingError.OVERHEATED
        ) {
            notification.reportFailure(error)
        }
    }

    /** Releases GPS even if the system destroys the service outside the normal stop path. */
    override fun onDestroy() {
        subscription?.close()
        samples.close()
        scope.cancel()
        if (ownsSession) recorder.finished(failure)
        super.onDestroy()
    }

    companion object {
        internal const val START = "pl.st1rex.blackbox.START_RECORDING"
        internal const val STOP = "pl.st1rex.blackbox.STOP_RECORDING"
    }
}
