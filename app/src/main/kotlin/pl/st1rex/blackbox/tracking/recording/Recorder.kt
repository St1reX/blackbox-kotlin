package pl.st1rex.blackbox.tracking.recording

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.SystemClock
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.domain.analysis.AccelerationTimer
import pl.st1rex.blackbox.domain.analysis.RunFailure
import pl.st1rex.blackbox.domain.analysis.RunMode
import pl.st1rex.blackbox.domain.analysis.RunState
import pl.st1rex.blackbox.tracking.RecorderConfig
import pl.st1rex.blackbox.tracking.gps.GpsReading
import pl.st1rex.blackbox.tracking.gps.GpsSample
import pl.st1rex.blackbox.tracking.motion.MotionState
import pl.st1rex.blackbox.tracking.resources.observeResources

data class SessionProgress(
    val startedElapsedMs: Long,
    val savedSamples: Long = 0,
    val distanceMeters: Double? = null,
    val lastWriteElapsedMs: Long? = null,
    val stoppedAtFixNs: Long? = null,
)

data class RecorderFailure(val error: RecordingError, val timeUtcMs: Long)

/** Process-local bridge between the foreground service and recreated activities. */
class Recorder(
    private val context: Context,
    settings: StateFlow<AppSettings>,
    private val recoverTrips: suspend () -> Boolean,
) {
    private val processScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val recoveryStatus = MutableStateFlow(RecoveryState.READY)
    val recovery = recoveryStatus.asStateFlow()
    private val current = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val state = current.asStateFlow()
    internal val latest = MutableStateFlow<GpsReading>(GpsReading.Waiting)
    val reading = latest.asStateFlow()
    private val session = MutableStateFlow<SessionProgress?>(null)
    val progress = session.asStateFlow()
    internal val motion = MutableStateFlow(MotionState())
    private val timing = MutableStateFlow<RunState>(RunState.Idle)
    internal val run = timing.asStateFlow()
    private val selectedMode = MutableStateFlow(RunMode.ZERO_TO_100)
    internal val runMode = selectedMode.asStateFlow()
    private var timer: AccelerationTimer? = null
    private val queued = MutableStateFlow(0)
    val queueSize = queued.asStateFlow()
    private val failure = MutableStateFlow<RecorderFailure?>(null)
    val lastFailure = failure.asStateFlow()
    val resources = context.observeResources().combine(settings) { resources, options ->
        resources.withWarnings(options)
    }.stateIn(
        scope = processScope,
        started = SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
        initialValue = null,
    )

    private var stopAction: (() -> Unit)? = null
    private var maintaining = false

    /** Keep the selection across navigation and never relabel an attempt in progress. */
    internal fun selectRunMode(mode: RunMode) {
        if (timing.value.locked || selectedMode.value == mode) return
        timing.value = RunState.Idle
        selectedMode.value = mode
    }

    /** Arms one attempt in the existing trip and ignores any fixes already queued at the tap. */
    internal fun armRun() {
        if (current.value != RecordingState.Recording || timing.value.locked) return
        timer = AccelerationTimer(SystemClock.elapsedRealtimeNanos(), selectedMode.value)
        timing.value = RunState.Waiting
    }

    /** Disarms without starting or ending the surrounding recording. */
    internal fun cancelRun() {
        if (timer == null) return
        timer = null
        timing.value = RunState.Idle
    }

    /** Invalidates only the attempt when the provider stops delivering fresh fixes. */
    internal fun gpsUnavailable() {
        if (timer == null) return
        timer = null
        timing.value = RunState.Rejected(RunFailure.GAP)
    }

    /** Advances the one-shot timer and withholds success until the result is durable. */
    internal suspend fun timeFix(id: UUID, sample: GpsSample, trips: TripRepository) {
        val next = timer?.accept(id, sample) ?: return
        if (!next.armed) timer = null
        if (next is RunState.Finished) {
            timing.value = RunState.Saving
            try {
                trips.saveRun(next.result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                timing.value = RunState.Rejected(RunFailure.STORAGE)
                return
            }
        }
        timing.value = next
    }

    /** Reserves the idle recorder on the main thread until local maintenance finishes. */
    internal suspend fun <T> whileIdle(block: suspend () -> T): T {
        check(!maintaining && !current.value.active)
        check(recoveryStatus.value == RecoveryState.READY || recoveryStatus.value == RecoveryState.RECOVERED)
        maintaining = true
        return try {
            block()
        } finally {
            maintaining = false
        }
    }

    /** Serializes startup and retries with manual commands on the main thread. */
    internal fun recover() {
        if (maintaining || current.value.active || recoveryStatus.value == RecoveryState.CHECKING) return
        recoveryStatus.value = RecoveryState.CHECKING
        processScope.launch {
            recoveryStatus.value = try {
                if (recoverTrips()) {
                    if (failure.value == null) {
                        failure.value = RecorderFailure(RecordingError.INTERRUPTED, System.currentTimeMillis())
                    }
                    RecoveryState.RECOVERED
                } else RecoveryState.READY
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                RecoveryState.FAILED
            }
        }
    }

    /** Publishes only progress acknowledged by the database writer. */
    internal fun report(progress: SessionProgress) {
        session.value = progress
    }

    /** Publishes buffered fixes excluding the transaction in progress. */
    internal fun reportQueue(size: Int) {
        queued.value = size
    }

    /** Accepts a manual start only from idle or after a previous failure. */
    fun start() {
        if (maintaining || current.value.active) return
        if (recoveryStatus.value == RecoveryState.CHECKING || recoveryStatus.value == RecoveryState.FAILED) return
        current.value = RecordingState.Starting
        timing.value = RunState.Idle
        motion.value = MotionState()
        recoveryStatus.value = RecoveryState.READY
        try {
            val manager = context.getSystemService(LocationManager::class.java)
            if (context.checkSelfPermission(ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                manager?.isProviderEnabled(RecorderConfig.PROVIDER) != true
            ) {
                finished(RecordingError.NEEDS_SETUP)
                return
            }
            val service = context.startForegroundService(
                Intent(context, RecordingService::class.java).setAction(RecordingService.START),
            )
            if (service == null) finished(RecordingError.START_FAILED)
        } catch (_: SecurityException) {
            finished(RecordingError.NEEDS_SETUP)
        } catch (_: IllegalStateException) {
            finished(RecordingError.START_FAILED)
        }
    }

    /** Enables Stop only after Room opens a session, unless shutdown already began. */
    internal fun started(onStop: () -> Unit) {
        if (current.value != RecordingState.Starting) return
        stopAction = onStop
        current.value = RecordingState.Recording
    }

    /** Binds a pending dashboard confirmation to the service that opened this session. */
    fun stopForCurrentSession(): () -> Unit {
        val action = stopAction
        return { if (action === stopAction) action?.invoke() }
    }

    /** A notification can request shutdown even while Room is opening the trip. */
    internal fun stopping() {
        if (current.value != RecordingState.Starting && current.value != RecordingState.Recording) return
        cancelRun()
        stopAction = null
        current.value = RecordingState.Stopping
    }

    /** Completes a drained session or exposes a failure until the next manual start. */
    internal fun finished(error: RecordingError?) {
        if (!current.value.active) return
        timer = null
        timing.value = RunState.Idle
        motion.value = MotionState()
        stopAction = null
        latest.value = GpsReading.Waiting
        session.value = null
        queued.value = 0
        val result = when {
            error != null -> RecordingState.Error(error)
            current.value == RecordingState.Stopping -> RecordingState.Idle
            else -> RecordingState.Error(RecordingError.INTERRUPTED)
        }
        if (result is RecordingState.Error) failure.value = RecorderFailure(result.reason, System.currentTimeMillis())
        current.value = result
        if (result is RecordingState.Error &&
            (result.reason == RecordingError.WRITE_FAILED || result.reason == RecordingError.INTERRUPTED)
        ) {
            recover()
        }
    }
}
