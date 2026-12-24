package pl.st1rex.blackbox.ui.navigation

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.satinSelect
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val tabGradient = Brush.horizontalGradient(listOf(Color(0xFF39324F), Color(0xFF302B49)))

/** Wraps a displacement in tab units while preserving direction for opposite destinations. */
internal fun orbitDistance(distance: Float): Float {
    val count = Tab.entries.size
    val shift = distance % count
    return when {
        shift > count / 2f -> shift - count
        shift < -count / 2f -> shift + count
        else -> shift
    }
}

/** Keeps the recorder stationary and commits one adjacent destination only after a deliberate swipe. */
@Composable
internal fun OrbitBar(selected: Tab, onSelect: (Tab) -> Unit, recorder: @Composable () -> Unit) {
    val select by rememberUpdatedState(onSelect)
    var position by remember { mutableFloatStateOf(selected.ordinal.toFloat()) }
    var release by remember { mutableIntStateOf(0) }
    var dragging by remember(selected) { mutableStateOf(false) }
    LaunchedEffect(selected, release, dragging) {
        if (dragging) return@LaunchedEffect
        val target = selected.ordinal.toFloat()
        val start = target + orbitDistance(position - target)
        if (start != target) {
            animate(start, target, animationSpec = tween(SatinMotion.REVEAL)) { value, _ ->
                if (!dragging) position = value
            }
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BoxWithConstraints(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().height(108.dp)
                .pointerInput(selected) {
                    var travel = 0f
                    var start = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            travel = 0f
                            start = orbitDistance(position - selected.ordinal)
                        },
                        onDragCancel = {
                            dragging = false
                            release++
                        },
                        onDragEnd = {
                            dragging = false
                            release++
                            if (abs(travel) >= .30f) {
                                val step = if (travel > 0) 1 else -1
                                select(Tab.entries[(selected.ordinal + step).mod(Tab.entries.size)])
                            }
                        },
                    ) { change, dx ->
                        change.consume()
                        travel -= dx / (size.width * .34f)
                        position = selected.ordinal + (start + travel).coerceIn(-1f, 1f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val radius = maxWidth * .34f
            val pixels = with(LocalDensity.current) { radius.toPx() }
            val width = minOf(148.dp, maxWidth * .48f)
            for (tab in Tab.entries) {
                OrbitStation(tab, pixels, Modifier.size(width, 40.dp)) { position }
            }
            Box(Modifier.matchParentSize().selectableGroup(), contentAlignment = Alignment.Center) {
                for (step in -1..1) {
                    val tab = Tab.entries[(selected.ordinal + step).mod(Tab.entries.size)]
                    val title = stringResource(tab.title)
                    Box(
                        Modifier.offset(x = radius * step, y = if (step == 0) 30.dp else (-6).dp)
                            .size(if (step == 0) width else 64.dp, 48.dp)
                            .satinSelect(step == 0, Role.Tab) { select(tab) }
                            .semantics { contentDescription = title },
                    )
                }
            }
            Box(Modifier.align(Alignment.TopCenter).padding(top = 4.dp)) { recorder() }
        }
    }
}

/** Projects fixed-size layers onto a shallow ellipse without measuring labels on each frame. */
@Composable
private fun OrbitStation(tab: Tab, radius: Float, modifier: Modifier, position: () -> Float) {
    val colors = RikkaTheme.colors
    val front = { cos((tab.ordinal - position()) * PI / 2).toFloat().coerceIn(0f, 1f) }
    Box(
        modifier.clearAndSetSemantics { }.graphicsLayer {
            val distance = orbitDistance(tab.ordinal - position())
            val angle = distance * PI / 2
            val side = sin(angle).toFloat()
            val depth = cos(angle).toFloat()
            translationX = side * radius
            translationY = (-6 + 36 * depth).dp.toPx()
            rotationY = -18f * side
            scaleX = .84f + .16f * depth
            scaleY = scaleX
            alpha = ((1.5f - abs(distance)) * 2f).coerceIn(0f, 1f) * (.78f + .22f * depth)
        },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.graphicsLayer {
                // Center the glyph as the text recedes, keeping a single image throughout the turn.
                translationX = (size.width / 2f - 24.dp.toPx()) * (1f - front())
            }.drawBehind {
                val depth = front()
                if (depth > 0f) {
                    drawRoundRect(tabGradient, cornerRadius = CornerRadius(size.height / 2f), alpha = depth * depth)
                }
            }.padding(horizontal = 12.dp).height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InstrumentIcon(tab.icon, colors.primary, Modifier.size(24.dp))
            BasicText(
                stringResource(tab.title),
                Modifier.padding(start = 6.dp).graphicsLayer { alpha = (front() * 2f - 1f).coerceAtLeast(0f) },
                style = RikkaTheme.typography.small.copy(color = colors.primary),
                autoSize = TextAutoSize.StepBased(10.sp, 14.sp), maxLines = 1,
            )
        }
    }
}
