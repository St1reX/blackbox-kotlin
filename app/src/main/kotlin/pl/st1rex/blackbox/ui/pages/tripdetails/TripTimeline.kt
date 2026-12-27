package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import kotlin.math.roundToLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pl.st1rex.blackbox.domain.analysis.RoutePoint
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.formatDuration

/** Fractions of the monotonic interval between the first and last accepted fixes. */
internal data class TimeWindow(val start: Double = 0.0, val width: Double = 1.0) {
    val end get() = start + width

    /** Maps a trip fraction to the visible horizontal axis. */
    fun position(time: Double) = (time - start) / width
}

/** Shares the viewport and exact sample selection between both charts and the map. */
@Stable
internal class TripTimeline(private val points: List<RoutePoint>) {
    private val first = points.first().elapsedNs
    private val span = points.last().elapsedNs - first
    val minimum = (5_000_000_000.0 / span.coerceAtLeast(1)).coerceIn(1.0 / 512, 1.0)
    var window by mutableStateOf(TimeWindow())
        private set
    var cursor by mutableDoubleStateOf(0.0)
        private set
    var point by mutableStateOf<RoutePoint?>(points.first())
        private set
    private var animation: Job? = null

    val visibleSeconds: Double get() = span * window.width / 1_000_000_000

    /** Formats a position relative to the first fix, independent of wall-clock changes. */
    fun label(time: Double): String {
        val duration = formatDuration((span * time).roundToLong() / 1_000_000)
        return duration.removePrefix("00:")
    }

    /** Gives direct manipulation priority over a pending animated zoom. */
    fun interrupt() {
        animation?.cancel()
        animation = null
    }

    /** Selects a catalogued stop on the existing axis, retaining the current zoom. */
    fun selectStop(start: RoutePoint) {
        interrupt()
        seek((start.elapsedNs - first).toDouble() / span.coerceAtLeast(1))
    }

    /** Frames the measured interval with context and places the cursor on the last stationary fix. */
    fun selectRun(startBeforeNs: Long, finishNs: Long) {
        if (span <= 0L || startBeforeNs !in first..points.last().elapsedNs) return
        interrupt()
        val start = (startBeforeNs - first).toDouble() / span
        val duration = (finishNs - startBeforeNs).toDouble() / span
        transform(start + duration / 2, .5, duration * 1.4)
        seek(start)
    }

    /** Resolves the nearest real fix only inside a connected segment. */
    fun seek(time: Double, withinWindow: Boolean = false) {
        val target = (time.coerceIn(0.0, 1.0) * span).roundToLong() + first
        val index = points.binarySearchBy(target) { it.elapsedNs }
        point = if (index >= 0) points[index] else {
            val next = points[-index - 1]
            val previous = points[-index - 2]
            when {
                next.segmentSpeedMps == null -> null
                withinWindow && (previous.elapsedNs - first) < (window.start * span).roundToLong() -> next
                withinWindow && (next.elapsedNs - first) > (window.end * span).roundToLong() -> previous
                next.elapsedNs - target < target - previous.elapsedNs -> next
                else -> previous
            }
        }
        cursor = ((point?.elapsedNs ?: target) - first).toDouble() / span.coerceAtLeast(1)
        if (!withinWindow && cursor !in window.start..window.end) {
            window = TimeWindow((cursor - window.width / 2).coerceIn(0.0, 1 - window.width), window.width)
        }
    }

    /** Keeps an anchor under the fingers and the selection within the visible range. */
    fun transform(anchor: Double, position: Double, width: Double, cursorPosition: Double? = null) {
        val size = width.coerceIn(minimum, 1.0)
        val start = (anchor - position * size).coerceIn(0.0, 1 - size)
        window = TimeWindow(start, size)
        val target = cursorPosition?.let { start + it * size } ?: cursor
        seek(target.coerceIn(start, start + size), withinWindow = true)
    }

    /** Animates only the axis, never a measurement or a missing GPS interval. */
    fun zoom(scope: CoroutineScope, factor: Double) {
        interrupt()
        val initial = window
        val anchor = cursor
        val position = initial.position(anchor)
        val target = (initial.width / factor).coerceIn(minimum, 1.0)
        animation = scope.launch {
            animate(0f, 1f, animationSpec = tween(SatinMotion.PAGE)) { progress, _ ->
                transform(anchor, position, initial.width + (target - initial.width) * progress)
            }
        }
    }

    companion object {
        /** Saves only scalar UI state, leaving telemetry in the details model. */
        fun saver(points: List<RoutePoint>) = listSaver<TripTimeline, Double>(
            save = { listOf(it.window.start, it.window.width, it.cursor) },
            restore = { values ->
                TripTimeline(points).apply {
                    window = TimeWindow(values[0], values[1])
                    seek(values[2], withinWindow = true)
                }
            },
        )
    }
}
