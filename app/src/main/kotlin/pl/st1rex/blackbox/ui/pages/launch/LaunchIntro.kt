package pl.st1rex.blackbox.ui.pages.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.theme.signatureGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Writes both pen strokes and enters navigation immediately after the final stroke. */
@Composable
fun LaunchIntro(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1640, easing = LinearEasing))
        onFinished()
    }
    Column(
        Modifier.fillMaxSize().background(RikkaTheme.colors.background).safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Signature(Modifier.size(148.dp)) { progress.value }
        BasicText(
            stringResource(R.string.app_name),
            Modifier.graphicsLayer {
                alpha = ((progress.value - 0.45f) / 0.45f).coerceIn(0f, 1f)
                translationY = 7.dp.toPx() * (1f - alpha)
            },
            style = RikkaTheme.typography.h3.copy(color = RikkaTheme.colors.onBackground, letterSpacing = 4.sp),
        )
    }
}

/** Keeps the finished signature visible without replaying it on dashboard changes. */
@Composable
internal fun BrandHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        Signature(Modifier.size(36.dp))
        BoxWithConstraints {
            if (maxWidth >= 128.dp * LocalDensity.current.fontScale) {
                BasicText(
                    stringResource(R.string.app_name),
                    style = RikkaTheme.typography.h3.copy(color = RikkaTheme.colors.onBackground, letterSpacing = 2.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Uses the same silhouette as the launcher and traces the handwritten centre lines. */
@Composable
private fun Signature(modifier: Modifier, progress: () -> Float = { 1f }) {
    val stem = stringResource(R.string.signature_stem)
    val loops = stringResource(R.string.signature_loops)
    val down = remember(stem) { PenStroke(stem, "M49 18Q35 53 26 94") }
    val curves = remember(loops) {
        PenStroke(loops, "M14 39C43 9 89 3 76 29Q68 43 40 56C99 40 85 79 35 86")
    }
    Canvas(modifier) {
        val t = progress()
        scale(size.width / 100f, pivot = Offset.Zero) {
            down.draw(this, t / 0.29f)
            curves.draw(this, (t - 0.29f) / 0.71f)
        }
    }
}

/** Clips a moving brush to the original variable-width outline. */
private class PenStroke(outline: String, guide: String) {
    private val shape = PathParser().parsePathString(outline).toPath()
    private val measure = PathMeasure().apply {
        setPath(PathParser().parsePathString(guide).toPath(), false)
    }
    private val segment = Path()
    private val brush = Stroke(21f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    /** Reuses the path buffer during the reveal and paints the exact outline at rest. */
    fun draw(scope: DrawScope, fraction: Float) = with(scope) {
        if (fraction >= 1f) {
            drawPath(shape, signatureGradient)
        } else if (fraction > 0f) {
            segment.reset()
            measure.getSegment(0f, measure.length * fraction, segment)
            clipPath(shape) { drawPath(segment, signatureGradient, style = brush) }
        }
    }
}
