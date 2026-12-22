package pl.st1rex.blackbox.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Displays the system GPS setting independently of satellite reception. */
@Composable
fun DashboardScreen(status: GpsStatus) {
    val label = when (status) {
        GpsStatus.CHECKING -> R.string.gps_checking
        GpsStatus.ENABLED -> R.string.gps_enabled
        GpsStatus.DISABLED -> R.string.gps_disabled
    }

    Column(
        modifier = Modifier.fillMaxSize().background(RikkaTheme.colors.background),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = stringResource(R.string.app_name),
            style = TextStyle(
                color = RikkaTheme.colors.onBackground,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
            ),
        )
        BasicText(
            text = stringResource(label),
            style = TextStyle(color = RikkaTheme.colors.onBackground),
        )
    }
}
