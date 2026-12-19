package com.tinkercobble.ham.ui

import android.content.Context
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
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
    "3. In Tasks, tap Set up Nextcloud tasks or Manage task lists. Choose the lists you want, or tap Select all, then Save lists. " +
    "On your other devices, choose the same account and lists.\n\n" +
    "Tap Add shared task under the list you want. Shared lists sync when you open Tasks or tap Refresh. " +
    "Tasks under On this device stay on that device."

internal data class ListedTasks(
    val id: String,
    val accountId: String,
    val collection: DavConnection.DiscoveredCalendar,
    val snapshot: DavTasks.Snapshot?,
    val failed: Boolean = false
)

internal class NextcloudTasksState(context: Context, private val scope: CoroutineScope) {
    private val store = DavAccounts(context)
    private val prefs = context.getSharedPreferences("nextcloud-task-list", Context.MODE_PRIVATE)
    var selected by mutableStateOf(prefs.getStringSet("lists", null)?.toSet()
        ?: setOfNotNull(prefs.getString("list", null)))
        private set
    var lists by mutableStateOf(emptyList<ListedTasks>())
        private set
    var unavailable by mutableStateOf(0)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf("")
        private set

    private fun account(id: String) = store.account(id) ?: error("The calendar account was disconnected")

    fun selectedFor(id: String) = selected.filter { it.startsWith("dav:$id:") }.toSet()

    private fun save(next: Set<String>) {
        check(prefs.edit().putStringSet("lists", next).remove("account").remove("list").commit())
        selected = next
        lists = lists.filter { it.id in next }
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

    private fun discover(account: DavAccount) = DavTasks.lists(account).associateBy { DavConnection.source(account, it).id }

    fun locate(id: String, onFound: (Map<String, DavConnection.DiscoveredCalendar>) -> Unit) = scope.launch {
        guarded { onFound(withContext(Dispatchers.IO) { discover(account(id)) }) }
    }

    fun select(id: String, offered: Set<String>, checked: Set<String>, accounts: Set<String>,
        onDone: () -> Unit) = scope.launch {
        guarded {
            save((selected - (offered intersect selectedFor(id))) + (checked intersect offered))
            onDone()
            reload(accounts)
        }
    }

    fun createList(id: String, onFound: (String, DavConnection.DiscoveredCalendar) -> Unit) = scope.launch {
        guarded {
            val (key, list) = withContext(Dispatchers.IO) {
                val account = account(id)
                val list = DavTasks.createList(account)
                DavConnection.source(account, list).id to list
            }
            onFound(key, list)
        }
    }

    private suspend fun read(account: DavAccount, id: String, list: DavConnection.DiscoveredCalendar,
        previous: ListedTasks?): ListedTasks = try {
        ListedTasks(id, account.id, list, DavTasks.read(account, list))
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        ListedTasks(id, account.id, list, previous?.snapshot, failed = true)
    }

    private suspend fun reload(accounts: Set<String>) {
        val previous = lists.associateBy { it.id }
        val chosen = accounts.associateWith(::selectedFor).filterValues { it.isNotEmpty() }
        val refreshed = withContext(Dispatchers.IO) {
            val requests = Semaphore(4)
            coroutineScope {
                chosen.map { (id, ids) ->
                    async {
                        try {
                            val account = account(id)
                            val discovered = requests.withPermit { discover(account) }
                            ids.mapNotNull { key ->
                                discovered[key]?.let { list ->
                                    async { requests.withPermit { read(account, key, list, previous[key]) } }
                                }
                            }.awaitAll()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            ids.mapNotNull { previous[it]?.copy(failed = true) }
                        }
                    }
                }.awaitAll().flatten()
            }
        }
        lists = refreshed.sortedWith(compareBy({ it.collection.name.lowercase() }, { it.id }))
        unavailable = selected.size - refreshed.size
    }

    suspend fun refresh(accounts: Set<String>) {
        if (selected.isNotEmpty()) guarded { reload(accounts) }
    }

    fun refreshNow(accounts: Set<String>) = scope.launch { refresh(accounts) }

    fun write(listId: String, item: DavTasks.Item?, id: UUID, title: String, notes: String,
        completed: Boolean, remove: Boolean = false, onSaved: () -> Unit = {}) = scope.launch {
        val list = lists.singleOrNull { it.id == listId && !it.failed } ?: return@launch
        val target = list.collection
        guarded {
            val account = withContext(Dispatchers.IO) {
                val account = account(list.accountId)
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
            val updated = withContext(Dispatchers.IO) { read(account, list.id, target, list) }
            lists = lists.map { if (it.id == updated.id) updated else it }
        }
    }
}

@Composable
internal fun rememberNextcloudTasks(accounts: List<DavAccountSummary>, offline: Boolean): NextcloudTasksState {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val state = remember(context, scope) { NextcloudTasksState(context, scope) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val connected = accounts.filter { it.kind == DavKind.CALDAV }.map { it.id }.toSet()
    LaunchedEffect(state, lifecycle, offline, connected) {
        if (!offline && connected.isNotEmpty()) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                state.refresh(connected)
                delay(60_000)
            }
        }
    }
    return state
}

private class TaskEditor(val list: ListedTasks, val item: DavTasks.Item? = null, val id: UUID = UUID.randomUUID())

@Composable
internal fun NextcloudTasksSection(state: NextcloudTasksState, accounts: List<DavAccountSummary>,
    offline: Boolean, openSetup: () -> Unit, render: @Composable (LazyListScope.() -> Unit) -> Unit) {
    var choose by remember { mutableStateOf(false) }
    var account by remember { mutableStateOf<String?>(null) }
    var choices by remember { mutableStateOf<Map<String, DavConnection.DiscoveredCalendar>?>(null) }
    var checked by remember { mutableStateOf(emptySet<String>()) }
    var editor by remember { mutableStateOf<TaskEditor?>(null) }
    var deletion by remember { mutableStateOf<Pair<ListedTasks, DavTasks.Item>?>(null) }
    val configured = accounts.filter { it.kind == DavKind.CALDAV }
    val connected = configured.map { it.id }.toSet()
    val enabled = !offline && !state.busy
    val openAccount: (String) -> Unit = { id ->
        account = id
        choices = null
        state.locate(id) { available ->
            choices = available
            checked = state.selectedFor(id) intersect available.keys
        }
    }
    render {
        item("nextcloud-tasks-header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Nextcloud tasks", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                SetupInfo("Set up Nextcloud tasks", TASK_HELP)
            }
            if (offline) Text("Nextcloud tasks need a connection. Turn off Offline to sync.")
            TextButton(enabled = enabled, onClick = {
                if (configured.isEmpty()) openSetup()
                else {
                    account = null
                    choices = null
                    choose = true
                    configured.singleOrNull()?.let { openAccount(it.id) }
                }
            }) { Text(if (state.selected.isEmpty()) "Set up Nextcloud tasks" else "Manage task lists") }
            if (state.selected.isNotEmpty())
                OutlinedButton(enabled = enabled && connected.isNotEmpty(), onClick = { state.refreshNow(connected) }) {
                    Text("Refresh")
                }
            if (state.busy) Text("Syncing with Nextcloud…")
            if (state.message.isNotBlank()) Text(state.message, color = MaterialTheme.colorScheme.error)
            if (state.unavailable > 0)
                Text("Some selected lists are unavailable. Check their accounts or tap Refresh.")
        }
        state.lists.filter { it.accountId in connected }.forEach { list ->
            val snapshot = list.snapshot
            val ready = enabled && !list.failed
            item(key = list.id) {
                Column {
                    Text(list.collection.name, style = MaterialTheme.typography.titleMedium)
                    if (configured.size > 1) configured.find { it.id == list.accountId }?.let { Text(it.username) }
                    if (list.failed) Text("This list could not refresh. Tap Refresh to retry.")
                    if (list.collection.canCreate) Button(enabled = ready, onClick = { editor = TaskEditor(list) }) {
                        Text("Add shared task")
                    }
                    if (snapshot != null && snapshot.unreadable > 0)
                        Text("${snapshot.unreadable} task records could not be displayed.")
                    if (snapshot?.items?.isEmpty() == true) Text("No tasks in this list.")
                }
            }
            items(snapshot?.items.orEmpty().sortedWith(compareBy({ it.task.completed }, { it.task.title.lowercase() })),
                key = { "${list.id}|${it.url}" }) { row ->
                val canEdit = row.task.editable && row.etag != null && list.collection.canUpdate
                val canDelete = row.task.editable && row.etag != null && list.collection.canDelete
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = row.task.completed, enabled = ready && canEdit,
                                onCheckedChange = { state.write(list.id, row, UUID.randomUUID(), row.task.title, row.task.notes, it) })
                            Text(row.task.title, Modifier.weight(1f))
                        }
                        if (row.task.notes.isNotBlank()) Text(row.task.notes)
                        Row {
                            if (canEdit) TextButton(enabled = ready, onClick = { editor = TaskEditor(list, row) }) { Text("Edit") }
                            if (canDelete) TextButton(enabled = ready, onClick = { deletion = list to row }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
    if (choose) AlertDialog(onDismissRequest = { if (!state.busy) choose = false },
        title = { Text("Choose Nextcloud task lists") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val selected = account
                val available = choices
                if (selected == null || available == null) configured.forEach { profile ->
                    TextButton(enabled = enabled, onClick = { openAccount(profile.id) }) { Text(profile.username) }
                } else {
                    if (available.isNotEmpty()) {
                        Text("${checked.size} of ${available.size} selected")
                        Row {
                            TextButton(enabled = enabled && checked.size != available.size,
                                onClick = { checked = available.keys.toSet() }) { Text("Select all") }
                            TextButton(enabled = enabled && checked.isNotEmpty(),
                                onClick = { checked = emptySet() }) { Text("Deselect all") }
                        }
                    } else Text("This account has no task lists yet.")
                    available.entries.sortedBy { it.value.name.lowercase() }.forEach { (id, candidate) ->
                        Row(Modifier.fillMaxWidth().toggleable(value = id in checked, enabled = enabled,
                            role = Role.Checkbox, onValueChange = { checked = if (it) checked + id else checked - id }),
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = id in checked, onCheckedChange = null, enabled = enabled,
                                modifier = Modifier.padding(12.dp))
                            Text(candidate.name + if (candidate.canCreate) "" else " · No new tasks")
                        }
                    }
                    TextButton(enabled = enabled, onClick = {
                        state.createList(selected) { id, list ->
                            choices = available + (id to list)
                            checked = checked + id
                        }
                    }) { Text("Create or use CinderDiem Tasks") }
                    if (configured.size > 1) TextButton(enabled = enabled, onClick = { account = null; choices = null }) {
                        Text("Choose another account")
                    }
                }
                if (state.busy && choices == null) Text("Loading task lists…")
                if (state.message.isNotBlank()) Text(state.message, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            val id = account
            val available = choices
            if (id != null && available != null)
                Button(enabled = enabled, onClick = {
                    state.select(id, available.keys, checked, connected) { choose = false }
                }) { Text("Save lists") }
        },
        dismissButton = { TextButton(enabled = !state.busy, onClick = { choose = false }) { Text("Cancel") } })
    editor?.let { draft ->
        var title by remember(draft) { mutableStateOf(draft.item?.task?.title.orEmpty()) }
        var notes by remember(draft) { mutableStateOf(draft.item?.task?.notes.orEmpty()) }
        AlertDialog(onDismissRequest = { if (!state.busy) editor = null },
            title = { Text(if (draft.item == null) "Add shared task" else "Edit shared task") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(draft.list.collection.name, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(title, { title = it.take(200) }, label = { Text("Task") }, singleLine = true)
                OutlinedTextField(notes, { notes = it.take(2000) }, label = { Text("Notes") })
                if (state.message.isNotBlank()) Text(state.message, color = MaterialTheme.colorScheme.error)
            } },
            confirmButton = { Button(enabled = enabled && title.isNotBlank() &&
                state.lists.any { it.id == draft.list.id && !it.failed && it.accountId in connected }, onClick = {
                state.write(draft.list.id, draft.item, draft.id, title.trim(), notes, draft.item?.task?.completed == true) {
                    editor = null
                }
            }) { Text("Save") } },
            dismissButton = { TextButton(enabled = !state.busy, onClick = { editor = null }) { Text("Cancel") } })
    }
    deletion?.let { (list, item) ->
        AlertDialog(onDismissRequest = { if (!state.busy) deletion = null },
            title = { Text("Remove shared task?") },
            text = { Text(state.message.ifBlank { "Nextcloud will remove this task for every device using the list." }) },
            confirmButton = { Button(enabled = enabled &&
                state.lists.any { it.id == list.id && !it.failed && it.accountId in connected }, onClick = {
                state.write(list.id, item, UUID.randomUUID(), "", "", false, remove = true) { deletion = null }
            }) { Text("Remove") } },
            dismissButton = { TextButton(enabled = !state.busy, onClick = { deletion = null }) { Text("Cancel") } })
    }
}
