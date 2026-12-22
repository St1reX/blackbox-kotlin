package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps supporting screens scrollable and aligned with the dashboard panels. */
@Composable
fun ScreenContent(title: String, content: @Composable ColumnScope.() -> Unit) {
    val gap = RikkaTheme.spacing
    Box(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(gap.lg),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap.lg),
        ) {
            BasicText(title, style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onBackground))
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
