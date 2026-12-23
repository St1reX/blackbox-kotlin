package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope

private enum class Drag { SEEK, PAN, MOVE, START, END }

/** Locks horizontal gestures after touch slop and leaves vertical scrolling to the trip list. */
internal fun Modifier.chartGestures(
    timeline: TripTimeline,
    scope: CoroutineScope,
    overview: Boolean = false,
    atlas: Boolean = false,
): Modifier = semantics {
    progressBarRangeInfo = ProgressBarRangeInfo(timeline.cursor.toFloat(), 0f..1f)
    setProgress {
        timeline.interrupt()
        timeline.seek(it.toDouble())
        true
    }
}.pointerInput(timeline, overview, atlas, scope) {
    var lastTap = 0L
    var lastPosition = Offset.Zero
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        timeline.interrupt()
        val width = size.width.coerceAtLeast(1).toDouble()
        val initial = timeline.window
        val cursorPosition = initial.position(timeline.cursor)
        val start = down.position.x / width
        val handle = minOf(20.dp.toPx() / width, initial.width / 3)
        val mode = when {
            atlas && initial.width < 1 && abs(start - cursorPosition) * width > 24.dp.toPx() -> Drag.PAN
            !overview -> Drag.SEEK
            initial.width * width < 48.dp.toPx() &&
                abs(start - initial.start - initial.width / 2) * width < 24.dp.toPx() -> Drag.MOVE
            abs(start - initial.start) < handle -> Drag.START
            abs(start - initial.end) < handle -> Drag.END
            initial.width < 1 && start in initial.start..initial.end -> Drag.MOVE
            else -> Drag.SEEK
        }
        var dragged = false
        var multi = false
        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.any { it.isConsumed }) break
            val count = event.changes.count { it.pressed }
            val change = event.changes.first()
            val x = (change.position.x / width).coerceIn(0.0, 1.0)
            if (count == 0) {
                if (!dragged && !multi && change.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                    change.consume()
                    timeline.seek(if (overview) x else initial.start + x * initial.width, withinWindow = !overview)
                    val doubleTap = change.uptimeMillis - lastTap in
                        viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis &&
                        (lastPosition - change.position).getDistance() <= 32.dp.toPx()
                    if (doubleTap) {
                        timeline.zoom(scope, if (initial.width < 1) initial.width else 3.0)
                        lastTap = 0
                    } else {
                        lastTap = change.uptimeMillis
                        lastPosition = change.position
                    }
                }
                break
            }
            if (count >= 2) {
                multi = true
                lastTap = 0
                val before = event.calculateCentroid(useCurrent = false)
                val after = event.calculateCentroid()
                val scale = event.calculateZoom()
                if (before != Offset.Unspecified && after != Offset.Unspecified && scale > 0) {
                    val current = timeline.window
                    val anchor = current.start + before.x / width * current.width
                    timeline.transform(anchor, after.x / width, current.width / scale)
                }
                event.changes.forEach { it.consume() }
                continue
            }
            if (multi) {
                change.consume()
                continue
            }
            val delta = change.position - down.position
            if (!dragged) {
                if (delta.getDistance() < viewConfiguration.touchSlop) continue
                if (abs(delta.y) > abs(delta.x)) break
                dragged = true
                lastTap = 0
            }
            change.consume()
            when (mode) {
                Drag.SEEK -> timeline.seek(if (overview) x else initial.start + x * initial.width, withinWindow = !overview)
                Drag.MOVE -> timeline.transform(initial.start + x - start, 0.0, initial.width, cursorPosition)
                Drag.PAN -> timeline.transform(initial.start + (start - x) * initial.width, 0.0, initial.width, cursorPosition)
                Drag.START -> timeline.transform(initial.end, 1.0, initial.end - x)
                Drag.END -> timeline.transform(initial.start, 0.0, x - initial.start)
            }
        }
    }
}
