package pl.st1rex.blackbox.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zed.rainxch.rikkaui.foundation.RikkaTheme
import zed.rainxch.rikkaui.foundation.rikkaShapes
import zed.rainxch.rikkaui.foundation.rikkaSpacing
import zed.rainxch.rikkaui.foundation.rikkaTypography

private val tabular = TextStyle(fontFeatureSettings = "tnum")
private val type = rikkaTypography().copy(
    h1 = tabular.copy(fontWeight = FontWeight.Normal, fontSize = 96.sp),
    h2 = tabular.copy(fontWeight = FontWeight.Medium, fontSize = 26.sp),
    h3 = tabular.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.4.sp),
    large = tabular.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    p = tabular.copy(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    small = tabular.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    muted = tabular.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.6.sp),
)

private val spacing = rikkaSpacing(base = 4.dp)
private val shapes = rikkaShapes(radius = 12.dp)

/** Applies the Satyna Motion design system to the whole navigation host. */
@Composable
fun BlackboxTheme(content: @Composable () -> Unit) {
    RikkaTheme(
        colors = blackboxColors,
        typography = type,
        spacing = spacing,
        shapes = shapes,
        content = content,
    )
}
