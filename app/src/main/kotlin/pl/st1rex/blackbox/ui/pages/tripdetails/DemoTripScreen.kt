package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.TripList
import pl.st1rex.blackbox.ui.components.StatusLight
import pl.st1rex.blackbox.ui.components.TrendChart
import pl.st1rex.blackbox.ui.demo.DemoTrip
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Shows the sample summary and the range of speeds in its last minute. */
@Composable
fun DemoTripScreen(onBack: () -> Unit) {
    TripList(stringResource(R.string.trip_details), onBack = onBack) {
        item { StatusLight(stringResource(R.string.demo), RikkaTheme.colors.primary) }
        item {
            TripFacts(
                listOf(
                    R.string.trip_distance_label to DemoTrip.distance,
                    R.string.session_time to DemoTrip.duration,
                ),
            )
        }
        item {
            InfoCard(
                stringResource(R.string.speed_window),
                stringResource(R.string.speed_range, DemoTrip.minimumKmh, DemoTrip.maximumKmh),
            ) {
                TrendChart(DemoTrip.trend)
            }
        }
    }
}
