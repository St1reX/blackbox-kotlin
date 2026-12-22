package pl.st1rex.blackbox.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zed.rainxch.rikkaui.foundation.RikkaPalettes
import zed.rainxch.rikkaui.foundation.RikkaTheme
import zed.rainxch.rikkaui.foundation.rikkaShapes
import zed.rainxch.rikkaui.foundation.rikkaSpacing
import zed.rainxch.rikkaui.foundation.rikkaTypography

private val orange = Color(0xFFFF762B)
private val night = Color(0xFF090B0E)
private val ink = Color(0xFFF4F6F8)
private val palette = RikkaPalettes.ZincDark.copy(
    background = night,
    onBackground = ink,
    surface = Color(0xFF11151B),
    onSurface = ink,
    primary = orange,
    onPrimary = night,
    primaryPressed = Color(0xFFE86119),
    ring = orange,
    onMuted = Color(0xFFA0AAB8),
    border = Color(0xFF252C36),
    success = Color(0xFF51E6AC),
    warning = Color(0xFFFFBF47),
    destructive = Color(0xFFFF6066),
)

private val type = rikkaTypography().copy(
    h1 = TextStyle(fontWeight = FontWeight.Black, fontSize = 96.sp, fontFeatureSettings = "tnum"),
    h2 = TextStyle(fontWeight = FontWeight.Bold, fontSize = 25.sp, fontFeatureSettings = "tnum"),
    h3 = TextStyle(fontWeight = FontWeight.Black, fontSize = 19.sp, letterSpacing = 1.sp),
    small = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp),
    muted = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.3.sp),
)

/** Supplies the shared night palette and instrument typography to all screens. */
@Composable
fun BlackboxTheme(content: @Composable () -> Unit) {
    RikkaTheme(
        colors = palette,
        typography = type,
        spacing = rikkaSpacing(base = 4.dp),
        shapes = rikkaShapes(radius = 16.dp),
        content = content,
    )
}
