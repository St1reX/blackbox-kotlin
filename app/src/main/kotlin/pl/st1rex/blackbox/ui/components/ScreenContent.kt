package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Slides between detail levels without restarting on telemetry updates. */
@Composable
internal fun <T> DetailTransition(page: T, home: T, content: @Composable (T) -> Unit) {
    AnimatedContent(
        page,
        transitionSpec = {
            val direction = if (targetState == home) -1 else 1
            (fadeIn(tween(160)) + slideInHorizontally(tween(210)) { direction * it / 12 }) togetherWith
                (fadeOut(tween(110)) + slideOutHorizontally(tween(160)) { -direction * it / 18 })
        },
        label = "Detail level",
    ) { content(it) }
}

/** Preserves the preview's title rhythm and lets the bottom sheet reach the screen edge. */
@Composable
internal fun ScreenContent(
    title: String,
    back: (() -> Unit)? = null,
    orbit: Boolean = false,
    glow: Boolean = orbit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RikkaTheme.colors
    val backdrop = if (glow) Modifier.drawWithCache {
        val gradient = Brush.radialGradient(
            listOf(Color(0xFF2B2344), colors.background),
            center = Offset(size.width / 2, size.height * 0.2f),
            radius = (size.width * 0.75f).coerceAtLeast(1f),
        )
        onDrawBehind { drawRect(gradient) }
    } else Modifier
    BoxWithConstraints(Modifier.fillMaxSize().then(backdrop), contentAlignment = Alignment.TopCenter) {
        val height = maxHeight
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = height).padding(horizontal = if (orbit) 0.dp else 18.dp),
        ) {
            Column(Modifier.padding(horizontal = if (orbit) 18.dp else 0.dp)) {
                BasicText(
                    stringResource(R.string.app_name),
                    Modifier.padding(start = 3.dp, top = 18.dp),
                    style = RikkaTheme.typography.muted.copy(
                        fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.SemiBold, color = colors.onMuted,
                    ),
                )
                Row(Modifier.fillMaxWidth().heightIn(min = 69.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (back != null) TripIconButton(Symbol.BACK, stringResource(R.string.nav_back), back)
                    BasicText(title, style = RikkaTheme.typography.h2.copy(color = colors.onBackground, letterSpacing = (-0.9).sp))
                }
            }
            content()
        }
    }
}

/** Groups a section heading with its supporting text and optional controls. */
@Composable
fun InfoCard(title: String, description: String, content: @Composable ColumnScope.() -> Unit = {}) {
    InstrumentCard(Modifier.fillMaxWidth()) {
        BasicText(title, style = RikkaTheme.typography.large.copy(color = RikkaTheme.colors.onSurface))
        BasicText(description, style = RikkaTheme.typography.p.copy(color = RikkaTheme.colors.onMuted))
        content()
    }
}
