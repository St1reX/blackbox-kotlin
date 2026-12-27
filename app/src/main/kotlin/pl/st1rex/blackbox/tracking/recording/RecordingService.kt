package pl.st1rex.blackbox.tracking.recording

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import java.io.Closeable
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.domain.statistics.TripStatisticsAccumulator
import pl.st1rex.blackbox.tracking.RecorderConfig
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.tracking.motion.MotionCapture
import pl.st1rex.blackbox.tracking.resources.ResourceWarning

class RecordingService : Service() {
    private val app get() = application as BlackboxApplication
    private val recorder get() = app.recorder
    private val session = Uri.fromParts("blackbox", UUID.randomUUID().toString(), null)
    private val notification by lazy { RecordingNotification(this, session) }
    private var confirmation: Job? = null
    private var warning: ResourceWarning? = null
    private var queued = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val samples = Channel<GpsSample>(capacity = RecorderConfig.QUEUE_CAPACITY)
    private var subscription: Closeable? = null
    private var motion: MotionCapture? = null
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
            ownsSession && stoppedAtUtcMs == null && intent?.data == session -> handleAction(intent.action)
            !recorder.state.value.active -> stopSelf()
        }
        return START_NOT_STICKY
    }

    /** Accepts confirmation only during a pending request for the current foreground session. */
    private fun handleAction(action: String?) {
        when (action) {
            STOP -> {
                if (app.settings.state.value.confirmStop) {
                    if (confirmation != null) return
                    notification.update(true, warning)
                    confirmation = scope.launch {
                        delay(15_000L)
                        confirmation = null
                        notification.update(false, warning)
                    }
                    return
                }
            }
            CONFIRM_STOP -> if (confirmation == null) return
            CANCEL_STOP -> {
                confirmation?.cancel()
                confirmation = null
                notification.update(false, warning)
                return
            }
            else -> return
        }
        if (subscription == null && stoppedAtUtcMs == null) finishService(null) else stopReceiving()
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
                if (warning != resources.warning) {
                    warning = resources.warning
                    notification.update(confirmation != null, warning)
                }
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
            highRate = recorder.run.map { it.armed },
            onReading = {
                recorder.latest.value = it
                if (it !is GpsReading.Fix) recorder.gpsUnavailable()
            },
            onSample = { sample ->
                // Main.immediate can hand the item to the consumer before trySend returns.
                queued++
                if (samples.trySend(sample).isFailure) {
                    queued--
                    failure = RecordingError.WRITE_FAILED
                    stopReceiving()
                }
                recorder.reportQueue(queued)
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
            if (stoppedAtUtcMs == null) motion = MotionCapture(this, scope, recorder, app.settings.state, trips, id)
            recorder.report(progress)
            recorder.started(::stopReceiving)
            for (sample in samples) {
                recorder.reportQueue(--queued)
                val inserted = trips.append(id, listOf(sample))
                if (inserted == 0) continue
                statistics.add(sample)
                progress = progress.copy(
                    savedSamples = progress.savedSamples + inserted,
                    distanceMeters = statistics.distanceMeters,
                    stoppedAtFixNs = statistics.stoppedAtFixNs,
                    lastWriteElapsedMs = SystemClock.elapsedRealtime(),
                )
                recorder.report(progress)
                recorder.timeFix(id, sample, trips)
            }
            motion?.drain()
            if (failure == RecordingError.WRITE_FAILED) {
                finishService(RecordingError.WRITE_FAILED)
                return
            }
            trips.finish(
                id, checkNotNull(stoppedAtUtcMs), interrupted = resourceError != null,
                motionFailed = recorder.motion.value.failed,
            )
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
        confirmation?.cancel()
        confirmation = null
        recorder.stopping()
        motion?.stop()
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
        motion?.stop()
        subscription?.close()
        samples.close()
        scope.cancel()
        if (ownsSession) recorder.finished(failure)
        super.onDestroy()
    }

    companion object {
        internal const val START = "pl.st1rex.blackbox.START_RECORDING"
        internal const val CONFIRM_STOP = "pl.st1rex.blackbox.CONFIRM_STOP"
        internal const val CANCEL_STOP = "pl.st1rex.blackbox.CANCEL_STOP"
        internal const val STOP = "pl.st1rex.blackbox.STOP_RECORDING"
    }
}
