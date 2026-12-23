package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.theme.surfaceGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Groups related readings on a softly shaded instrument surface. */
@Composable
fun InstrumentCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RikkaTheme.shapes.lg
    Column(
        modifier.background(surfaceGradient, shape)
            .padding(RikkaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
        content = content,
    )
}

/** Pairs each indicator light with a readable status label. */
@Composable
fun StatusLight(label: String, tint: Color, symbol: Symbol? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        if (symbol == null) Box(Modifier.size(8.dp).background(tint, CircleShape))
        else InstrumentIcon(symbol, tint)
        BasicText(label, style = RikkaTheme.typography.small.copy(color = tint))
    }
}

/** Gives an empty measurement series a readable label instead of a zero value. */
@Composable
fun EmptyMeasurements(modifier: Modifier = Modifier) {
    BasicText(
        stringResource(R.string.chart_empty),
        modifier,
        style = RikkaTheme.typography.small.copy(color = RikkaTheme.colors.onMuted),
    )
}

/** Provides a full touch target with visible press feedback. */
@Composable
fun ActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inverse: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = RikkaTheme.colors
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "Button press",
    )
    val background = when {
        !enabled -> colors.muted
        inverse -> colors.inverseSurface
        pressed -> colors.primaryPressed
        else -> colors.primary
    }
    val foreground = when {
        !enabled -> colors.onMuted
        inverse -> colors.onInverseSurface
        else -> colors.onPrimary
    }
    Box(
        modifier.heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RikkaTheme.shapes.full)
            .background(background)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(RikkaTheme.spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = RikkaTheme.typography.p.copy(
            color = foreground,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        ))
    }
}
