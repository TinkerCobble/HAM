package com.tinkercobble.ham

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import com.tinkercobble.ham.data.EventEntryTime
import com.tinkercobble.ham.data.SchedulePdf
import com.tinkercobble.ham.data.ScreenshotExtraction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.tinkercobble.ham.data.FlyerEvents
import com.tinkercobble.ham.data.PhotoAppointmentOcr
import com.tinkercobble.ham.ui.HamViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.util.UUID

private enum class FlyerSaveOutcome(val label: String, val onCalendar: Boolean = false) {
    SAVED("Saved", true),
    MERGED("Merged", true),
    KEPT("Existing event kept · review manually"),
    EXISTS("Already on this date", true),
    PENDING("Already pending"),
    ACCEPTED("Accepted. Check pending changes for sync status."),
    UNCERTAIN("Check the calendar before trying this event again."),
}

@Composable
internal fun FlyerEventPage(model: HamViewModel, image: Uri, onCancel: () -> Unit,
    onImported: (LocalDate) -> Unit, pdf: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var rotation by remember { mutableStateOf(0f) }
    var rows by remember { mutableStateOf<List<FlyerDraft>>(emptyList()) }
    var editId by remember { mutableStateOf<UUID?>(null) }
    var calendarId by remember { mutableStateOf<String?>(null) }
    var choosingCalendar by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var inferredYear by remember { mutableStateOf(false) }
    var pageCount by remember { mutableStateOf(0) }
    var viewing by remember { mutableStateOf<Int?>(null) }
    var scanning by remember { mutableStateOf(pdf) }
    BackHandler(busy && !scanning) {}
    viewing?.let { number ->
        var sheet by remember(number) { mutableStateOf<Bitmap?>(null) }
        var failed by remember(number) { mutableStateOf(false) }
        LaunchedEffect(number) {
            try {
                sheet = SchedulePdf.preview(context, image, number)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            }
        }
        AlertDialog(onDismissRequest = { viewing = null }, title = { Text("Page $number of $pageCount") },
            text = {
                Column {
                    sheet?.let { FlyerReference(it, 320.dp, reviewing = true) }
                        ?: Text(if (failed) "Couldn’t open this page." else "Opening page…")
                    Row {
                        TextButton({ viewing = number - 1 }, enabled = number > 1) { Text("Previous") }
                        TextButton({ viewing = number + 1 }, enabled = number < pageCount) { Text("Next") }
                    }
                }
            }, confirmButton = { TextButton({ viewing = null }) { Text("Close") } })
    }

    LaunchedEffect(image, rotation) {
        if (pdf) {
            busy = true
            message = "Opening PDF…"
            val duration = EventEntryPreferences.defaultMinutes(context)
            try {
                val found = SchedulePdf.read(context, image, LocalDate.now()) { page, total ->
                    withContext(Dispatchers.Main) {
                        pageCount = total
                        message = "Reading page $page of $total…"
                    }
                }
                rows = withContext(Dispatchers.Default) {
                    found.map { (number, event) ->
                        val time = ScreenshotExtraction.parse(event.title + " " + event.notes)
                        val end = time.end ?: time.start?.let { EventEntryTime.suggestedEnd(it, duration) }
                        FlyerDraft(event.date.toString(), event.title, event.notes, event.weekdayMismatch,
                            page = number, inferred = event.inferredYear, allDay = time.start == null,
                            start = time.start?.toString().orEmpty(), end = end?.toString().orEmpty(),
                            suggested = time.start != null && time.end == null)
                    }
                }
                message = if (rows.isEmpty()) "No dated rows found. View the PDF and add missing dates manually."
                    else "Review " + (if (rows.size == 1) "1 event" else "${rows.size} events") + " before saving."
            } catch (e: CancellationException) {
                throw e
            } catch (e: SchedulePdf.Limit) {
                message = e.message.orEmpty()
            } catch (_: SecurityException) {
                message = "This PDF is locked or unavailable. Choose an unlocked copy."
            } catch (_: Exception) {
                message = "Couldn’t read this PDF. Try an unlocked copy from Downloads."
            } finally {
                busy = false
                scanning = false
            }
            return@LaunchedEffect
        }
        try {
            preview = PhotoAppointmentOcr.preview(context, image, rotation, 0)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = "Could not open the flyer. Choose another image."
        }
    }
    fun update(id: UUID, edit: (FlyerDraft) -> FlyerDraft) {
        rows = rows.map { if (it.id == id) edit(it) else it }
    }
    fun readFlyer() {
        if (busy) return
        busy = true
        message = "Reading flyer…"
        scope.launch {
            try {
                val words = PhotoAppointmentOcr.flyerWords(context, image, rotation, 0)
                val found = FlyerEvents.parse(words, LocalDate.now())
                rows = found.map { FlyerDraft(it.date.toString(), it.title, it.notes, it.weekdayMismatch) }
                inferredYear = found.any { it.inferredYear }
                message = if (found.isEmpty()) "No event dates found. Try a clearer image or add a row."
                    else if (found.size == 1) "1 all-day event to review"
                    else "${found.size} all-day events to review"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Could not read this flyer. Try rotating it or choose a clearer image."
            } finally {
                busy = false
            }
        }
    }
    var merge by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf<ScheduleReview?>(null) }
    var changed by remember { mutableStateOf(false) }
    fun saveSelected(approved: ScheduleReview? = null) {
        if (busy) return
        val source = model.selectedWritable(calendarId) ?: return
        val selected = rows.filter { it.selected && it.ready }
        if (selected.isEmpty()) return
        val days = selected.mapNotNull { it.day }
        if (days.max().isAfter(days.min().plusDays(367))) {
            message = "Select events within one year and save them in batches."
            return
        }
        busy = true
        message = "Checking ${source.name}…"
        scope.launch {
            try {
                // The scanner queries an inclusive span. Two endpoints also cover long PDFs.
                val scan = model.scanPhotoAppointments(listOf(days.min(), days.max()), source.id)
                if (scan.unverifiedCalendars.isNotEmpty() || model.selectedWritable(calendarId) != source) {
                    message = "Could not check ${source.name}. Reconnect the calendar and try again."
                    return@launch
                }
                val plan = planSchedule(source, selected, scan.events, scan.pendingEvents, merge) { event ->
                    model.hasPendingDavResource(event) || model.haPending.value.any {
                        it.calendarId == event.calendarId && it.originalStart == event.start
                    }
                }
                if (merge && plan != approved) {
                    review = plan
                    changed = approved != null
                    message = ""
                    return@launch
                }
                var firstSaved: LocalDate? = null
                var saved = 0
                var complete = true
                val statuses = mutableMapOf<UUID, String>()
                for ((index, change) in plan.changes.withIndex()) {
                    val row = change.row
                    val day = requireNotNull(row.day)
                    message = "Saving ${index + 1} of ${plan.changes.size}…"
                    val outcome = when (change.action) {
                        ScheduleAction.PENDING -> FlyerSaveOutcome.PENDING
                        ScheduleAction.KEEP, ScheduleAction.AMBIGUOUS -> FlyerSaveOutcome.KEPT
                        ScheduleAction.SAME -> FlyerSaveOutcome.EXISTS
                        ScheduleAction.MERGE, ScheduleAction.ADD -> {
                            val result = CompletableDeferred<Pair<Boolean, Boolean>>()
                            val callback: (Boolean, Boolean, String) -> Unit = { accepted, confirmed, _ ->
                                result.complete(accepted to confirmed)
                            }
                            val event = change.event
                            if (event != null) {
                                model.editEventDetails(source, event, change.notes, event.location,
                                    onResult = { accepted, confirmed -> result.complete(accepted to confirmed) }) {}
                            } else if (row.allDay) model.create(source.id, day, row.title.trim(),
                                description = change.notes, done = {}, onResult = callback)
                            else model.createTimed(source.id, day, row.from.toString(), row.until.toString(),
                                row.title.trim(), description = change.notes, done = {}, onResult = callback)
                            when (withTimeoutOrNull(40_000) { result.await() }) {
                                true to true -> {
                                    saved++
                                    firstSaved = minOf(firstSaved ?: day, day)
                                    if (event == null) FlyerSaveOutcome.SAVED else FlyerSaveOutcome.MERGED
                                }
                                true to false -> FlyerSaveOutcome.ACCEPTED
                                else -> FlyerSaveOutcome.UNCERTAIN
                            }
                        }
                    }
                    complete = complete && outcome.onCalendar
                    change.rows.forEach { statuses[it.id] = outcome.label }
                    rows = rows.map { item -> statuses[item.id]?.let { item.copy(status = it, selected = false) } ?: item }
                    statuses.clear()
                }
                if (complete) {
                    onImported(firstSaved ?: days.min())
                } else {
                    message = "Saved $saved. Check the remaining rows for their status."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "Import stopped. Check your calendar and pending changes before trying again."
            } finally {
                busy = false
            }
        }
    }

    review?.let { plan ->
        val additions = plan.changes.count { it.action == ScheduleAction.ADD }
        val merges = plan.changes.count { it.action == ScheduleAction.MERGE }
        val skipped = plan.changes.size - additions - merges
        AlertDialog(
            onDismissRequest = { review = null },
            title = { Text(if (changed) "Calendar changed · review again" else "Review changes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(plan.source.name, style = MaterialTheme.typography.titleSmall)
                    Text("$additions new · $merges to merge · $skipped unchanged")
                    LazyColumn(Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(plan.changes) { change ->
                            Column {
                                Text(change.action.label, color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge)
                                Text(change.row.title, style = MaterialTheme.typography.titleSmall)
                                Text(readableDate(requireNotNull(change.row.day)) + " · " +
                                    if (change.row.allDay) "All day" else EventEntryTime.display(requireNotNull(change.row.from)),
                                    style = MaterialTheme.typography.bodySmall)
                                if (change.action == ScheduleAction.MERGE) {
                                    Text("Keep the scheduled time and location. Append:", style = MaterialTheme.typography.bodySmall)
                                    Text(change.addition)
                                }
                                if (change.action == ScheduleAction.KEEP)
                                    Text("This event can’t be edited safely.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { review = null; saveSelected(plan) }) {
                    Text(if (additions + merges == 0) "Done" else "Save changes")
                }
            },
            dismissButton = { TextButton(onClick = { review = null }) { Text("Back") } }
        )
    }
    val eligible = rows.count { it.ready }
    val destination = model.selectedWritable(calendarId)
    val selected = rows.count { it.selected && it.ready }
    val hasOutcomes = rows.any { it.status != null }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val previewHeight = (maxHeight * if (rows.isEmpty()) .48f else .36f).coerceAtMost(360.dp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pdf && rows.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("PDF schedule", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { rows = rows.checkReady(selected != eligible) },
                        enabled = !busy && eligible > 0) {
                        Text(if (eligible > 0 && selected == eligible) "Clear all" else "Check all")
                    }
                }
            } else Text(if (pdf) "PDF schedule" else "Flyer or school schedule", style = MaterialTheme.typography.headlineSmall)
            if (scanning) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Read on this device. Nothing is saved until you choose events.")
            }
            preview?.let { FlyerReference(it, previewHeight, reviewing = rows.isNotEmpty()) }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    if (!pdf && rows.isEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = ::readFlyer, enabled = !busy) { Text("Read flyer") }
                        TextButton(onClick = { rotation = (rotation + 90f) % 360f }, enabled = !busy) { Text("Rotate") }
                    }
                    if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.titleSmall)
                    if (pdf && !scanning && pageCount > 0) {
                        TextButton({ viewing = 1 }) { Text("View PDF · $pageCount " + if (pageCount == 1) "page" else "pages") }
                        val years = rows.filter { it.inferred }.mapNotNull { it.day?.year }.distinct().sorted()
                        if (years.isNotEmpty()) Text("Check inferred years · " + years.joinToString(),
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        if (rows.isNotEmpty()) Text("Tap a row to edit. Check times, grids and ranges against the PDF.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (inferredYear) Text("Check the year on dates where the flyer leaves it out.")
                }
                if (rows.isNotEmpty()) {
                    item {
                        if (pdf) {
                            Row(Modifier.fillMaxWidth().toggleable(value = merge, enabled = !busy,
                                role = Role.Switch, onValueChange = { merge = it }),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Merge matching events", style = MaterialTheme.typography.titleSmall)
                                    Text(if (merge) "Review new notes before adding them. Scheduled times stay the same."
                                        else "Skip matches by name and date. Different start times stay separate.",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = merge, onCheckedChange = null)
                            }
                        } else {
                            OutlinedButton(onClick = { choosingCalendar = true }, enabled = !busy && !hasOutcomes) {
                                Text(destination?.name ?: "Choose calendar")
                            }
                        }
                        val safe = rows.filter { it.ready && !it.inferred && !it.suggested && !it.weekdayMismatch }
                        if (!pdf || safe.isNotEmpty() && safe.size < eligible) {
                            TextButton(onClick = { rows = rows.map { if (it in safe) it.copy(selected = true) else it } },
                                enabled = !busy && safe.any { !it.selected }) {
                                Text(if (pdf) "Check dates without warnings" else "Select all reviewed dates")
                            }
                        }
                    }
                    items(rows, key = { it.id.toString() }) { row ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(end = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(row.selected, { checked -> update(row.id) { it.copy(selected = checked) } },
                                        enabled = !busy && row.ready)
                                    Column(Modifier.weight(1f).clickable(enabled = !busy && row.status == null) {
                                        editId = if (editId == row.id) null else row.id
                                    }.padding(vertical = 8.dp)) {
                                        Text(row.title.ifBlank { "Untitled event" }, style = MaterialTheme.typography.titleSmall)
                                        Text(row.day?.let(::readableDate) ?: "Choose date", style = MaterialTheme.typography.bodySmall)
                                        if (pdf) {
                                            val time = if (row.allDay) "All day" else if (row.validTime)
                                                EventEntryTime.display(requireNotNull(row.from)) + " – " +
                                                    EventEntryTime.display(requireNotNull(row.until)) else "Check start and end times"
                                            Text(time, style = MaterialTheme.typography.labelLarge)
                                            if (row.suggested && !row.allDay) Text("Suggested end time", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                            if (pageCount > 1) row.page?.let { number ->
                                                TextButton({ viewing = number }) { Text("View page $number") }
                                            }
                                        }
                                        if (row.notes.isNotBlank() && editId != row.id) Text(row.notes)
                                        if (row.weekdayMismatch) Text("Check date: the printed weekday differs.",
                                            color = MaterialTheme.colorScheme.error)
                                        row.status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                                    }
                                }
                                if (!busy && editId == row.id && row.status == null) Column(Modifier.padding(start = 12.dp)) {
                                    EventDateField(row.date) { date -> update(row.id) { it.copy(date = date, weekdayMismatch = false, inferred = false) } }
                                    if (pdf) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(row.allDay, { checked -> update(row.id) { it.copy(allDay = checked, suggested = false) } })
                                            Text("All day")
                                        }
                                        if (!row.allDay) {
                                            EventTimeField(row.start, { v -> update(row.id) { it.copy(start = v) } }, "Starts")
                                            EventTimeField(row.end, { v -> update(row.id) { it.copy(end = v, suggested = false) } }, "Ends")
                                        }
                                    }
                                    OutlinedTextField(row.title, { title -> update(row.id) { it.copy(title = title) } },
                                        label = { Text("Event title") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(row.notes, { notes -> update(row.id) { it.copy(notes = notes) } },
                                        label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                                    TextButton(onClick = { editId = null }) { Text("Done") }
                                }
                            }
                        }
                    }
                }
                item {
                    TextButton(onClick = {
                        val row = FlyerDraft("", "", "")
                        rows = rows + row
                        editId = row.id
                    }, enabled = !busy && rows.size < (if (pdf) 500 else 100)) { Text("Add a missing row") }
                    if (!pdf && rows.isNotEmpty()) Button(onClick = { saveSelected() },
                        enabled = !busy && destination != null && selected > 0) {
                        Text(if (selected == 1) "Save 1 event" else "Save $selected events")
                    }
                    TextButton(onClick = onCancel, enabled = !busy || scanning) { Text(if (pdf) "Cancel" else "Back to image import") }
                }
            }
            if (pdf && rows.isNotEmpty()) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { choosingCalendar = true }, enabled = !busy && !hasOutcomes,
                        modifier = Modifier.weight(1f)) {
                        Text(destination?.name ?: "Choose calendar", maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Button(onClick = { saveSelected() }, enabled = !busy && destination != null && selected > 0,
                        modifier = Modifier.weight(1f)) {
                        Text(when {
                            busy -> "Checking…"
                            merge -> "Review ($selected)"
                            selected == 1 -> "Save 1 event"
                            else -> "Save $selected events"
                        })
                    }
                }
            }
        }
    }
    if (choosingCalendar) CalendarPicker(model, onDismiss = { choosingCalendar = false }) {
        calendarId = it
        choosingCalendar = false
    }
}

@Composable
private fun FlyerReference(photo: Bitmap, height: Dp, reviewing: Boolean) {
    var fullWidth by remember(photo, reviewing) { mutableStateOf(reviewing) }
    val image = remember(photo) { photo.asImageBitmap() }
    val scroll = rememberScrollState()
    if (reviewing) TextButton(onClick = { fullWidth = !fullWidth }) {
        Text(if (fullWidth) "Fit whole flyer" else "Read at full width")
    }
    Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        if (fullWidth) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Image(image, "Flyer preview", Modifier.fillMaxWidth()
                    .aspectRatio(photo.width.toFloat() / photo.height))
            }
        } else {
            Image(image, "Flyer preview", Modifier.fillMaxSize())
        }
    }
}
