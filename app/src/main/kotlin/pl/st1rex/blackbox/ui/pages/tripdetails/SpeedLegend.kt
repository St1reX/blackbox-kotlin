package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows the lower limit of each speed band beside the map's active colour control. */
@Composable
internal fun SpeedLegend() {
    val colors = RikkaTheme.colors
    val caption = RikkaTheme.typography.muted.copy(
        color = colors.onBackground, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.sp,
    )
    FlowRow(
        Modifier.background(colors.background.copy(alpha = 0.88f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((limit, hex) in speedBands) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.width(26.dp).height(4.dp).background(Color(android.graphics.Color.parseColor(hex)), CircleShape))
                BasicText("$limit+", style = caption)
            }
        }
        BasicText(
            stringResource(R.string.speed_unit),
            Modifier.align(Alignment.CenterVertically).padding(start = 3.dp),
            style = caption.copy(color = colors.onMuted),
        )
    }
}
