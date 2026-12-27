package pl.st1rex.blackbox.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.ModalCancel
import pl.st1rex.blackbox.ui.components.ModalTitle
import pl.st1rex.blackbox.ui.components.RowDivider
import pl.st1rex.blackbox.ui.components.SatinModal
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.satinSelect
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val moreTabs = listOf(Tab.DIAGNOSTICS, Tab.SETTINGS)
private val barSurface = Brush.verticalGradient(
    0f to Color(0xFF49435D), .016f to Color(0xFF252235), 1f to Color(0xFF191723),
)

/** Reserves the full center target so the raised recorder never overlaps a navigation key. */
@Composable
internal fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit, recorder: @Composable (Dp) -> Unit) {
    var moreOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        BoxWithConstraints(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().heightIn(min = 108.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val diameter = (maxWidth * .19f).coerceIn(56.dp, 68.dp)
            Row(
                Modifier.fillMaxWidth().height(diameter + 6.dp).background(barSurface, RoundedCornerShape(22.dp))
                    .padding(horizontal = 2.dp).selectableGroup(),
            ) {
                Destination(Tab.DASHBOARD, selected, onSelect)
                Destination(Tab.MEASUREMENTS, selected, onSelect)
                Spacer(Modifier.width(diameter + 12.dp))
                Destination(Tab.HISTORY, selected, onSelect)
                BarKey(Symbol.MORE, R.string.navigation_more, selected in moreTabs, Role.Button) { moreOpen = true }
            }
            Box(Modifier.padding(bottom = 10.dp)) { recorder(diameter) }
        }
    }
    val dismiss = { moreOpen = false }
    SatinModal(Unit.takeIf { moreOpen }, dismiss, sheet = true) {
        ModalTitle(stringResource(R.string.navigation_more))
        Column {
            for (tab in moreTabs) {
                if (tab != moreTabs.first()) RowDivider()
                SatinRow(
                    tab.icon, stringResource(tab.title),
                    note = if (selected == tab) stringResource(R.string.navigation_current) else null,
                ) {
                    dismiss()
                    onSelect(tab)
                }
            }
        }
        ModalCancel(stringResource(R.string.history_cancel), dismiss)
    }
}

/** Uses the same tab identity for navigation, selection and the visible caption. */
@Composable
private fun RowScope.Destination(tab: Tab, selected: Tab, onSelect: (Tab) -> Unit) {
    BarKey(tab.icon, tab.title, selected == tab, Role.Tab) { onSelect(tab) }
}

/** Keeps all labels visible and animates the indicator without changing the tap area. */
@Composable
private fun RowScope.BarKey(icon: Symbol, title: Int, active: Boolean, role: Role, onClick: () -> Unit) {
    val colors = RikkaTheme.colors
    val tint by animateColorAsState(
        if (active) Color(0xFFD4BEFF) else Color(0xFFC5C0D8), tween(SatinMotion.RESPONSE), label = "Tab tint",
    )
    val reveal by animateFloatAsState(
        if (active) 1f else 0f, tween(SatinMotion.PAGE), label = "Tab indicator",
    )
    val minimum = with(LocalDensity.current) { 10.dp.toSp().value.coerceAtMost(10f).sp }
    Column(
        Modifier.weight(1f).fillMaxHeight().satinSelect(active, role, onClick = onClick).padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(6.dp))
        InstrumentIcon(icon, tint, Modifier.size(24.dp))
        Spacer(Modifier.height(3.dp))
        BasicText(
            stringResource(title), maxLines = 1,
            style = RikkaTheme.typography.muted.copy(
                color = tint, letterSpacing = 0.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            autoSize = TextAutoSize.StepBased(minimum, 12.sp),
        )
        Spacer(Modifier.height(5.dp))
        Spacer(
            Modifier.size(19.dp, 3.dp).graphicsLayer {
                scaleX = reveal
                alpha = reveal
            }.background(colors.primary, CircleShape),
        )
    }
}
