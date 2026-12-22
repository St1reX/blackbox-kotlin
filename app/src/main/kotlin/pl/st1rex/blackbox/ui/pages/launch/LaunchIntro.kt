package pl.st1rex.blackbox.ui.pages.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Reveals the original wordmark from the center, then folds it back in. */
@Composable
fun LaunchIntro(onFinished: () -> Unit) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(0f, keyframes {
            durationMillis = 2500
            0f at 0 using LinearOutSlowInEasing
            1f at 1087
            1f at 1783 using FastOutLinearInEasing
        })
        onFinished()
    }

    Box(
        Modifier.fillMaxSize().background(RikkaTheme.colors.background),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = stringResource(R.string.app_name),
            modifier = Modifier.drawWithContent {
                val inset = size.width * (1f - reveal.value) / 2f
                clipRect(left = inset, right = size.width - inset) {
                    this@drawWithContent.drawContent()
                }
            },
            style = RikkaTheme.typography.h3.copy(
                color = RikkaTheme.colors.onBackground,
                fontWeight = FontWeight.Bold,
                letterSpacing = (4f * reveal.value).sp,
            ),
            autoSize = TextAutoSize.StepBased(12.sp, 28.sp),
            maxLines = 1,
        )
    }
}
