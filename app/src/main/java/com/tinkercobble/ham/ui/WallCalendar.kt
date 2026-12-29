package com.tinkercobble.ham.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarDisplay
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.EventGroups
import com.tinkercobble.ham.data.WallCalendarPreferences
import com.tinkercobble.ham.data.WallCalendarStartDay
import com.tinkercobble.ham.data.WallCalendarWeeks
import com.tinkercobble.ham.data.normalizeWallColor
import com.tinkercobble.ham.data.wallCalendarKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun WallCalendarPage(model: HamViewModel, openFocus: Int, onExit: () -> Unit) {
    val today = model.actualToday.value
    val settings = model.wallCalendarPreferences.value
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val firstDay = settings.startDay.firstDay(today, model.weekStart.value.firstDay(locale))
    val weeks = remember(today, firstDay) { WallCalendarWeeks(today, firstDay) }
    val todayRow = weeks.rowFor(today)
    val scroll = rememberLazyListState(initialFirstVisibleItemIndex = todayRow)
    var showWeek by remember { mutableStateOf(settings.weekByDefault) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var resetFocus by remember { mutableIntStateOf(0) }
    var options by rememberSaveable { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(today, firstDay, openFocus, resetFocus) {
        weekOffset = 0
        scroll.scrollToItem(todayRow)
    }
    LaunchedEffect(weeks.range) { model.setWallCalendarRange(weeks.range) }
    DisposableEffect(model) { onDispose { model.setWallCalendarRange(null) } }

    WallCalendarScreenOptions(settings.stayAwake, settings.dimAtNight)
    val available = model.shownCalendarSources
    val sources = available.filter(settings::shows)
    val byId = sources.associateBy { it.id }
    val events = model.wallCalendarEvents.filter { it.calendarId in byId }
    val startFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val dayFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEEE, MMMM d", locale) }
    val visibleRow = if (showWeek) todayRow + weekOffset else scroll.firstVisibleItemIndex
    val titleDay = if (visibleRow == todayRow) today else weeks.startOf(visibleRow).plusDays(3)
    val fallbackColor = MaterialTheme.colorScheme.primary
    val accent: (AgendaEvent) -> Color = { event ->
        byId[event.calendarId]?.let(settings::color)?.let(::wallColor) ?: fallbackColor
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
        .windowInsetsPadding(WindowInsets.safeDrawing).testTag("wallCalendar")) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(titleDay.format(startFormatter), Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = { resetFocus++ }) { Text("Today") }
            TextButton(onClick = onExit) { Text("Exit") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (showWeek) {
                TextButton(enabled = visibleRow > 0, onClick = { weekOffset-- },
                    modifier = Modifier.semantics { contentDescription = "Previous week" }) { Text("‹") }
                TextButton(enabled = visibleRow < weeks.count - 1, onClick = { weekOffset++ },
                    modifier = Modifier.semantics { contentDescription = "Next week" }) { Text("›") }
            }
            TextButton(onClick = {
                showWeek = !showWeek
                resetFocus++
            }) { Text(if (showWeek) "Month" else "Week") }
            Box(Modifier.weight(1f))
            TextButton(onClick = { options = true }) { Text("Wall Calendar settings") }
        }
        if (sources.isEmpty()) Text(
            if (available.isEmpty()) "Enable calendars in the app to show their events here."
            else "Choose calendars in Wall Calendar settings.",
            Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MonthWeekdays(firstDay, locale)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val roomy = maxWidth >= 590.dp
            val cellHeight = if (roomy) 188.dp else 142.dp
            val displayedEvents = if (roomy) 3 else 2
            LazyColumn(
                Modifier.fillMaxSize().testTag(if (showWeek) "wallWeek" else "wallMonth"),
                state = if (showWeek) rememberLazyListState() else scroll,
            ) {
                val rows = if (showWeek) 1 else weeks.count
                items(rows) { index ->
                    val first = weeks.startOf(if (showWeek) visibleRow else index)
                    val daily = remember(first, events) {
                        (0L..6L).map { offset ->
                            val day = first.plusDays(offset)
                            EventGroups.display(CalendarDisplay.onDay(events, day)).map { it.first() }
                        }
                    }
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = cellHeight)) {
                        daily.forEachIndexed { offset, entries ->
                            val day = first.plusDays(offset.toLong())
                            val isToday = day == today
                            val scheme = MaterialTheme.colorScheme
                            Surface(
                                onClick = { selectedDay = day },
                                shape = RectangleShape,
                                color = if (isToday) scheme.primaryContainer else scheme.surface,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                                    .border(if (isToday) 2.dp else 0.5.dp,
                                        if (isToday) scheme.primary else scheme.outlineVariant)
                                    .semantics {
                                        contentDescription = day.format(dayFormatter)
                                        if (isToday) stateDescription = "Today"
                                    }.testTag(if (isToday) "wallTodaySquare" else "wallDay"),
                            ) {
                                Column(Modifier.padding(horizontal = if (roomy) 7.dp else 3.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = if (roomy) 24.sp else 20.sp),
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium)
                                    entries.take(displayedEvents).forEach { event ->
                                        WallEventLabel(event, accent(event), roomy,
                                            showWeek || settings.showMonthTimes)
                                    }
                                    val remaining = entries.size - displayedEvents
                                    if (remaining > 0) Text("+$remaining more",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                if (showWeek && visibleRow == todayRow) {
                    item { Text("Today", Modifier.padding(12.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge) }
                    val upcoming = EventGroups.display(CalendarDisplay.onDay(events, today)).map { it.first() }
                    if (upcoming.isEmpty()) item {
                        Text("No events today", Modifier.padding(horizontal = 12.dp))
                    }
                    items(upcoming) { event ->
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) {
                            WallEventLabel(event, accent(event), roomy = true, showTime = true, expanded = true)
                        }
                    }
                }
            }
        }
    }
    if (options) WallCalendarOptions(settings, available, model::saveWallCalendarPreferences) { options = false }
    selectedDay?.let { day ->
        val entries = EventGroups.display(CalendarDisplay.onDay(events, day)).map { it.first() }
        AlertDialog(onDismissRequest = { selectedDay = null },
            title = { Text(day.format(dayFormatter)) },
            text = {
                if (entries.isEmpty()) Text("No events")
                else LazyColumn(Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(entries) { event ->
                        WallEventLabel(event, accent(event), roomy = true, showTime = true, expanded = true)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedDay = null }) { Text("Done") } })
    }
}

private fun wallColor(value: String): Color? =
    runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrNull()

@Composable
private fun WallEventLabel(event: AgendaEvent, color: Color, roomy: Boolean, showTime: Boolean,
    expanded: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.padding(top = 5.dp).size(if (roomy) 7.dp else 4.dp).background(color, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(event.summary,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (roomy) 14.sp else 11.sp,
                    lineHeight = if (roomy) 17.sp else 14.sp),
                maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
            if (showTime && !event.allDay) Text(CalendarDisplay.time(event.start),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun WallCalendarOptions(settings: WallCalendarPreferences, sources: List<CalendarSource>,
    onSave: (WallCalendarPreferences) -> Boolean, onClose: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    var editColor by remember { mutableStateOf<CalendarSource?>(null) }
    var chooseStartDay by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    fun save(next: WallCalendarPreferences): Boolean = onSave(next).also { failed = !it }
    AlertDialog(onDismissRequest = onClose, title = { Text("Wall Calendar settings") },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                item {
                    WallCheckbox("Open in Wall Calendar", settings.openOnLaunch) {
                        save(settings.copy(openOnLaunch = it))
                    }
                    WallCheckbox("Open in Week view", settings.weekByDefault) {
                        save(settings.copy(weekByDefault = it))
                    }
                    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        failed = false
                        chooseStartDay = true
                    }.testTag("wallStartDay").heightIn(min = 48.dp).padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.Center) {
                        Text("Week starts on", style = MaterialTheme.typography.bodyLarge)
                        Text(settings.startDay.label(locale), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    WallCheckbox("Show times in Month", settings.showMonthTimes) {
                        save(settings.copy(showMonthTimes = it))
                    }
                    WallCheckbox("Keep awake while charging", settings.stayAwake) {
                        save(settings.copy(stayAwake = it))
                    }
                    WallCheckbox("Dim from 10 PM to 6 AM", settings.dimAtNight) {
                        save(settings.copy(dimAtNight = it))
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Calendars", Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium)
                    Text("Choose from calendars enabled in the app. Colors follow their source unless changed here.",
                        style = MaterialTheme.typography.bodySmall)
                    if (failed) Text("Could not save settings on this device.",
                        color = MaterialTheme.colorScheme.error)
                }
                items(sources, key = { it.id }) { source ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            WallCheckbox(source.name, settings.shows(source)) { checked ->
                                val current = settings.selected ?: sources.map { it.wallCalendarKey }.toSet()
                                val next = if (checked) current + source.wallCalendarKey else current - source.wallCalendarKey
                                save(settings.copy(selected = next))
                            }
                        }
                        TextButton(onClick = { editColor = source },
                            modifier = Modifier.semantics { contentDescription = "Color for ${source.name}" }) {
                            Box(Modifier.size(15.dp).background(settings.color(source)?.let(::wallColor)
                                ?: MaterialTheme.colorScheme.primary, CircleShape))
                            Text("Color", Modifier.padding(start = 5.dp))
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = onClose) { Text("Done") } })
    if (chooseStartDay) AlertDialog(onDismissRequest = { chooseStartDay = false },
        title = { Text("Week starts on") },
        text = {
            LazyColumn(Modifier.heightIn(max = 390.dp).selectableGroup().testTag("wallStartDayOptions")) {
                items(WallCalendarStartDay.entries) { choice ->
                    val selected = settings.startDay == choice
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected, role = Role.RadioButton) {
                            if (save(settings.copy(startDay = choice))) chooseStartDay = false
                        }.testTag("wallStartDay_${choice.name}"),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected, onClick = null)
                        Column(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp)) {
                            Text(choice.label(locale))
                            if (choice == WallCalendarStartDay.TODAY) Text("Today is the first column, followed by the next six days.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (failed) item {
                    Text("Could not save settings on this device.", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { chooseStartDay = false }) { Text("Cancel") } })
    editColor?.let { source ->
        val key = source.wallCalendarKey
        var colorText by remember(key) { mutableStateOf(settings.colors[key] ?: source.haColor.orEmpty()) }
        var customColor by remember(key) { mutableStateOf(false) }
        val focus = LocalFocusManager.current
        val color = normalizeWallColor(colorText)
        AlertDialog(onDismissRequest = { editColor = null }, title = { Text(source.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("Red" to "#BA3B46", "Amber" to "#B36B20", "Green" to "#39845A",
                            "Blue" to "#396DC4", "Purple" to "#8556B0").forEach { (name, value) ->
                            Box(Modifier.size(36.dp)
                                .semantics { contentDescription = name }
                                .clickable { colorText = value }.padding(5.dp)
                                .background(requireNotNull(wallColor(value)), CircleShape)
                                .border(if (color == value) 2.dp else 0.dp,
                                    MaterialTheme.colorScheme.onSurface, CircleShape))
                        }
                    }
                    if (customColor) {
                        OutlinedTextField(colorText, { colorText = it }, singleLine = true,
                            isError = colorText.isNotBlank() && color == null,
                            label = { Text("Color hex code") }, placeholder = { Text("#3A7C55") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
                    } else TextButton(onClick = { customColor = true }) { Text("Custom color") }
                }
            },
            confirmButton = {
                TextButton(enabled = color != null, onClick = {
                    if (color != null) save(settings.copy(colors = settings.colors + (key to color)))
                    editColor = null
                }) { Text("Save color") }
            },
            dismissButton = {
                TextButton(onClick = {
                    save(settings.copy(colors = settings.colors - key))
                    editColor = null
                }) { Text("Use source color") }
            })
    }
}

private fun WallCalendarStartDay.label(locale: Locale): String = when (this) {
    WallCalendarStartDay.FOLLOW_APP -> "Follow app setting"
    WallCalendarStartDay.TODAY -> "Today"
    else -> checkNotNull(weekday).getDisplayName(TextStyle.FULL, locale)
}

@Composable
private fun WallCheckbox(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).toggleable(checked,
        role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(end = 8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun WallCalendarScreenOptions(stayAwake: Boolean, dimAtNight: Boolean) {
    val activity = LocalActivity.current ?: return
    var pluggedIn by remember { mutableStateOf(false) }
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    DisposableEffect(activity, stayAwake) {
        if (!stayAwake) onDispose { }
        else {
            fun update(intent: Intent?) {
                pluggedIn = (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) { update(intent) }
            }
            update(ContextCompat.registerReceiver(activity, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED))
            onDispose { activity.unregisterReceiver(receiver) }
        }
    }
    LaunchedEffect(dimAtNight) {
        while (dimAtNight && isActive) {
            hour = LocalTime.now().hour
            delay(30_000)
        }
    }
    val dim = dimAtNight && (hour >= 22 || hour < 6)
    val keepAwake = stayAwake && pluggedIn
    DisposableEffect(activity, keepAwake, dim) {
        val window = activity.window
        val wasAwake = window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
        val originalBrightness = window.attributes.screenBrightness
        if (keepAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (dim) window.attributes = window.attributes.apply { screenBrightness = 0.16f }
        onDispose {
            if (keepAwake && !wasAwake) window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (dim) window.attributes = window.attributes.apply { screenBrightness = originalBrightness }
        }
    }
}

