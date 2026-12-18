package com.tinkercobble.ham.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tinkercobble.ham.data.DavAccount
import com.tinkercobble.ham.data.DavAccountSummary
import com.tinkercobble.ham.data.DavAccounts
import com.tinkercobble.ham.data.DavConflictException
import com.tinkercobble.ham.data.DavConnection
import com.tinkercobble.ham.data.DavKind
import com.tinkercobble.ham.data.DavMutations
import com.tinkercobble.ham.data.DavTaskPayload
import com.tinkercobble.ham.data.DavTasks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

@Composable
internal fun SetupInfo(title: String, instructions: String) {
    var open by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val painter = remember(ink) {
        object : Painter() {
            override val intrinsicSize = Size(24f, 24f)
            override fun DrawScope.onDraw() {
                val unit = size.minDimension / 24f
                drawCircle(ink, 9 * unit, style = Stroke(1.7f * unit))
                drawCircle(ink, unit, Offset(12 * unit, 8 * unit))
                drawLine(ink, Offset(12 * unit, 11 * unit), Offset(12 * unit, 16 * unit),
                    strokeWidth = 1.8f * unit, cap = StrokeCap.Round)
            }
        }
    }
    IconButton(onClick = { open = true }) { Icon(painter, contentDescription = title) }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text(title) },
        text = { Text(instructions, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Done") } })
}

private const val TASK_HELP = "1. Connect to your VPN if your Nextcloud needs one.\n\n" +
    "2. If you haven’t already connected Nextcloud, open Settings → Connections → Add calendar. " +
    "Choose CalDAV and enter your HTTPS address, username and Nextcloud app password. " +
    "Create an app password in Nextcloud under Personal settings → Security.\n\n" +
    "3. In Tasks, tap Set up Nextcloud tasks. Pick the account and create CinderDiem Tasks, or choose an existing task list. " +
    "On your other devices, choose the same account and list.\n\n" +
    "Tasks in the Nextcloud list sync when you open Tasks or tap Refresh. You can edit the shared list while online. " +
    "Tasks under On this device stay on that device."

internal class NextcloudTasksState(context: Context, private val scope: CoroutineScope) {
    private val store = DavAccounts(context)
    private val prefs = context.getSharedPreferences("nextcloud-task-list", Context.MODE_PRIVATE)
    var accountId by mutableStateOf(prefs.getString("account", null))
        private set
    private var listId by mutableStateOf(prefs.getString("list", null))
    var list by mutableStateOf<DavConnection.DiscoveredCalendar?>(null)
        private set
    var snapshot by mutableStateOf<DavTasks.Snapshot?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf("")
        private set

    private fun account(id: String) = store.account(id) ?: error("The calendar account was disconnected")
    private fun save(account: DavAccount?, desired: DavConnection.DiscoveredCalendar?, found: DavTasks.Snapshot?) {
        val id = if (account != null && desired != null) DavConnection.source(account, desired).id else null
        check(prefs.edit().putString("account", account?.id).putString("list", id).commit())
        listId = id
        accountId = account?.id
        list = desired
        snapshot = found
    }

    private suspend fun refreshList(account: DavAccount, desired: DavConnection.DiscoveredCalendar) {
        val data = withContext(Dispatchers.IO) { DavTasks.read(account, desired) }
        list = desired
        snapshot = data
    }

    private suspend fun guarded(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = ""
        try { block() }
        catch (e: CancellationException) { throw e }
        catch (_: DavConflictException) {
            message = "The task changed on the server. Close the edit and refresh before trying again."
        } catch (_: Exception) {
            message = "Could not sync with Nextcloud. Check the connection and list access, then retry."
        } finally { busy = false }
    }

    fun locate(id: String, onFound: (List<DavConnection.DiscoveredCalendar>) -> Unit) = scope.launch {
        guarded { onFound(withContext(Dispatchers.IO) { DavTasks.lists(account(id)) }) }
    }

    fun select(id: String, desired: DavConnection.DiscoveredCalendar?, onDone: () -> Unit) = scope.launch {
        guarded {
            val (account, target, found) = withContext(Dispatchers.IO) {
                val account = account(id)
                val target = desired ?: DavTasks.createList(account)
                Triple(account, target, DavTasks.read(account, target))
            }
            save(account, target, found)
            onDone()
        }
    }

    fun disconnect() = scope.launch { guarded { save(null, null, null) } }

    suspend fun refresh() {
        val id = accountId ?: return
        val chosen = listId ?: return
        guarded {
            val (account, desired) = withContext(Dispatchers.IO) {
                val account = account(id)
                val desired = DavTasks.lists(account).singleOrNull { DavConnection.source(account, it).id == chosen }
                    ?: error("Task list is no longer available")
                account to desired
            }
            refreshList(account, desired)
        }
    }

    fun refreshNow() = scope.launch { refresh() }

    fun write(item: DavTasks.Item?, id: UUID, title: String, notes: String,
        completed: Boolean, remove: Boolean = false, onSaved: () -> Unit = {}) = scope.launch {
        val active = accountId ?: return@launch
        val target = list ?: return@launch
        guarded {
            val account = withContext(Dispatchers.IO) {
                val account = account(active)
                when {
                    item == null -> {
                        val payload = DavTaskPayload.create(id, title, notes, Instant.now())
                        try { DavMutations.create(account, target, id, payload) }
                        catch (e: DavConflictException) {
                            val existing = DavTasks.read(account, target).items.singleOrNull { it.task.uid == id.toString() }
                            if (existing?.task != DavTaskPayload.read(payload)) throw e
                        }
                    }
                    remove -> {
                        check(item.task.editable)
                        DavMutations.delete(account, target, item.url, checkNotNull(item.etag))
                    }
                    else -> {
                        val changed = DavTaskPayload.update(item.payload, item.task, title, notes, completed, Instant.now())
                        DavMutations.update(account, target, item.url, checkNotNull(item.etag), changed)
                    }
                }
                account
            }
            onSaved()
            refreshList(account, target)
        }
    }
}

@Composable
internal fun rememberNextcloudTasks(accounts: List<DavAccountSummary>, offline: Boolean): NextcloudTasksState {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val state = remember(context, scope) { NextcloudTasksState(context, scope) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val selected = state.accountId
    val available = accounts.any { it.id == selected }
    LaunchedEffect(state, lifecycle, selected, offline, available) {
        if (!offline && available) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                state.refresh()
                delay(60_000)
            }
        }
    }
    return state
}

private class TaskEditor(val item: DavTasks.Item? = null, val id: UUID = UUID.randomUUID())

@Composable
internal fun NextcloudTasksSection(state: NextcloudTasksState, accounts: List<DavAccountSummary>,
    offline: Boolean, openSetup: () -> Unit, render: @Composable (LazyListScope.() -> Unit) -> Unit) {
    var choose by remember { mutableStateOf(false) }
    var account by remember { mutableStateOf<String?>(null) }
    var choices by remember { mutableStateOf<List<DavConnection.DiscoveredCalendar>?>(null) }
    var editor by remember { mutableStateOf<TaskEditor?>(null) }
    var deletion by remember { mutableStateOf<DavTasks.Item?>(null) }
    val configured = accounts.filter { it.kind == DavKind.CALDAV }
    val connected = configured.any { it.id == state.accountId }
    val list = state.list.takeIf { connected }
    val snapshot = state.snapshot.takeIf { connected }
    val enabled = connected && !offline && !state.busy
    render {
        item("nextcloud-tasks-header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Nextcloud tasks", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                SetupInfo("Set up Nextcloud tasks", TASK_HELP)
            }
            if (offline) Text("Nextcloud tasks need a connection. Turn off Offline to sync.")
            if (list != null) {
                Text(list.name)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (list.canCreate) Button(enabled = enabled, onClick = { editor = TaskEditor() }) {
                        Text("Add shared task")
                    }
                    OutlinedButton(enabled = enabled, onClick = { state.refreshNow() }) { Text("Refresh") }
                }
            }
            TextButton(enabled = !offline && !state.busy, onClick = {
                if (configured.isEmpty()) openSetup()
                else {
                    account = null
                    choices = null
                    choose = true
                }
            }) { Text(if (list == null) "Set up Nextcloud tasks" else "Change task list") }
            if (state.busy) Text("Syncing with Nextcloud…")
            if (state.message.isNotBlank()) Text(state.message, color = MaterialTheme.colorScheme.error)
            if (snapshot != null && snapshot.unreadable > 0)
                Text("${snapshot.unreadable} task records could not be displayed.")
            if (snapshot?.items?.isEmpty() == true) Text("No tasks in this list.")
        }
        items(snapshot?.items.orEmpty().sortedWith(compareBy({ it.task.completed }, { it.task.title.lowercase() })),
            key = { "nextcloud-${it.url}" }) { row ->
            val canEdit = row.task.editable && row.etag != null && list?.canUpdate == true
            val canDelete = row.task.editable && row.etag != null && list?.canDelete == true
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = row.task.completed, enabled = enabled && canEdit,
                            onCheckedChange = { state.write(row, UUID.randomUUID(), row.task.title, row.task.notes, it) })
                        Text(row.task.title, Modifier.weight(1f))
                    }
                    if (row.task.notes.isNotBlank()) Text(row.task.notes)
                    Row {
                        if (canEdit) TextButton(enabled = enabled, onClick = { editor = TaskEditor(row) }) { Text("Edit") }
                        if (canDelete) TextButton(enabled = enabled, onClick = { deletion = row }) { Text("Remove") }
                    }
                }
            }
        }
    }
    if (choose) AlertDialog(onDismissRequest = { if (!state.busy) choose = false },
        title = { Text("Choose a Nextcloud task list") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val selected = account
                val available = choices
                if (selected == null || available == null) configured.forEach { profile ->
                    TextButton(enabled = !state.busy && !offline, onClick = {
                        account = profile.id
                        state.locate(profile.id) { choices = it }
                    }) { Text(profile.username) }
                } else {
                    available.forEach { candidate ->
                        TextButton(enabled = !state.busy && !offline, onClick = {
                            state.select(selected, candidate) { choose = false }
                        }) { Text(candidate.name) }
                    }
                    TextButton(enabled = !state.busy && !offline, onClick = {
                        state.select(selected, null) { choose = false }
                    }) { Text("Create or use CinderDiem Tasks") }
                    TextButton(enabled = !state.busy, onClick = { account = null; choices = null }) { Text("Choose another account") }
                }
                if (state.message.isNotBlank()) Text(state.message, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(enabled = !state.busy, onClick = { choose = false }) { Text("Close") } },
        dismissButton = {
            if (state.accountId != null) TextButton(enabled = !state.busy, onClick = {
                state.disconnect()
                choose = false
            }) { Text("Disconnect list") }
        })
    editor?.let { draft ->
        var title by remember(draft) { mutableStateOf(draft.item?.task?.title.orEmpty()) }
        var notes by remember(draft) { mutableStateOf(draft.item?.task?.notes.orEmpty()) }
        AlertDialog(onDismissRequest = { if (!state.busy) editor = null },
            title = { Text(if (draft.item == null) "Add shared task" else "Edit shared task") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(title, { title = it.take(200) }, label = { Text("Task") }, singleLine = true)
                OutlinedTextField(notes, { notes = it.take(2000) }, label = { Text("Notes") })
                if (state.message.isNotBlank()) Text(state.message, color = MaterialTheme.colorScheme.error)
            } },
            confirmButton = { Button(enabled = enabled && title.isNotBlank(), onClick = {
                state.write(draft.item, draft.id, title.trim(), notes, draft.item?.task?.completed == true) { editor = null }
            }) { Text("Save") } },
            dismissButton = { TextButton(enabled = !state.busy, onClick = { editor = null }) { Text("Cancel") } })
    }
    deletion?.let { item ->
        AlertDialog(onDismissRequest = { if (!state.busy) deletion = null },
            title = { Text("Remove shared task?") },
            text = { Text(state.message.ifBlank { "Nextcloud will remove this task for every device using the list." }) },
            confirmButton = { Button(enabled = enabled, onClick = {
                state.write(item, UUID.randomUUID(), "", "", false, remove = true) { deletion = null }
            }) { Text("Remove") } },
            dismissButton = { TextButton(enabled = !state.busy, onClick = { deletion = null }) { Text("Cancel") } })
    }
}
