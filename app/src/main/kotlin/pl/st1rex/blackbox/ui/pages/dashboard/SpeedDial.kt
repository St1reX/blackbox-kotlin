package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.theme.dialGradient
import pl.st1rex.blackbox.ui.theme.surfaceGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Reserves the same three-digit footprint for every fix and hides the pointer immediately on loss. */
@Composable
internal fun SpeedDial(speed: Int?, stopped: Boolean, modifier: Modifier) {
    val colors = RikkaTheme.colors
    val scale = RikkaTheme.typography.small.copy(fontSize = 12.sp, color = colors.onMuted)
    val measurer = rememberTextMeasurer()
    val progress = if (speed == null) null else animateFloatAsState(
        targetValue = (speed / 240f).coerceIn(0f, 1f),
        animationSpec = tween(150),
        label = "Speed dial",
    )
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val diameter = minOf(maxWidth, maxHeight, 398.dp)
        val compact = diameter < 170.dp
        val font = with(LocalDensity.current) { (diameter * if (compact) 0.39f else 0.31f).toSp() }
        val unit = stringResource(R.string.speed_unit)
        val caption = if (stopped) "$unit · ${stringResource(R.string.dashboard_stopped)}" else unit
        val reading = speed?.let { "$it $unit" } ?: stringResource(R.string.dashboard_no_speed)
        val description = if (stopped) "$reading · ${stringResource(R.string.dashboard_stopped)}" else reading
        Column(
            Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = description }
                .drawWithCache {
                    val radius = diameter.toPx() * 0.46f
                    val origin = Offset(size.width / 2f, size.height / 2f)
                    val corner = origin - Offset(radius, radius)
                    val bounds = Size(radius * 2, radius * 2)
                    val track = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
                    val ticks = List(61) { axis(it / 60f) }
                    val labels = if (radius > 12.sp.toPx() * 10) {
                        (0..240 step 60).map { measurer.measure(it.toString(), scale) }
                    } else emptyList()
                    onDrawBehind {
                        if (compact) return@onDrawBehind
                        drawCircle(surfaceGradient, radius * 1.04f, origin)
                        drawCircle(colors.background, radius * 0.95f, origin)
                        drawArc(colors.border, 135f, 270f, false, corner, bounds, style = track)
                        ticks.forEachIndexed { index, direction ->
                            val outer = origin + direction * (radius * 0.93f)
                            if (index % 5 == 0) {
                                val major = index % 15 == 0
                                val inner = origin + direction * (radius * if (major) 0.85f else 0.89f)
                                drawLine(if (major) colors.onBackground else colors.onMuted, outer, inner, 1.2.dp.toPx())
                            } else {
                                drawCircle(colors.onMuted, 0.85.dp.toPx(), outer)
                            }
                        }
                        labels.forEachIndexed { index, text ->
                            val at = origin + ticks[index * 15] * (radius * 0.76f)
                            drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f))
                        }
                        progress?.value?.let { fraction ->
                            drawArc(dialGradient, 135f, 270f * fraction, false, corner, bounds, style = track)
                            val tip = origin + axis(fraction) * radius
                            drawCircle(colors.background, 8.dp.toPx(), tip)
                            drawCircle(colors.primary, 5.dp.toPx(), tip)
                            drawCircle(colors.onBackground, 2.dp.toPx(), tip)
                        }
                    }
                }.padding(top = diameter * 0.1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BasicText(
                speed?.toString() ?: "—",
                style = RikkaTheme.typography.h1.copy(
                    fontSize = font,
                    color = if (speed == null) colors.onMuted else colors.onBackground,
                ),
                maxLines = 1,
            )
            BasicText(
                caption,
                style = RikkaTheme.typography.p.copy(color = if (stopped) colors.primary else colors.onMuted),
                maxLines = 1,
            )
        }
    }
}

/** Maps a normalized speed to the 270-degree instrument sweep. */
private fun axis(fraction: Float): Offset {
    val angle = Math.toRadians(135.0 + 270.0 * fraction)
    return Offset(cos(angle).toFloat(), sin(angle).toFloat())
}
