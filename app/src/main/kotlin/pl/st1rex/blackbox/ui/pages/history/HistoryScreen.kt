package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InfoCard
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.demo.DemoTrip

/** Offers a sample trip only after the user enables preview mode. */
@Composable
fun HistoryScreen(demo: Boolean, onToggleDemo: (() -> Unit)?, onOpenTrip: () -> Unit) {
    ScreenContent(stringResource(R.string.history)) {
        if (onToggleDemo == null) {
            InfoCard(stringResource(R.string.recording), stringResource(R.string.recording_background))
            return@ScreenContent
        }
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
