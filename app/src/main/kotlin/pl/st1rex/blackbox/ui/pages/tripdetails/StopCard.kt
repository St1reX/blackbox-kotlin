package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.maps.PlaceCell
import pl.st1rex.blackbox.domain.analysis.TripStop
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.placeLabel
import pl.st1rex.blackbox.ui.components.satinClick
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val stopTime = DateTimeFormatter.ofPattern("HH:mm:ss")
private val stopDateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")

/** Shows the recorded time range and monotonic duration, even across a local date change. */
@Composable
internal fun StopCard(number: Int, stop: TripStop, inconsistentClock: Boolean, onSelect: () -> Unit) {
    val place = placeLabel(PlaceCell.of(stop.point.latitude, stop.point.longitude))
    val zone = ZoneId.systemDefault()
    val start = Instant.ofEpochMilli(stop.point.utcMs).atZone(zone)
    val end = Instant.ofEpochMilli(stop.end.utcMs).atZone(zone)
    val formatter = if (start.toLocalDate() == end.toLocalDate()) stopTime else stopDateTime
    val type = RikkaTheme.typography
    val colors = RikkaTheme.colors
    InstrumentCard(Modifier.fillMaxWidth().satinClick(onClick = onSelect)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(stringResource(R.string.stop_number, number), style = type.large.copy(color = colors.onSurface))
            InstrumentIcon(Symbol.MAP)
        }
        if (place != null) BasicText(place, style = type.p.copy(color = colors.primary))
        if (!inconsistentClock) Caption("${formatter.format(start)} – ${formatter.format(end)}")
        Caption(stringResource(R.string.stop_length, formatDuration(stop.durationMs)))
    }
}
