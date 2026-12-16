package dev.yimura.ember.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yimura.ember.system.Agenda
import dev.yimura.ember.system.AgendaItem
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.pressable
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private val CellSize = 30.dp
private val TimeFormat = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

/**
 * A month grid with today lit in the accent, over the next events when the
 * calendar permission is granted, or a prompt to grant it.
 */
@Composable
fun CalendarCard(calendarGranted: Boolean, onRequestCalendar: () -> Unit, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val locale = Locale.getDefault()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val month = YearMonth.from(today)
    val context = LocalContext.current
    val events by produceState(emptyList<AgendaItem>(), calendarGranted) {
        value = if (calendarGranted) Agenda.next(context) else emptyList()
    }
    HomeCard("${month.month.getDisplayName(TextStyle.FULL, locale)} ${month.year}", modifier) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            WeekdayHeader(firstDay, locale)
            MonthGrid.weeks(month, firstDay).forEach { week -> WeekRow(week, today.dayOfMonth) }
        }
        if (calendarGranted) AgendaList(events) else GrantPrompt(onRequestCalendar)
    }
}

@Composable
private fun WeekdayHeader(firstDay: java.time.DayOfWeek, locale: Locale) {
    Row(Modifier.fillMaxWidth()) {
        MonthGrid.headers(firstDay).forEach { day ->
            BasicText(
                day.getDisplayName(TextStyle.NARROW, locale),
                style = Ember.type.section.copy(textAlign = TextAlign.Center),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeekRow(week: List<Int?>, today: Int) {
    Row(Modifier.fillMaxWidth()) {
        week.forEach { day -> DayCell(day, isToday = day == today, modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun DayCell(day: Int?, isToday: Boolean, modifier: Modifier) {
    val palette = Ember.palette
    Box(modifier, contentAlignment = Alignment.Center) {
        if (day == null) return@Box
        Box(
            Modifier.size(CellSize).background(if (isToday) palette.accent else androidx.compose.ui.graphics.Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                day.toString(),
                style = Ember.type.caption.copy(
                    color = if (isToday) palette.textOnAccent else palette.text.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

@Composable
private fun AgendaList(events: List<AgendaItem>) {
    if (events.isEmpty()) {
        BasicText("Nothing planned for the next two days", style = Ember.type.caption)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        events.forEach { event ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(whenLabel(event), style = Ember.type.caption.copy(color = Ember.palette.accent), modifier = Modifier.size(width = 78.dp, height = 14.dp))
                BasicText(event.title, style = Ember.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun whenLabel(event: AgendaItem): String {
    if (event.allDay) return "all day"
    val start = Instant.ofEpochMilli(event.startMillis).atZone(ZoneId.systemDefault())
    val prefix = if (start.toLocalDate() == LocalDate.now()) "" else "tmrw "
    return prefix + start.format(TimeFormat)
}

@Composable
private fun GrantPrompt(onClick: () -> Unit) {
    val palette = Ember.palette
    BasicText(
        "Show upcoming events",
        style = Ember.type.caption.copy(color = palette.accent),
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(palette.accentFill)
            .pressable(onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
