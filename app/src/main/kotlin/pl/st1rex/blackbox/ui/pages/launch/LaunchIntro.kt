package pl.st1rex.blackbox.ui.pages.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.theme.signatureGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Reveals the signature once in the header without gating navigation or session controls. */
@Composable
fun LaunchIntro(active: Boolean) {
    var shown by rememberSaveable { mutableStateOf(active) }
    val reveal = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(active) {
        shown = true
        if (active) reveal.snapTo(1f)
        else if (reveal.value < 1f) reveal.animateTo(1f, tween(1640, easing = LinearEasing))
    }

    val stemData = stringResource(R.string.signature_stem)
    val loopData = stringResource(R.string.signature_loops)
    val stem = remember(stemData) { PathParser().parsePathString(stemData).toPath() }
    val loops = remember(loopData) { PathParser().parsePathString(loopData).toPath() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        Canvas(Modifier.size(36.dp)) {
            val t = reveal.value
            clipRect(bottom = size.height * (t / 0.4f).coerceIn(0f, 1f)) {
                scale(size.width / 100f, pivot = Offset.Zero) { drawPath(stem, signatureGradient) }
            }
            val progress = ((t - 0.14f) / 0.6f).coerceIn(0f, 1f)
            clipRect(right = size.width * (progress * 2).coerceAtMost(1f), bottom = size.height * progress) {
                scale(size.width / 100f, pivot = Offset.Zero) { drawPath(loops, signatureGradient) }
            }
        }
        BasicText(
            stringResource(R.string.app_name),
            Modifier.graphicsLayer {
                alpha = ((reveal.value - 0.45f) / 0.55f).coerceIn(0f, 1f)
                translationY = 7.dp.toPx() * (1f - alpha)
            },
            style = RikkaTheme.typography.h3.copy(color = RikkaTheme.colors.onBackground, letterSpacing = 2.sp),
            maxLines = 1,
        )
    }
}
