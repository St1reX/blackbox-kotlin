package pl.st1rex.blackbox.domain.analysis

import java.nio.ByteBuffer
import kotlin.math.sqrt

internal const val ACCELERATION: Byte = 1
internal const val ROTATION: Byte = 2
internal const val MOTION_SAMPLE_BYTES = 21
internal const val BLOCK_BYTES = MOTION_SAMPLE_BYTES * 50
internal const val GRAVITY_MPS2 = 9.80665f

/** Dynamic acceleration in phone coordinates. Rotation is not a vehicle heading. */
internal data class MotionPoint(val timeNs: Long, val x: Float, val y: Float, val z: Float, val unstable: Boolean) {
    val magnitude = sqrt(x * x + y * y + z * z)
}

/** Tracks gravity in device axes with gyro prediction and slow accelerometer correction. */
internal class MotionFilter {
    private var gx = 0f
    private var gy = 0f
    private var gz = 0f
    private var lastAccel = 0L
    private var lastGyro = 0L
    private var settlingUntil = 0L
    private var previous: MotionPoint? = null

    /** Rotates gravity opposite to device motion and suppresses peaks during handling. */
    fun accept(kind: Byte, time: Long, x: Float, y: Float, z: Float): MotionPoint? {
        if (kind == ROTATION) {
            val dt = (time - lastGyro) / 1e9f
            lastGyro = time
            if (x * x + y * y + z * z > 1f) settlingUntil = time + 600_000_000L
            if (dt in 0f..0.2f && lastAccel != 0L) {
                val dx = (gy * z - gz * y) * dt
                val dy = (gz * x - gx * z) * dt
                val dz = (gx * y - gy * x) * dt
                gx += dx
                gy += dy
                gz += dz
            }
            return null
        }
        val dt = (time - lastAccel) / 1e9f
        if (lastAccel == 0L || dt !in 0f..0.4f) {
            gx = x
            gy = y
            gz = z
            previous = null
            settlingUntil = time + 800_000_000L
        }
        lastAccel = time
        val correction = dt.coerceIn(0f, .4f) / if (time - lastGyro < 400_000_000L) 12f else 2f
        gx += (x - gx) * correction
        gy += (y - gy) * correction
        gz += (z - gz) * correction
        val norm = sqrt(gx * gx + gy * gy + gz * gz)
        if (norm < 0.1f) return null
        val scale = GRAVITY_MPS2 / norm
        gx *= scale
        gy *= scale
        gz *= scale
        val old = previous
        val blend = if (old == null) 1f else dt / (dt + .09f)
        val point = MotionPoint(
            time,
            (old?.x ?: 0f) * (1f - blend) + (x - gx) * blend,
            (old?.y ?: 0f) * (1f - blend) + (y - gy) * blend,
            (old?.z ?: 0f) * (1f - blend) + (z - gz) * blend,
            time < settlingUntil,
        )
        previous = point
        return point
    }
}

/** Validates the same bounded binary records for archive import and local replay. */
internal fun readMotion(payload: ByteArray, filter: MotionFilter? = null, consume: (MotionPoint) -> Unit = {}) {
    require(payload.size in MOTION_SAMPLE_BYTES..BLOCK_BYTES && payload.size % MOTION_SAMPLE_BYTES == 0)
    val input = ByteBuffer.wrap(payload)
    while (input.hasRemaining()) {
        val kind = input.get()
        val time = input.long
        val x = input.float
        val y = input.float
        val z = input.float
        require((kind == ACCELERATION || kind == ROTATION) && time >= 0)
        require(x.isFinite() && y.isFinite() && z.isFinite())
        filter?.accept(kind, time, x, y, z)?.let(consume)
    }
}

/** Retains only a peak per 200 ms window for charts, without bridging missing blocks. */
internal class MotionSummary(private val interval: LongRange? = null) {
    private val filter = MotionFilter()
    private val buckets = mutableListOf<MotionPoint>()
    val points: List<MotionPoint> get() = buckets
    var samples = 0L
        private set

    /** Reuses the live filter on original readings to keep derived values reproducible. */
    fun add(payload: ByteArray) {
        samples += payload.size / MOTION_SAMPLE_BYTES
        readMotion(payload, filter) { point ->
            if (!point.unstable && (interval == null || point.timeNs in interval)) {
                val last = buckets.lastOrNull()
                if (last == null || point.timeNs / 200_000_000L != last.timeNs / 200_000_000L) {
                    buckets.add(point)
                } else if (point.magnitude > last.magnitude) {
                    buckets[buckets.lastIndex] = point
                }
            }
        }
    }
}
