package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Plots equally spaced, normalized samples with an empty grid when no data exists. */
@Composable
fun TrendChart(samples: List<Float>, modifier: Modifier = Modifier) {
    val colors = RikkaTheme.colors
    Canvas(modifier.fillMaxWidth().height(64.dp).clearAndSetSemantics {}) {
        for (line in 0..3) {
            val y = line * size.height / 3
            drawLine(colors.border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        if (samples.size < 2) return@Canvas
        val path = Path()
        samples.forEachIndexed { index, value ->
            val x = size.width * index / samples.lastIndex
            val y = size.height * (1f - value.coerceIn(0f, 1f))
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, colors.primary, style = Stroke(2.dp.toPx()))
        path.lineTo(size.width, size.height)
        path.lineTo(0f, size.height)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(colors.primary.copy(alpha = 0.32f), Color.Transparent)))
    }
}
