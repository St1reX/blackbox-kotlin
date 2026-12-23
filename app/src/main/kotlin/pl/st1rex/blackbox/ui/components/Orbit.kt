package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Animates the open arc independently of the actual reported count. */
@Composable
internal fun OrbitRing(value: String, fraction: Float?, caption: String, total: String? = null) {
    val progress = remember { Animatable(0f) }
    val colors = RikkaTheme.colors
    val target = fraction?.coerceIn(0f, 1f)
    LaunchedEffect(target) {
        if (target == null) progress.snapTo(0f) else progress.animateTo(target, tween(350))
    }
    Box(
        Modifier.sizeIn(minWidth = 164.dp, minHeight = 164.dp)
            .semantics { if (target != null) progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(164.dp).padding(9.dp)) {
            val stroke = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
            drawArc(colors.secondary, 121f, 298.8f, false, style = stroke)
            if (progress.value > 0) drawArc(colors.primary, 121f, 298.8f * progress.value, false, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(
                buildAnnotatedString {
                    append(value)
                    if (total != null) withStyle(SpanStyle(
                        color = colors.onMuted, fontSize = 17.sp, letterSpacing = 0.sp,
                    )) { append(" / $total") }
                },
                style = RikkaTheme.typography.h2.copy(
                    fontSize = 43.sp, lineHeight = 48.sp, letterSpacing = (-1.9).sp, color = colors.onBackground,
                ),
            )
            Caption(caption)
        }
    }
}

/** Anchors the rounded panel at the bottom, allowing short screens to scroll. */
@Composable
internal fun ColumnScope.OrbitSheet(content: @Composable ColumnScope.() -> Unit) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(210)) }
    Spacer(Modifier.weight(1f))
    Column(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = reveal.value
            translationY = 14.dp.toPx() * (1f - reveal.value)
        }.background(
            Brush.linearGradient(listOf(Color(0xFF262136), Color(0xFF191724))),
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ).padding(horizontal = 19.dp, vertical = 22.dp),
        content = content,
    )
}

/** Matches the lighter section headings in Orbit panels. */
@Composable
internal fun PanelTitle(title: String) {
    BasicText(title, style = RikkaTheme.typography.large.copy(
        color = RikkaTheme.colors.onSurface, fontSize = 20.sp,
        letterSpacing = (-0.5).sp, fontWeight = FontWeight.Medium,
    ))
}
