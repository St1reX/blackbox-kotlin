package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

enum class Symbol(data: String) {
    EXPAND("M4 10V4H10M14 4H20V10M20 14V20H14M10 20H4V14"),
    MOUNTAIN("M2 19L9 5L14 14L17 9L22 19ZM7 10L10 12L12 10"),
    TIME("M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20M12 6V12L16 14"),
    TRASH("M3 6H21M9 6V3H15V6M5 6L6 19Q6 21 8 21H16Q18 21 18 19L19 6M10 10V17M14 10V17"),
    BACK("M20 12H4M11 5L4 12L11 19"),
    DOWN("M6 9L12 15L18 9"),
    RESTORE("M4 4V10H10M4 10Q7 5 13 5A8 8 0 1 1 6 18"),
    ALERT("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7V13M12 16V16.2"),
    DIAL("M5 19a9 9 0 1 1 14 0M6 13a6 6 0 0 1 6-6M13.5 12L18 8M10 14a2 2 0 1 0 4 0a2 2 0 1 0-4 0"),
    HISTORY("M4 8A9 9 0 1 1 3 15M3 3V9H9M12 7V12L16 15"),
    PULSE("M2 12H5Q7 12 8 7T11 9L13 16Q15 23 17 15Q18 12 20 12H22"),
    SLIDERS("M4 4V12M4 18V20M12 4V6M12 12V20M20 4V12M20 18V20M1 15a3 3 0 1 0 6 0a3 3 0 1 0-6 0M9 9a3 3 0 1 0 6 0a3 3 0 1 0-6 0M17 15a3 3 0 1 0 6 0a3 3 0 1 0-6 0"),
    GPS("M4 12a8 8 0 1 0 16 0a8 8 0 1 0-16 0M12 1V6M12 18V23M1 12H6M18 12H23M10 12a2 2 0 1 0 4 0a2 2 0 1 0-4 0"),
    CLOCK("M4 14a8 8 0 1 0 16 0a8 8 0 1 0-16 0M9 2H15M12 2V6M12 14L15 10"),
    RECORD("M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0"),
    ROUTE("M7 6H17A3 3 0 0 1 17 12H7A3 3 0 0 0 7 18H17M3 6a2 2 0 1 0 4 0a2 2 0 1 0-4 0M17 18a2 2 0 1 0 4 0a2 2 0 1 0-4 0");

    internal val path = PathParser().parsePathString(data).toPath()
}

private val outline = Stroke(1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Draws a cached loop icon beside its accessible label. */
@Composable
fun InstrumentIcon(symbol: Symbol, tint: Color = RikkaTheme.colors.primary, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(symbol.path, tint, style = outline)
        }
    }
}
