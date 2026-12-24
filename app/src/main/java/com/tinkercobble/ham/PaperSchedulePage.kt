package com.tinkercobble.ham

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tinkercobble.ham.data.CinderFileReference
import com.tinkercobble.ham.data.EventDocuments
import com.tinkercobble.ham.data.IcsImportDraft
import com.tinkercobble.ham.ui.HamViewModel
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun PaperSchedulePage(model: HamViewModel, drafts: List<IcsImportDraft>,
    updateDrafts: (List<IcsImportDraft>) -> Unit, setSaving: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    var calendarId by rememberSaveable { mutableStateOf(model.calendarPreferences.value.defaultId) }
    val calendar = model.selectedWritable(calendarId)
    var chooser by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var status by rememberSaveable { mutableStateOf("") }
    var stopped by rememberSaveable { mutableStateOf(false) }
    val date = remember { DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.getDefault()) }
    BackHandler(saving) { }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Schedule from CinderFile", style = MaterialTheme.typography.headlineMedium)
        if (status.isNotBlank()) Text(status, color = if (stopped) MaterialTheme.colorScheme.error else
            MaterialTheme.colorScheme.onSurface)
        if (drafts.isEmpty()) return@Column
        val link = CinderFileReference.read(drafts.first().description)
        if (link != null) SupportingDocumentLinks(EventDocuments(emptyList(), null, link), model.offline.value)
        OutlinedButton(onClick = { chooser = true }, enabled = !saving) {
            Text(calendar?.let { "Calendar: ${it.name}" } ?: "Choose destination calendar")
        }
        drafts.forEach { draft ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(draft.title, style = MaterialTheme.typography.titleMedium)
                    val last = draft.endExclusive.minusDays(1)
                    Text(if (last == draft.date) date.format(last) else
                        "${date.format(draft.date)} to ${date.format(last)}")
                    Text("All day", style = MaterialTheme.typography.bodySmall)
                    if (!saving) TextButton(onClick = { updateDrafts(drafts - draft) }) { Text("Skip this event") }
                }
            }
        }
        Button(onClick = { confirm = true }, enabled = calendar != null && !saving && !model.loading.value) {
            Text(if (saving) "Saving events…" else "Review and save ${drafts.size} ${if (drafts.size == 1) "event" else "events"}")
        }
    }
    if (chooser) CalendarPicker(model, onDismiss = { chooser = false }, allowHidden = true) {
        calendarId = it
        chooser = false
    }
    if (confirm && calendar != null) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Save these events?") },
        text = { Text("Add ${drafts.size} all-day events to ${calendar.name}. Each event links to the same paper.") },
        confirmButton = { Button(onClick = {
            confirm = false
            saving = true
            setSaving(true)
            stopped = false
            val target = calendar.id
            val batch = drafts
            scope.launch {
                var saved = 0
                var pending = 0
                try {
                    for (draft in batch) {
                        status = "Saving ${saved + pending + 1} of ${batch.size}"
                        var accepted = false
                        var verified = false
                        var detail = "Check that the calendar is still available."
                        model.create(target, draft.date, draft.title, draft.description,
                            done = {}, endExclusive = draft.endExclusive, onResult = { ok, confirmed, message ->
                                accepted = ok
                                verified = confirmed
                                detail = message
                            }).join()
                        if (!accepted) {
                            stopped = true
                            status = "$saved saved, $pending queued. Could not save ${draft.title}. $detail"
                            break
                        }
                        if (verified) saved++ else pending++
                        updateDrafts(batch.drop(saved + pending))
                    }
                    if (!stopped) status = if (pending == 0) "$saved events saved." else
                        "$saved events saved. $pending queued or awaiting confirmation."
                } finally {
                    saving = false
                    setSaving(false)
                }
            }
        }) { Text("Save events") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}
