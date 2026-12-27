package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.hypot
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.domain.analysis.GRAVITY_MPS2
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Plots the phone's X/Y projection on a 1 g target, with full 3D magnitude beside it. */
@Composable
internal fun GravityMeter() {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val sensors by app.recorder.motion.collectAsStateWithLifecycle()
    val point = sensors.point?.takeUnless { it.unstable }
    val colors = RikkaTheme.colors
    val status = when {
        sensors.failed -> R.string.motion_failed
        !sensors.enabled -> R.string.motion_off
        !sensors.accelerometer -> R.string.motion_missing
        sensors.point == null -> R.string.motion_wait
        point == null -> R.string.motion_unstable
        !sensors.gyroscope -> R.string.motion_no_gyro
        else -> R.string.motion_axes
    }
    Row(
        Modifier.fillMaxWidth().height(100.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(92.dp)) {
            val r = size.minDimension * .45f
            for (step in 1..3) drawCircle(colors.border, r * step / 3, style = Stroke(1.dp.toPx()))
            drawLine(colors.border, Offset(center.x - r, center.y), Offset(center.x + r, center.y))
            drawLine(colors.border, Offset(center.x, center.y - r), Offset(center.x, center.y + r))
            if (point != null) {
                val scale = r / maxOf(GRAVITY_MPS2, hypot(point.x, point.y))
                val tip = center + Offset(point.x, -point.y) * scale
                drawLine(colors.primary, center, tip, 2.dp.toPx())
                drawCircle(colors.primary.copy(alpha = .2f), 10.dp.toPx(), tip)
                drawCircle(colors.primary, 4.dp.toPx(), tip)
            }
        }
        Column {
            BasicText(
                if (point == null) "G-Meter" else stringResource(R.string.motion_live, point.magnitude / GRAVITY_MPS2),
                style = RikkaTheme.typography.large.copy(color = colors.onBackground),
            )
            Caption(stringResource(status))
            if (!sensors.enabled && !sensors.failed) Caption(stringResource(R.string.motion_enable_hint))
        }
    }
}
