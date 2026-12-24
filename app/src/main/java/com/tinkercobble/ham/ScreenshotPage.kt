package com.tinkercobble.ham

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tinkercobble.ham.data.HomeAssistantClient
import com.tinkercobble.ham.data.ScreenshotExtraction
import com.tinkercobble.ham.data.ScreenshotOcr
import com.tinkercobble.ham.data.ScreenshotDraft
import com.tinkercobble.ham.data.ScreenshotDraftStore
import com.tinkercobble.ham.data.EventEntryTime
import com.tinkercobble.ham.data.EventImageAttachment
import com.tinkercobble.ham.ui.HamViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import com.tinkercobble.ham.data.CalendarProviderKind
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

@Composable
internal fun ScreenshotPage(model: HamViewModel, uri: Uri?, onCancel: () -> Unit,
    onSaved: () -> Unit, onSettings: () -> Unit, onResumeDraft: () -> Unit) {
    key(uri) { ScreenshotReview(model, uri, onCancel, onSaved, onSettings, onResumeDraft) }
}

@Composable
private fun ScreenshotReview(model: HamViewModel, uri: Uri?, onCancel: () -> Unit,
    onSaved: () -> Unit, onSettings: () -> Unit, onResumeDraft: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember(model.server.value) { HomeAssistantClient(context) }
    val draftStore = remember { ScreenshotDraftStore(context) }
    var image by remember(uri) { mutableStateOf<File?>(null) }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var ocrDone by remember(uri) { mutableStateOf(false) }
    var title by remember(uri) { mutableStateOf("") }
    var date by remember(uri) { mutableStateOf("") }
    var dateChoices by remember(uri) { mutableStateOf<List<LocalDate>>(emptyList()) }
    var savedDates by remember(uri) { mutableStateOf<List<String>>(emptyList()) }
    var dateConfirmed by remember(uri) { mutableStateOf(false) }
    var suggestedEnd by remember(uri) { mutableStateOf(false) }
    var defaultMinutes by remember { mutableStateOf(EventEntryPreferences.defaultMinutes(context)) }
    var allDay by remember(uri) { mutableStateOf(false) }
    var start by remember(uri) { mutableStateOf("") }
    var end by remember(uri) { mutableStateOf("") }
    var venue by remember(uri) { mutableStateOf("") }
    var address by remember(uri) { mutableStateOf("") }
    var locationOpen by remember(uri) { mutableStateOf(false) }
    var description by remember(uri) { mutableStateOf("") }
    var originalText by remember(uri) { mutableStateOf("") }
    var descriptionOpen by remember(uri) { mutableStateOf(false) }
    var warnings by remember(uri) { mutableStateOf<List<String>>(emptyList()) }
    var calendarId by remember(uri) { mutableStateOf(model.calendarPreferences.value.defaultId) }
    var chooser by remember { mutableStateOf(false) }
    var attachmentId by remember(uri) { mutableStateOf<String?>(null) }
    var writeAttempted by remember(uri) { mutableStateOf(false) }
    var keepImage by remember(uri) { mutableStateOf(false) }
    var reviewRetry by remember { mutableStateOf(false) }
    var previousDraft by remember { mutableStateOf<ScreenshotDraft?>(null) }
    var confirmReplacement by remember { mutableStateOf(false) }
    val previousNeedsReview = previousDraft?.let {
        it.writeAttempted || it.attachmentId != null || it.savedDates.isNotEmpty()
    } == true
    val selectedCalendar = model.selectedWritable(calendarId)
    var scanPending by remember(uri) { mutableStateOf(true) }
    var more by remember(uri) { mutableStateOf(false) }
    var showImage by remember(uri) { mutableStateOf(false) }
    var showTitles by remember(uri) { mutableStateOf(false) }
    var timing by remember(uri) { mutableStateOf(false) }
    val titleChoices = remember(originalText) { ScreenshotExtraction.titleChoices(originalText) }

    LaunchedEffect(uri) {
        if (uri != null) {
            working = true
            try {
                image = ScreenshotOcr.copy(context, uri)
                previousDraft = draftStore.load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Could not open image"
            } finally {
                working = false
            }
            return@LaunchedEffect
        }
        val draft = draftStore.load()
        if (draft != null) {
            image = draftStore.image(draft)
            title = draft.title; date = draft.date; start = draft.start; end = draft.end
            allDay = draft.allDay; venue = draft.venue; address = draft.address
            locationOpen = false
            description = draft.description; calendarId = draft.calendarId; attachmentId = draft.attachmentId
            originalText = draft.originalText
            writeAttempted = draft.writeAttempted
            keepImage = draft.keepImage || draft.attachmentId != null
            dateChoices = draft.dateChoices.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            savedDates = draft.savedDates
            suggestedEnd = draft.suggestedEnd
            ocrDone = true
        } else {
            error = "No image draft to resume"
        }
    }

    image?.let { file ->
        DisposableEffect(file) {
            onDispose { if (draftStore.load()?.filename != file.name) file.delete() }
        }
    }

    LaunchedEffect(image, ocrDone, title, date, start, end, allDay, venue, address, description, originalText, calendarId, attachmentId, writeAttempted, dateChoices, savedDates, keepImage) {
        val file = image
        if (ocrDone && file != null && file.isFile) {
            draftStore.save(ScreenshotDraft(file.name, title, date, start, end, allDay,
                venue, address, description, calendarId, attachmentId, writeAttempted,
                dateChoices.map(LocalDate::toString), savedDates, suggestedEnd, originalText, keepImage))
        }
    }

    fun persist(attempted: Boolean = writeAttempted) {
        val file = image ?: return
        draftStore.save(ScreenshotDraft(file.name, title, date, start, end, allDay,
            venue, address, description, calendarId, attachmentId, attempted,
            dateChoices.map(LocalDate::toString), savedDates, suggestedEnd, originalText, keepImage), durable = true)
    }

    fun readImage(replace: ScreenshotDraft?) {
        val file = image ?: return
        working = true
        error = ""
        scope.launch {
            try {
                val suggestion = ScreenshotExtraction.parse(ScreenshotOcr.read(context, file))
                val currentDraft = draftStore.load()
                if (currentDraft != replace) {
                    previousDraft = currentDraft
                    error = "The saved draft changed. Review it before continuing."
                    return@launch
                }
                title = suggestion.title
                calendarId = model.calendarPreferences.value.defaultId
                dateChoices = suggestion.dates.sortedWith(
                    compareBy<LocalDate> { it.isBefore(LocalDate.now()) }.thenBy { it })
                date = dateChoices.firstOrNull()?.toString().orEmpty()
                start = suggestion.start?.toString().orEmpty()
                suggestedEnd = suggestion.start != null && suggestion.end == null
                end = (suggestion.end ?: suggestion.start?.let { EventEntryTime.suggestedEnd(it, defaultMinutes) })?.toString().orEmpty()
                allDay = false
                venue = suggestion.venue
                address = suggestion.address
                locationOpen = false
                description = ""
                originalText = suggestion.description
                warnings = suggestion.warnings
                persist(false)
                replace?.let { draftStore.image(it)?.delete() }
                previousDraft = null
                ocrDone = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "Couldn’t read this image. Try again or enter the details yourself."
            } finally {
                working = false
            }
        }
    }

    // Reading a selected image is local. Replacing another draft still needs a decision.
    LaunchedEffect(image, uri) {
        if (uri != null && image != null && !ocrDone && previousDraft == null && scanPending) {
            scanPending = false
            readImage(null)
        }
    }

    fun save() {
        if (writeAttempted) {
            error = "A previous save needs review. Check the destination calendar or pending changes in Settings before trying again. Your draft is retained."
            return
        }
        val file = image ?: return
        val day = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
        val begins = if (allDay) null else EventEntryTime.parse(start)
        val finishes = if (allDay) null else EventEntryTime.parse(end)
        if (dateChoices.size > 1 && !dateConfirmed) {
            error = "Choose the intended date before saving."
            return
        }
        if (day == null || title.isBlank() || (!allDay && (begins == null || finishes == null || !finishes.isAfter(begins)))) {
            error = "Check the title, date, and time range."
            return
        }
        val source = selectedCalendar ?: run { error = "Choose a writable calendar"; return }
        if (keepImage && model.offline.value) {
            error = "Image storage needs a connection. Turn off Offline or choose to save without the image."
            return
        }
        if ((keepImage || source.provider == CalendarProviderKind.HOME_ASSISTANT) && model.server.value.isBlank()) {
            error = "Connect to Home Assistant in Settings for this destination or optional image storage."
            return
        }
        working = true
        error = ""
        scope.launch {
            try {
                if (keepImage) {
                    val stored = attachmentId ?: client.uploadScreenshot(file).also {
                        attachmentId = it
                        persist(false)
                    }
                    require(client.screenshot(stored).contentEquals(file.readBytes())) {
                        "Stored image read-back differs from the selected image"
                    }
                }
                val details = EventImageAttachment(description.trim(), attachmentId.takeIf { keepImage }).withNotes()
                val location = ScreenshotExtraction.eventLocation(venue, address)
                persist(true)
                writeAttempted = true
                val completed = CompletableDeferred<Triple<Boolean, Boolean, String>>()
                val result: (Boolean, Boolean, String) -> Unit = { accepted, sent, message ->
                    completed.complete(Triple(accepted, sent, message))
                }
                if (allDay) model.create(source.id, day, title, details, location, done = {}, onResult = result)
                else model.createTimed(source.id, day, begins!!.toString(), finishes!!.toString(), title,
                    details, location, done = {}, onResult = result)
                val outcome = completed.await()
                if (!outcome.first) throw IllegalStateException(outcome.third)
                // Accepted includes the canonical encrypted offline/pending queue. Never resubmit it.
                savedDates = (savedDates + date).distinct()
                model.activeAgenda.value = "Calendar"
                model.calendarAnchor.value = day
                val next = dateChoices.firstOrNull { it.toString() !in savedDates }
                if (next != null) {
                    date = next.toString()
                    dateConfirmed = false
                    writeAttempted = false
                    persist(false)
                    error = outcome.third + ". Review the next date before saving another event."
                } else {
                    draftStore.clear()
                    onSaved()
                }
            } catch (e: Exception) {
                error = e.message ?: "Could not save; your reviewed event and image remain here."
            } finally { working = false }
        }
    }

    fun cancel() {
        if (!ocrDone) {
            onCancel()
            return
        }
        if (model.offline.value && !writeAttempted && attachmentId != null) {
            error = "Turn off Offline to remove the uploaded screenshot"
            return
        }
        working = true
        scope.launch {
            try {
                if (!writeAttempted) attachmentId?.let { client.deleteScreenshot(it) }
                draftStore.clear()
                image?.delete()
                onCancel()
            } catch (e: Exception) {
                error = "Could not remove the stored screenshot. Retry Cancel when connected."
            } finally { working = false }
        }
    }

    val currentFile = image
    val parsedDay = remember(date) { runCatching { LocalDate.parse(date) }.getOrNull() }
    val editable = !working && !writeAttempted
    val startTime = EventEntryTime.parse(start)
    val endTime = EventEntryTime.parse(end)
    fun setStart(value: String) {
        start = value
        if (end.isBlank() || suggestedEnd) {
            end = EventEntryTime.parse(value)?.let { EventEntryTime.suggestedEnd(it, defaultMinutes) }?.toString().orEmpty()
            suggestedEnd = end.isNotBlank()
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (ocrDone) "Review event" else "Event from image",
                Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (currentFile != null) TextButton(onClick = { showImage = true }) { Text("View image") }
        }
        if (working) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(if (ocrDone) "Working…" else "Reading on this device…")
        }
        if (!ocrDone) {
            if (currentFile != null) {
                val preview = remember(currentFile) {
                    BitmapFactory.decodeFile(currentFile.path, BitmapFactory.Options().apply { inSampleSize = 4 })
                }
                if (preview != null) Image(preview.asImageBitmap(), "Selected image",
                    Modifier.fillMaxWidth().heightIn(max = 220.dp).clickable { showImage = true })
            }
            if (previousDraft != null) {
                Text(if (previousNeedsReview) "Check your previous import before starting another event."
                    else "You have an unfinished event. Resume it or replace it with this image.")
                TextButton(onClick = onResumeDraft, enabled = !working) { Text("Resume previous draft") }
            }
            if (!working && (previousDraft != null || error.isNotBlank())) {
                Button(onClick = {
                    if (previousDraft == null) readImage(null) else confirmReplacement = true
                }, enabled = image != null && !previousNeedsReview) { Text("Read image") }
                if (previousDraft == null && image != null) TextButton(onClick = { ocrDone = true; error = "" }) {
                    Text("Enter details manually")
                }
            }
            OutlinedButton(onClick = ::cancel, enabled = !working) { Text("Cancel") }
        } else {
            OutlinedTextField(title, { title = it; error = "" }, label = { Text("Event title") },
                modifier = Modifier.fillMaxWidth(), maxLines = 3, enabled = editable)
            if (titleChoices.size > 1 || title.isBlank() && titleChoices.isNotEmpty()) {
                TextButton(onClick = { showTitles = true }, enabled = editable) { Text("Choose a title") }
            }
            if (dateChoices.size > 1) {
                Text("Multiple dates found. Choose the intended date before saving each event.")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    dateChoices.filterNot { it.toString() in savedDates }.take(3).forEach { candidate ->
                        TextButton(onClick = { date = candidate.toString(); dateConfirmed = true }) {
                            Text((if (dateConfirmed && date == candidate.toString()) "Selected: " else "") + readableDate(candidate))
                        }
                    }
                }
            }
            ImageEventRow("Date", parsedDay?.let {
                it.format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu", Locale.getDefault()))
            } ?: "Choose date", editable) {
                val initial = parsedDay ?: LocalDate.now()
                android.app.DatePickerDialog(context, { _, year, month, day ->
                    date = LocalDate.of(year, month + 1, day).toString()
                    dateConfirmed = true
                    error = ""
                }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!allDay) {
                    ImageEventTime("Starts", startTime, Modifier.weight(1f), editable) {
                        setStart(it); error = ""
                    }
                    ImageEventTime(if (suggestedEnd) "Ends · suggested" else "Ends", endTime,
                        Modifier.weight(1f), editable) { end = it; suggestedEnd = false; error = "" }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("All-day", style = MaterialTheme.typography.labelMedium)
                    Switch(checked = allDay, onCheckedChange = { allDay = it; error = "" }, enabled = editable)
                }
            }
            if (!allDay) {
                TextButton(onClick = { timing = !timing }) {
                    Text(if (timing) "Hide time options" else "Time options")
                }
                if (timing && editable) {
                    EventTimeField(start, ::setStart, "Starts", Modifier.fillMaxWidth())
                    EventTimeField(end, { end = it; suggestedEnd = false }, "Ends", Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        listOf(15, 30, 60, 120).forEach { minutes ->
                            TextButton(onClick = {
                                end = startTime?.let { EventEntryTime.suggestedEnd(it, minutes) }?.toString().orEmpty()
                                suggestedEnd = end.isNotBlank()
                            }, enabled = editable && startTime != null) {
                                Text(when (minutes) { 60 -> "1 hour"; 120 -> "2 hours"; else -> "$minutes min" })
                            }
                        }
                    }
                    TextButton(onClick = {
                        defaultMinutes = listOf(15, 30, 60, 120).let { options ->
                            options[(options.indexOf(defaultMinutes) + 1) % options.size]
                        }
                        EventEntryPreferences.setDefaultMinutes(context, defaultMinutes)
                    }) { Text("Default duration for new events: $defaultMinutes min · Change") }
                }
            }
            val place = ScreenshotExtraction.eventLocation(venue, address)
            ImageEventRow("Location", place.ifBlank { "Add location" }, editable) {
                locationOpen = !locationOpen
            }
            if (locationOpen && editable) {
                OutlinedTextField(venue, { venue = it }, label = { Text("Venue (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(address, { address = it }, label = { Text("Address (optional)") },
                    modifier = Modifier.fillMaxWidth())
                AddressCheck(address, model.offline.value, onMatch = { address = it })
                if (address.isNotBlank()) TextButton(onClick = {
                    val query = Uri.encode(address)
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))) }
                        .onFailure { error = "No map app is available." }
                }) { Text("Maps") }
            }
            ImageEventRow("Calendar", selectedCalendar?.name ?: "Choose calendar", editable) {
                chooser = true
            }
            ScreenshotExtraction.reviewWarnings(warnings, date, start, allDay).forEach {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (keepImage) Text("The original image will be saved to Home Assistant.",
                style = MaterialTheme.typography.bodySmall)
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            if (writeAttempted) {
                Text("Save needs review. Your draft is retained; ${BuildConfig.APP_NAME} will not automatically submit it again.")
                TextButton(onClick = { reviewRetry = true }, enabled = !working) { Text("I checked the save result") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = ::cancel, enabled = !working) { Text("Cancel") }
                Button(onClick = { save() }, modifier = Modifier.weight(1f), enabled = editable &&
                    selectedCalendar != null) { Text("Save Event") }
            }
            if (keepImage || selectedCalendar?.provider == CalendarProviderKind.HOME_ASSISTANT || writeAttempted) {
                TextButton(onClick = { persist(); onSettings() }, enabled = !working) {
                    Text(if (writeAttempted) "Review pending changes in Settings" else "Home Assistant settings")
                }
            }
            TextButton(onClick = { more = !more }) {
                Text(if (more) "Hide options" else "More options · Notes and image")
            }
            if (more && editable) {
                TextButton(onClick = { descriptionOpen = !descriptionOpen }) {
                    Text(if (descriptionOpen) "Hide notes" else "Add or edit notes")
                }
                if (descriptionOpen) {
                    OutlinedTextField(description, { description = it },
                        label = { Text("Event notes (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    if (originalText.isNotBlank()) {
                        Text("Text read from the image", style = MaterialTheme.typography.labelMedium)
                        Text(originalText, style = MaterialTheme.typography.bodySmall)
                        if (description.isBlank()) TextButton(onClick = { description = originalText }) {
                            Text("Use extracted text as notes")
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = keepImage, onCheckedChange = { keepImage = it },
                        enabled = editable && attachmentId == null)
                    Text("Keep original image in Home Assistant", Modifier.weight(1f))
                }
                if (!keepImage) Text("The original stays on this phone while you review.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        if (!ocrDone && error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    }
    if (showImage && currentFile != null) ReviewImage(currentFile) { showImage = false }
    if (showTitles) AlertDialog(onDismissRequest = { showTitles = false }, title = { Text("Choose a title") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            titleChoices.forEach { line ->
                TextButton(onClick = { title = line; showTitles = false; error = "" }, modifier = Modifier.fillMaxWidth()) {
                    Text(line, modifier = Modifier.fillMaxWidth())
                }
            }
        } }, confirmButton = { TextButton(onClick = { showTitles = false }) { Text("Close") } })
    if (confirmReplacement) AlertDialog(onDismissRequest = { confirmReplacement = false },
        title = { Text("Replace the previous draft?") },
        text = { Text("${BuildConfig.APP_NAME} will replace the unfinished draft after it reads your new image.") },
        confirmButton = { TextButton(onClick = {
            confirmReplacement = false
            readImage(previousDraft)
        }) { Text("Read new image") } },
        dismissButton = { TextButton(onClick = { confirmReplacement = false }) { Text("Keep previous draft") } })
    if (chooser) CalendarPicker(model, onDismiss = { chooser = false }) { calendarId = it; chooser = false }
    if (reviewRetry) AlertDialog(onDismissRequest = { reviewRetry = false },
        title = { Text("Review before retrying") },
        text = { Text("Check the destination calendar and ${BuildConfig.APP_NAME}'s pending changes in Settings. Retry only if this event is absent and no pending request will create it. An uncertain save may already have succeeded.") },
        confirmButton = { TextButton(onClick = {
            writeAttempted = false
            persist(false)
            reviewRetry = false
            error = "Review the details, then tap Save Event to retry."
        }) { Text("No event or pending request — allow retry") } },
        dismissButton = { TextButton(onClick = { reviewRetry = false }) { Text("Keep draft without retrying") } })
}

@Composable
private fun ImageEventRow(label: String, value: String, enabled: Boolean, action: () -> Unit) {
    OutlinedCard(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(value, style = MaterialTheme.typography.bodyLarge)
            }
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ImageEventTime(label: String, time: LocalTime?, modifier: Modifier, enabled: Boolean,
    onChange: (String) -> Unit) {
    val context = LocalContext.current
    OutlinedCard(onClick = {
        val initial = time ?: LocalTime.of(9, 0)
        android.app.TimePickerDialog(context, { _, h, m -> onChange(LocalTime.of(h, m).toString()) },
            initial.hour, initial.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
    }, enabled = enabled, modifier = modifier) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(time?.let { EventEntryTime.display(it) } ?: "Set time", style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ReviewImage(file: File, close: () -> Unit) {
    val bitmap = androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, file) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth < 1 || bounds.outHeight < 1) null else {
                val scale = ScreenshotOcr.sampleSize(bounds.outWidth, bounds.outHeight, 6_000_000, 4800)
                BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = scale })
            }
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                TextButton(onClick = close) { Text("Close image") }
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    bitmap.value?.let { ZoomableDocumentImage(it) } ?: Text("Loading image…")
                }
            }
        }
    }
}
