package pl.st1rex.blackbox.ui.pages.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.InstrumentCard
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripAction
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val polish = Locale.forLanguageTag("pl-PL")
internal val historyDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", polish)
private val monthTitle = DateTimeFormatter.ofPattern("LLLL yyyy", polish)
private val weekday = DateTimeFormatter.ofPattern("EEEE", polish)

/** Uses the standalone Polish month name in the heading and menu. */
private fun monthLabel(month: YearMonth) = monthTitle.format(month).replaceFirstChar { it.titlecase(polish) }

/** Shows recorded days in the selected month, newest on the right. */
@Composable
internal fun HistoryCalendar(dates: List<LocalDate>, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val colors = RikkaTheme.colors
    val gap = RikkaTheme.spacing
    val type = RikkaTheme.typography
    var picker by remember { mutableStateOf(false) }
    val months = remember(dates) { dates.groupBy { YearMonth.from(it) } }
    val month = YearMonth.from(selected)
    val days = months.getValue(month)
    val index = days.indexOf(selected)
    val strip = rememberLazyListState(index)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap.sm)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { picker = true },
            horizontalArrangement = Arrangement.spacedBy(gap.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(monthLabel(month), Modifier.weight(1f, fill = false), style = type.p.copy(color = colors.onSurface))
                InstrumentIcon(Symbol.DOWN, colors.onMuted, Modifier.size(16.dp))
            }
            BasicText(
                if (days.size == 1) stringResource(R.string.history_single_day)
                else stringResource(R.string.history_days, days.size),
                style = type.muted.copy(color = colors.onMuted),
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = ((maxWidth - gap.sm * 5) / 6).coerceAtLeast(48.dp)
            LazyRow(
                Modifier.fillMaxWidth().selectableGroup(),
                state = strip,
                reverseLayout = true,
                horizontalArrangement = Arrangement.spacedBy(gap.sm, Alignment.End),
            ) {
                items(days, key = { it.toEpochDay() }) { date ->
                    DateChip(date, date == selected, Modifier.widthIn(min = width)) { onSelect(date) }
                }
            }
        }
    }
    LaunchedEffect(selected, days) {
        val layout = strip.layoutInfo
        if (layout.visibleItemsInfo.none { it.index == index && it.offset >= 0 &&
                it.offset + it.size <= layout.viewportEndOffset }) {
            strip.scrollToItem(index)
        }
    }
    if (picker) {
        val choices = months.keys.toList()
        Dialog(onDismissRequest = { picker = false }) {
            InstrumentCard(Modifier.fillMaxWidth()) {
                BasicText(stringResource(R.string.history_month), style = type.large.copy(color = colors.onSurface))
                LazyColumn(
                    Modifier.weight(1f, fill = false),
                    state = rememberLazyListState(choices.indexOf(month)),
                ) {
                    items(choices, key = { it.toString() }) { choice ->
                        TripAction(monthLabel(choice), Modifier.fillMaxWidth()) {
                            picker = false
                            if (choice != month) onSelect(months.getValue(choice).first())
                        }
                    }
                }
            }
        }
    }
}

/** Keeps month and year available to screen readers without repeating them on each day. */
@Composable
private fun DateChip(date: LocalDate, active: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val colors = RikkaTheme.colors
    val background by animateColorAsState(if (active) colors.primary else colors.surface, label = "Date selection")
    val ink = if (active) colors.onPrimary else colors.onSurface
    Column(
        modifier.heightIn(min = 68.dp).clip(RikkaTheme.shapes.xl).background(background)
            .selectable(active, role = Role.RadioButton, onClick = onSelect)
            .clearAndSetSemantics { contentDescription = historyDate.format(date) }
            .padding(vertical = RikkaTheme.spacing.sm, horizontal = RikkaTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        BasicText(
            weekday.format(date).take(2),
            style = RikkaTheme.typography.muted.copy(color = if (active) ink.copy(alpha = 0.78f) else colors.onMuted),
        )
        BasicText(date.dayOfMonth.toString(), style = RikkaTheme.typography.large.copy(color = ink))
    }
}
