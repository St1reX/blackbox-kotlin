package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Draws an auxiliary dial around the accessible numeric speed reading. */
@Composable
fun SpeedDial(speedKmh: Int?) {
    val colors = RikkaTheme.colors
    val scale = RikkaTheme.typography.small.copy(color = colors.onMuted, fontSize = 11.sp)
    val measurer = rememberTextMeasurer()
    val progress by animateFloatAsState(
        targetValue = ((speedKmh ?: 0) / 240f).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "Speed dial",
    )
    Canvas(Modifier.fillMaxWidth().aspectRatio(1.25f)) {
        val radius = size.width * 0.47f
        val origin = Offset(center.x, size.width * 0.50f)
        val start = 140f
        val sweep = 260f
        val track = Stroke(radius * 0.049f)
        val corner = origin - Offset(radius, radius)
        val bounds = Size(radius * 2, radius * 2)
        drawArc(colors.border, start, sweep, false, corner, bounds, style = track)
        drawArc(colors.primary, start, sweep * progress, false, corner, bounds, style = track)
        for (tick in 0..60) {
            val angle = Math.toRadians((start + sweep * tick / 60).toDouble())
            val axis = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            val major = tick % 5 == 0
            drawLine(
                if (major) colors.onBackground else colors.onMuted,
                origin + axis * (radius * 0.93f),
                origin + axis * (radius * if (major) 0.85f else 0.90f),
                if (major) 2.dp.toPx() else 1.dp.toPx(),
            )
            if (tick % 10 == 0 && 11.sp.toPx() < radius * 0.12f) {
                val text = measurer.measure((tick * 4).toString(), scale)
                drawText(text, topLeft = origin + axis * (radius * 0.74f) -
                    Offset(text.size.width / 2f, text.size.height / 2f))
            }
        }
    }
}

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
