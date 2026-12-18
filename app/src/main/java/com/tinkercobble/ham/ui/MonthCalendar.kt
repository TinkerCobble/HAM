package com.tinkercobble.ham.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarDisplay
import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.EventGroups
import com.tinkercobble.ham.data.MonthLayout
import com.tinkercobble.ham.data.SavedGroupSelection
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
internal fun calendarColor(model: HamViewModel, sourceId: String, providerColor: String?): Color {
    val color = model.calendarPreferences.value.colors[sourceId] ?: providerColor
    return color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
        ?: MaterialTheme.colorScheme.primary
}

@Composable
internal fun CalendarVisibilityPane(
    model: HamViewModel,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val sources = model.calendars.value
    val order = model.calendarPreferences.value.order
    val locale = LocalConfiguration.current.locales[0]
    val sections = remember(sources, order, locale) {
        val collator = java.text.Collator.getInstance(locale)
        sources.sortedWith(compareBy<com.tinkercobble.ham.data.CalendarSource> { order[it.id] ?: Int.MAX_VALUE }
            .thenComparator { a, b -> collator.compare(a.name, b.name) }
            .thenBy { it.id })
            .groupBy { it.provider }.toSortedMap()
    }
    val duplicates = remember(sources) { sources.groupingBy { it.name }.eachCount() }
    val activeGroup = model.activeSavedGroup
    val groupIds = if (activeGroup == null) emptySet()
        else SavedGroupSelection.activeSourceIds(model.savedGroups.value, sources)

    Surface(modifier = modifier, color = scheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Calendars", Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (onClose != null) TextButton(onClick = onClose) { Text("Done") }
            }
            HorizontalDivider(color = scheme.outlineVariant)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (activeGroup != null) {
                    item(key = "active-group") {
                        Column(Modifier.padding(start = 6.dp, top = 10.dp)) {
                            Text(activeGroup.name, style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = { model.setActiveSavedGroup(null) }) {
                                Text("Leave group")
                            }
                        }
                    }
                }
                sections.forEach { (provider, members) ->
                    item(key = provider) {
                        Text(
                            when (provider) {
                                CalendarProviderKind.ANDROID -> "Android"
                                CalendarProviderKind.CALDAV -> "CalDAV"
                                CalendarProviderKind.HOME_ASSISTANT -> "Home Assistant"
                                CalendarProviderKind.ICS -> "Subscribed"
                            },
                            Modifier.padding(start = 6.dp, top = 12.dp, bottom = 3.dp).semantics { heading() },
                            color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    items(members, key = { it.id }) { source ->
                        val shown = if (activeGroup == null) model.isCalendarVisible(source)
                            else source.id in groupIds
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(shown, enabled = activeGroup == null, role = Role.Checkbox,
                                    onValueChange = { model.setCalendarVisible(source, it) })
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = shown, onCheckedChange = null, enabled = activeGroup == null)
                            Box(Modifier.size(7.dp).background(calendarColor(model, source.id, source.haColor), CircleShape))
                            Column(Modifier.weight(1f)) {
                                Text(source.name, style = MaterialTheme.typography.bodyMedium)
                                if (duplicates.getValue(source.name) > 1) {
                                    Text(source.displaySource, style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = scheme.outlineVariant)
            TextButton(onClick = onManage) { Text("Manage calendars") }
        }
    }
}

@Composable
internal fun MonthGrid(model: HamViewModel, onDayClick: (LocalDate) -> Unit) {
    val range = com.tinkercobble.ham.data.CalendarView.MONTH.range(model.calendarAnchor.value)
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = model.weekStart.value.firstDay(locale)
    val weeks = remember(range, firstDay) {
        MonthLayout.cells(range.start, range.days.size, firstDay).chunked(7)
    }
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE, MMM d", locale) }
    val visibleEvents = model.visibleEvents
    val today = model.actualToday.value
    val focus = remember { BringIntoViewRequester() }
    LaunchedEffect(model.todayFocus.intValue, range.start, model.loading.value) {
        if (range.contains(today) && model.monthSelectedDate == today && model.navigationDirection.intValue == 0) {
            androidx.compose.runtime.withFrameNanos { }
            focus.bringIntoView()
        }
    }
    val colors = MaterialTheme.colorScheme
    val lines = colors.outlineVariant.copy(alpha = 0.68f)
    val sources = model.calendars.value.associateBy { it.id }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val roomy = maxWidth >= 480.dp
        Column {
            Row(Modifier.fillMaxWidth().padding(bottom = 7.dp)) {
                MonthLayout.weekdays(firstDay).forEach { day ->
                    Text(day.getDisplayName(TextStyle.SHORT, locale), Modifier.weight(1f),
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = lines)
            weeks.forEach { week ->
                val days = week.map { date ->
                    val inMonth = range.contains(date)
                    MonthDay(
                        date = date,
                        inMonth = inMonth,
                        selected = date == model.monthSelectedDate,
                        today = date == model.actualToday.value,
                        events = if (inMonth) EventGroups.display(CalendarDisplay.onDay(visibleEvents, date))
                            .map { it.first() } else emptyList(),
                    )
                }
                MonthWeek(days, dateFormat, roomy, model.monthShowsTimes.value, focus, onDayClick) { event ->
                    calendarColor(model, event.calendarId, sources[event.calendarId]?.haColor)
                }
            }
        }
    }
}

private data class MonthDay(
    val date: LocalDate,
    val inMonth: Boolean,
    val selected: Boolean,
    val today: Boolean,
    val events: List<AgendaEvent>,
)

@Composable
private fun MonthWeek(
    days: List<MonthDay>,
    dateFormat: DateTimeFormatter,
    roomy: Boolean,
    showTimes: Boolean,
    todayFocus: BringIntoViewRequester,
    onSelect: (LocalDate) -> Unit,
    eventColor: @Composable (AgendaEvent) -> Color,
) {
    val colors = MaterialTheme.colorScheme
    val lines = colors.outlineVariant.copy(alpha = 0.68f)
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val weekWidth = constraints.maxWidth
        val dayWidths = days.indices.map { index ->
            weekWidth / days.size + if (index < weekWidth % days.size) 1 else 0
        }
        // Measure wrapped titles and times at the same pixel width used to draw them.
        val heights = subcompose("day heights") {
            days.forEach { day -> MonthDayContent(day, roomy, showTimes, eventColor) }
        }.mapIndexed { index, measurable ->
            val width = dayWidths[index]
            measurable.measure(Constraints(minWidth = width, maxWidth = width)).height
        }
        val minimum = if (roomy) 118.dp else 102.dp
        val weekHeight = maxOf(minimum.roundToPx(), heights.max())
        val cells = subcompose("day cells") {
            days.forEachIndexed { index, day ->
                Surface(
                    onClick = { onSelect(day.date) }, enabled = day.inMonth,
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        val width = 1.dp.toPx()
                        if (index > 0) drawLine(lines, Offset(width / 2, 0f),
                            Offset(width / 2, size.height), width)
                        drawLine(lines, Offset(0f, size.height - width / 2),
                            Offset(size.width, size.height - width / 2), width)
                    }.semantics {
                        contentDescription = "${day.date.format(dateFormat)}, ${day.events.size} events" +
                            day.events.joinToString(prefix = if (day.events.isEmpty()) "" else ", ") { it.summary }
                    },
                    shape = RectangleShape,
                    color = when {
                        day.selected -> colors.primary.copy(alpha = 0.08f).compositeOver(colors.surface)
                        day.inMonth -> colors.surface
                        else -> colors.surfaceContainerLow
                    },
                ) {
                    MonthDayContent(day, roomy, showTimes, eventColor, if (day.today) todayFocus else null)
                }
            }
        }.mapIndexed { index, measurable ->
            measurable.measure(Constraints.fixed(dayWidths[index], weekHeight))
        }
        layout(weekWidth, weekHeight) {
            var left = 0
            cells.forEach { cell ->
                cell.placeRelative(left, 0)
                left += cell.width
            }
        }
    }
}

@Composable
private fun MonthDayContent(day: MonthDay, roomy: Boolean, showTimes: Boolean,
    eventColor: @Composable (AgendaEvent) -> Color, focus: BringIntoViewRequester? = null) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (roomy) 7.dp else 3.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(if (roomy) 4.dp else 3.dp),
    ) {
        Text(
            day.date.dayOfMonth.toString(),
            modifier = Modifier.align(Alignment.Start)
                .then(if (focus == null) Modifier else Modifier.bringIntoViewRequester(focus))
                .background(if (day.today) colors.primary else Color.Transparent, RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (day.today || day.selected) FontWeight.Bold else FontWeight.Normal,
            color = when {
                day.today -> colors.onPrimary
                day.inMonth -> colors.onSurface
                else -> colors.onSurfaceVariant
            },
        )
        day.events.forEach { event -> MonthGridEvent(event, eventColor(event), roomy, showTimes) }
    }
}

@Composable
private fun MonthGridEvent(event: AgendaEvent, accent: Color, roomy: Boolean, showTimes: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val titleStyle = MaterialTheme.typography.bodySmall.copy(
        fontSize = if (roomy) 12.sp else 10.sp, lineHeight = if (roomy) 15.sp else 12.sp,
    )
    if (event.allDay) {
        val fill = accent.copy(alpha = 0.20f).compositeOver(scheme.surface)
        Surface(
            Modifier.fillMaxWidth().semantics { stateDescription = "All day" },
            color = fill,
            shape = RoundedCornerShape(5.dp),
        ) {
            Text(event.summary, Modifier.padding(horizontal = if (roomy) 5.dp else 3.dp, vertical = 2.dp),
                style = titleStyle, color = scheme.onSurface, fontWeight = FontWeight.SemiBold)
        }
    } else {
        Row(Modifier.fillMaxWidth().semantics { stateDescription = "Timed event" },
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(Modifier.padding(top = 4.dp).size(5.dp).background(accent, CircleShape))
            Column(Modifier.weight(1f)) {
                Text(event.summary, style = titleStyle, color = scheme.onSurface)
                if (showTimes) Text(CalendarDisplay.time(event.start), style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant)
            }
        }
    }
}
