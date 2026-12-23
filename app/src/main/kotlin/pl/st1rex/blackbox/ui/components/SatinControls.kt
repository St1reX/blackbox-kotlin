package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zed.rainxch.rikkaui.foundation.RikkaTheme

internal val satinGradient = Brush.linearGradient(listOf(Color(0xFF221F32), Color(0xFF1B1926)))
private val actionGradient = Brush.horizontalGradient(listOf(Color(0xFF989BFF), Color(0xFFB49AFF), Color(0xFFC4B1FF)))

/** Gives related rows one continuous, rounded surface. */
@Composable
internal fun SatinGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(19.dp))
            .background(satinGradient).padding(horizontal = 14.dp, vertical = 4.dp),
        content = content,
    )
}

/** Separates adjacent rows without outlining every item. */
@Composable
internal fun RowDivider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
}

/** Keeps secondary text at the same density as the compact previews. */
@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    BasicText(
        text, modifier,
        style = RikkaTheme.typography.muted.copy(
            color = RikkaTheme.colors.onMuted, letterSpacing = 0.sp, lineHeight = 17.sp,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        ),
    )
}

/** Shares the brief press response across navigation rows and diagnostic tiles. */
@Composable
internal fun Modifier.satinClick(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(120), label = "Row press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(source, indication = null, role = Role.Button, onClick = onClick)
}

/** Renders either a navigable row, a device measurement or a full-width switch. */
@Composable
internal fun SatinRow(
    symbol: Symbol,
    title: String,
    value: String = "",
    note: String? = null,
    checked: Boolean? = null,
    action: (() -> Unit)? = null,
) {
    val colors = RikkaTheme.colors
    val modifier = when {
        action == null -> Modifier
        checked != null -> Modifier.toggleable(checked, role = Role.Switch) { action() }
        else -> Modifier.satinClick(action)
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = 59.dp).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        InstrumentIcon(symbol)
        Column(Modifier.weight(1f)) {
            BasicText(title, style = RikkaTheme.typography.small.copy(color = colors.onSurface))
            if (note != null) Caption(note)
        }
        if (checked != null) {
            val fraction by animateFloatAsState(if (checked) 1f else 0f, tween(170), label = "Switch thumb")
            val track by animateColorAsState(if (checked) colors.primary else Color(0xFF494455), tween(150), label = "Switch track")
            Box(Modifier.size(40.dp, 24.dp).background(track, CircleShape).padding(3.dp)) {
                Box(Modifier.offset(x = 16.dp * fraction).size(18.dp)
                    .background(if (checked) colors.onPrimary else colors.onSurface, CircleShape))
            }
        } else {
            if (value.isNotEmpty()) {
                BasicText(value, Modifier.widthIn(max = 154.dp), style = RikkaTheme.typography.small.copy(
                    fontSize = 13.sp, fontWeight = FontWeight.Normal, color = colors.onMuted, textAlign = TextAlign.End,
                ))
            }
            if (action != null) InstrumentIcon(Symbol.NEXT, colors.onMuted, Modifier.size(15.dp))
        }
    }
}

/** Scales only the visual surface, leaving the full hit target available. */
@Composable
internal fun SatinAction(
    label: String,
    primary: Boolean = true,
    enabled: Boolean = true,
    symbol: Symbol? = null,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(120), label = "Button press")
    val colors = RikkaTheme.colors
    val ink = if (primary) colors.onPrimary else colors.primary
    val fill = if (primary) Modifier.background(actionGradient) else Modifier.background(colors.surface)
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.42f
            }
            .clip(CircleShape).then(fill)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) InstrumentIcon(symbol, ink)
        BasicText(label, style = RikkaTheme.typography.small.copy(
            color = ink, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        ))
    }
}

/** Pairs a mutually exclusive selection with an explanatory line and a check mark. */
@Composable
internal fun SatinChoice(
    symbol: Symbol,
    title: String,
    note: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = RikkaTheme.colors
    val shape = RoundedCornerShape(19.dp)
    val fill by animateColorAsState(if (active) Color(0xFF332B4B) else colors.surface, tween(160), label = "Selection")
    Row(
        Modifier.fillMaxWidth().padding(bottom = 9.dp).heightIn(min = 64.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(shape).background(fill).border(1.dp, if (active) colors.primary.copy(alpha = 0.53f) else Color.Transparent, shape)
            .selectable(active, enabled, Role.RadioButton, onClick = onClick).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InstrumentIcon(symbol)
        Column(Modifier.weight(1f)) {
            BasicText(title, style = RikkaTheme.typography.small.copy(color = colors.onSurface))
            Caption(note)
        }
        if (active) InstrumentIcon(Symbol.CHECK)
    }
}

/** Explains a restriction and its remedy in one visible block. */
@Composable
internal fun Notice(text: String, error: Boolean = false) {
    val tint = if (error) RikkaTheme.colors.destructive else RikkaTheme.colors.warning
    BasicText(
        text,
        Modifier.fillMaxWidth().padding(bottom = 12.dp).background(tint.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        style = RikkaTheme.typography.small.copy(color = tint, fontSize = 13.sp),
    )
}
