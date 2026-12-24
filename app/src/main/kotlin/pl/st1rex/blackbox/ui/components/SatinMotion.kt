package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role

/** Compose scales these durations with the system animator duration scale. */
internal object SatinMotion {
    const val PRESS = 85
    const val FADE_OUT = 110
    const val RESPONSE = 160
    const val PAGE = 210
    const val REVEAL = 280

    /** Moves new content a short distance along the navigation axis. */
    fun enter(offset: Int) = fadeIn(tween(RESPONSE)) + slideInHorizontally(tween(PAGE)) { offset }

    /** Clears the outgoing surface before the incoming one settles. */
    fun exit(offset: Int) = fadeOut(tween(FADE_OUT)) + slideOutHorizontally(tween(RESPONSE)) { -offset / 2 }
}

/** Responds to press and cancellation without relaying out the touch target. */
@Composable
internal fun Modifier.satinPress(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.98f else 1f,
        tween(if (pressed) SatinMotion.PRESS else SatinMotion.RESPONSE),
        label = "Satin press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = 1f - (1f - scale) * 5f
    }
}

/** Gives selectable chips and tabs the same press response without changing their role. */
@Composable
internal fun Modifier.satinSelect(
    selected: Boolean,
    role: Role,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return selectable(selected, source, indication = null, enabled = enabled, role = role, onClick = onClick)
        .satinPress(source)
}
