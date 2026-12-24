package pl.st1rex.blackbox.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val modalGradient = Brush.linearGradient(listOf(Color(0xFF302942), Color(0xFF1B1926), Color(0xFF1B1926)))

/** Keeps only the outgoing visual during dismissal. Commands always run before the exit animation. */
@Composable
internal fun <T : Any> SatinModal(
    item: T?,
    onDismiss: (() -> Unit)?,
    sheet: Boolean = false,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    var retained by remember { mutableStateOf<T?>(null) }
    val shown = item ?: retained ?: return
    val reveal = remember { Animatable(0f) }
    val visible = item != null
    LaunchedEffect(item) {
        if (visible) {
            retained = item
            reveal.animateTo(1f, tween(if (sheet) 320 else 230))
        } else {
            reveal.animateTo(0f, tween(if (sheet) SatinMotion.PAGE else SatinMotion.RESPONSE))
            retained = null
        }
    }
    val dismiss = onDismiss.takeIf { visible }
    Dialog(
        onDismissRequest = { dismiss?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = dismiss != null, dismissOnClickOutside = false,
            usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
        ),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(window) {
            window?.setDimAmount(0f)
            window?.setWindowAnimations(0)
        }
        Box(
            Modifier.fillMaxSize().onPreviewKeyEvent { !visible }
                .drawBehind { drawRect(Color(0xFF030309), alpha = 0.68f * reveal.value) },
            contentAlignment = if (sheet) Alignment.BottomCenter else Alignment.Center,
        ) {
            if (dismiss != null) {
                Box(Modifier.matchParentSize().pointerInput(dismiss) { detectTapGestures { dismiss() } })
            }
            val shape = if (sheet) RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp) else RoundedCornerShape(26.dp)
            val bounds = if (sheet) Modifier else Modifier.padding(horizontal = 19.dp, vertical = 12.dp)
            val scroll = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
            Column(
                Modifier.safeDrawingPadding().then(bounds).widthIn(max = if (sheet) 520.dp else 400.dp)
                    .fillMaxWidth().graphicsLayer {
                        val remaining = 1f - reveal.value
                        alpha = reveal.value
                        translationY = remaining * if (sheet) size.height else 12.dp.toPx()
                        scaleX = if (sheet) 1f else 1f - 0.034f * remaining
                        scaleY = scaleX
                    }
                    .clip(shape).background(modalGradient)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .then(if (visible) Modifier else Modifier.clearAndSetSemantics { })
                    .then(scroll).padding(22.dp),
                horizontalAlignment = if (sheet) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                content(shown)
            }
            if (!visible) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
        }
    }
}

/** Marks the decision as a heading for screen readers. */
@Composable
internal fun ModalTitle(title: String) {
    BasicText(
        title, Modifier.semantics { heading() },
        style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onSurface, textAlign = TextAlign.Center),
    )
}

/** Gives cancellation a consistent full-width target below the primary actions. */
@Composable
internal fun ModalCancel(label: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).satinClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = RikkaTheme.typography.p.copy(color = RikkaTheme.colors.onSurface))
    }
}
