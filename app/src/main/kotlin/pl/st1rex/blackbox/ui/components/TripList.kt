package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import pl.st1rex.blackbox.R
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Composes only visible trip or sample cards and keeps the heading in the scroll area. */
@Composable
fun TripList(
    title: String,
    state: LazyListState = rememberLazyListState(),
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    heading: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val gap = RikkaTheme.spacing.lg
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = state,
            modifier = Modifier.widthIn(max = 552.dp).fillMaxSize(),
            contentPadding = PaddingValues(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        TripIconButton(Symbol.BACK, stringResource(R.string.return_history), onBack)
                    }
                    Box(Modifier.weight(1f)) {
                        if (heading != null) heading()
                        else BasicText(title, style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onBackground))
                    }
                    actions()
                }
            }
            content()
        }
    }
}

/** Leaves a full touch target around each secondary trip action. */
@Composable
internal fun TripIconButton(symbol: Symbol, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        InstrumentIcon(symbol, RikkaTheme.colors.onMuted)
    }
}

/** Keeps secondary actions visually distinct from primary controls. */
@Composable
internal fun TripAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    BasicText(
        label,
        modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = RikkaTheme.spacing.md),
        style = RikkaTheme.typography.p.copy(color = RikkaTheme.colors.primary),
    )
}

private val dateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm:ss")

/** Converts measured or derived speed to km/h while preserving missing values. */
@Composable
fun speedLabel(mps: Double?): String =
    mps?.let { stringResource(R.string.trip_speed_kmh, it * 3.6) } ?: "—"

/** Uses the same distance precision throughout the trip UI. */
@Composable
fun distanceLabel(meters: Double?): String =
    meters?.let { stringResource(R.string.trip_distance_km, it / 1_000) } ?: "—"

/** Converts stored UTC timestamps to the current device time zone for display. */
fun formatTripTime(utcMs: Long): String =
    dateTime.format(Instant.ofEpochMilli(utcMs).atZone(ZoneId.systemDefault()))

/** Never presents a recovered trip's last sample as a manual stop time. */
@Composable
fun tripDurationLabel(durationMs: Long?, interrupted: Boolean): String {
    if (durationMs == null || durationMs < 0 || (interrupted && durationMs == 0L)) {
        return stringResource(R.string.trip_duration_unknown)
    }
    val label = if (interrupted) R.string.trip_partial_duration else R.string.trip_duration
    return stringResource(label, formatDuration(durationMs))
}

/** Preserves hours beyond a day and flags inconsistent wall-clock timestamps. */
fun formatDuration(milliseconds: Long): String {
    if (milliseconds < 0) return "—"
    val seconds = milliseconds / 1_000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
