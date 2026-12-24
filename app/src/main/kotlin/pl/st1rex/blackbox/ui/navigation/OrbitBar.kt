package pl.st1rex.blackbox.ui.navigation

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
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
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val keySurface = Brush.linearGradient(listOf(Color(0xFF665A8A), Color(0xFF352F4C), Color(0xFF211D32)))
private val keyAccent = Brush.linearGradient(listOf(Color(0xFFAB91E7), Color(0xFF675198), Color(0xFF423162)))
private val keyRim = Brush.verticalGradient(listOf(Color(0xB0F0E9FF), Color(0x22CDBBFF), Color(0x508C77CC)))
private val keyEdge = Brush.horizontalGradient(listOf(Color(0xFF534670), Color(0xFF241E36), Color(0xFF514171)))
private const val ORBIT_RADIUS_FRACTION = .34f

/** Grounds the moving keys on a stationary satin ellipse without observing the drag position. */
@Composable
private fun OrbitBase(modifier: Modifier) {
    val colors = RikkaTheme.colors
    Spacer(modifier.drawWithCache {
        val radius = size.width * ORBIT_RADIUS_FRACTION
        val origin = Offset(size.width / 2 - radius, 9.dp.toPx())
        val bounds = Size(radius * 2, 80.dp.toPx())
        val glow = Brush.radialGradient(
            0f to colors.primary.copy(alpha = .16f),
            .72f to colors.primary.copy(alpha = .09f),
            1f to colors.primary.copy(alpha = 0f),
            radius = size.width / 2,
        )
        val surface = Brush.verticalGradient(
            listOf(colors.surface.copy(alpha = .54f), colors.background.copy(alpha = .48f)),
        )
        val rim = Brush.verticalGradient(
            0f to colors.primary.copy(alpha = .08f),
            .55f to colors.primary.copy(alpha = .19f),
            1f to colors.primary.copy(alpha = .43f),
        )
        val stroke = Stroke(1.dp.toPx())
        val shadow = origin + Offset(0f, 2.dp.toPx())
        val lip = Stroke(4.dp.toPx())
        onDrawBehind {
            scale(1f, size.height / size.width) { drawCircle(glow, radius = size.width / 2) }
            drawArc(Color.Black.copy(alpha = .42f), 0f, 180f, false, shadow, bounds, style = lip)
            drawOval(surface, origin, bounds)
            drawOval(rim, origin, bounds, style = stroke)
        }
    })
}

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
    var held by remember(selected) { mutableStateOf<Tab?>(null) }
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
    Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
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
                        travel -= dx / (size.width * ORBIT_RADIUS_FRACTION)
                        position = selected.ordinal + (start + travel).coerceIn(-1f, 1f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val radius = maxWidth * ORBIT_RADIUS_FRACTION
            val pixels = with(LocalDensity.current) { radius.toPx() }
            val width = minOf(148.dp, maxWidth * .48f)
            OrbitBase(Modifier.matchParentSize())
            for (tab in Tab.entries) {
                OrbitStation(tab, pixels, held == tab, Modifier.size(width, 56.dp)) { position }
            }
            Box(Modifier.matchParentSize().selectableGroup(), contentAlignment = Alignment.Center) {
                for (step in -1..1) {
                    val tab = Tab.entries[(selected.ordinal + step).mod(Tab.entries.size)]
                    val title = stringResource(tab.title)
                    Box(
                        Modifier.offset(x = radius * step, y = if (step == 0) 30.dp else (-8).dp)
                            .size(if (step == 0) width else 64.dp, 48.dp)
                            // Track the original key even after the parent claims the drag.
                            .pointerInput(tab) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    held = tab
                                    try {
                                        do {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                        } while (event.changes.any { it.id == down.id && it.pressed })
                                    } finally {
                                        if (held == tab) held = null
                                    }
                                }
                            }
                            .selectable(
                                selected = step == 0,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                            ) { select(tab) }
                            .semantics { contentDescription = title },
                    )
                }
            }
            Box(Modifier.align(Alignment.TopCenter)) { recorder() }
        }
    }
}

/** Moves the entire key on an ellipse, keeping the label measured once throughout the turn. */
@Composable
private fun OrbitStation(tab: Tab, radius: Float, held: Boolean, modifier: Modifier, position: () -> Float) {
    val lift by animateFloatAsState(
        if (held) 1f else 0f, tween(if (held) SatinMotion.PRESS else SatinMotion.RESPONSE), label = "Key lift",
    )
    // Keep the glyph centered until there is room for the label.
    val opening = {
        val depth = cos((tab.ordinal - position()) * PI / 2).toFloat()
        val t = ((depth - .55f) / .45f).coerceIn(0f, 1f)
        t * t * (3f - 2f * t)
    }
    Box(
        modifier.clearAndSetSemantics { }.graphicsLayer {
            val distance = orbitDistance(tab.ordinal - position())
            val angle = distance * PI / 2
            val side = sin(angle).toFloat()
            val depth = cos(angle).toFloat()
            translationX = side * radius
            translationY = (-8 + 40 * depth - 4 * lift).dp.toPx()
            cameraDistance = 330.dp.toPx()
            rotationY = -32f * side
            rotationZ = 3f * side
            rotationX = 12f - 7f * depth - 6f * lift
            scaleX = .855f + .145f * depth + .045f * lift
            scaleY = scaleX
            alpha = ((1.46f - abs(distance)) / .46f).coerceIn(0f, 1f) * (.85f + .15f * depth)
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.height(56.dp).drawBehind {
                val focus = opening()
                val side = sin((tab.ordinal - position()) * PI / 2).toFloat()
                val width = 56.dp.toPx() + (size.width - 56.dp.toPx()) * focus
                val height = (52 - 16 * focus).dp.toPx()
                val bounds = Size(width, height)
                val origin = Offset((size.width - width) / 2, (size.height - height) / 2)
                val corner = CornerRadius(15.dp.toPx())
                val edge = Offset(3.dp.toPx() * side, 3.dp.toPx())
                drawRoundRect(Color(0x66000000), origin + Offset(0f, (5 + 2 * lift).dp.toPx()), bounds, corner)
                drawRoundRect(keyEdge, origin + edge, bounds, corner)
                drawRoundRect(keySurface, origin, bounds, corner)
                if (focus > 0f) drawRoundRect(keyAccent, origin, bounds, corner, alpha = focus)
                drawRoundRect(keyRim, origin, bounds, corner, style = Stroke(1.dp.toPx()))
            },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.matchParentSize().graphicsLayer {
                translationX = 12.dp.toPx() + (size.width / 2f - 24.dp.toPx()) * (1f - opening())
            }, contentAlignment = Alignment.CenterStart) {
                InstrumentIcon(tab.icon, Color(0xFF43316D), Modifier.offset(y = 2.dp).size(24.dp))
                InstrumentIcon(tab.icon, Color(0xFFF0EAFF), Modifier.size(24.dp))
            }
            BasicText(
                stringResource(tab.title),
                Modifier.padding(start = 42.dp, end = 12.dp).graphicsLayer {
                    val progress = opening()
                    translationX = (size.width + 6.dp.toPx()) * .5f * (1f - progress)
                    alpha = (progress * 5f - 4f).coerceAtLeast(0f)
                },
                style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onBackground),
                autoSize = TextAutoSize.StepBased(10.sp, 14.sp), maxLines = 1,
            )
        }
    }
}
