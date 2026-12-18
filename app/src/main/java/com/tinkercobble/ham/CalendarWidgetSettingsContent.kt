package com.tinkercobble.ham

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tinkercobble.ham.data.ScheduleWidget
import com.tinkercobble.ham.ui.HamViewModel

@Composable
internal fun CalendarWidgetSettingsContent(model: HamViewModel) {
    val context = LocalContext.current
    val settings = remember(context, model.server.value) { CalendarWidgetSettings(context) }
    val calendars = model.calendars.value.filter {
        model.isCalendarVisible(it) && it.id !in model.calendarPreferences.value.mirrorHidden
    }.associateBy(CalendarWidgetSettings::calendarKey)
    var editing by remember { mutableStateOf<ScheduleWidget?>(null) }
    var editSelection by remember { mutableStateOf(emptySet<String>()) }
    var savedSelections by remember(settings) {
        mutableStateOf(ScheduleWidget.entries.associateWith(settings::selection))
    }
    var details by remember(settings) {
        mutableStateOf(ScheduleWidget.entries.associateWith(settings::showDetails))
    }
    var todayOnly by remember(settings) { mutableStateOf(settings.todayOnly()) }
    var error by remember { mutableStateOf(false) }
    var pinMessage by remember { mutableStateOf<String?>(null) }

    fun saveSelection(widget: ScheduleWidget, selection: Set<String>?) {
        error = !settings.setSelection(widget, selection)
        if (!error) {
            savedSelections = savedSelections + (widget to selection)
            editing = null
            ScheduleWidgetProvider.request(context, widget, clear = true)
        }
    }

    Text("The Date Icon uses your phone’s date. Upcoming and Month each have their own calendar choices.",
        style = MaterialTheme.typography.bodyMedium)
    ScheduleWidget.entries.forEach { widget ->
        HorizontalDivider()
        Text(widget.label, style = MaterialTheme.typography.titleLarge)
        val selection = savedSelections[widget]
        val summary = if (selection == null) "All calendars shown in CinderDiem"
            else "${selection.count { it in calendars }} selected calendars available"
        SettingsLink("${widget.label} calendars", summary) {
            editSelection = selection ?: calendars.keys.toSet()
            error = false
            editing = widget
        }
        WidgetCheckbox("Show event titles in ${widget.label}", details[widget] == true) { checked ->
            error = !settings.setDetails(widget, checked)
            if (!error) {
                details = details + (widget to checked)
                ScheduleWidgetProvider.request(context, widget, clear = true)
            }
        }
        if (widget == ScheduleWidget.MONTH) {
            WidgetCheckbox("Show event times in Month", model.monthShowsTimes.value) { checked ->
                error = !model.setMonthShowsTimes(checked)
            }
        }
        if (widget == ScheduleWidget.UPCOMING) {
            WidgetCheckbox("Show only today", todayOnly) { checked ->
                error = !settings.setTodayOnly(checked)
                if (!error) {
                    todayOnly = checked
                    ScheduleWidgetProvider.request(context, widget, clear = true)
                }
            }
        }
        val launcher = remember(context) { AppWidgetManager.getInstance(context) }
        if (Build.VERSION.SDK_INT >= 26 && launcher.isRequestPinAppWidgetSupported) {
            OutlinedButton(onClick = {
                val receiver = when (widget) {
                    ScheduleWidget.UPCOMING -> HamAgendaWidget::class.java
                    ScheduleWidget.MONTH -> CalendarMonthWidget::class.java
                }
                val requested = runCatching {
                    launcher.requestPinAppWidget(ComponentName(context, receiver), null, null)
                }.getOrDefault(false)
                pinMessage = if (requested) null else "Open your launcher’s widget picker to add ${widget.label}."
            }) { Text("Add ${widget.label} to Home Screen") }
        }
    }
    pinMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    Text("Anyone who can see your home screen can see the details you turn on.",
        style = MaterialTheme.typography.bodySmall)
    if (error && editing == null) Text("Could not save the widget setting.", color = MaterialTheme.colorScheme.error)

    editing?.let { widget ->
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("${widget.label} calendars") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    if (calendars.isEmpty()) Text("Show a calendar in CinderDiem to make it available here.")
                    calendars.forEach { (key, source) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(key in editSelection, role = Role.Checkbox,
                            onValueChange = { checked ->
                                editSelection = if (checked) editSelection + key else editSelection - key
                            }), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(key in editSelection, onCheckedChange = null)
                            Column { Text(source.name); Text(source.displaySource, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                    TextButton(onClick = { saveSelection(widget, null) }) { Text("Use all visible calendars") }
                    if (error) Text("Could not save the calendar selection.", color = MaterialTheme.colorScheme.error)
                }
            }, confirmButton = { Button(onClick = { saveSelection(widget, editSelection) }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } })
    }
}

@Composable
internal fun WidgetCheckbox(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = null)
        Text(label)
    }
}
