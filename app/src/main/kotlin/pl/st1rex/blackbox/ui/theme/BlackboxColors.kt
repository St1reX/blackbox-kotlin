package pl.st1rex.blackbox.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import zed.rainxch.rikkaui.foundation.RikkaPalettes

private val night = Color(0xFF09090F)
private val graphite = Color(0xFF1B1926)
private val raised = Color(0xFF39324F)
private val ink = Color(0xFFF7F8FA)
private val amethyst = Color(0xFFB49AFF)
private val iris = Color(0xFF9295FF)

internal val blackboxColors = RikkaPalettes.ZincDark.copy(
    background = night,
    onBackground = ink,
    surface = graphite,
    onSurface = ink,
    primary = amethyst,
    onPrimary = night,
    primaryPressed = Color(0xFFA383F2),
    secondary = raised,
    onSecondary = ink,
    muted = Color(0xFF2A2639),
    onMuted = Color(0xFFB9B5CA),
    border = Color(0xFF464056),
    borderSubtle = raised,
    ring = amethyst,
    success = Color(0xFF95D9BF),
    onSuccess = night,
    warning = Color(0xFFFFBC72),
    onWarning = night,
    destructive = Color(0xFFFF858E),
    onDestructive = night,
    inverseSurface = ink,
    onInverseSurface = night,
)

internal val instrumentSpectrum = listOf(iris, amethyst, Color(0xFFE2D6FF))
internal val dialGradient = Brush.horizontalGradient(instrumentSpectrum)
internal val signatureGradient = Brush.linearGradient(instrumentSpectrum, Offset(0f, 100f), Offset(100f, 0f))
internal val chartGradient = Brush.verticalGradient(
    0f to amethyst.copy(alpha = 0.38f),
    0.5f to iris.copy(alpha = 0.17f),
    1f to iris.copy(alpha = 0f),
)
internal val surfaceGradient = Brush.verticalGradient(listOf(Color(0xFF211E30), graphite))
