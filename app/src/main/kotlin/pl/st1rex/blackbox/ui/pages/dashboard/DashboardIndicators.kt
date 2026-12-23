package pl.st1rex.blackbox.ui.pages.dashboard

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Keeps the recording dot solid while only its translucent halo breathes. */
@Composable
internal fun RecordingLight() {
    val colors = RikkaTheme.colors
    val pulse = rememberInfiniteTransition(label = "Recording")
    val halo = pulse.animateFloat(
        initialValue = 0.13f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "Recording halo",
    )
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
