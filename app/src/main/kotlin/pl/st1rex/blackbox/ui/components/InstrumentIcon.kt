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
    MORE("M3 12a1 1 0 1 0 2 0a1 1 0 1 0-2 0M11 12a1 1 0 1 0 2 0a1 1 0 1 0-2 0M19 12a1 1 0 1 0 2 0a1 1 0 1 0-2 0"),
    STOPWATCH("M9 2H15M12 2V5M18 7L20 5M12 5a8 8 0 1 1 0 16a8 8 0 1 1 0-16M12 13L16 9M6 13H7M17 13H18M12 18V19"),
    NEXT("M9 5L16 12L9 19"),
    CHECK("M4 12L9 17L20 6"),
    SHIELD("M12 2L21 6V12Q21 19 12 22Q3 19 3 12V6ZM8 12L11 15L16 9"),
    PIN("M12 22S4 14 4 9a8 8 0 1 1 16 0c0 5-8 13-8 13ZM9 9a3 3 0 1 0 6 0 3 3 0 1 0-6 0"),
    BELL("M4 17H20L18 13V9a6 6 0 0 0-12 0V13ZM10 20Q12 23 14 20M12 1V3"),
    BATTERY("M4 6H18Q20 6 20 8V16Q20 18 18 18H4Q2 18 2 16V8Q2 6 4 6M22 10V14M6 10V14M10 10V14M14 10V14"),
    DATABASE("M3 6a9 3.5 0 1 0 18 0 9 3.5 0 1 0-18 0V18a9 3.5 0 0 0 18 0V6M3 12a9 3.5 0 0 0 18 0"),
    MAP("M3 6L9 3L15 6L21 3V18L15 21L9 18L3 21ZM9 3V18M15 6V21"),
    ZIP("M3 7H21V21H3ZM2 3H22V7H2ZM10 11H14M10 15H14"),
    INFO("M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20M12 11V17M12 7V7.5"),
    TABLE("M3 4H21V20H3ZM3 9H21M3 14H21M9 9V20M15 9V20"),
    PHONE("M7 2H17Q19 2 19 4V20Q19 22 17 22H7Q5 22 5 20V4Q5 2 7 2M10 18H14"),
    EXPORT("M12 3V15M7 10L12 15L17 10M4 15V20H20V15"),
    FOLDER("M2 6Q2 4 4 4H10L12 7H20Q22 7 22 9V18Q22 20 20 20H4Q2 20 2 18Z"),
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
