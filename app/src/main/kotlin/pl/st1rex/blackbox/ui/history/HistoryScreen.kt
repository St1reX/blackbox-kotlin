package pl.st1rex.blackbox.ui.history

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

/** Offers a sample trip only after the user enables preview mode. */
@Composable
fun HistoryScreen(demo: Boolean, onToggleDemo: () -> Unit, onOpenTrip: () -> Unit) {
    ScreenContent(stringResource(R.string.history)) {
        if (demo) {
            InfoCard(
                stringResource(R.string.demo_trip),
                stringResource(R.string.demo_summary, DemoTrip.distance, DemoTrip.duration),
            ) {
                ActionButton(stringResource(R.string.view_trip), onOpenTrip, Modifier.fillMaxWidth())
            }
        } else {
            InfoCard(stringResource(R.string.no_trips), stringResource(R.string.empty_history))
        }
        ActionButton(
            stringResource(if (demo) R.string.hide_demo else R.string.show_demo),
            onToggleDemo,
            Modifier.fillMaxWidth(),
        )
    }
}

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
