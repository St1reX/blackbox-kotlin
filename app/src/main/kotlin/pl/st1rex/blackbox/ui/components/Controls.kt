package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Groups related readings on a bordered instrument surface. */
@Composable
fun InstrumentCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RikkaTheme.shapes.lg
    Column(
        modifier.background(RikkaTheme.colors.surface, shape)
            .border(1.dp, RikkaTheme.colors.border, shape)
            .padding(RikkaTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
        content = content,
    )
}

/** Pairs each indicator light with a readable status label. */
@Composable
fun StatusLight(label: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        Box(Modifier.size(8.dp).background(tint, CircleShape))
        BasicText(label, style = RikkaTheme.typography.small.copy(color = tint))
    }
}

/** Provides a full touch target with visible press feedback. */
@Composable
fun ActionButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = RikkaTheme.colors
    Box(
        modifier.heightIn(min = 52.dp)
            .clip(RikkaTheme.shapes.md)
            .background(if (pressed) colors.primaryPressed else colors.primary)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(RikkaTheme.spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = RikkaTheme.typography.p.copy(
            color = colors.onPrimary,
            fontWeight = FontWeight.Bold,
        ))
    }
}
