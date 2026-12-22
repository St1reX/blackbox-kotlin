package pl.st1rex.blackbox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import zed.rainxch.rikkaui.foundation.RikkaTheme

/** Composes only visible trip or sample cards and keeps the heading in the scroll area. */
@Composable
fun TripList(title: String, content: LazyListScope.() -> Unit) {
    val gap = RikkaTheme.spacing.lg
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 552.dp).fillMaxSize(),
            contentPadding = PaddingValues(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            item {
                BasicText(title, style = RikkaTheme.typography.h2.copy(color = RikkaTheme.colors.onBackground))
            }
            content()
        }
    }
}

private val dateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm:ss")

/** Converts stored UTC timestamps to the current device time zone for display. */
fun formatTripTime(utcMs: Long): String =
    dateTime.format(Instant.ofEpochMilli(utcMs).atZone(ZoneId.systemDefault()))

/** Preserves hours beyond a day and flags inconsistent wall-clock timestamps. */
fun formatDuration(milliseconds: Long): String {
    if (milliseconds < 0) return "—"
    val seconds = milliseconds / 1_000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
