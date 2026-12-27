package pl.st1rex.blackbox.tracking.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import java.nio.ByteBuffer
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.local.MotionBlock
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.domain.analysis.ACCELERATION
import pl.st1rex.blackbox.domain.analysis.BLOCK_BYTES
import pl.st1rex.blackbox.domain.analysis.MotionFilter
import pl.st1rex.blackbox.domain.analysis.MotionPoint
import pl.st1rex.blackbox.domain.analysis.ROTATION
import pl.st1rex.blackbox.tracking.recording.Recorder

internal const val MOTION_HZ = 25

internal data class MotionState(
    val enabled: Boolean = false,
    val accelerometer: Boolean = false,
    val gyroscope: Boolean = false,
    val point: MotionPoint? = null,
    val failed: Boolean = false,
    val accelerationHz: Double? = null,
    val rotationHz: Double? = null,
)

/** Owns both sensor listeners and a separate bounded writer for exactly one open trip. */
internal class MotionCapture(
    context: Context,
    private val scope: CoroutineScope,
    private val recorder: Recorder,
    settings: StateFlow<AppSettings>,
    trips: TripRepository,
    private val tripId: UUID,
) : SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val pending = Channel<MotionBlock>(16)
    private val buffer = ByteBuffer.allocate(BLOCK_BYTES)
    private var sequence = 0
    private var enabledSince: Long? = null
    private var filter = MotionFilter()
    private var lastDisplay = 0L
    private var accelerations = 0
    private var rotations = 0
    private var stopped = false
    private var rates: Job? = null
    private val writer = scope.launch {
        try {
            for (block in pending) trips.appendMotion(block)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            fail()
        }
    }
    private val preference = scope.launch {
        combine(settings, recorder.run) { options, state -> options.recordMotion || state.armed }
            .distinctUntilChanged().collect { enabled ->
                if (!stopped && !recorder.motion.value.failed) {
                    if (enabled) start() else pause()
                }
            }
    }

    /** Samples delivery counters only while sensor recording is enabled. */
    private suspend fun reportRates() {
        var previous = SystemClock.elapsedRealtimeNanos()
        while (true) {
            delay(1_000)
            val now = SystemClock.elapsedRealtimeNanos()
            val seconds = (now - previous) / 1e9
            val state = recorder.motion.value
            recorder.motion.value = state.copy(
                point = state.point?.takeIf { now - it.timeNs < 1_000_000_000L },
                accelerationHz = if (accelerations > 0) accelerations / seconds else null,
                rotationHz = if (rotations > 0) rotations / seconds else null,
            )
            accelerations = 0
            rotations = 0
            previous = now
        }
    }

    /** Requests device events on the service main looper, tolerating absent sensors independently. */
    private fun register(type: Int): Boolean {
        val sensors = manager ?: return false
        return try {
            val sensor = sensors.getDefaultSensor(type) ?: return false
            sensors.registerListener(this, sensor, 1_000_000 / MOTION_HZ)
        } catch (_: RuntimeException) {
            false
        }
    }

    /** Starts a fresh gravity estimate whenever a disabled recorder is temporarily armed. */
    private fun start() {
        filter = MotionFilter()
        accelerations = 0
        rotations = 0
        enabledSince = SystemClock.elapsedRealtimeNanos()
        recorder.motion.value = MotionState(true, register(Sensor.TYPE_ACCELEROMETER), register(Sensor.TYPE_GYROSCOPE))
        rates = scope.launch { reportRates() }
    }

    /** Stops receiving before flushing the partial batch without blocking GPS recording. */
    private fun pause() {
        rates?.cancel()
        enabledSince = null
        manager?.unregisterListener(this)
        flush()
        if (!recorder.motion.value.failed) recorder.motion.value = MotionState()
    }

    /** Stops optional sensors on backpressure or a write error, leaving GPS independent. */
    private fun fail() {
        rates?.cancel()
        enabledSince = null
        manager?.unregisterListener(this)
        recorder.motion.value = MotionState(failed = true)
    }

    /** Copies raw nanosecond timestamps and SI axes before Android recycles the event. */
    override fun onSensorChanged(event: SensorEvent) {
        val time = event.timestamp
        if (time < (enabledSince ?: return)) return
        val kind = if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) ACCELERATION else ROTATION
        val (x, y, z) = event.values
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return
        if (kind == ACCELERATION) accelerations++ else rotations++
        buffer.put(kind).putLong(time).putFloat(x).putFloat(y).putFloat(z)
        if (!buffer.hasRemaining()) flush()
        val point = filter.accept(kind, time, x, y, z) ?: return
        if (time - lastDisplay >= 60_000_000L && enabledSince != null) {
            lastDisplay = time
            recorder.motion.value = recorder.motion.value.copy(point = point)
        }
    }

    /** The raw axes are retained independently of vendor-specific accuracy labels. */
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /** Transfers ownership of one immutable copy to the Room writer. */
    private fun flush() {
        if (buffer.position() == 0) return
        val block = MotionBlock(tripId, sequence++, buffer.array().copyOf(buffer.position()))
        buffer.clear()
        if (pending.trySend(block).isFailure) fail()
    }

    /** Prevents late preference emissions from reopening sensors while the trip closes. */
    fun stop() {
        if (stopped) return
        stopped = true
        preference.cancel()
        pause()
        pending.close()
    }

    /** Waits for accepted blocks before closing the trip. */
    suspend fun drain() = writer.join()
}
