package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.SatinMotion
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Accents only a newly confirmed recording, leaving a steady light at rest. */
@Composable
internal fun RecordingLight(accent: Boolean = false) {
    val colors = RikkaTheme.colors
    val halo = remember { Animatable(if (accent) 0.48f else 0.2f) }
    LaunchedEffect(Unit) {
        if (accent) halo.animateTo(0.2f, tween(SatinMotion.REVEAL))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RikkaTheme.spacing.sm),
    ) {
        Canvas(Modifier.size(16.dp)) {
            drawCircle(colors.primary.copy(alpha = halo.value))
            drawCircle(colors.primary, 4.dp.toPx())
        }
        BasicText(
            stringResource(R.string.dashboard_recording),
            style = RikkaTheme.typography.small.copy(color = colors.onBackground),
        )
    }
}
