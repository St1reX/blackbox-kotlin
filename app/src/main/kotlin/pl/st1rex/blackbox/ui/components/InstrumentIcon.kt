package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

enum class Symbol { BRAND, ROUTE, CLOCK, PULSE, SLIDERS }

/** Draws decorative vector marks next to their text equivalents. */
@Composable
fun InstrumentIcon(symbol: Symbol, tint: Color = RikkaTheme.colors.primary) {
    Canvas(Modifier.size(if (symbol == Symbol.BRAND) 24.dp else 18.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            when (symbol) {
                Symbol.BRAND -> repeat(3) { index ->
                    val x = index * 7f
                    drawLine(tint, Offset(x + 2, 20f), Offset(x + 8, 4f), 4f)
                }
                Symbol.SLIDERS -> repeat(3) { index ->
                    val y = 5f + index * 7f
                    val x = if (index == 1) 16f else 8f
                    drawLine(tint, Offset(2f, y), Offset(x - 2, y), 2f)
                    drawCircle(tint, 2.2f, Offset(x, y), style = Stroke(2f))
                    drawLine(tint, Offset(x + 2, y), Offset(22f, y), 2f)
                }
                Symbol.CLOCK -> {
                    drawCircle(tint, 9.5f, Offset(12f, 12f), style = Stroke(2f))
                    drawLine(tint, Offset(12f, 6f), Offset(12f, 12f), 2f)
                    drawLine(tint, Offset(12f, 12f), Offset(16f, 15f), 2f)
                }
                Symbol.ROUTE -> {
                    drawCircle(tint, 2.5f, Offset(5f, 5f), style = Stroke(2f))
                    drawCircle(tint, 2.5f, Offset(19f, 19f), style = Stroke(2f))
                    val route = Path().apply {
                        moveTo(8f, 5f)
                        lineTo(17f, 5f)
                        cubicTo(22f, 5f, 22f, 12f, 17f, 12f)
                        lineTo(7f, 12f)
                        cubicTo(2f, 12f, 2f, 19f, 7f, 19f)
                        lineTo(16f, 19f)
                    }
                    drawPath(route, tint, style = Stroke(2f))
                }
                Symbol.PULSE -> {
                    val pulse = Path().apply {
                        moveTo(1f, 12f)
                        lineTo(7f, 12f)
                        lineTo(10f, 4f)
                        lineTo(14f, 20f)
                        lineTo(17f, 12f)
                        lineTo(23f, 12f)
                    }
                    drawPath(pulse, tint, style = Stroke(2f, cap = StrokeCap.Round))
                }
            }
        }
    }
}
