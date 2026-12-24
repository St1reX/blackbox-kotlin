package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Plots equally spaced, normalized samples with the same fill as recorded telemetry. */
@Composable
fun TrendChart(samples: List<Float>, modifier: Modifier = Modifier, grid: Boolean = true) {
    if (samples.isEmpty()) {
        EmptyMeasurements(modifier)
        return
    }
    val colors = RikkaTheme.colors
    Canvas(modifier.fillMaxWidth().height(64.dp).clearAndSetSemantics {}) {
        if (grid) for (line in 0..3) {
            val y = line * size.height / 3
            drawLine(colors.border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val plot = TelemetryPlot(size.height)
        samples.forEachIndexed { index, value ->
            val x = size.width * index / samples.lastIndex.coerceAtLeast(1)
            val y = size.height * (1f - value.coerceIn(0f, 1f))
            plot.add(Offset(x, y))
        }
        plot.draw(this, colors.primary)
    }
}
