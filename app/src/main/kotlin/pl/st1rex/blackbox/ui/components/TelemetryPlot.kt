package pl.st1rex.blackbox.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.ui.theme.chartGradient

/** Builds independent line and fill contours for each continuous run of measurements. */
internal class TelemetryPlot(private val baseline: Float) {
    private val line = Path()
    private val area = Path()
    private val isolated = mutableListOf<Offset>()
    private var first: Offset? = null
    private var last: Offset? = null

    /** Starts a new contour after a gap and keeps isolated measurements visible. */
    fun add(point: Offset, startsLine: Boolean = false) {
        if (startsLine) endSegment()
        if (first == null) {
            first = point
            line.moveTo(point.x, point.y)
            area.moveTo(point.x, baseline)
        } else {
            line.lineTo(point.x, point.y)
        }
        area.lineTo(point.x, point.y)
        last = point
    }

    /** Closes only the shaded area, leaving the measured line open. */
    fun endSegment() {
        val point = last ?: return
        if (first == point) isolated.add(point)
        area.lineTo(point.x, baseline)
        area.close()
        first = null
        last = null
    }

    /** Paints the completed plot with an opaque line over the fading gradient. */
    fun draw(scope: DrawScope, color: Color) = with(scope) {
        endSegment()
        drawPath(area, chartGradient)
        drawPath(line, color, style = Stroke(2.dp.toPx()))
        for (point in isolated) drawCircle(color, 2.dp.toPx(), point)
    }
}
