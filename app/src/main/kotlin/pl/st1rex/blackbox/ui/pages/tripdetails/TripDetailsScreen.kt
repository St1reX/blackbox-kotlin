package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TrendChart
import pl.st1rex.blackbox.ui.demo.DemoTrip
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows the sample summary and the range of speeds in its last minute. */
@Composable
fun TripDetailsScreen(onBack: () -> Unit) {
    ScreenContent(stringResource(R.string.trip_details)) {
        StatusLight(stringResource(R.string.demo), RikkaTheme.colors.primary)
        InfoCard(stringResource(R.string.distance), DemoTrip.distance)
        InfoCard(stringResource(R.string.duration), DemoTrip.duration)
        InfoCard(
            stringResource(R.string.speed_window),
            stringResource(R.string.speed_range, DemoTrip.minimumKmh, DemoTrip.maximumKmh),
        ) {
            TrendChart(DemoTrip.trend)
        }
        ActionButton(stringResource(R.string.return_history), onBack, Modifier.fillMaxWidth())
    }
}
