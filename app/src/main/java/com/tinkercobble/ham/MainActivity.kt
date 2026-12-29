package com.tinkercobble.ham

import android.os.Bundle
import com.tinkercobble.ham.data.EventEntryTime
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import com.tinkercobble.ham.data.OfflineMode
import com.tinkercobble.ham.data.MonthAgenda
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import com.tinkercobble.ham.auth.HomeAssistantAuth
import com.tinkercobble.ham.auth.ConnectionPolicy
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.RepeatFrequency
import com.tinkercobble.ham.data.RepeatSpec
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.CalendarReadDiagnostic
import com.tinkercobble.ham.data.CalendarReadDiagnosticStore
import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.CalendarSelection
import com.tinkercobble.ham.data.CalendarView
import com.tinkercobble.ham.data.MonthLayout
import com.tinkercobble.ham.data.CalendarDisplay
import com.tinkercobble.ham.data.WeekStart
import com.tinkercobble.ham.data.EventGroups
import com.tinkercobble.ham.data.DavKind
import com.tinkercobble.ham.data.DavOperation
import com.tinkercobble.ham.data.DavPendingState
import com.tinkercobble.ham.data.DavConnection
import com.tinkercobble.ham.data.DateRange
import com.tinkercobble.ham.data.IcsSingleEventExport
import com.tinkercobble.ham.data.IcsDayExport
import com.tinkercobble.ham.data.IcsSingleEventImport
import com.tinkercobble.ham.data.IcsImportDraft
import com.tinkercobble.ham.data.EventCopyDraft
import com.tinkercobble.ham.data.FindTime
import com.tinkercobble.ham.data.SchedulingConflicts
import com.tinkercobble.ham.data.ConflictKind
import com.tinkercobble.ham.data.EventTemplate
import com.tinkercobble.ham.data.EventTemplateStore
import com.tinkercobble.ham.data.QuickAddDraft
import com.tinkercobble.ham.data.QuickAddDraftStore
import com.tinkercobble.ham.data.AddressVerification
import com.tinkercobble.ham.data.EventDocuments
import com.tinkercobble.ham.data.CinderFileReference
import com.tinkercobble.ham.data.EventImageAttachment
import com.tinkercobble.ham.data.ScreenshotExtraction
import com.tinkercobble.ham.data.LocalTask
import com.tinkercobble.ham.data.LocalTaskStore
import com.tinkercobble.ham.ui.NextcloudTasksSection
import com.tinkercobble.ham.ui.SetupInfo
import com.tinkercobble.ham.ui.rememberNextcloudTasks
import com.tinkercobble.ham.data.AndroidCalendarProvider
import com.tinkercobble.ham.data.AndroidReminder
import com.tinkercobble.ham.data.AndroidReminders
import com.tinkercobble.ham.data.LocalReminderPlanner
import com.tinkercobble.ham.data.LocalReminderRecord
import com.tinkercobble.ham.data.LocalReminderStore
import com.tinkercobble.ham.data.LocalReminderWhen
import com.tinkercobble.ham.data.PinnedReminderText
import com.tinkercobble.ham.ui.HamViewModel
import com.tinkercobble.ham.ui.CalendarVisibilityPane
import com.tinkercobble.ham.ui.MonthGridWeek
import com.tinkercobble.ham.ui.MonthWeekdays
import com.tinkercobble.ham.ui.WallCalendarOptions
import com.tinkercobble.ham.ui.WallCalendarPage
import com.tinkercobble.ham.ui.calendarColor
import com.tinkercobble.ham.ui.HamTheme
import com.tinkercobble.ham.ui.LocalBackupPage
import com.tinkercobble.ham.ui.PreferenceSyncPage
import com.tinkercobble.ham.updates.AvailableUpdate
import com.tinkercobble.ham.updates.UpdateService
import com.tinkercobble.ham.updates.AutoUpdateScheduler
import com.tinkercobble.ham.updates.UpdateSessionGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class MainActivity : ComponentActivity() {
    private var calendarIntent by mutableStateOf<Intent?>(null)
    private var sharedScreenshot by mutableStateOf<Uri?>(null)
    private var paperDraft by mutableStateOf<EventCopyRequest?>(null)
    private var paperSchedule by mutableStateOf<List<IcsImportDraft>?>(null)
    private var openPinnedId by mutableStateOf<String?>(null)
    private var widgetNavigation by mutableStateOf<CalendarWidgetNavigation?>(null)
    private fun acceptReminder(incoming: Intent?) {
        if (incoming?.action == "com.tinkercobble.ham.OPEN_PINNED_REMINDER")
            openPinnedId = incoming.getStringExtra(LocalReminderAlarms.EXTRA_ID)
    }
    private fun acceptShare(incoming: Intent?) {
        if (incoming != null && CalendarInput.accepts(incoming)) {
            calendarIntent = incoming
            return
        }
        incoming?.let(CinderFileReference::schedule)?.let { paperSchedule = it }
        incoming?.let(CinderFileReference::draft)?.let { draft ->
            paperDraft = EventCopyRequest(UUID.randomUUID(), draft, null, "CinderFile")
        }
        if (incoming?.action == Intent.ACTION_SEND && incoming.type?.startsWith("image/") == true)
            sharedScreenshot = (if (android.os.Build.VERSION.SDK_INT >= 33)
                incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") incoming.getParcelableExtra(Intent.EXTRA_STREAM))
                ?: incoming.clipData?.getItemAt(0)?.uri
                ?: (incoming.extras?.get(Intent.EXTRA_STREAM) as? String)?.let(Uri::parse)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { LocalReminderAlarms(this@MainActivity).reschedule() }
        }
        acceptShare(intent)
        acceptReminder(intent)
        widgetNavigation = CalendarWidgetNavigation.parse(intent)
        setContent {
            val model: HamViewModel = viewModel()
            if (BuildConfig.DEBUG && intent.getBooleanExtra("ham_demo_fixture", false)) {
                remember(model) {
                    Class.forName("com.tinkercobble.ham.DemoFixture")
                        .getMethod("seed", HamViewModel::class.java).invoke(null, model)
                    true
                }
            }
            HamTheme { HamApp(model, calendarIntent, { calendarIntent = null }, sharedScreenshot, { sharedScreenshot = null },
                openPinnedId, { openPinnedId = null }, widgetNavigation, { widgetNavigation = null },
                paperDraft, { paperDraft = null }, paperSchedule, { paperSchedule = null }) }
        }
    }
    override fun onStart() {
        super.onStart()
        AutoUpdateScheduler.foreground()
        com.tinkercobble.ham.data.PreferenceBackgroundSync.foreground()
        com.tinkercobble.ham.data.PreferenceBackgroundSync.schedule(this)
        AutoUpdateScheduler.schedule(this)
    }
    override fun onStop() {
        com.tinkercobble.ham.data.PreferenceBackgroundSync.background(this)
        AutoUpdateScheduler.background(this)
        super.onStop()
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptShare(intent)
        acceptReminder(intent)
        widgetNavigation = CalendarWidgetNavigation.parse(intent)
    }
}

private val pages = listOf("Today", "Calendar", "Wall Calendar", "Quick Add", "Find Time", "Tasks", "Search", "Settings", "About")
private val dayFormat = DateTimeFormatter.ofPattern("EEE, MMM d")
internal data class EventCopyRequest(val id: java.util.UUID, val draft: IcsImportDraft,
    val sourceId: String?, val sourceName: String, val moveSource: AgendaEvent? = null)

@Composable
private fun TodayCalendarButton(date: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val month = date.format(DateTimeFormatter.ofPattern("MMM"))
    val weekday = date.format(DateTimeFormatter.ofPattern("EEE"))
    val day = date.format(DateTimeFormatter.ofPattern("d"))
    Box(
        modifier = Modifier.size(56.dp)
            .semantics { contentDescription = "Go to today" }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(54.dp).clearAndSetSemantics { },
            shape = RoundedCornerShape(8.dp),
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.primary),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.fillMaxWidth().height(16.dp).background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(month, color = colors.onPrimary, fontSize = with(density) { 12.dp.toSp() },
                        lineHeight = with(density) { 14.dp.toSp() },
                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text(weekday, color = colors.onSurface, fontSize = with(density) { 11.dp.toSp() },
                        lineHeight = with(density) { 12.dp.toSp() }, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(day, color = colors.onSurface, fontSize = with(density) { 20.dp.toSp() },
                        lineHeight = with(density) { 21.dp.toSp() }, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun HamApp(model: HamViewModel = viewModel(),
    calendarIntent: Intent?, consumedCalendar: () -> Unit, sharedScreenshot: Uri?,
    clearShare: () -> Unit, openPinnedId: String?, clearPinned: () -> Unit,
    widgetNavigation: CalendarWidgetNavigation?, clearWidgetNavigation: () -> Unit,
    paperDraft: EventCopyRequest?, clearPaperDraft: () -> Unit,
    incomingSchedule: List<IcsImportDraft>?, clearSchedule: () -> Unit) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var page by remember {
        mutableStateOf(when {
            model.wallCalendarPreferences.value.openOnLaunch -> "Wall Calendar"
            model.hasAgendaSource -> "Calendar"
            else -> "Settings"
        })
    }
    var wallOpenFocus by remember { mutableIntStateOf(0) }
    var dayOptions by remember { mutableStateOf<LocalDate?>(null) }
    var showDayDocuments by remember { mutableStateOf(false) }
    var exportDay by remember { mutableStateOf<LocalDate?>(null) }
    var quickAddDate by remember { mutableStateOf<LocalDate?>(null) }
    var quickAddSlot by remember { mutableStateOf<Pair<String, String>?>(null) }
    var quickAddPaper by remember { mutableStateOf<EventCopyRequest?>(null) }
    var scheduleDrafts by remember { mutableStateOf<List<IcsImportDraft>>(emptyList()) }
    var scheduleSaving by remember { mutableStateOf(false) }
    var linkInput by remember { mutableStateOf<CalendarInput?>(null) }
    var linkError by remember { mutableStateOf(false) }
    var subscription by remember { mutableStateOf<String?>(null) }
    val pageHistory = remember { mutableStateListOf<String>() }
    fun showPage(destination: String) {
        if (scheduleSaving) return
        if (destination != page) {
            if (destination == "Quick Add") linkInput = null
            if (destination == "Quick Add") quickAddPaper = null
            if (pageHistory.size >= 32) pageHistory.removeAt(0)
            pageHistory.add(page)
            page = destination
        }
    }
    fun goBack() {
        if (scheduleSaving) return
        if (pageHistory.isNotEmpty()) {
            if (page == "Quick Add") {
                linkInput = null
                quickAddDate = null
                quickAddSlot = null
                quickAddPaper = null
            }
            page = pageHistory.removeAt(pageHistory.lastIndex)
            if (page == "Calendar") model.resumeCalendar()
        }
    }
    fun closeWallCalendar() {
        if (pageHistory.isNotEmpty()) goBack()
        else {
            page = if (model.hasAgendaSource) "Calendar" else "Settings"
            if (page == "Calendar") model.openAtToday()
        }
    }
    BackHandler(pageHistory.isNotEmpty() || page == "Wall Calendar") {
        if (page == "Wall Calendar") closeWallCalendar() else goBack()
    }
    LaunchedEffect(model.message.value) {
        val notice = model.message.value
        if (notice == "Calendars updated" || notice == "Loaded information cleared") {
            delay(2_500)
            if (model.message.value == notice) model.message.value = ""
        }
    }
    var eventCopy by remember { mutableStateOf<EventCopyRequest?>(null) }
    fun openCalendarInput(input: CalendarInput) {
        if (input.subscription != null) {
            subscription = input.subscription
            return
        }
        eventCopy = null
        quickAddDate = null
        quickAddSlot = null
        showPage("Quick Add")
        quickAddPaper = null
        linkInput = input
    }
    LaunchedEffect(calendarIntent, scheduleSaving) {
        if (calendarIntent == null || scheduleSaving) return@LaunchedEffect
        try {
            openCalendarInput(withContext(Dispatchers.IO) { CalendarInput.read(context, calendarIntent) })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            linkError = true
        } finally {
            consumedCalendar()
        }
    }
    subscription?.let { feed ->
        IcsConnectDialog(model, initialAddress = feed, onClose = { subscription = null })
    }
    if (linkError) AlertDialog(onDismissRequest = { linkError = false },
        title = { Text("Couldn’t open this calendar item") },
        text = { Text("Share the full Google or Outlook add-event link, or open a downloaded ICS file. Timed events must start and end on the same day. Nothing was saved.") },
        confirmButton = { TextButton(onClick = { linkError = false }) { Text("Close") } })
    LaunchedEffect(paperDraft?.id) {
        if (paperDraft != null) {
            eventCopy = null
            quickAddDate = null
            quickAddSlot = null
            showPage("Quick Add")
            linkInput = null
            quickAddPaper = paperDraft
            clearPaperDraft()
        }
    }
    LaunchedEffect(incomingSchedule) {
        if (incomingSchedule != null && !scheduleSaving) {
            scheduleDrafts = incomingSchedule
            showPage("Paper Schedule")
            clearSchedule()
        }
    }
    var screenshotUri by remember { mutableStateOf<Uri?>(null) }
    var photoImportUri by remember { mutableStateOf<Uri?>(null) }
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfUri = uri
            showPage("PDF Schedule")
        }
    }
    val choosePdf = { pdfPicker.launch(arrayOf("application/pdf")) }
    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { photoImportUri = uri; showPage("Image Action") }
    }
    var importCameraUri by remember { mutableStateOf<Uri?>(null) }
    val importCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) { photoImportUri = importCameraUri; showPage("Image Action") }
    }
    LaunchedEffect(sharedScreenshot) {
        if (sharedScreenshot != null) { photoImportUri = sharedScreenshot; showPage("Image Action"); clearShare() }
    }
    var manageId by remember { mutableStateOf<String?>(null) }
    var setupRequested by remember { mutableStateOf(false) }
    val calendarScroll = rememberLazyListState()
    var focusExistingEvent by remember { mutableStateOf<AgendaEvent?>(null) }
    var widgetEventKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(widgetNavigation) {
        widgetNavigation?.let { route ->
            if (route.add) {
                // Reuse Quick Add, including its existing draft and save protections.
                if (page != "Quick Add") {
                    quickAddDate = route.day
                    quickAddSlot = null
                    showPage("Quick Add")
                }
            } else {
                model.enterDay(route.day)
                widgetEventKey = route.eventKey
                showPage("Today")
            }
            clearWidgetNavigation()
        }
    }
    LaunchedEffect(page, widgetEventKey, model.visibleEvents, model.loading.value) {
        if (page == "Today" && !model.loading.value) {
            widgetEventKey?.let { key ->
                focusExistingEvent = model.visibleEvents.firstOrNull {
                    CalendarWidgetNavigation.eventKey(it) == key
                }
                widgetEventKey = null
            }
        } else if (page != "Today") widgetEventKey = null
    }
    var selectedPinnedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(openPinnedId) {
        if (openPinnedId != null) {
            selectedPinnedId = openPinnedId
            showPage("Pinned Reminders")
            clearPinned()
        }
    }
    fun navigate(destination: String) {
        when (destination) {
            "Today" -> model.enterToday()
            "Calendar" -> {
                model.showTodayInFormat(nextFormat = page == "Calendar")
            }
        }
        showPage(destination)
    }
    fun openCalendars(id: String? = null) { manageId = id; showPage("Calendars") }
    fun openSetup() { setupRequested = true; showPage("Settings") }
    var availableUpdate by remember { mutableStateOf<AvailableUpdate?>(null) }
    var showUpdatePrompt by remember { mutableStateOf(false) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf(0) }
    var updateError by remember { mutableStateOf("") }
    var pendingInstall by remember { mutableStateOf<File?>(null) }
    var permissionNeeded by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    val updateSession = remember { UpdateSessionGate() }
    val pendingWidgetNavigation by rememberUpdatedState(widgetNavigation)
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && page == "Wall Calendar") wallOpenFocus++
            if (event == Lifecycle.Event.ON_START && pendingWidgetNavigation == null &&
                (page == "Today" || page == "Calendar")) {
                page = "Calendar"
                pageHistory.clear()
                model.openAtToday()
            }
            if (event == Lifecycle.Event.ON_STOP)
                updateSession.stopped(android.os.SystemClock.elapsedRealtime())
            if (event == Lifecycle.Event.ON_RESUME) HamAgendaWidget.requestUpdate(activity)
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    fun openInstaller(file: File) {
        runCatching { context.startActivity(UpdateService.installerIntent(context, file)) }
            .onFailure { updateError = "Android could not open the installer. Try again." }
    }
    val installPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val file = pendingInstall
        if (file != null && UpdateService.canInstall(context)) openInstaller(file)
        else updateError = "Installation permission is still off. Try again when ready."
    }
    fun beginDownload(update: AvailableUpdate) {
        updateError = ""
        downloadingUpdate = true
        updateProgress = 0
        pendingInstall = null
        downloadJob = scope.launch {
            try {
                val file = UpdateService.downloadAndVerify(context, update) { updateProgress = it }
                pendingInstall = file
                downloadingUpdate = false
                if (UpdateService.canInstall(context)) openInstaller(file)
                else permissionNeeded = true
            } catch (_: CancellationException) {
                downloadingUpdate = false
                updateError = "Download canceled."
            } catch (error: Exception) {
                downloadingUpdate = false
                updateError = error.message ?: "The update could not be verified."
            } finally {
                downloadJob = null
            }
        }
    }
    LaunchedEffect(Unit) {
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            model.updateActualToday()
            model.refreshIfStaleOnResume()
            model.syncDavPendingIfStaleOnResume()
            model.syncHaPendingIfStaleOnResume()
            model.syncGlobalSettings()
            while (true) {
                val now = java.time.ZonedDateTime.now()
                val until = java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone))
                    .toMillis().coerceAtLeast(1000)
                delay(until)
                model.updateActualToday()
            }
        }
    }
    LaunchedEffect(model.androidEnabled.value, model.androidPermissionGranted.value) {
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!model.androidEnabled.value || !AndroidCalendarProvider(activity).canRead())
                return@repeatOnLifecycle
            val changes = Channel<Unit>(Channel.CONFLATED)
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) { changes.trySend(Unit) }
            }
            try {
                activity.contentResolver.registerContentObserver(
                    CalendarContract.Events.CONTENT_URI, true, observer)
            } catch (_: SecurityException) {
                // Permission can be revoked between the check and registration.
                changes.close()
                return@repeatOnLifecycle
            }
            try {
                var lastObservedRefresh = 0L
                for (change in changes) {
                    delay(2_000)
                    while (changes.tryReceive().isSuccess) Unit
                    val elapsed = android.os.SystemClock.elapsedRealtime()
                    delay((lastObservedRefresh + 30_000L - elapsed).coerceAtLeast(0L))
                    if (model.androidEnabled.value && model.androidPermissionGranted.value) {
                        model.refresh()
                        lastObservedRefresh = android.os.SystemClock.elapsedRealtime()
                    }
                }
            } finally {
                activity.contentResolver.unregisterContentObserver(observer)
                changes.close()
            }
        }
    }
    LaunchedEffect(Unit) {
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (updateSession.beginNormalLaunch(android.os.SystemClock.elapsedRealtime(),
                    pendingInstall != null || downloadingUpdate) && UpdateService.shouldAutoCheck(context) &&
                    !OfflineMode.enabled(context)) {
                delay(1_500)
                val result = UpdateService.check(context, manual = false)
                result.update?.let {
                    if (updateSession.shouldPrompt(it.versionCode, BuildConfig.VERSION_CODE, manual = false)) {
                        if (AutoUpdateScheduler.canTrySilently(context, it.versionCode)) {
                            AutoUpdateScheduler.schedule(context)
                        } else {
                            availableUpdate = it
                            showUpdatePrompt = true
                        }
                    }
                }
            }
        }
    }
    val destinations = listOf("Today", "Calendar", "Quick Add", "More")
    if (page == "Wall Calendar") {
        WallCalendarPage(model, wallOpenFocus, ::closeWallCalendar)
    } else Scaffold(topBar = {
        TopAppBar(title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (pageHistory.isNotEmpty()) Box(Modifier.size(40.dp)
                    .clickable(onClickLabel = "Back to previous screen") { goBack() },
                    contentAlignment = Alignment.Center) {
                    Text("‹", style = MaterialTheme.typography.headlineMedium)
                }
                val today = model.actualToday.value
                TodayCalendarButton(today) {
                    model.showTodayInFormat(nextFormat = false, todaySquare = true)
                    showPage("Calendar")
                }
                Column(Modifier.weight(1f)) {
                    Text(BuildConfig.APP_NAME, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")),
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val iconColor = MaterialTheme.colorScheme.onSurface
                Box(Modifier.size(48.dp).semantics { contentDescription = "Search events" }
                    .combinedClickable(onClick = { showPage("Search") },
                        onLongClick = { android.widget.Toast.makeText(context, "Search events", android.widget.Toast.LENGTH_SHORT).show() }),
                    contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(24.dp)) {
                        drawCircle(iconColor, radius = size.minDimension * 0.28f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.42f, size.height * 0.4f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                        drawLine(iconColor,
                            androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height * 0.62f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.9f),
                            strokeWidth = 2.dp.toPx())
                    }
                }
            }
        })
    }) { insets ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(insets)) {
            val wide = maxWidth >= 600.dp
            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    Surface(modifier = Modifier.width(180.dp), tonalElevation = 2.dp) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pages.forEach { destination ->
                                NavigationChoice(destination, page == destination, { navigate(destination) }, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        Column(Modifier.widthIn(max = 900.dp).fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            val emptyAgenda = model.calendars.value.isEmpty() && page in listOf("Today", "Calendar", "Calendars")
                            if (model.loading.value && page != "Calendar" && !emptyAgenda) Text("Updating…", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary)
                            if (model.message.value.isNotBlank() && model.message.value != "Updated from Home Assistant" &&
                                !(model.message.value == "Calendars updated" && page != "Settings"))
                                Text(model.message.value, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (page in listOf("Calendar", "Wall Calendar", "Search") && !emptyAgenda &&
                                model.failedCalendars.value.isNotEmpty()) RefreshStatus(model)
                            if (emptyAgenda && model.loading.value) {
                                Text("Loading calendars…", style = MaterialTheme.typography.headlineSmall)
                            } else if (emptyAgenda) {
                                Text("No calendars found yet", style = MaterialTheme.typography.headlineSmall)
                                Text("Connect an existing calendar to see events, or create a local calendar on this device.")
                                Button(onClick = ::openSetup) { Text("+ Add Calendar") }
                                OutlinedButton(onClick = { photoImportUri = null; showPage("Image Action") }) {
                                    Text("Import from image")
                                }
                                OutlinedButton(onClick = choosePdf) { Text("Import from PDF") }
                            } else when (page) {
                                "Today" -> TodayPage(model, ::openCalendars, ::openSetup,
                                    focusEvent = focusExistingEvent,
                                    onFocusConsumed = { focusExistingEvent = null }) { eventCopy = it; showPage("Quick Add") }
                                "Calendar" -> CalendarPage(model, calendarScroll, ::openCalendars,
                                    onCopy = { eventCopy = it; showPage("Quick Add") },
                                    onDayClick = {
                                        if (model.calendarView.value == CalendarView.MONTH &&
                                            model.calendarRange().contains(it)) model.selectMonthDay(it)
                                        dayOptions = it
                                    },
                                    focusEvent = focusExistingEvent,
                                    onFocusConsumed = { focusExistingEvent = null })
                                "Paper Schedule" -> PaperSchedulePage(model, scheduleDrafts, { scheduleDrafts = it },
                                    { scheduleSaving = it })
                                "Quick Add" -> androidx.compose.runtime.key(quickAddPaper?.id, linkInput?.id) {
                                    QuickAddPage(model, quickAddDate, quickAddSlot, {
                                    quickAddDate = null
                                    quickAddSlot = null
                                },
                                    eventCopy, { eventCopy = null }, quickAddPaper?.draft, onScreenshot = {
                                    photoImportUri = null; showPage("Image Action")
                                    }, linkInput = linkInput, onLink = ::openCalendarInput, onPdf = choosePdf, onResume = { screenshotUri = null; showPage("Screenshot") },

                                    onAddCalendar = ::openSetup, onSaved = { date, detail, notice ->
                                        if (model.message.value == detail) model.message.value = ""
                                        if (page == "Quick Add") {
                                            linkInput = null
                                            quickAddPaper = null
                                            model.selectedDate.value = date
                                            model.calendarAnchor.value = date
                                            model.selectMonthDay(date)
                                            if (model.activeAgenda.value != "Calendar") model.enterCalendar()
                                            pageHistory.removeAll { it == "Quick Add" }
                                            if (pageHistory.lastOrNull() == "Calendar") goBack()
                                            else page = "Calendar"
                                        }
                                        scope.launch { snackbar.showSnackbar(notice) }
                                    }, onOpenExisting = { event ->
                                        model.calendars.value.firstOrNull { it.id == event.calendarId }?.let { source ->
                                                        }
                                        model.selectedDate.value = event.date
                                        model.calendarAnchor.value = event.date
                                        model.selectMonthDay(event.date)
                                        focusExistingEvent = event
                                        navigate("Calendar")
                                    })
                                }
                                "Find Time" -> FindTimePage(model) { start, end ->
                                    quickAddDate = model.selectedDate.value
                                    quickAddSlot = start to end
                                    showPage("Quick Add")
                                }
                                "Screenshot" -> ScreenshotPage(model, screenshotUri,
                                    onCancel = { screenshotUri = null; goBack() },
                                    onSaved = { screenshotUri = null; model.activeAgenda.value = "Calendar";
                                        pageHistory.clear(); page = "Calendar" },
                                    onSettings = { screenshotUri = null; showPage("Settings") },
                                    onResumeDraft = { screenshotUri = null })
                                "Photo Appointments" -> PhotoAppointmentPage(model, photoImportUri,
                                    onCancel = { photoImportUri = null; goBack() },
                                    onOpenCalendar = { date -> model.calendarAnchor.value = date; photoImportUri = null;
                                        pageHistory.clear(); page = "Calendar" })
                                "Flyer Events", "PDF Schedule" -> (if (page == "PDF Schedule") pdfUri else photoImportUri)?.let { image ->
                                    FlyerEventPage(model, image, pdf = page == "PDF Schedule", onCancel = { pdfUri = null; goBack() },
                                        onImported = { date ->
                                            model.selectedDate.value = date
                                            model.calendarAnchor.value = date
                                            model.selectMonthDay(date)
                                            model.enterCalendar()
                                            pdfUri = null
                                            photoImportUri = null
                                            pageHistory.clear()
                                            page = "Calendar"
                                        })
                                }
                                "Image Action" -> Column(Modifier.verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Import events", style = MaterialTheme.typography.headlineSmall)
                                    OutlinedButton(onClick = choosePdf) { Text("Choose PDF schedule") }
                                    if (photoImportUri != null) {
                                        Text("Read on this device. Review before saving.")
                                        Button(onClick = { screenshotUri = photoImportUri; photoImportUri = null; showPage("Screenshot") }) {
                                            Text("One event")
                                        }
                                        OutlinedButton(onClick = { showPage("Flyer Events") }) { Text("Flyer or school schedule") }
                                        OutlinedButton(onClick = { showPage("Photo Appointments") }) { Text("Appointment list") }
                                    } else {
                                        Text("Choose a screenshot or take a photo of an event, schedule or appointment list.")
                                    }
                                    OutlinedButton(onClick = { screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                        Text(if (photoImportUri == null) "Choose image" else "Choose a different image")
                                    }
                                    OutlinedButton(onClick = {
                                        val file = java.io.File(context.cacheDir, "appointment_photos/${java.util.UUID.randomUUID()}.jpg")
                                        file.parentFile?.mkdirs()
                                        val target = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.photo_import", file)
                                        importCameraUri = target
                                        importCamera.launch(target)
                                    }) { Text("Take photo") }
                                    TextButton(onClick = { photoImportUri = null; goBack() }) { Text("Cancel") }
                                }
                                "Tasks" -> TasksPage(model, ::openSetup)
                                "Search" -> SearchPage(model, ::openCalendars) { eventCopy = it; showPage("Quick Add") }
                                "Calendars" -> ManageCalendarsPage(model, { goBack() }, ::openSetup, manageId)
                                "About" -> AboutPage()
                                "More" -> MorePage { showPage(it) }
                                "Pinned Reminders" -> PinnedRemindersPage(selectedPinnedId) {
                                    selectedPinnedId = null
                                }
                                else -> SettingsPage(model, onConnected = { navigate("Today") },
                                    openSetup = setupRequested, onSetupConsumed = { setupRequested = false }, onUpdateAvailable = {
                                    availableUpdate = it
                                    showUpdatePrompt = true
                                })
                            }
                        }
                        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
                    }
                    if (!wide) Surface(tonalElevation = 3.dp) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            destinations.forEach { destination ->
                                NavigationChoice(destination, page == destination ||
                                    (destination == "More" && page in listOf("Pinned Reminders", "Find Time", "Tasks", "Search", "Settings", "About", "Calendars")),
                                    { navigate(destination) }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
    dayOptions?.let { day ->
        val dayEvents = CalendarDisplay.onDay(model.visibleEvents, day)
        if (showDayDocuments) DayDocumentsDialog(dayEvents, model.offline.value,
            onBack = { showDayDocuments = false })
        else CalendarDayOptions(day, canExport = dayEvents.isNotEmpty(),
            onDismiss = { dayOptions = null },
            onAdd = {
                dayOptions = null
                quickAddDate = day
                showPage("Quick Add")
            },
            onView = {
                dayOptions = null
                model.enterDay(day)
                showPage("Today")
            },
            onDocuments = { showDayDocuments = true },
            onFindTime = {
                dayOptions = null
                model.enterDay(day)
                showPage("Find Time")
            },
            onExport = {
                dayOptions = null
                exportDay = day
            })
    }
    DayExportDialog(exportDay, model.visibleEvents, onDismiss = { exportDay = null },
        onError = { scope.launch { snackbar.showSnackbar(it) } })
    availableUpdate?.let { update ->
        if (showUpdatePrompt) AlertDialog(onDismissRequest = {
            updateSession.dismiss(update.versionCode); UpdateService.later(context, update)
            showUpdatePrompt = false; availableUpdate = null
        }, title = { Text("${BuildConfig.APP_NAME} Update Available") },
            text = { Text("Installed ${BuildConfig.VERSION_NAME} · Available ${update.versionName}" +
                update.releaseNotes.takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty()) },
            confirmButton = { Button(onClick = { showUpdatePrompt = false; beginDownload(update) }) { Text("Update now") } },
            dismissButton = { TextButton(onClick = {
                updateSession.dismiss(update.versionCode); UpdateService.later(context, update)
                showUpdatePrompt = false; availableUpdate = null
            }) { Text("Later") } })
    }
    if (downloadingUpdate) AlertDialog(onDismissRequest = {}, title = { Text("Downloading ${BuildConfig.APP_NAME} update") },
        text = { Text(if (updateProgress > 0) "Downloading… $updateProgress%" else "Downloading…") },
        confirmButton = { TextButton(onClick = { downloadJob?.cancel() }) { Text("Cancel") } })
    if (permissionNeeded) AlertDialog(onDismissRequest = { permissionNeeded = false },
        title = { Text("Allow ${BuildConfig.APP_NAME} updates") },
        text = { Text("Allow ${BuildConfig.APP_NAME} to install this verified update in Android settings.") },
        confirmButton = { Button(onClick = {
            permissionNeeded = false
            runCatching { installPermission.launch(UpdateService.permissionIntent(context)) }
                .onFailure { updateError = "Could not open Android installation settings." }
        }) { Text("Open Settings") } },
        dismissButton = { TextButton(onClick = { permissionNeeded = false }) { Text("Later") } })
    if (updateError.isNotBlank()) AlertDialog(onDismissRequest = { updateError = "" },
        title = { Text("${BuildConfig.APP_NAME} update could not continue") }, text = { Text(updateError) },
        confirmButton = { Button(onClick = {
            updateError = ""
            val file = pendingInstall
            if (file != null && file.isFile && UpdateService.canInstall(context)) openInstaller(file)
            else availableUpdate?.let(::beginDownload)
        }) { Text("Retry") } },
        dismissButton = { TextButton(onClick = { updateError = "" }) { Text("Later") } })
}

@Composable
private fun NavigationChoice(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val display = when (label) { "Quick Add" -> "+ Add"; "Calendar" -> "Format"; else -> label }
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
        color = when { label == "Quick Add" -> MaterialTheme.colorScheme.secondary; selected -> MaterialTheme.colorScheme.primary; else -> Color.Transparent },
        contentColor = when { label == "Quick Add" -> MaterialTheme.colorScheme.onSecondary; selected -> MaterialTheme.colorScheme.onPrimary; else -> MaterialTheme.colorScheme.onSurface }) {
        Box(contentAlignment = Alignment.Center) {
            Text(display, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@Composable
private fun MorePage(open: (String) -> Unit) {
    Text("More", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    listOf("Wall Calendar" to "Full-screen calendar for a shared display",
        "Pinned Reminders" to "Reminders kept until you mark them Done", "Find Time" to "See open time with a travel buffer", "Tasks" to "Local tasks and Home Assistant items", "Search" to "Find an event",
        "Settings" to "Connection, calendars, and updates", "About" to "Version and app information")
        .forEach { (name, detail) ->
            Card(onClick = { open(name) }, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
}

@Composable
private fun PinnedRemindersPage(initiallySelectedId: String?, onSelectedConsumed: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { LocalReminderStore(context) }
    val alarms = remember(context) { LocalReminderAlarms(context) }
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<LocalReminderRecord>>(emptyList()) }
    var selectedId by remember { mutableStateOf(initiallySelectedId) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(initiallySelectedId) {
        if (initiallySelectedId != null) selectedId = initiallySelectedId
        try { rows = withContext(Dispatchers.IO) { store.list().filter { it.keepUntilDone } } }
        catch (_: Exception) { error = "Could not open protected reminders on this device." }
        finally { loading = false }
        onSelectedConsumed()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pinned Reminders", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("These reminders stay here until you mark them Done. Opening or dismissing a notification does not remove the pin.",
            style = MaterialTheme.typography.bodySmall)
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        if (loading) Text("Loading pinned reminders…")
        else if (rows.isEmpty() && error.isBlank()) Text("No pinned reminders.")
        val selected = rows.firstOrNull { it.id == selectedId }
        if (selectedId != null && selected == null) Text("This reminder is no longer available.")
        if (selected != null) {
            Text("Event details", style = MaterialTheme.typography.titleLarge)
            selected.details?.title?.takeIf { it.isNotBlank() }?.let {
                Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium)
            }
            Text(PinnedReminderText.range(selected), Modifier.fillMaxWidth())
            selected.details?.location?.takeIf { it.isNotBlank() }?.let {
                Text(it, Modifier.fillMaxWidth())
            }
            if (!selected.active) Text("The calendar did not include this event in its last complete read. Its reminder is paused until the source can confirm it again.",
                style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { selectedId = null }) { Text("Back to pinned reminders") }
        } else rows.sortedBy { it.triggerAt }.forEach { record ->
            Card(onClick = { selectedId = record.id }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(record.details?.title.orEmpty(), Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleMedium)
                    Text(PinnedReminderText.range(record), Modifier.fillMaxWidth())
                    Text(if (record.delivered) "Waiting for Done" else "Scheduled",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (selected != null) Button(onClick = {
            busy = true; error = ""
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { alarms.done(selected.id) }
                    rows = withContext(Dispatchers.IO) { store.list().filter { it.keepUntilDone } }
                    selectedId = null
                } catch (_: Exception) { error = "Could not mark this reminder Done." }
                finally { busy = false }
            }
        }, enabled = !busy) { Text("Done") }
    }
}

@Composable
private fun FindTimePage(model: HamViewModel, onChoose: (String, String) -> Unit) {
    var opening by remember { mutableStateOf("09:00") }
    var closing by remember { mutableStateOf("17:00") }
    var duration by remember { mutableStateOf("60") }
    var buffer by remember { mutableStateOf("15") }
    var calendarPickerOpen by remember { mutableStateOf(false) }
    var calendarQuery by remember { mutableStateOf("") }
    val time = remember { com.tinkercobble.ham.data.EventEntryTime.formatter() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Find Time", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            SetupInfo("How Find Time works", "Choose the date, time window, duration and any travel buffer. " +
                "Tap Calendars considered and select the calendars that should block time. " +
                "All-day events count as busy. Refresh before booking. Use in Quick Add fills the suggested times.")
        }
        DayPicker(model)
        Text("Choose which connected calendars count as busy. These choices are separate from what ${BuildConfig.APP_NAME} shows in your agenda. All-day events block the day. Refresh before booking.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { calendarPickerOpen = true }) {
            Text("Calendars considered: ${model.consideredCalendarIds.size}")
        }
        RefreshStatus(model)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EventTimeField(opening, { opening = it }, "From", Modifier.weight(1f))
            EventTimeField(closing, { closing = it }, "Until", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(duration, { duration = it }, label = { Text("Minutes needed") },
                singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(buffer, { buffer = it }, label = { Text("Travel buffer (min)") },
                singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedButton(onClick = model::refresh, enabled = !model.loading.value) {
            Text("Refresh calendars")
        }
        val day = model.selectedDate.value
        if (model.consideredCalendarIds.isEmpty() || model.availabilityStorageError.value ||
            model.consideredCalendarIds.any { id -> model.availableCalendarSources.none { it.id == id } } ||
            model.loading.value || model.loadedRange.value?.contains(day) != true ||
            model.failedCalendars.value.isNotEmpty() || model.haPending.value.isNotEmpty() ||
            model.davPending.value.isNotEmpty()) {
            Text("Availability is incomplete, no busy calendars are chosen, or changes are pending. Review calendars considered and pending changes before using Find Time.",
                color = MaterialTheme.colorScheme.error)
        } else {
            val slots = runCatching { FindTime.suggest(day, model.availabilityEvents,
                requireNotNull(EventEntryTime.parse(opening)), requireNotNull(EventEntryTime.parse(closing)),
                duration.toInt(), buffer.toInt()) }
            slots.fold(onSuccess = { suggestions ->
                if (suggestions.isEmpty()) Text("No open time in this window. Try another day or shorter duration.")
                suggestions.forEach { slot ->
                    val start = slot.start.format(time)
                    val end = slot.end.format(time)
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("$start–$end", modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { onChoose(start, end) }) { Text("Use in Quick Add") }
                        }
                    }
                }
                val conflicts = runCatching { SchedulingConflicts.detect(day, model.availabilityEvents,
                    buffer.toInt()) }
                conflicts.onSuccess { matches ->
                    Text("Potential conflicts today: ${matches.size}",
                        style = MaterialTheme.typography.titleMedium)
                    matches.take(10).forEach { match ->
                        val label = if (match.kind == ConflictKind.OVERLAP)
                            "Time overlap" else "Travel buffer"
                        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                            Text("${match.first.first().summary} · ${match.second.first().summary}",
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        } }
                    }
                    if (matches.size > 10) Text("${matches.size - 10} more potential conflicts on this day.")
                }.onFailure { Text("Could not evaluate conflicts for this day.",
                    color = MaterialTheme.colorScheme.error) }
            }, onFailure = {
                Text("Enter a valid same-day window, duration in 15-minute steps, and a buffer of 0–180 minutes.",
                    color = MaterialTheme.colorScheme.error)
            })
        }
    }
    if (calendarPickerOpen) AlertDialog(onDismissRequest = { calendarPickerOpen = false },
        title = { Text("Calendars considered for Find Time") },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("An unchecked calendar will not block suggestions, even if its events appear in your agenda. Checked calendars may count as busy while hidden from the agenda.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(calendarQuery, { calendarQuery = it },
                label = { Text("Search calendars") }, singleLine = true)
            CalendarSelection.search(model.availableCalendarSources, calendarQuery).forEach { source ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = source.id in model.availabilityIds.value,
                        onCheckedChange = { model.setAvailabilityIncluded(source, it) })
                    Column {
                        Text(source.name, style = MaterialTheme.typography.bodyMedium)
                        Text(source.provider.name.replace('_', ' '),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (model.calendars.value.isEmpty()) Text("Connect a calendar source in Settings first.")
            if (model.availabilityStorageError.value) Text("Could not save Find Time calendar choices.",
                color = MaterialTheme.colorScheme.error)
        } }, confirmButton = { TextButton(onClick = { calendarPickerOpen = false }) {
            Text("Done")
        } })
}

@Composable
private fun AboutPage() {
    Text("About", style = MaterialTheme.typography.headlineMedium)
    Text(stringResource(R.string.brand_former_name), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.brand_tagline), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.brand_description))
    Text(stringResource(R.string.brand_privacy_tagline), style = MaterialTheme.typography.titleSmall)
    Text(stringResource(R.string.brand_publisher))
    Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun DayPicker(model: HamViewModel) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { model.move(-1) }, modifier = Modifier.size(48.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("‹") }
        Text(model.selectedDate.value.format(dayFormat), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        OutlinedButton(onClick = { model.move(1) }, modifier = Modifier.size(48.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("›") }
    }
    if (model.selectedDate.value != model.actualToday.value)
        TextButton(onClick = { model.today() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Go to today") }
}

@Composable
private fun CalendarDayOptions(day: LocalDate, canExport: Boolean, onDismiss: () -> Unit,
    onAdd: () -> Unit, onView: () -> Unit, onDocuments: () -> Unit, onFindTime: () -> Unit, onExport: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Add event")
                }
                OutlinedButton(onClick = onView, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("View day agenda")
                }
                OutlinedButton(onClick = onDocuments, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Supporting documents")
                }
                OutlinedButton(onClick = onFindTime, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Find time")
                }
                if (canExport) OutlinedButton(onClick = onExport,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Export day as ICS")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}

@Composable
private fun TodayPage(model: HamViewModel, openCalendars: (String?) -> Unit, openSetup: () -> Unit,
    focusEvent: AgendaEvent?, onFocusConsumed: () -> Unit,
    onCopy: (EventCopyRequest) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(CalendarDisplay.titleForDay(model.selectedDate.value, model.actualToday.value),
            style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = { openCalendars(null) }) { Text("Calendars") }
    }
    if (model.calendars.value.isEmpty()) Button(onClick = openSetup) { Text("+ Add Calendar") }
    DayPicker(model)
    model.activeSavedGroup?.let { Text("Showing group: ${it.name}", style = MaterialTheme.typography.bodySmall) }
    RefreshStatus(model)
    AgendaContent(model, listOf(model.selectedDate.value), openCalendars, Modifier.fillMaxSize(),
        false, onCopy, focusEvent = focusEvent, onFocusConsumed = onFocusConsumed)
}

@Composable
private fun DayExportDialog(day: LocalDate?, visibleEvents: List<AgendaEvent>, onDismiss: () -> Unit,
    onError: (String) -> Unit) {
    val context = LocalContext.current
    var dayExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    val dayExportDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        val bytes = dayExportBytes
        dayExportBytes = null
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                    ?: error("Could not open the chosen document")
                android.widget.Toast.makeText(context, "Day exported", android.widget.Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { onError("Could not save the day. Choose another location.") }
        }
    }
    if (day == null) return
    val dayEvents = IcsDayExport.events(visibleEvents, day)
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Export displayed day") },
        text = { Text("Save ${dayEvents.size} visible ${if (dayEvents.size == 1) "event" else "events"} for $day as a standalone ICS file. Each selected calendar record is included, so overlapping sources may create duplicate-looking entries. Repeated events export only the displayed occurrence. Titles, times, locations and descriptions may be readable by the chosen storage provider. Refresh first if you need the latest server changes. ${BuildConfig.APP_NAME} does not change the original calendars.") },
        confirmButton = { Button(onClick = {
            onDismiss()
            try {
                dayExportBytes = IcsSingleEventExport.renderMany(dayEvents,
                    dayEvents.map { java.util.UUID.randomUUID() }, java.time.Instant.now())
                dayExportDocument.launch("ham-agenda-$day.ics")
            } catch (_: Exception) {
                dayExportBytes = null
                onError("This day could not be exported (limit: 50 events and 2 MiB).")
            }
        }, enabled = dayEvents.isNotEmpty()) { Text("Choose save location") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun CalendarPage(model: HamViewModel, scroll: androidx.compose.foundation.lazy.LazyListState,
    openCalendars: (String?) -> Unit, onCopy: (EventCopyRequest) -> Unit, onDayClick: (LocalDate) -> Unit,
    focusEvent: AgendaEvent? = null, onFocusConsumed: () -> Unit = {}) {
    val range = model.calendarRange()
    val month = model.calendarView.value == CalendarView.MONTH
    var showSidePane by rememberSaveable { mutableStateOf(true) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val inlinePane = month && maxWidth >= 640.dp
        val content: @Composable () -> Unit = {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                if (inlinePane && showSidePane) CalendarVisibilityPane(model,
                    onManage = { openCalendars(null) },
                    modifier = Modifier.width(188.dp).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Row(Modifier.fillMaxWidth().padding(bottom = if (month) 8.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (!month) OutlinedButton(onClick = { model.moveCalendar(-1) },
                            modifier = Modifier.size(48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("‹") }
                        Text(
                            if (month) range.start.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                            else "${range.start.format(DateTimeFormatter.ofPattern("MMM d"))} – " +
                                range.endExclusive.minusDays(1).format(DateTimeFormatter.ofPattern("MMM d, yyyy")),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = if (month) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = if (month) TextAlign.Start else TextAlign.Center,
                            maxLines = if (month) 2 else 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        if (month) {
                            TextButton(onClick = {
                                if (inlinePane) showSidePane = !showSidePane else scope.launch { drawer.open() }
                            }) { Text(if (inlinePane && showSidePane) "Hide list" else "Calendars") }
                            OutlinedButton(onClick = { model.moveCalendar(-1) },
                                modifier = Modifier.size(48.dp).semantics { contentDescription = "Previous month" },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("‹") }
                        }
                        OutlinedButton(onClick = { model.moveCalendar(1) }, modifier = Modifier.size(48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("›") }
                    }
                    if (month) {
                        val locale = LocalConfiguration.current.locales[0]
                        MonthWeekdays(model.weekStart.value.firstDay(locale), locale)
                    }
                    AgendaContent(model, range.days, openCalendars, Modifier.weight(1f).fillMaxWidth(), month,
                        onCopy, scroll, focusEvent, onFocusConsumed, onDayClick)
                }
            }
        }
        if (month && !inlinePane) {
            ModalNavigationDrawer(
                drawerState = drawer,
                gesturesEnabled = drawer.isOpen,
                drawerContent = {
                    ModalDrawerSheet(Modifier.widthIn(max = 300.dp), windowInsets = WindowInsets(0, 0, 0, 0)) {
                        if (drawer.isOpen || drawer.targetValue == DrawerValue.Open) {
                            CalendarVisibilityPane(model, onManage = {
                                scope.launch { drawer.close() }
                                openCalendars(null)
                            }, modifier = Modifier.fillMaxSize(), onClose = { scope.launch { drawer.close() } })
                        }
                    }
                },
                content = content,
            )
            BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
        } else content()
    }
}

@Composable
internal fun CalendarRefreshNotice(names: List<String>, updating: Boolean, retry: () -> Unit) {
    if (names.isEmpty()) return
    var details by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(if (updating) "Updating…" else if (names.size == 1) "1 calendar didn’t sync" else "${names.size} calendars didn’t sync",
            modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = retry, enabled = !updating) { Text("Retry") }
        TextButton(onClick = { details = true }) { Text("Details") }
    }
    if (details) AlertDialog(onDismissRequest = { details = false },
        title = { Text("Calendar updates") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Some events may be out of date. Saved events are still available where possible.")
                names.forEach { name ->
                    Text(name, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = { details = false }) { Text("Close") } })
}

@Composable
private fun RefreshStatus(model: HamViewModel) {
    if (model.failedCalendars.value.isNotEmpty()) {
        val failures = model.failedCalendars.value
        val names = model.calendars.value.associate { it.id to it.name }
        CalendarRefreshNotice(failures.keys.map { names[it] ?: "Unavailable calendar" },
            model.loading.value, model::refresh)
    } else if (model.lastSync.value != null) {
        val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault())
        Text("Updated ${formatter.format(model.lastSync.value)}", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgendaContent(model: HamViewModel, days: List<LocalDate>, openCalendars: (String?) -> Unit,
    modifier: Modifier, month: Boolean, onCopy: (EventCopyRequest) -> Unit,
    scroll: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    focusEvent: AgendaEvent? = null, onFocusConsumed: () -> Unit = {}, onDayClick: ((LocalDate) -> Unit)? = null) {
    var selected by remember { mutableStateOf<AgendaEvent?>(null) }
    var selectedGroup by remember { mutableStateOf<List<AgendaEvent>?>(null) }
    BackHandler(selected != null || selectedGroup != null) {
        if (selectedGroup != null) selectedGroup = null else selected = null
    }
    var horizontalDrag by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val threshold = with(density) { 64.dp.toPx() }
    val slide = remember { Animatable(0f) }
    val context = LocalContext.current
    val displayKey = "${model.activeAgenda.value}-${model.calendarView.value}-${days.firstOrNull()}"
    val monthSections = if (month) MonthAgenda.sections(days.first(), model.visibleEvents,
        model.monthSelectedDate) else emptyList()
    LaunchedEffect(focusEvent?.identity, model.visibleEvents, model.loading.value) {
        if (focusEvent != null && !model.loading.value) {
            val match = model.visibleEvents.firstOrNull { it.identity == focusEvent.identity }
            if (match != null) { selected = match; onFocusConsumed() }
        }
    }
    val displayedMonth = days.firstOrNull()?.takeIf { month }?.let(java.time.YearMonth::from)
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = model.weekStart.value.firstDay(locale)
    val weeks = remember(displayedMonth, firstDay) {
        displayedMonth?.let { MonthLayout.cells(it.atDay(1), it.lengthOfMonth(), firstDay).chunked(7) }.orEmpty()
    }
    val today = model.actualToday.value
    LaunchedEffect(displayKey, model.todayFocus.intValue, firstDay, today) {
        val showToday = displayedMonth == java.time.YearMonth.from(today) &&
            model.monthSelectedDate == today && model.navigationDirection.intValue == 0
        val index = if (showToday) weeks.indexOfFirst { today in it }.coerceAtLeast(0) else 0
        scroll.requestScrollToItem(index)
    }
    val expandedMonths = remember(days.firstOrNull(), month) { mutableStateMapOf<java.time.YearMonth, Boolean>() }
    LaunchedEffect(displayKey) {
        val scale = android.provider.Settings.Global.getFloat(context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val direction = model.navigationDirection.intValue
        if (direction != 0 && scale > 0f) {
            slide.snapTo(with(density) { 28.dp.toPx() } * direction)
            slide.animateTo(0f, tween((160 * scale).toInt().coerceAtLeast(1)))
        } else slide.snapTo(0f)
    }
    val body = modifier.pointerInput(month, model.calendarView.value, model.activeAgenda.value) {
        detectHorizontalDragGestures(onHorizontalDrag = { _, delta -> horizontalDrag += delta },
            onDragEnd = {
                if (kotlin.math.abs(horizontalDrag) >= threshold) {
                    if (model.activeAgenda.value == "Calendar") model.moveCalendar(if (horizontalDrag < 0) 1 else -1)
                    else model.move(if (horizontalDrag < 0) 1 else -1)
                }
                horizontalDrag = 0f
            }, onDragCancel = { horizontalDrag = 0f })
    }
    PullToRefreshBox(isRefreshing = model.loading.value, onRefresh = model::refresh, modifier = body) {
        LazyColumn(state = scroll, verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().testTag("calendar-agenda").graphicsLayer { translationX = slide.value }) {
            if (displayedMonth != null) {
                items(weeks, key = { "month-week-${it.first()}" }) { week ->
                    MonthGridWeek(model, displayedMonth, week, locale, requireNotNull(onDayClick))
                }
                if (monthSections.isEmpty()) item(key = "month-empty") {
                    Text("No events in the next 12 months", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 16.dp))
                }
                monthSections.forEach { section ->
                    val expanded = expandedMonths[section.month] ?: section.expandedByDefault
                    item(key = "month-heading-${section.month}") {
                        Surface(onClick = { expandedMonths[section.month] = !expanded },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(section.month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f))
                                Text("${section.events.size} · ${if (expanded) "Collapse" else "Expand"}",
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (expanded) {
                        EventGroups.display(section.events).groupBy { group ->
                            section.dayFor(group.first())
                        }.forEach { (day, groups) ->
                            item(key = "month-day-${section.month}-$day") {
                                Text(day.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth().dayOptionsClick(day, onDayClick)
                                        .padding(top = 8.dp))
                            }
                            groups.forEach { group ->
                                val event = group.first()
                                item(key = "month-event-${section.month}-${event.identity}") {
                                    EventCard(event, model, group.size) {
                                        if (group.size == 1) selected = event else selectedGroup = group
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val displayed = if (month) emptyList() else days
            displayed.forEach { day ->
                item(key = "heading-$day") {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha =
                        if (day.dayOfYear % 2 == 0) 0.58f else 0.32f),
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Text(day.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            modifier = Modifier.dayOptionsClick(day, onDayClick).padding(12.dp))
                    }
                }
                val events = CalendarDisplay.onDay(model.visibleEvents, day)
                if (events.isEmpty()) item(key = "empty-$day") {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                        Text("No events", Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                EventGroups.display(events).forEach { group ->
                    val event = group.first()
                    item(key = "${day}-${event.identity}") {
                        EventCard(event, model, group.size) {
                            if (group.size == 1) selected = event else selectedGroup = group
                        }
                    }
                }
            }
        }
    }
    selected?.let { event -> EventDetails(event, model.calendars.value.find { it.id == event.calendarId }, model,
        close = { selected = null }, manage = { id -> selected = null; openCalendars(id) },
        copy = { selected = null; onCopy(it) }) }
    selectedGroup?.let { group -> MirrorSourcePicker(group, { selectedGroup = null }) { event ->
        selectedGroup = null; selected = event
    } }
}

private fun Modifier.dayOptionsClick(day: LocalDate, open: ((LocalDate) -> Unit)?): Modifier =
    if (open == null) this else clickable(onClickLabel = "Day options", role = Role.Button) { open(day) }

@Composable
private fun eventColor(event: AgendaEvent, model: HamViewModel): Color =
    calendarColor(model, event.calendarId, model.calendars.value.find { it.id == event.calendarId }?.haColor)

@Composable
private fun EventCard(event: AgendaEvent, model: HamViewModel, groupSize: Int = 1, open: () -> Unit) {
    val stripe = eventColor(event, model)
    Card(Modifier.fillMaxWidth().clickable(onClick = open)) {
        Row(Modifier.fillMaxWidth()) {
            Surface(color = stripe, modifier = Modifier.size(width = 5.dp, height = 76.dp)) {}
            Column(Modifier.padding(12.dp)) {
                Text(event.summary, fontWeight = FontWeight.SemiBold)
                Text(event.calendarName, style = MaterialTheme.typography.bodySmall)
                if (groupSize > 1) Text("Also on another calendar · choose a source to open",
                    style = MaterialTheme.typography.labelSmall)
                when (model.pendingStateFor(event)) {
                    DavPendingState.QUEUED -> Text("Pending synchronization on this device",
                        style = MaterialTheme.typography.labelSmall)
                    DavPendingState.CONFLICT -> Text("Local draft has a server conflict",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    null -> Unit
                }
                if (event.calendarId in model.calendarPreferences.value.hidden)
                    Text("Hidden calendar", style = MaterialTheme.typography.labelSmall)
                Text(if (event.allDay) "All day" else "${CalendarDisplay.time(event.start)} – ${CalendarDisplay.time(event.end)}",
                    style = MaterialTheme.typography.bodySmall)
                if (event.location.isNotBlank() && event.location != "null") Text(event.location,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun EventList(events: List<AgendaEvent>, model: HamViewModel, openCalendars: (String?) -> Unit,
    onCopy: (EventCopyRequest) -> Unit) {
    var selected by remember { mutableStateOf<AgendaEvent?>(null) }
    var selectedGroup by remember { mutableStateOf<List<AgendaEvent>?>(null) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EventGroups.display(events), key = { it.first().identity }) { group ->
            EventCard(group.first(), model, group.size) {
                if (group.size == 1) selected = group.first() else selectedGroup = group
            }
        }
    }
    selected?.let { event -> EventDetails(event, model.calendars.value.find { it.id == event.calendarId }, model,
        close = { selected = null }, manage = { id -> selected = null; openCalendars(id) },
        copy = { selected = null; onCopy(it) }) }
    selectedGroup?.let { group -> MirrorSourcePicker(group, { selectedGroup = null }) { event ->
        selectedGroup = null; selected = event
    } }
}

@Composable
private fun MirrorSourcePicker(group: List<AgendaEvent>, close: () -> Unit, choose: (AgendaEvent) -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text("Choose calendar copy") },
        text = { Column {
            group.forEach { event ->
                TextButton(onClick = { choose(event) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${event.calendarName} · ${when (event.provider) {
                        CalendarProviderKind.ANDROID -> "Android"
                        CalendarProviderKind.CALDAV -> "CalDAV"
                        CalendarProviderKind.ICS -> "ICS subscription"
                        CalendarProviderKind.HOME_ASSISTANT -> "Home Assistant"
                    }}")
                }
            }
        } }, confirmButton = { TextButton(onClick = close) { Text("Close") } })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EventLocationLink(location: String) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(
                onClickLabel = "Open in Maps",
                onLongClickLabel = "Copy location",
                role = Role.Button,
                onClick = {
                    if (!EventLocationIntents.open(context, location)) {
                        android.widget.Toast.makeText(
                            context,
                            "No mapping app is available.",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onLongClick = {
                    clipboard.setText(AnnotatedString(location))
                    android.widget.Toast.makeText(
                        context,
                        "Location copied.",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                },
            )
            .semantics { contentDescription = "$location. Opens in Maps. Long press to copy." }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_location_pin),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            location,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun EventDetails(event: AgendaEvent, source: CalendarSource?, model: HamViewModel,
    close: () -> Unit, manage: (String) -> Unit, copy: (EventCopyRequest) -> Unit) {
    val context = LocalContext.current
    var confirmExport by remember(event.identity) { mutableStateOf(false) }
    var exportError by remember(event.identity) { mutableStateOf("") }
    var copyError by remember(event.identity) { mutableStateOf("") }
    var remindersOpen by remember(event.identity) { mutableStateOf(false) }
    var localRemindersOpen by remember(event.identity) { mutableStateOf(false) }
    var exportBytes by remember(event.identity) { mutableStateOf<ByteArray?>(null) }
    val exportDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        val bytes = exportBytes
        exportBytes = null
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                    ?: error("Could not open the chosen document")
                android.widget.Toast.makeText(context, "Event exported", android.widget.Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { exportError = "Could not save the event. Choose another location." }
        }
    }
    var title by remember(event.identity) { mutableStateOf(event.summary) }
    val simpleSeries = source != null && source.provider == event.provider &&
        (event.provider == CalendarProviderKind.ANDROID || event.provider == CalendarProviderKind.CALDAV) &&
        event.uid != null &&
        event.recurrenceId != null &&
        RepeatSpec.supported(event.rrule) != null && !model.hasPendingDavResource(event)
    val editableSeries = simpleSeries && source?.canUpdate == true
    val removableSeries = simpleSeries && source?.canDelete == true
    val editable = source?.canUpdate == true && event.uid != null && event.recurrenceId == null &&
        !model.hasPendingDavResource(event) &&
        (event.provider != CalendarProviderKind.HOME_ASSISTANT ||
            event.recurrenceKnown && event.rrule == null)
    val removable = source != null && event.uid != null && event.recurrenceId == null &&
        !model.hasPendingDavResource(event) &&
        (event.provider == CalendarProviderKind.ANDROID && editable ||
            event.provider == CalendarProviderKind.CALDAV && source.canDelete ||
            event.provider == CalendarProviderKind.HOME_ASSISTANT && source.canDelete &&
                event.recurrenceKnown && event.rrule == null)
    var confirmDelete by remember(event.identity) { mutableStateOf(false) }
    var editSchedule by remember(event.identity) { mutableStateOf(false) }
    var editDetails by remember(event.identity) { mutableStateOf(false) }
    var optionsOpen by remember(event.identity) { mutableStateOf(false) }
    var addressOpen by remember(event.identity) { mutableStateOf(false) }
    var notesOpen by remember(event.identity) { mutableStateOf(false) }
    val imageDetails = remember(event.description) { EventImageAttachment.read(event.description) }
    var detailDescription by remember(event.identity, event.description) { mutableStateOf(imageDetails.notes) }
    var detailLocation by remember(event.identity) { mutableStateOf(event.location) }
    fun openDetails(location: String = event.location) {
        detailDescription = imageDetails.notes
        detailLocation = location
        editDetails = true
    }
    var confirmTimeChange by remember(event.identity) { mutableStateOf(false) }
    var confirmDateChange by remember(event.identity) { mutableStateOf(false) }
    val canEditAllDayDate = editable &&
        (event.provider == CalendarProviderKind.ANDROID || event.provider == CalendarProviderKind.CALDAV ||
            event.provider == CalendarProviderKind.HOME_ASSISTANT) &&
        event.allDay && runCatching { LocalDate.parse(event.end).isAfter(event.date) }
            .getOrDefault(false)
    var newDateText by remember(event.identity) { mutableStateOf(event.date.toString()) }
    val newDate = runCatching { LocalDate.parse(newDateText) }.getOrNull()
    val startLocal = remember(event.identity) { AgendaEvent.instant(event.start)
        ?.atZone(java.time.ZoneId.systemDefault()) }
    val endLocal = remember(event.identity) { AgendaEvent.instant(event.end)
        ?.atZone(java.time.ZoneId.systemDefault()) }
    val canEditTime = (editable || (editableSeries && (event.provider == CalendarProviderKind.ANDROID ||
        event.provider == CalendarProviderKind.CALDAV))) &&
        (event.provider == CalendarProviderKind.ANDROID ||
        event.provider == CalendarProviderKind.CALDAV ||
        event.provider == CalendarProviderKind.HOME_ASSISTANT) && !event.allDay &&
        startLocal != null && endLocal != null && startLocal.toLocalDate() == endLocal.toLocalDate()
    val canEditTimedDate = canEditTime && editable &&
        (event.provider == CalendarProviderKind.ANDROID || event.provider == CalendarProviderKind.CALDAV)
    val dateChanged = (canEditAllDayDate || canEditTimedDate) && newDateText != event.date.toString()
    val dateValid = !dateChanged || newDate != null
    val timeFormat = remember { com.tinkercobble.ham.data.EventEntryTime.formatter() }
    val originalStartText = startLocal?.format(timeFormat).orEmpty()
    val originalEndText = endLocal?.format(timeFormat).orEmpty()
    var startText by remember(event.identity) { mutableStateOf(originalStartText) }
    var endText by remember(event.identity) { mutableStateOf(originalEndText) }
    val providerStart = EventEntryTime.parse(startText)?.toString().orEmpty()
    val providerEnd = EventEntryTime.parse(endText)?.toString().orEmpty()
    val timeChanged = canEditTime && (startText != originalStartText || endText != originalEndText)
    val timedValid = !(timeChanged || (canEditTimedDate && dateChanged)) || runCatching {
        com.tinkercobble.ham.data.TimedEventTime.parse(newDate ?: event.date, providerStart, providerEnd)
    }.isSuccess
    val attachmentId = imageDetails.id
    val canEditDetails = editable && (event.provider == CalendarProviderKind.ANDROID ||
        event.provider == CalendarProviderKind.HOME_ASSISTANT && attachmentId == null ||
        event.provider == CalendarProviderKind.CALDAV)
    val documents = remember(event.description, event.documentUrls) { EventDocuments.read(event) }
    AlertDialog(onDismissRequest = close, title = {
        Text(event.summary, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }, text = {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val lastAllDayDate = if (event.allDay)
                runCatching { LocalDate.parse(event.end).minusDays(1) }.getOrNull() else null
            val displayDate = startLocal?.toLocalDate() ?: event.date
            Text(if (lastAllDayDate != null && lastAllDayDate.isAfter(displayDate))
                "${readableDate(displayDate)} – ${readableDate(lastAllDayDate)}" else readableDate(displayDate),
                style = MaterialTheme.typography.titleSmall)
            Text(when {
                event.allDay -> "All day"
                startLocal != null && endLocal != null && startLocal.toLocalDate() == endLocal.toLocalDate() ->
                    "$originalStartText – $originalEndText"
                else -> "${CalendarDisplay.dateTime(event.start)} – ${CalendarDisplay.dateTime(event.end)}"
            }, style = MaterialTheme.typography.bodyMedium)
            Text(event.calendarName, style = MaterialTheme.typography.bodySmall)
            when (model.pendingStateFor(event)) {
                DavPendingState.QUEUED -> Text("This event is saved on this device and awaits calendar synchronization.",
                    style = MaterialTheme.typography.bodySmall)
                DavPendingState.CONFLICT -> Text("This local draft has a server conflict. The server copy was not overwritten. Review pending changes in Settings.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                null -> Unit
            }
            when (model.pendingDeleteStateFor(event)) {
                DavPendingState.QUEUED -> Text("Removal is saved on this device and awaits calendar synchronization.",
                    style = MaterialTheme.typography.bodySmall)
                DavPendingState.CONFLICT -> Text("Removal has a server conflict. The server event was not removed. Review pending changes in Settings.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                null -> Unit
            }
            val location = EventLocationIntents.visibleLocation(event.location)
            if (location != null) {
                HorizontalDivider()
                Text("Location", style = MaterialTheme.typography.labelMedium)
                EventLocationLink(location)
                if (AddressVerification.streetAddress(location) != null) {
                    TextButton(onClick = { addressOpen = !addressOpen }) {
                        Text(if (addressOpen) "Hide address check" else "Check saved address")
                    }
                    if (addressOpen) AddressCheck(location, model.offline.value,
                        onMatch = if (canEditDetails) ({ match -> openDetails(match) }) else null)
                }
            }
            if (imageDetails.notes.isNotBlank() && !imageDetails.notes.equals("null", ignoreCase = true)) {
                if (attachmentId != null || imageDetails.notes.length > 240) {
                    TextButton(onClick = { notesOpen = !notesOpen }) {
                        Text(if (notesOpen) "Hide notes" else "Show notes")
                    }
                }
                if (notesOpen || (attachmentId == null && imageDetails.notes.length <= 240)) {
                    Text("Notes", style = MaterialTheme.typography.labelMedium)
                    SelectionContainer { Text(imageDetails.notes) }
                }
            }
            if (canEditDetails) {
                TextButton(onClick = { openDetails() }) {
                    Text("Edit location and notes")
                }
            }
            if (!documents.isEmpty) {
                Text("Supporting documents", style = MaterialTheme.typography.labelMedium)
                SupportingDocumentLinks(documents, model.offline.value)
            }
            if (editable || editableSeries) {
                TextButton(onClick = { editSchedule = !editSchedule }) {
                    Text(if (editSchedule) "Hide title and time editor" else if (canEditTime || canEditAllDayDate)
                        "Edit title and time" else "Edit title")
                }
                if (editSchedule) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    if (editableSeries) Text("Changes here apply to the entire series.",
                        style = MaterialTheme.typography.bodySmall)
                    if (canEditAllDayDate || canEditTimedDate) EventDateField(newDateText) { newDateText = it }
                    if (canEditTime) {
                        EventTimeField(startText, { startText = it }, "Start time", Modifier.fillMaxWidth())
                        EventTimeField(endText, { endText = it }, "End time", Modifier.fillMaxWidth())
                        if (!timedValid) Text("Choose valid times with the end later on the same day.",
                            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            TextButton(onClick = { optionsOpen = !optionsOpen }) {
                Text(if (optionsOpen) "Hide more options" else "More options")
            }
            if (optionsOpen) {
                Text(source?.displaySource ?: "Calendar source unavailable", style = MaterialTheme.typography.bodySmall)
                SelectionContainer { Text("Calendar ID: ${event.calendarId}", style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = { manage(event.calendarId) }) { Text("Manage this calendar") }
                TextButton(onClick = { confirmExport = true }) { Text("Export this event as ICS") }
                if (event.provider == CalendarProviderKind.ANDROID && !event.allDay &&
                    editable && source?.canCreate == true) {
                    TextButton(onClick = { remindersOpen = true }) { Text("Android calendar reminders") }
                }
                if (source != null) {
                    TextButton(onClick = { localRemindersOpen = true }) { Text("${BuildConfig.APP_NAME} local reminders") }
                }
                TextButton(onClick = {
                    runCatching {
                        EventCopyRequest(java.util.UUID.randomUUID(), EventCopyDraft.from(event),
                            event.calendarId, event.calendarName)
                    }.onSuccess { copy(it) }
                        .onFailure { copyError = "This event cannot be copied safely with the current calendar format." }
                }) { Text("Copy to another calendar") }
                if (event.provider == CalendarProviderKind.ANDROID && removable && event.rrule == null)
                    TextButton(onClick = {
                        runCatching {
                            EventCopyRequest(java.util.UUID.randomUUID(), EventCopyDraft.from(event),
                                event.calendarId, event.calendarName, event)
                        }.onSuccess { copy(it) }
                            .onFailure { copyError = "This event cannot be moved safely with the current calendar format." }
                    }) { Text("Move to another Android calendar") }
                if (exportError.isNotBlank()) Text(exportError, color = MaterialTheme.colorScheme.error)
                if (copyError.isNotBlank()) Text(copyError, color = MaterialTheme.colorScheme.error)
                if (removable || removableSeries)
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(if (removableSeries) "Remove entire series" else "Remove event")
                    }
                if (!editable && !editableSeries && !removable && !removableSeries)
                    Text("This event can't be edited here.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }, confirmButton = {
        if ((editable || editableSeries) && source != null &&
            (title != event.summary || timeChanged || dateChanged))
            Button(onClick = { if (timeChanged || (canEditTimedDate && dateChanged)) confirmTimeChange = true else if (dateChanged)
                confirmDateChange = true else if (editableSeries) {
                when (event.provider) {
                    CalendarProviderKind.ANDROID -> model.editAndroidSeriesTitle(source, event, title, close)
                    CalendarProviderKind.CALDAV -> model.editDavSeriesTitle(source, event, title, close)
                    CalendarProviderKind.HOME_ASSISTANT -> Unit
                    CalendarProviderKind.ICS -> Unit
                }
            } else model.edit(source, event, title, close) },
                enabled = timedValid && dateValid && title.isNotBlank() && !model.loading.value) {
                Text(if (editableSeries && timeChanged) "Save series time" else if (editableSeries)
                    "Save series title" else "Save change")
            }
        else TextButton(onClick = close) { Text("Close") }
    }, dismissButton = {
        if ((editable || editableSeries) && (title != event.summary || timeChanged || dateChanged))
            TextButton(onClick = close) { Text("Cancel") }
    })
    if (confirmExport) AlertDialog(
        onDismissRequest = { confirmExport = false },
        title = { Text("Export event") },
        text = { Text("Save a standalone copy of this displayed event using Android's document picker. Its title, time, location and description may be readable by the chosen storage provider. The original calendar is unchanged. Repeated events export only this occurrence; ${BuildConfig.APP_NAME} screenshot attachments are excluded.") },
        confirmButton = { Button(onClick = {
            confirmExport = false
            try {
                exportBytes = IcsSingleEventExport.render(event, java.util.UUID.randomUUID(),
                    java.time.Instant.now())
                exportDocument.launch("ham-event.ics")
            } catch (_: Exception) { exportError = "This event could not be exported." }
        }) { Text("Choose save location") } },
        dismissButton = { TextButton(onClick = { confirmExport = false }) { Text("Cancel") } },
    )
    if (editDetails && source != null && canEditDetails) {
        val savedDescription = if (detailDescription == imageDetails.notes) event.description
            else imageDetails.withNotes(detailDescription)
        val detailValid = runCatching { com.tinkercobble.ham.data.EventDraftDetails.of(
            savedDescription, detailLocation) }.isSuccess
        AlertDialog(onDismissRequest = { editDetails = false },
            title = { Text("Edit event details") },
            text = { Column(Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${event.summary} · ${source.name}")
                OutlinedTextField(detailLocation,
                    { if (it.length <= 8_192) detailLocation = it },
                    label = { Text("Location") }, modifier = Modifier.fillMaxWidth())
                AddressCheck(detailLocation, model.offline.value, onMatch = { detailLocation = it })
                OutlinedTextField(detailDescription,
                    { if (it.length <= 65_536) detailDescription = it },
                    label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                Text(if (source.provider == CalendarProviderKind.ANDROID)
                    "Save to this Android calendar. Its account may sync the change to other devices."
                else "${BuildConfig.APP_NAME} saves this change encrypted on this device and sends it directly to the selected calendar server. Review pending changes in Settings if it cannot be confirmed.",
                    style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { Button(onClick = {
                model.editEventDetails(source, event, savedDescription, detailLocation) {
                    editDetails = false
                    close()
                }
            }, enabled = detailValid &&
                (savedDescription != event.description || detailLocation != event.location) &&
                !model.loading.value) { Text("Save details") } },
            dismissButton = { TextButton(onClick = { editDetails = false }) { Text("Cancel") } })
    }
    if (confirmDelete && source != null) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text(if (removableSeries) "Remove entire series from calendar?" else "Remove event from calendar?") },
        text = { Text(if (removableSeries)
            "This removes all occurrences of this series from ${source.name}. The provider may sync that removal to other views. ${BuildConfig.APP_NAME} targets only this selected calendar resource."
            else "This removes the event from ${source.name} and may sync the removal to its account. Connected calendars may show the same underlying event elsewhere.") },
        confirmButton = { Button(onClick = {
            confirmDelete = false
            when (event.provider) {
                CalendarProviderKind.ANDROID -> if (removableSeries)
                    model.deleteAndroidSeries(source, event, close) else model.deleteAndroidEvent(source, event, close)
                CalendarProviderKind.HOME_ASSISTANT -> model.deleteHomeAssistantEvent(source, event, close)
                CalendarProviderKind.CALDAV -> if (removableSeries)
                    model.deleteDavSeries(source, event, close) else model.deleteDavEvent(source, event, close)
                CalendarProviderKind.ICS -> Unit
            }
        }, enabled = !model.loading.value) { Text(if (removableSeries) "Remove series" else "Remove event") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
    if (confirmTimeChange && source != null) AlertDialog(onDismissRequest = { confirmTimeChange = false },
        title = { Text(if (editableSeries) "Change entire series time?" else if (canEditTimedDate && dateChanged)
            "Move timed event?" else "Change event time?") },
        text = { Text("${event.summary}" + (if (title.trim() != event.summary) " → ${title.trim()}" else "") +
            " on ${event.date}: $originalStartText–$originalEndText → ${if (canEditTimedDate) newDate else event.date} $startText–$endText. Calendar: ${source.name}. " +
            (if (editableSeries) "This changes every occurrence. " else "") +
            (if (editableSeries && event.provider == CalendarProviderKind.CALDAV)
                "${BuildConfig.APP_NAME} checks the whole series. Named-zone clock edits require the device to use that calendar zone. "
            else "") +
            "Connected calendars may show the same underlying event.") },
        confirmButton = { Button(onClick = {
            confirmTimeChange = false
            when (event.provider) {
                CalendarProviderKind.ANDROID -> if (editableSeries)
                    model.editTimedAndroidSeries(source, event, title, providerStart, providerEnd, close) else
                    model.editTimedAndroid(source, event, title, providerStart, providerEnd,
                        close, newDate ?: event.date)
                CalendarProviderKind.HOME_ASSISTANT -> model.editTimedHomeAssistant(source, event, title, providerStart, providerEnd, close)
                CalendarProviderKind.CALDAV -> if (editableSeries)
                    model.editTimedDavSeries(source, event, title, providerStart, providerEnd, close) else
                    model.editTimedDav(source, event, title, providerStart, providerEnd, close,
                        newDate ?: event.date)
                CalendarProviderKind.ICS -> Unit
            }
        }, enabled = timedValid && dateValid && !model.loading.value) {
            Text(if (editableSeries) "Save entire series" else if (canEditTimedDate && dateChanged)
                "Move event" else "Save time")
        } },
        dismissButton = { TextButton(onClick = { confirmTimeChange = false }) { Text("Cancel") } })
    if (confirmDateChange && source != null && newDate != null) AlertDialog(
        onDismissRequest = { confirmDateChange = false }, title = { Text("Move all-day event?") },
        text = { Text("${event.summary}" +
            (if (title.trim() != event.summary) " → ${title.trim()}" else "") +
            " from ${event.date} to $newDate on ${source.name}. The calendar account may sync this change to other devices.") },
        confirmButton = { Button(onClick = {
            confirmDateChange = false
            when (event.provider) {
                CalendarProviderKind.ANDROID -> model.editAllDayDateAndroid(source, event, title, newDate, close)
                CalendarProviderKind.CALDAV -> model.editAllDayDateDav(source, event, title, newDate, close)
                CalendarProviderKind.HOME_ASSISTANT ->
                    model.editAllDayDateHomeAssistant(source, event, title, newDate, close)
                else -> Unit
            }
        }, enabled = !model.loading.value) { Text("Move event") } },
        dismissButton = { TextButton(onClick = { confirmDateChange = false }) { Text("Cancel") } })
    if (remindersOpen && source != null) AndroidReminderDialog(source, event) {
        remindersOpen = false
    }
    if (localRemindersOpen) LocalReminderDialog(event) { localRemindersOpen = false }
}

@Composable
private fun LocalReminderDialog(event: AgendaEvent, close: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { LocalReminderStore(context) }
    val alarms = remember(context) { LocalReminderAlarms(context) }
    val scope = rememberCoroutineScope()
    val eventKey = remember(event.identity) {
        LocalReminderPlanner.plan(event, LocalReminderWhen.MORNING_OF).eventKey
    }
    var rows by remember(eventKey) { mutableStateOf<List<LocalReminderRecord>>(emptyList()) }
    var choice by remember(eventKey) { mutableStateOf(LocalReminderWhen.MORNING_OF) }
    var keepUntilDone by remember(eventKey) { mutableStateOf(false) }
    var minutesText by remember(eventKey) { mutableStateOf("60") }
    var busy by remember(eventKey) { mutableStateOf(true) }
    var error by remember(eventKey) { mutableStateOf("") }
    var precision by remember(eventKey) { mutableStateOf("") }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { granted ->
        error = if (granted) "Notifications allowed. Tap Add local reminder again."
            else "${BuildConfig.APP_NAME} needs notification permission to deliver a local reminder."
    }
    LaunchedEffect(eventKey) {
        try {
            rows = withContext(Dispatchers.IO) { store.list().filter { it.eventKey == eventKey } }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Could not read protected local reminders on this device." }
        finally { busy = false }
    }
    AlertDialog(onDismissRequest = { if (!busy) close() },
        title = { Text("${BuildConfig.APP_NAME} local reminders") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${BuildConfig.APP_NAME} stores these reminders on this device. The calendar provider is unchanged. Its own alerts may also fire. ${BuildConfig.APP_NAME} notifications do not show event details on the lock screen.",
                style = MaterialTheme.typography.bodySmall)
            if (android.os.Build.VERSION.SDK_INT >= 31 &&
                !context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()) {
                Text("Android may delay local reminders until exact alarm access is allowed.",
                    style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(
                        android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}"))) }
                        .onFailure { error = "Open Android settings to allow Alarms & reminders." }
                }) { Text("Open Alarms & reminders settings") }
            }
            if (busy) Text("Checking reminders…")
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            if (precision.isNotBlank()) Text(precision, style = MaterialTheme.typography.bodySmall)
            if (!busy && rows.isEmpty()) Text("No ${BuildConfig.APP_NAME} local reminders for this event.")
            rows.sortedBy { it.triggerAt }.forEach { record ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val label = when (record.whenToNotify) {
                        LocalReminderWhen.PREVIOUS_EVENING -> "Previous evening"
                        LocalReminderWhen.MORNING_OF -> "Morning of event"
                        LocalReminderWhen.MINUTES_BEFORE -> "${record.minutesBefore} minutes before"
                    }
                    Text(label + if (record.keepUntilDone) " · Keep until Done" else "",
                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        busy = true; error = ""; precision = ""
                        scope.launch {
                            try {
                                rows = withContext(Dispatchers.IO) {
                                    alarms.done(record.id)
                                    store.list().filter { it.eventKey == eventKey }
                                }
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "Could not remove the local reminder." }
                            finally { busy = false }
                        }
                    }, enabled = !busy) { Text("Remove") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = choice == LocalReminderWhen.PREVIOUS_EVENING,
                    onClick = { choice = LocalReminderWhen.PREVIOUS_EVENING })
                Text("Previous evening, 6 PM")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = choice == LocalReminderWhen.MORNING_OF,
                    onClick = { choice = LocalReminderWhen.MORNING_OF })
                Text("Morning of event, 9 AM")
            }
            if (!event.allDay) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = choice == LocalReminderWhen.MINUTES_BEFORE,
                        onClick = { choice = LocalReminderWhen.MINUTES_BEFORE })
                    Text("Minutes before start")
                }
                if (choice == LocalReminderWhen.MINUTES_BEFORE)
                    OutlinedTextField(minutesText, { minutesText = it.take(5) },
                        label = { Text("Minutes (0–10080)") }, singleLine = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = keepUntilDone, onCheckedChange = { keepUntilDone = it })
                Text("Keep until Done")
            }
            if (keepUntilDone) Text("Alerts once, then stays in Pinned Reminders until Done. Opening or dismissing the notification will not clear the pin. Full event details appear after unlocking; the lock screen stays generic.",
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                if (!alarms.notificationAllowed()) {
                    if (android.os.Build.VERSION.SDK_INT >= 33)
                        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    else error = "${BuildConfig.APP_NAME} notifications are disabled on this device."
                    return@Button
                }
                val minutes = if (choice == LocalReminderWhen.MINUTES_BEFORE)
                    minutesText.toIntOrNull() else 0
                if (minutes == null) { error = "Enter a valid minute offset."; return@Button }
                busy = true; error = ""; precision = ""
                scope.launch {
                    try {
                        val exact = withContext(Dispatchers.IO) {
                            val plan = LocalReminderPlanner.plan(event, choice, minutes)
                            val saved = store.add(plan, event, keepUntilDone)
                            try { alarms.schedule(saved) }
                            catch (failure: Exception) {
                                store.remove(saved.id)
                                throw failure
                            }
                        }
                        rows = withContext(Dispatchers.IO) {
                            store.list().filter { it.eventKey == eventKey }
                        }
                        precision = if (exact) "Reminder scheduled with Android's exact alarm service."
                            else "Reminder saved. Android may deliver it later than the chosen time."
                    } catch (e: CancellationException) { throw e }
                    catch (e: IllegalStateException) {
                        error = when (e.message) {
                            "This local reminder already exists" -> "This local reminder already exists."
                            "An equivalent local reminder exists on another calendar connection" ->
                                "An equivalent local reminder already exists on another calendar connection."
                            "Reminder time has already passed" -> "That reminder time has already passed."
                            else -> "Could not schedule this reminder. Check its permissions and time."
                        }
                    } catch (_: Exception) {
                        error = "Could not schedule this reminder. Check its time and permissions."
                    } finally { busy = false }
                }
            }, enabled = !busy) { Text("Add local reminder") }
        } },
        confirmButton = { TextButton(onClick = close, enabled = !busy) { Text("Close") } })
}

@Composable
private fun AndroidReminderDialog(source: CalendarSource, event: AgendaEvent, close: () -> Unit) {
    val context = LocalContext.current
    val provider = remember(context) { AndroidCalendarProvider(context) }
    val scope = rememberCoroutineScope()
    var rows by remember(event.identity) { mutableStateOf<List<AndroidReminder>>(emptyList()) }
    var minutesText by remember(event.identity) { mutableStateOf("60") }
    var busy by remember(event.identity) { mutableStateOf(true) }
    var error by remember(event.identity) { mutableStateOf("") }
    LaunchedEffect(event.identity) {
        try { rows = withContext(Dispatchers.IO) { provider.reminders(source, event) } }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "Could not read this event's Android reminders. Refresh the event." }
        finally { busy = false }
    }
    AlertDialog(onDismissRequest = close, title = { Text("Android calendar reminders") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("These reminders belong to the Android calendar. Its account may sync them. ${BuildConfig.APP_NAME} does not create a separate notification.",
                style = MaterialTheme.typography.bodySmall)
            if (busy) Text("Checking reminders…")
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            if (!busy && rows.isEmpty()) Text("No provider reminders on this event.")
            rows.sortedBy { it.minutes }.forEach { reminder ->
                val deviceAlert = reminder.method in setOf(
                    android.provider.CalendarContract.Reminders.METHOD_DEFAULT,
                    android.provider.CalendarContract.Reminders.METHOD_ALERT)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${reminder.minutes} minutes before · ${if (deviceAlert) "Device alert" else "Provider-managed reminder"}",
                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        busy = true; error = ""
                        scope.launch {
                            try {
                                rows = withContext(Dispatchers.IO) {
                                    provider.removeReminder(source, event, reminder)
                                    provider.reminders(source, event)
                                }
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) {
                                error = "Reminder changed or could not be removed. Refresh the event."
                            } finally { busy = false }
                        }
                    }, enabled = !busy && deviceAlert) { Text("Remove") }
                }
            }
            OutlinedTextField(minutesText, { minutesText = it.take(5) },
                label = { Text("Minutes before event (0–10080)") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { minutesText = "15" }) { Text("15 min") }
                TextButton(onClick = { minutesText = "60" }) { Text("1 hour") }
                TextButton(onClick = { minutesText = "1440" }) { Text("1 day") }
            }
            Button(onClick = {
                val minutes = runCatching { AndroidReminders.minutes(minutesText) }.getOrNull()
                if (minutes == null) { error = "Enter 0–10080 minutes before the event."; return@Button }
                busy = true; error = ""
                scope.launch {
                    try {
                        rows = withContext(Dispatchers.IO) {
                            provider.addReminder(source, event, minutes)
                            provider.reminders(source, event)
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) {
                        error = "Reminder was not confirmed. Refresh the event before trying again."
                    } finally { busy = false }
                }
            }, enabled = !busy) { Text("Add provider reminder") }
        } }, confirmButton = { TextButton(onClick = close) { Text("Close") } })
}

@Composable
private fun QuickAddPage(model: HamViewModel, suggestedDate: LocalDate?, suggestedSlot: Pair<String, String>?,
    onSuggestionApplied: () -> Unit, copyRequest: EventCopyRequest?, onCopyConsumed: () -> Unit,
    paperDraft: IcsImportDraft?,
    linkInput: CalendarInput?, onLink: (CalendarInput) -> Unit,
    onScreenshot: () -> Unit, onPdf: () -> Unit, onResume: () -> Unit,
    onAddCalendar: () -> Unit, onSaved: (LocalDate, String, String) -> Unit,
    onOpenExisting: (AgendaEvent) -> Unit) {
    val context = LocalContext.current
    val templateStore = remember(context) { EventTemplateStore(context) }
    val quickDraftStore = remember(context) { QuickAddDraftStore(context) }
    var templates by remember { mutableStateOf<List<EventTemplate>>(emptyList()) }
    var templateError by remember { mutableStateOf("") }
    LaunchedEffect(templateStore) {
        runCatching { templateStore.list() }
            .onSuccess { templates = it }
            .onFailure { templateError = "Could not read protected event templates on this device." }
    }
    val scope = rememberCoroutineScope()
    val formScroll = rememberScrollState()
    var chooser by remember { mutableStateOf(false) }
    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var locationOpen by rememberSaveable { mutableStateOf(false) }
    var descriptionOpen by rememberSaveable { mutableStateOf(false) }
    val linked = linkInput?.editable
    var imported by remember { mutableStateOf(linkInput?.drafts?.takeIf { linked == null }) }
    var importIndex by remember { mutableStateOf(0) }
    var importError by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf(false) }
    var copyOrigin by remember { mutableStateOf<Pair<String, String>?>(null) }
    var moveSource by remember { mutableStateOf<AgendaEvent?>(null) }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            imported = null
            copyOrigin = null
            moveSource = null
            importIndex = 0
            importError = ""
            importing = true
            scope.launch {
                try {
                    imported = withContext(Dispatchers.IO) {
                        val bytes = context.contentResolver.openInputStream(uri)
                            ?.use(IcsSingleEventImport::readLimited)
                            ?: error("Could not open this file")
                        IcsSingleEventImport.previewAll(bytes)
                    }
                } catch (_: Exception) {
                    importError = "This ICS file could not be imported. Choose up to 50 nonrepeating events, or one finite daily, weekly or monthly series without exceptions. Timed events must be same-day, and timed series must preserve local time and duration."
                } finally { importing = false }
            }
        }
    }
    val prefs = model.calendarPreferences.value
    // Keep the chosen ID through list refreshes; never substitute an entry with the same name.
    var selectedId by rememberSaveable(model.server.value, prefs.defaultId) { mutableStateOf(prefs.defaultId) }
    LaunchedEffect(copyRequest?.id) {
        if (copyRequest != null) {
            imported = listOf(copyRequest.draft)
            importIndex = 0
            confirmImport = false
            importError = ""
            copyOrigin = copyRequest.sourceId?.let { it to copyRequest.sourceName }
            moveSource = copyRequest.moveSource
            selectedId = null
            onCopyConsumed()
        }
    }
    val choice = model.selectedWritable(selectedId).takeIf { it?.id != copyOrigin?.first &&
        (moveSource == null || it?.provider == CalendarProviderKind.ANDROID) }
    val initial = linked ?: paperDraft
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    var venue by rememberSaveable { mutableStateOf(initial?.location.orEmpty()) }
    var address by rememberSaveable { mutableStateOf("") }
    val location = ScreenshotExtraction.eventLocation(venue, address)
    var allDay by rememberSaveable { mutableStateOf(initial?.allDay ?: true) }
    var lastAllDayDateText by rememberSaveable { mutableStateOf(initial?.let {
        it.endExclusive.minusDays(1).takeIf { lastDay -> lastDay != it.date }?.toString()
    }.orEmpty()) }
    var repeatFrequency by rememberSaveable { mutableStateOf<RepeatFrequency?>(null) }
    var repeatCount by rememberSaveable { mutableStateOf("4") }
    var startTime by rememberSaveable { mutableStateOf(linked?.startText?.ifBlank { null } ?: "09:00") }
    var endTime by rememberSaveable { mutableStateOf(linked?.endText?.ifBlank { null } ?: "10:00") }
    var suggestedEnd by rememberSaveable { mutableStateOf(linked == null || linked.allDay) }
    var defaultMinutes by remember { mutableStateOf(EventEntryPreferences.defaultMinutes(context)) }
    var draftReady by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(paperDraft) {
        if (paperDraft != null) model.selectedDate.value = paperDraft.date
    }
    LaunchedEffect(linkInput?.id) {
        if (linked != null) model.selectedDate.value = linked.date
    }
    LaunchedEffect(quickDraftStore) {
        if (linkInput != null) return@LaunchedEffect
        if (draftReady || paperDraft != null) return@LaunchedEffect
        val draft = withContext(Dispatchers.IO) { quickDraftStore.load() }
        if (draft != null) {
            title = draft.title; description = draft.description
            venue = draft.venue; address = draft.address
            allDay = draft.allDay; startTime = draft.start; endTime = draft.end
            lastAllDayDateText = draft.lastDay; selectedId = draft.calendarId
            repeatFrequency = draft.repeatFrequency?.let { name ->
                RepeatFrequency.entries.firstOrNull { it.name == name }
            }
            repeatCount = draft.repeatCount
            runCatching { java.time.LocalDate.parse(draft.date) }.getOrNull()?.let {
                model.selectedDate.value = it
            }
        }
        draftReady = true
    }
    LaunchedEffect(draftReady, title, description, venue, address, allDay, startTime, endTime,
        lastAllDayDateText, selectedId, repeatFrequency, repeatCount, model.selectedDate.value) {
        if (!draftReady) return@LaunchedEffect
        delay(350)
        withContext(Dispatchers.IO) {
            if (title.isBlank() && description.isBlank() && location.isBlank() && allDay &&
                repeatFrequency == null && lastAllDayDateText.isBlank()) quickDraftStore.clear()
            else quickDraftStore.save(QuickAddDraft(title, description, location,
                model.selectedDate.value.toString(), allDay, startTime, endTime,
                lastAllDayDateText, selectedId, repeatFrequency?.name, repeatCount, venue, address))
        }
    }
    var templatesOpen by remember { mutableStateOf(false) }
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
    var saveTemplateOpen by remember { mutableStateOf(false) }
    var templateName by remember { mutableStateOf("") }
    var deleteTemplateId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(draftReady, suggestedDate, suggestedSlot) {
        if (!draftReady || (suggestedDate == null && suggestedSlot == null)) return@LaunchedEffect
        if (suggestedDate != null && model.selectedDate.value != suggestedDate) {
            model.selectedDate.value = suggestedDate
            lastAllDayDateText = ""
        }
        if (suggestedSlot != null) {
            startTime = suggestedSlot.first
            endTime = suggestedSlot.second
            allDay = false
        }
        onSuggestionApplied()
    }
    var confirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var checkingExisting by remember { mutableStateOf(false) }
    var saveFeedback by remember { mutableStateOf("") }
    var existingEvent by remember { mutableStateOf<AgendaEvent?>(null) }
    var permissionSettingsNeeded by remember { mutableStateOf(false) }
    val androidWritePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { granted ->
        model.onAndroidWritePermissionResult()
        permissionSettingsNeeded = !granted
        if (!granted) saveFeedback = "Could not enable Android calendar editing. Allow it in ${BuildConfig.APP_NAME}'s Android app permissions."
        else saveFeedback = "Android calendar editing is allowed. Choose a writable calendar below."
    }
    val repeatSpec = repeatFrequency?.let { frequency ->
        repeatCount.toIntOrNull()?.let { count -> runCatching { RepeatSpec(frequency, count) }.getOrNull() }
    }
    val repeatSupported = choice?.provider == CalendarProviderKind.ANDROID ||
        choice?.provider == CalendarProviderKind.CALDAV
    val repeatValid = repeatFrequency == null || (repeatSupported && repeatSpec != null)
    val lastAllDayDate = if (allDay && repeatFrequency == null && lastAllDayDateText.isNotBlank())
        runCatching { LocalDate.parse(lastAllDayDateText) }.getOrNull() else model.selectedDate.value
    val allDayEndExclusive = runCatching { lastAllDayDate?.plusDays(1) }.getOrNull()
    val allDayRangeValid = !allDay || repeatFrequency != null ||
        (lastAllDayDate != null && !lastAllDayDate.isBefore(model.selectedDate.value) &&
            allDayEndExclusive != null)
    val multiDay = allDay && repeatFrequency == null &&
        lastAllDayDate != null && lastAllDayDate.isAfter(model.selectedDate.value)
    val multiDaySupported = !multiDay || choice?.canCreate == true
    val normalizedStart = com.tinkercobble.ham.data.EventEntryTime.parse(startTime)?.toString().orEmpty()
    val normalizedEnd = com.tinkercobble.ham.data.EventEntryTime.parse(endTime)?.toString().orEmpty()
    LaunchedEffect(title, selectedId, model.selectedDate.value, normalizedStart, normalizedEnd) {
        existingEvent = null
    }
    val timedValid = allDay || runCatching { com.tinkercobble.ham.data.TimedEventTime.parse(
        model.selectedDate.value, normalizedStart, normalizedEnd) }.isSuccess
    val detailsValid = runCatching { com.tinkercobble.ham.data.EventDraftDetails.of(
        description, location) }.isSuccess
    val writable = model.calendars.value.any { it.canCreate }
    val manual = imported == null && copyRequest == null
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (linked != null) "Linked event" else if (manual) "New event" else "Review event", Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall)
            if (manual) Button(onClick = { saveFeedback = ""; existingEvent = null; confirm = true },
                enabled = title.isNotBlank() && timedValid && repeatValid && detailsValid &&
                    allDayRangeValid && multiDaySupported && choice != null && !saving && !importing) {
                Text("Review")
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(formScroll),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (manual) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event title") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                        QuickAddRow("Calendar", if (writable) choice?.name ?: "Choose calendar" else "Add calendar") {
                            if (writable) chooser = true else onAddCalendar()
                        }
                        androidx.compose.material3.HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("All day", Modifier.weight(1f))
                            Switch(checked = allDay, onCheckedChange = { allDay = it })
                        }
                        val first = model.selectedDate.value
                        QuickAddDate(if (multiDay) "First day" else "Date", first) { day ->
                            model.selectedDate.value = day
                        }
                        if (allDay && repeatFrequency == null) {
                            if (lastAllDayDateText.isBlank()) {
                                TextButton(onClick = {
                                    pickQuickDate(context, first, first) { lastAllDayDateText = it.toString() }
                                }) {
                                    Text("+ End date")
                                }
                            } else {
                                QuickAddDate("Last day", lastAllDayDate ?: first, first) { lastAllDayDateText = it.toString() }
                                TextButton(onClick = { lastAllDayDateText = "" }) { Text("Remove end date") }
                            }
                        }
                    }
                }
            if (!allDayRangeValid) Text("Choose a last day on or after the first day.",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            else if (!multiDaySupported) Text("Multi-day creation needs a writable calendar.",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            if (paperDraft != null) CinderFileReference.read(paperDraft.description)?.let { paper ->
                SupportingDocumentLinks(EventDocuments(emptyList(), null, paper), model.offline.value)
            }
            }
            if (manual) {
            if (!allDay) {
                EventTimeField(startTime, { value ->
                    startTime = value
                    if (suggestedEnd) {
                        endTime = com.tinkercobble.ham.data.EventEntryTime.parse(value)?.let {
                            com.tinkercobble.ham.data.EventEntryTime.suggestedEnd(it, defaultMinutes)
                        }?.toString().orEmpty()
                    }
                }, "Starts", Modifier.fillMaxWidth())
                EventTimeField(endTime, { endTime = it; suggestedEnd = false },
                    if (suggestedEnd) "Ends (suggested: $defaultMinutes min)" else "Ends", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(15, 30, 60, 120).forEach { minutes ->
                        TextButton(onClick = {
                            endTime = com.tinkercobble.ham.data.EventEntryTime.parse(startTime)?.let {
                                com.tinkercobble.ham.data.EventEntryTime.suggestedEnd(it, minutes)
                            }?.toString().orEmpty()
                            suggestedEnd = endTime.isNotBlank()
                        }) { Text(if (minutes == 60) "1 hour" else if (minutes == 120) "2 hours" else "$minutes min") }
                    }
                }
                if (advancedOpen) TextButton(onClick = {
                    defaultMinutes = listOf(15, 30, 60, 120).let { options ->
                        options[(options.indexOf(defaultMinutes) + 1) % options.size]
                    }
                    EventEntryPreferences.setDefaultMinutes(context, defaultMinutes)
                }) { Text("Default duration for new events: $defaultMinutes min · Change") }
                if (!timedValid) Text("Choose valid times with the end later on the same day. Times during a daylight-saving change are unavailable.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            }
            if (importError.isNotBlank()) Text(importError, color = MaterialTheme.colorScheme.error)
            if (manual) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Import", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onPdf) { Text("PDF") }
                    OutlinedButton(onClick = onScreenshot) { Text("Photo") }
                    TextButton(onClick = { toolsOpen = !toolsOpen }) { Text(if (toolsOpen) "Close" else "More ▾") }
                }
                if (toolsOpen) {
                    var paste by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { paste = true }, enabled = !importing && !saving) {
                        Text("Paste calendar link")
                    }
                    if (paste) {
                        var link by remember { mutableStateOf("") }
                        var invalid by remember { mutableStateOf(false) }
                        AlertDialog(onDismissRequest = { paste = false },
                            title = { Text("Open calendar link") },
                            text = {
                                Column {
                                    Text("Paste a Google or Outlook event link or a webcal subscription.")
                                    OutlinedTextField(link, { link = it; invalid = false },
                                        label = { Text("Calendar link") }, maxLines = 4, isError = invalid)
                                    if (invalid) Text("Check that the link includes the full event and its dates.")
                                }
                            },
                            confirmButton = { TextButton(enabled = link.isNotBlank(), onClick = {
                                val input = runCatching { CalendarInput.link(link) }.getOrNull()
                                if (input != null) { paste = false; onLink(input) } else invalid = true
                            }) { Text("Open") } },
                            dismissButton = { TextButton(onClick = { paste = false }) { Text("Cancel") } })
                    }
                    OutlinedButton(onClick = { importPicker.launch(arrayOf("*/*")) },
                        enabled = !importing && !model.loading.value) {
                        Text(if (importing) "Reading ICS file…" else "Open ICS event file")
                    }
                    if (com.tinkercobble.ham.data.ScreenshotDraftStore(LocalContext.current).load() != null)
                        TextButton(onClick = onResume) { Text("Resume image draft") }
                    if (templates.isNotEmpty()) OutlinedButton(onClick = { templatesOpen = true }) {
                        Text("Use event template (${templates.size})")
                    }
                    OutlinedButton(onClick = { templateName = title.trim().take(80); saveTemplateOpen = true },
                        enabled = title.isNotBlank() && title.length <= 200 && timedValid && detailsValid &&
                            (repeatFrequency == null || repeatSpec != null) && !multiDay) {
                        Text("Save form as template")
                    }
                }
            }
            if (templateError.isNotBlank()) Text(templateError, color = MaterialTheme.colorScheme.error)
            if (templatesOpen) AlertDialog(onDismissRequest = { templatesOpen = false },
                title = { Text("Event templates") },
                text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Applying a template fills this form. Choose a calendar and review before creating.")
                    templates.forEach { template ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(template.name, Modifier.weight(1f), maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = {
                                title = template.title; description = template.description
                                venue = template.location; address = ""; allDay = template.allDay
                                lastAllDayDateText = ""
                                startTime = template.startTime; endTime = template.endTime
                                repeatFrequency = template.repeat?.frequency
                                repeatCount = template.repeat?.count?.toString() ?: "4"
                                templatesOpen = false
                            }) { Text("Use") }
                            TextButton(onClick = { templatesOpen = false; deleteTemplateId = template.id }) {
                                Text("Remove")
                            }
                        }
                    }
                } }, confirmButton = { TextButton(onClick = { templatesOpen = false }) { Text("Close") } })
            deleteTemplateId?.let { id ->
                val template = templates.firstOrNull { it.id == id }
                AlertDialog(onDismissRequest = { deleteTemplateId = null },
                    title = { Text("Remove template?") },
                    text = { Text("Remove ${template?.name ?: "this template"} from this device? Calendar events are unchanged.") },
                    confirmButton = { Button(onClick = {
                        runCatching { templateStore.remove(id); templateStore.list() }
                            .onSuccess { templates = it; templateError = "" }
                            .onFailure { templateError = "Could not remove this event template." }
                        deleteTemplateId = null
                    }) { Text("Remove") } },
                    dismissButton = { TextButton(onClick = { deleteTemplateId = null }) { Text("Cancel") } })
            }
            imported?.getOrNull(importIndex)?.let { draft ->
                val paper = CinderFileReference.read(draft.description)
                Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (paper != null && copyOrigin == null) "Review event from CinderFile"
                        else if (moveSource != null) "Review Android calendar move" else if (copyOrigin != null) "Review event copy" else
                        "Review ICS import · event ${importIndex + 1} of ${imported?.size ?: 0}",
                        style = MaterialTheme.typography.titleMedium)
                    if (copyOrigin != null) Text(if (moveSource != null)
                        "Original calendar: ${copyOrigin?.second}. ${BuildConfig.APP_NAME} removes the original only after Android confirms the destination copy."
                        else "Original calendar: ${copyOrigin?.second}. The original event stays there.")
                    Text("${draft.title} · ${draft.date}" +
                        if (draft.allDay) "${if (draft.endExclusive != draft.date.plusDays(1))
                            " through ${draft.endExclusive.minusDays(1)}" else ""} · All day"
                        else " · ${draft.startText}–${draft.endText}")
                    if (draft.repeat != null) Text("Repeats: ${draft.repeat.label}")
                    if (draft.location.isNotBlank()) Text("Location: ${draft.location}")
                    if (paper != null) {
                        SupportingDocumentLinks(EventDocuments(emptyList(), null, paper), model.offline.value)
                    } else if (draft.description.isNotBlank()) Text("Description: ${draft.description}")
                    Text("Calendar: ${choice?.name ?: "Choose a writable calendar"}")
                    OutlinedButton(onClick = { chooser = true }) { Text("Choose destination calendar") }
                    val seriesSupported = draft.repeat == null || choice?.provider == CalendarProviderKind.ANDROID ||
                        choice?.provider == CalendarProviderKind.CALDAV
                    val multiDaySupported = !draft.allDay || draft.endExclusive == draft.date.plusDays(1) ||
                        choice?.canCreate == true
                    if (!seriesSupported) Text("This series needs a writable Android or CalDAV/iCloud calendar.",
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (!multiDaySupported) Text("This multi-day event needs a writable calendar.",
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (draft.repeat != null && !draft.allDay)
                        Text("${BuildConfig.APP_NAME} checked that each occurrence keeps the same local time and duration in ${draft.deviceZoneId}. CalDAV/iCloud writes use a calendar time-zone definition when UTC would shift the schedule; the provider may still refuse the series.",
                            style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { confirmImport = true }, enabled = choice != null && seriesSupported &&
                        multiDaySupported && !model.loading.value) {
                        Text(if (paper != null && copyOrigin == null) "Review and save event"
                            else if (moveSource != null) "Review move" else if (copyOrigin != null) "Review copy" else "Review import")
                    }
                    TextButton(onClick = { imported = null; importIndex = 0; confirmImport = false;
                        copyOrigin = null; moveSource = null }, enabled = !model.loading.value) {
                        Text(if (moveSource != null) "Discard move preview" else if (copyOrigin != null)
                            "Discard copy preview" else "Discard remaining file preview") }
                } }
            }
            if (confirmImport && imported?.getOrNull(importIndex) != null) {
                val draft = imported!![importIndex]
                val reviewed = model.selectedWritable(selectedId).takeIf { it?.id != copyOrigin?.first &&
                    (moveSource == null || it?.provider == CalendarProviderKind.ANDROID) }
                val seriesSupported = draft.repeat == null || reviewed?.provider == CalendarProviderKind.ANDROID ||
                    reviewed?.provider == CalendarProviderKind.CALDAV
                val multiDaySupported = !draft.allDay || draft.endExclusive == draft.date.plusDays(1) ||
                    reviewed?.canCreate == true
                AlertDialog(onDismissRequest = { confirmImport = false },
                    title = { Text(if (moveSource != null) "Move event to another Android calendar?"
                        else if (copyOrigin != null) "Copy event to another calendar?"
                        else if (draft.repeat == null) "Import event ${importIndex + 1} of ${imported?.size ?: 0}?"
                        else if (draft.allDay) "Import all-day series?" else "Import timed series?") },
                    text = { Text("Create ${draft.title} on ${reviewed?.name ?: "an unavailable calendar"} from ${draft.date}${if (draft.allDay && draft.endExclusive != draft.date.plusDays(1)) " through ${draft.endExclusive.minusDays(1)}" else ""}${draft.repeat?.let { " · ${it.label}" } ?: ""}. ${BuildConfig.APP_NAME} applies the selected calendar's normal duplicate and write checks. Only title, date/time, supported recurrence, location and description transfer. Invitations, alarms, attachments, provider IDs and other metadata are excluded. ${if (moveSource != null) "After Android confirms the destination, ${BuildConfig.APP_NAME} removes the original from ${copyOrigin?.second}. If removal fails, both events may remain for review. " else if (copyOrigin != null) "The original event stays on ${copyOrigin?.second}. " else ""}Connected calendar accounts may sync it to other devices. Repeating events copy only this displayed occurrence.") },
                    confirmButton = { Button(onClick = {
                        val id = reviewed?.id ?: return@Button
                        confirmImport = false
                        val done = {
                            val current = imported
                            if (current?.getOrNull(importIndex) == draft) {
                                importIndex += 1
                                if (importIndex >= current.size) { imported = null; importIndex = 0;
                                    copyOrigin = null; moveSource = null }
                            }
                            Unit
                        }
                        val moving = moveSource
                        if (moving != null) model.moveAndroidEvent(moving, id, draft, done)
                        else if (draft.repeat != null && !draft.allDay) model.createRecurringTimed(id, draft.date,
                            draft.startText, draft.endText, draft.title, draft.repeat,
                            draft.description, draft.location, done, draft.deviceZoneId)
                        else if (draft.repeat != null) model.createRecurringAllDay(id, draft.date, draft.title,
                            draft.repeat, draft.description, draft.location, done)
                        else if (draft.allDay) model.create(id, draft.date, draft.title,
                            draft.description, draft.location, done,
                            endExclusive = draft.endExclusive)
                        else model.createTimed(id, draft.date, draft.startText, draft.endText,
                            draft.title, draft.description, draft.location, done)
                    }, enabled = reviewed != null && seriesSupported && multiDaySupported &&
                        !model.loading.value) {
                        Text(if (moveSource != null) "Copy, confirm, then remove original" else if (copyOrigin != null) "Create copy" else if (draft.repeat == null)
                            "Create on selected calendar" else "Create series on selected calendar")
                    } },
                    dismissButton = { TextButton(onClick = { confirmImport = false }) { Text("Cancel") } })
            }
            if (saveTemplateOpen) AlertDialog(onDismissRequest = { saveTemplateOpen = false },
                title = { Text("Save event template") },
                text = { Column {
                    OutlinedTextField(templateName, { if (it.length <= 80) templateName = it },
                        label = { Text("Template name") }, singleLine = true)
                    Text("The date and calendar are never saved. Applying this template does not create an event.",
                        style = MaterialTheme.typography.bodySmall)
                } },
                confirmButton = { Button(onClick = {
                    runCatching {
                        templateStore.save(EventTemplate(UUID.randomUUID().toString(), templateName,
                            title, description, location, allDay, startTime, endTime, repeatSpec))
                        templateStore.list()
                    }.onSuccess { templates = it; templateError = ""; saveTemplateOpen = false }
                        .onFailure { templateError = "Could not save this protected event template." }
                }, enabled = templateName.isNotBlank() && templates.size < 20) { Text("Save") } },
                dismissButton = { TextButton(onClick = { saveTemplateOpen = false }) { Text("Cancel") } })
            if (manual) {
            QuickAddRow("Repeat", if (advancedOpen) "Close" else repeatSpec?.label ?: "Never") { advancedOpen = !advancedOpen }
            if (advancedOpen) {
                Text("Repeat", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = repeatFrequency == null, onClick = { repeatFrequency = null })
                    Text("Does not repeat")
                }
                RepeatFrequency.entries.forEach { frequency ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = repeatFrequency == frequency,
                            onClick = { repeatFrequency = frequency })
                        Text(frequency.label)
                    }
                }
            }
            if (repeatFrequency != null && advancedOpen) {
                OutlinedTextField(repeatCount, { repeatCount = it }, label = { Text("Occurrences (2–52)") },
                    singleLine = true)
                if (!repeatSupported)
                    Text("Repeating creation needs a writable Android or CalDAV/iCloud calendar.",
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                else if (repeatSpec == null)
                    Text("Choose 2 to 52 occurrences.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                else if (!allDay && choice?.provider == CalendarProviderKind.CALDAV)
                    Text("Timed CalDAV/iCloud repeats are checked across every occurrence. ${BuildConfig.APP_NAME} includes a calendar time-zone definition when needed to preserve local time; unsupported schedules are refused.",
                        style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { locationOpen = !locationOpen }) {
                Text(if (locationOpen) "Hide location" else if (location.isBlank()) "+ Location" else location, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (locationOpen) {
                OutlinedTextField(value = venue,
                    onValueChange = { if (it.length <= 8_192) venue = it },
                    label = { Text("Venue (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address,
                    onValueChange = { if (it.length <= 8_192) address = it },
                    label = { Text("Street address (optional)") }, modifier = Modifier.fillMaxWidth())
                AddressCheck(address, model.offline.value, onMatch = { address = it })
            }
            TextButton(onClick = { descriptionOpen = !descriptionOpen }) {
                Text(if (descriptionOpen) "Hide notes" else if (description.isBlank()) "+ Notes" else "Edit notes")
            }
            if (descriptionOpen) OutlinedTextField(value = description,
                onValueChange = { if (it.length <= 65_536) description = it },
                label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            if (saving) Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(Modifier.width(20.dp).height(20.dp), strokeWidth = 2.dp)
                Text("Saving event…")
            }
            if (saveFeedback.isNotBlank()) Text(saveFeedback,
                color = if (saveFeedback.startsWith("Could not")) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface)
            existingEvent?.let { event ->
                Button(onClick = { onOpenExisting(event) }) { Text("Show existing event on its calendar") }
            }
            if (model.calendars.value.none { it.canCreate }) {
                val androidEditingNeeded = model.androidEnabled.value &&
                    model.androidPermissionGranted.value && !model.androidWritePermissionGranted.value
                Text(if (androidEditingNeeded)
                    "Android calendar editing is off. Allow it to use calendars that permit event creation."
                    else "No writable calendars connected. Connect one before saving an event.",
                    color = MaterialTheme.colorScheme.error)
                if (androidEditingNeeded) {
                    Button(onClick = { androidWritePermission.launch(Manifest.permission.WRITE_CALENDAR) }) {
                        Text("Allow Android calendar editing")
                    }
                    if (permissionSettingsNeeded) OutlinedButton(onClick = {
                        context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")))
                    }) { Text("Open ${BuildConfig.APP_NAME} app permissions") }
                }
                Button(onClick = onAddCalendar) { Text("+ Add Calendar") }
            }
            else {
                if (selectedId != null && choice == null)
                    Text("The selected calendar is unavailable or read-only. Choose another calendar.", color = MaterialTheme.colorScheme.error)
                if (choice?.provider == CalendarProviderKind.ANDROID && !allDay && title.isNotBlank() && timedValid) {
                    OutlinedButton(onClick = {
                        val id = choice.id
                        val date = model.selectedDate.value
                        val start = normalizedStart
                        val end = normalizedEnd
                        val submittedTitle = title
                        checkingExisting = true
                        scope.launch {
                            try {
                                existingEvent = model.findExistingAndroidTimed(id, date, start, end, submittedTitle)
                                saveFeedback = if (existingEvent != null)
                                    "An event with this title and time is already on the selected calendar. Open it below."
                                else "No exact event match was found on the selected calendar."
                            } catch (_: Exception) {
                                saveFeedback = "Could not check this calendar right now. No event was changed."
                            } finally { checkingExisting = false }
                        }
                    }, enabled = !checkingExisting && !saving) {
                        Text(if (checkingExisting) "Checking calendar…" else "Check for existing event")
                    }
                }
                if (confirm) {
                    val reviewed = model.selectedWritable(selectedId)
                    AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Create event?") },
                        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text("${title.trim()} · ${model.selectedDate.value}" +
                                if (allDay) "${if (multiDay) " through $lastAllDayDate" else ""} · All day"
                                else " · $normalizedStart–$normalizedEnd")
                            if (repeatSpec != null) Text(repeatSpec.label)
                            if (location.isNotBlank()) Text("Location: ${location.trim()}")
                            if (description.isNotBlank()) Text("Description: ${description.trim()}")
                            Text(reviewed?.name ?: "Calendar unavailable")
                            reviewed?.let { Text(it.displaySource, style = MaterialTheme.typography.bodySmall) }
                            if (reviewed?.provider == CalendarProviderKind.CALDAV ||
                                reviewed?.provider == CalendarProviderKind.HOME_ASSISTANT)
                                Text(if (model.offline.value)
                                    "Offline is on. ${BuildConfig.APP_NAME} will save this change encrypted on your device and send it after you turn Offline off. Review pending changes in Settings."
                                else "${BuildConfig.APP_NAME} will save this change encrypted on your device and try to send it directly to this calendar server. If unavailable, review pending changes in Settings.",
                                    style = MaterialTheme.typography.bodySmall)
                        } },
                        confirmButton = { Button(onClick = {
                            if (saving) return@Button
                            val id = reviewed?.id ?: return@Button
                            val submittedDate = model.selectedDate.value
                            val submittedTitle = title
                            val submittedStart = normalizedStart
                            val submittedEnd = normalizedEnd
                            saving = true
                            confirm = false
                            saveFeedback = ""
                            val report: (Boolean, Boolean, String) -> Unit = { accepted, confirmed, detail ->
                                saving = false
                                if (accepted) {
                                    existingEvent = null
                                    val draftCleared = linkInput != null || paperDraft != null || runCatching { quickDraftStore.clear() }.isSuccess
                                    title = ""; description = ""; venue = ""; address = ""
                                    lastAllDayDateText = ""
                                    val notice = if (confirmed) "Event created." else detail.ifBlank {
                                        "Event saved on this device. Calendar confirmation is pending."
                                    }
                                    if (scope.isActive) onSaved(submittedDate, detail, notice +
                                        if (draftCleared) "" else " The draft could not be cleared and may reappear.")
                                } else {
                                    saveFeedback = "Could not save: $detail. Review the calendar and try again."
                                    if (!allDay && repeatSpec == null && reviewed?.provider == CalendarProviderKind.ANDROID &&
                                        (detail.contains("already appears on that calendar") ||
                                            detail.contains("already exists on that calendar"))) {
                                        scope.launch {
                                            val match = runCatching {
                                                model.findExistingAndroidTimed(id, submittedDate,
                                                    submittedStart, submittedEnd, submittedTitle)
                                            }.getOrNull()
                                            if (match != null) {
                                                existingEvent = match
                                                saveFeedback = "An event with this title and time is already on the selected calendar. No second event was created. Open the existing event below."
                                            }
                                        }
                                    }
                                }
                            }
                            if (repeatSpec != null && allDay) model.createRecurringAllDay(id,
                                model.selectedDate.value, title, repeatSpec, description, location, {}, report)
                            else if (repeatSpec != null) model.createRecurringTimed(id,
                                model.selectedDate.value, normalizedStart, normalizedEnd, title, repeatSpec,
                                description, location, {}, onResult = report)
                            else if (allDay) model.create(id, model.selectedDate.value, title,
                                description, location, {},
                                endExclusive = checkNotNull(allDayEndExclusive), onResult = report)
                            else model.createTimed(id, model.selectedDate.value, normalizedStart, normalizedEnd, title,
                                description, location, {}, report)
                        }, enabled = reviewed != null && timedValid && repeatValid && detailsValid &&
                            allDayRangeValid && multiDaySupported && !saving) {
                            Text(if (model.offline.value && (reviewed?.provider == CalendarProviderKind.CALDAV ||
                                reviewed?.provider == CalendarProviderKind.HOME_ASSISTANT)) "Save on device" else
                                if (reviewed?.provider == CalendarProviderKind.CALDAV ||
                                    reviewed?.provider == CalendarProviderKind.HOME_ASSISTANT) "Save and sync" else "Create")
                        } },
                        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
                }
            }
    }
    if (chooser) CalendarPicker(model, onDismiss = { chooser = false }, excludeId = copyOrigin?.first,
        allowHidden = paperDraft != null,
        allowedProvider = if (moveSource != null) CalendarProviderKind.ANDROID else null) {
        selectedId = it
        confirm = false
        chooser = false
    }
    }
}

@Composable
private fun QuickAddRow(label: String, value: String, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = click).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End,
            maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall)
        Text("›", color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun QuickAddDate(label: String, value: LocalDate, minimum: LocalDate? = null, choose: (LocalDate) -> Unit) {
    val context = LocalContext.current
    QuickAddRow(label, value.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))) {
        pickQuickDate(context, value, minimum, choose)
    }
}

private fun pickQuickDate(context: android.content.Context, value: LocalDate,
    minimum: LocalDate?, choose: (LocalDate) -> Unit) {
        val initial = if (minimum != null && value.isBefore(minimum)) minimum else value
        android.app.DatePickerDialog(context, { _, year, month, day ->
            choose(LocalDate.of(year, month + 1, day))
        }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
            minimum?.let { datePicker.minDate = it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        }.show()
}

@Composable
internal fun CalendarPicker(model: HamViewModel, onDismiss: () -> Unit,
    excludeId: String? = null, allowedProvider: CalendarProviderKind? = null,
    allowHidden: Boolean = false,
    onSelect: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(false) }
    val prefs = model.calendarPreferences.value
    val sources = if (showHidden) model.calendars.value.filterNot { it.id in prefs.removed }
        else model.shownCalendarSources
    val writable = CalendarSelection.writable(sources)
        .filter { it.id != excludeId && (allowedProvider == null || it.provider == allowedProvider) }
    val groups = CalendarSelection.groups(CalendarSelection.search(writable, query), prefs)
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    AlertDialog(onDismissRequest = onDismiss, title = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Choose calendar", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Close") }
        }
    },
        text = { Column {
            OutlinedTextField(query, { query = it }, label = { Text("Search calendars") }, modifier = Modifier.fillMaxWidth())
            if (allowHidden) TextButton(onClick = { showHidden = !showHidden }) {
                Text(if (showHidden) "Hide hidden calendars" else "Include hidden writable calendars")
            }
            LazyColumn(Modifier.height(if (keyboardVisible) 160.dp else 360.dp)) {
                groups.forEach { (heading, entries) ->
                    item { Text(heading, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp)) }
                    items(entries, key = { it.id }) { source ->
                        Column(Modifier.fillMaxWidth().clickable {
                            if (!model.isCalendarDisplayed(source)) model.setCalendarShown(source, true)
                            onSelect(source.id)
                        }.padding(vertical = 8.dp)) {
                            Text(source.name, fontWeight = FontWeight.SemiBold)
                            Text("Source: ${source.displaySource}", style = MaterialTheme.typography.bodySmall)
                            Text(source.id, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (groups.isEmpty()) item { Text("No matching writable calendars.") }
            }
        } },
        confirmButton = {})
}

@Composable
private fun TasksPage(model: HamViewModel, openSetup: () -> Unit) {
    val nextcloud = rememberNextcloudTasks(model.davAccounts.value, model.offline.value)
    val context = LocalContext.current
    val store = remember(context) { LocalTaskStore(context) }
    val initial = remember(store) { runCatching { store.list() } }
    var localTasks by remember(store) { mutableStateOf(initial.getOrDefault(emptyList())) }
    var localError by remember(store) { mutableStateOf(if (initial.isFailure) "Local tasks could not be opened" else "") }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LocalTask?>(null) }
    var deleting by remember { mutableStateOf<LocalTask?>(null) }
    var undoChange by remember { mutableStateOf<Pair<LocalTask?, LocalTask?>?>(null) }
    var undoMessage by remember { mutableStateOf("") }
    fun applyChange(change: () -> Unit): Boolean = try {
        change()
        localTasks = store.list()
        localError = ""
        undoMessage = ""
        true
    } catch (_: Exception) {
        localError = "Local tasks could not be saved. Existing tasks were kept."
        false
    }
    Text("Tasks", style = MaterialTheme.typography.headlineMedium)
    Text("Shared and device tasks appear below.")
    if (localError.isNotBlank()) Text(localError, color = MaterialTheme.colorScheme.error)
    if (undoMessage.isNotBlank()) Text(undoMessage, style = MaterialTheme.typography.bodySmall)
    Button(onClick = { creating = true }, enabled = localError.isBlank()) { Text("Add unscheduled task") }
    undoChange?.let { (before, after) ->
        Text("Last local task change can be undone while this page is open.",
            style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = {
            try {
                if (store.undo(before, after)) {
                    localTasks = store.list()
                    undoChange = null
                    undoMessage = "Last local task change undone."
                } else {
                    undoChange = null
                    undoMessage = "This task changed again; the last action cannot be undone."
                }
            } catch (_: Exception) {
                undoMessage = "The last local task change could not be undone. Try again."
            }
        }) { Text("Undo last task change") }
    }
    NextcloudTasksSection(nextcloud, model.davAccounts.value, model.offline.value, openSetup) { shared ->
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shared()
        item { Text("On this device", style = MaterialTheme.typography.titleMedium) }
        if (localTasks.isEmpty()) item { Text("No local tasks yet.") }
        items(localTasks.sortedWith(compareBy<LocalTask> { it.completed }.thenByDescending { it.createdAt }),
            key = { "local-${it.id}" }) { task ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = task.completed, onCheckedChange = { checked ->
                        val changed = task.copy(completed = checked)
                        if (applyChange { store.save(changed) }) undoChange = task to changed
                    }, enabled = localError.isBlank())
                    Text(task.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else null)
                }
                if (task.notes.isNotBlank()) Text(task.notes, style = MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(onClick = { editing = task }, enabled = localError.isBlank()) { Text("Edit") }
                    TextButton(onClick = { deleting = task }, enabled = localError.isBlank()) { Text("Remove") }
                }
            } }
        }
        item { Text("Home Assistant to-do lists", style = MaterialTheme.typography.titleMedium) }
        if (model.taskError.value.isNotBlank()) item { Text("Tasks could not load: ${model.taskError.value}") }
        else if (model.tasks.value.isEmpty()) item { Text("No open Home Assistant tasks are available.") }
        else items(model.tasks.value) { task ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                Text(task.summary, fontWeight = FontWeight.SemiBold)
                Text(task.listName + (task.due?.let { " · Due $it" } ?: ""), style = MaterialTheme.typography.bodySmall)
            } }
        }
      }
    }
    val draft = editing
    if (creating || draft != null) {
        var title by remember(creating, draft?.id) { mutableStateOf(draft?.title ?: "") }
        var notes by remember(creating, draft?.id) { mutableStateOf(draft?.notes ?: "") }
        AlertDialog(onDismissRequest = { creating = false; editing = null },
            title = { Text(if (draft == null) "Add unscheduled task" else "Edit local task") },
            text = { Column {
                OutlinedTextField(title, { title = it.take(200) }, label = { Text("Task") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(notes, { notes = it.take(2000) }, label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth())
            } },
            confirmButton = { Button(onClick = {
                val next = if (draft == null) LocalTask.create(title, notes)
                    else draft.copy(title = title, notes = notes).validated()
                if (applyChange { store.save(next) }) {
                    undoChange = draft to next
                    creating = false; editing = null
                }
            }, enabled = title.trim().isNotBlank()) { Text("Save") } },
            dismissButton = { TextButton(onClick = { creating = false; editing = null }) { Text("Cancel") } })
    }
    deleting?.let { task ->
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text("Remove local task?") },
            text = { Text("This removes this task from this device. Home Assistant items are unaffected.") },
            confirmButton = { Button(onClick = {
                if (applyChange { store.remove(task.id) }) {
                    undoChange = task to null
                    deleting = null
                }
            }) {
                Text("Remove")
            } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}

@Composable
private fun SearchPage(model: HamViewModel, openCalendars: (String?) -> Unit,
    onCopy: (EventCopyRequest) -> Unit) {
    var query by remember { mutableStateOf("") }
    Text("Search calendars", style = MaterialTheme.typography.headlineMedium)
    OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Find events") }, modifier = Modifier.fillMaxWidth())
    Text("Search loaded events.", style = MaterialTheme.typography.bodySmall)
    if (query.isBlank()) Text("Type a name or place to search.", Modifier.padding(top = 16.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    EventList(model.visibleEvents.filter {
        query.isNotBlank() && (it.summary.contains(query, true) || it.description.contains(query, true) || it.location.contains(query, true)) },
        model, openCalendars, onCopy)
}

@Composable
internal fun SettingsLink(title: String, summary: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
        .padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", Modifier.padding(start = 12.dp), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
internal fun SettingsPage(model: HamViewModel, onConnected: () -> Unit,
    openSetup: Boolean, onSetupConsumed: () -> Unit, onUpdateAvailable: (AvailableUpdate) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(model.server.value) }
    var section by remember { mutableStateOf("Settings") }
    var appearanceChoice by remember { mutableStateOf<String?>(null) }
    BackHandler(section != "Settings") { section = if (section in listOf("Home Assistant", "Android calendars", "Other accounts", "Offline & pending")) "Connections" else "Settings" }
    var error by remember { mutableStateOf("") }
    var updateMessage by remember { mutableStateOf("") }
    var checkingUpdate by remember { mutableStateOf(false) }
    var autoInstallUpdates by remember { mutableStateOf(AutoUpdateScheduler.isEnabled(context)) }
    var privacyOpen by remember { mutableStateOf(false) }
    var wallOptionsOpen by remember { mutableStateOf(false) }
    if (wallOptionsOpen) WallCalendarOptions(model.wallCalendarPreferences.value,
        model.shownCalendarSources, model::saveWallCalendarPreferences) { wallOptionsOpen = false }
    var backupOpen by remember { mutableStateOf(false) }
    var syncOpen by remember { mutableStateOf(false) }
    var manageOpen by remember { mutableStateOf(false) }
    var setupOpen by remember { mutableStateOf(false) }
    LaunchedEffect(openSetup) {
        if (openSetup) { setupOpen = true; onSetupConsumed() }
    }
    var showHttpWarning by remember { mutableStateOf(false) }
    var removeLocalOpen by remember { mutableStateOf(false) }
    var davKind by remember { mutableStateOf<DavKind?>(null) }
    var removeDavId by remember { mutableStateOf<String?>(null) }
    var icsConnectOpen by remember { mutableStateOf(false) }
    var removeIcsId by remember { mutableStateOf<String?>(null) }
    var discardDavId by remember { mutableStateOf<java.util.UUID?>(null) }
    var discardHaId by remember { mutableStateOf<java.util.UUID?>(null) }
    var retryHaId by remember { mutableStateOf<java.util.UUID?>(null) }
    val androidCalendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { model.enableAndroidCalendars(); manageOpen = true }
        else error = "Android calendar access was not granted. You can enable it later."
    }
    val androidWritePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.onAndroidWritePermissionResult()
        if (!granted) error = "Android calendar editing was not granted. Calendar reading still works."
    }
    BackHandler(privacyOpen) { privacyOpen = false }
    BackHandler(backupOpen) { backupOpen = false }
    BackHandler(syncOpen) { syncOpen = false }
    BackHandler(manageOpen) { manageOpen = false }
    val login = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val auth = model.authRequest.value
        val callback = result.data?.getStringExtra(HomeAssistantLoginActivity.EXTRA_CALLBACK_URL)
        if (result.resultCode == Activity.RESULT_OK && auth != null && callback != null) {
            try {
                val code = HomeAssistantAuth.callback(callback, auth)
                model.cancelAuth()
                model.connect(auth, code, onConnected)
            } catch (e: Exception) {
                error = e.message ?: "Sign-in failed"
                model.cancelAuth()
            }
        } else {
            result.data?.getStringExtra(HomeAssistantLoginActivity.EXTRA_AUTH_ERROR)?.let { error = it }
            model.cancelAuth()
        }
    }
    if (manageOpen) {
        ManageCalendarsPage(model, onBack = { manageOpen = false },
            onAddCalendar = { manageOpen = false; setupOpen = true },
            onFindCalendar = { manageOpen = false; section = "Find a calendar" })
        return
    }
    if (privacyOpen) {
        PrivacyConnectionPage(model, onBack = { privacyOpen = false })
        return
    }
    if (backupOpen) {
        LocalBackupPage(onBack = { backupOpen = false })
        return
    }
    if (syncOpen) {
        PreferenceSyncPage(offline = model.offline.value, sources = model.calendars.value,
            syncBusy = model.preferenceSyncBusy.value,
            syncMessage = model.preferenceSyncMessage.value,
            onSync = model::syncGlobalSettings, onBack = { syncOpen = false })
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(remember(section) { androidx.compose.foundation.ScrollState(0) }), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (section != "Settings") TextButton(onClick = {
        section = if (section in listOf("Home Assistant", "Android calendars", "Other accounts", "Offline & pending")) "Connections" else "Settings"
    }) { Text("‹ Back") }
    Text(section, style = MaterialTheme.typography.headlineMedium)
    if (section == "Settings") {
        SettingsLink("Calendars", "${model.shownCalendarSources.size} shown") { manageOpen = true }
        SettingsLink("Connections", if (model.connected.value) "Home Assistant configured · review status" else "Home Assistant not connected") { section = "Connections" }
        SettingsLink("Appearance", "${model.calendarPreferences.value.defaultView.label} · ${model.weekStart.value.label}") { section = "Appearance" }
        SettingsLink("Widgets", "Choose calendars for Upcoming and Month") { section = "Widgets" }
        SettingsLink("Wall Calendar", "Display, calendars and colors") { wallOptionsOpen = true }
        SettingsLink("Reminders", "Notification permissions and delivery") { section = "Reminders" }
        SettingsLink("Backup & settings sync", "Backup, restore and device settings") { section = "Backup & settings sync" }
        SettingsLink("Updates", "Version ${BuildConfig.VERSION_NAME} · check for updates") { section = "Updates" }
        SettingsLink("Help & privacy", "Connection details and privacy") { privacyOpen = true }
        SettingsLink("Missing a calendar?", "Find hidden calendars or connect a source") { section = "Find a calendar" }
    }
    if (section == "Find a calendar") {
        Text("Calendars can be hidden, outside your selected group, or supplied by a disconnected account.")
        SettingsLink("Review calendar visibility", "Open the Hidden tab to restore a calendar") { manageOpen = true }
        SettingsLink("Home Assistant", if (model.connected.value) "Review connection and refresh" else "Not connected · connect to find its calendars") { section = "Home Assistant" }
        SettingsLink("Android & Google calendars", if (model.androidEnabled.value && model.androidPermissionGranted.value) "Enabled · review phone calendars" else "Allow access to calendars on this phone") { section = "Android calendars" }
        SettingsLink("Add another calendar", "iCloud, calendar subscription or other source") { setupOpen = true }
        if (model.offline.value) SettingsLink("Offline is on", "Open Offline settings to resume remote reads") { section = "Offline & pending" }
        SettingsLink("Refresh calendars", "Check connected sources again") { model.refresh() }
    }
    if (section == "Connections") {
        SettingsLink("Home Assistant", if (model.connected.value) "Configured · check connection details" else "Not connected") { section = "Home Assistant" }
        SettingsLink("Android calendars", if (model.androidEnabled.value && model.androidPermissionGranted.value) "Calendar access enabled" else "Calendar access needed") { section = "Android calendars" }
        SettingsLink("Other accounts", "${model.davAccounts.value.size} CalDAV/iCloud · ${model.icsSubscriptions.value.size} subscriptions") { section = "Other accounts" }
        SettingsLink("Offline & pending", "Offline ${if (model.offline.value) "on" else "off"} · ${model.haPending.value.size + model.davPending.value.size} pending changes") { section = "Offline & pending" }
        SettingsLink("Add calendar", "Connect an existing source or create a local calendar") { setupOpen = true }
    }
    if (section == "Reminders") {
        Text("Choose a reminder on an event. Android controls how reminders are delivered.")
        SettingsLink("Notification settings", "Open Android notification controls for ${BuildConfig.APP_NAME}") {
            val notificationSettings = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                notificationSettings.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                notificationSettings.putExtra("app_package", context.packageName)
                notificationSettings.putExtra("app_uid", context.applicationInfo.uid)
            }
            try {
                context.startActivity(notificationSettings)
            } catch (_: ActivityNotFoundException) {
                val appInfo = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null))
                try {
                    context.startActivity(appInfo)
                } catch (_: ActivityNotFoundException) {
                    model.message.value = "Open Android Settings, choose Apps, then ${BuildConfig.APP_NAME}."
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT >= 31) SettingsLink("Alarms & reminders", "Review exact alarm access in Android") {
            context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                android.net.Uri.parse("package:${context.packageName}")))
        }
    }
    if (section == "Widgets") {
        CalendarWidgetSettingsContent(model)
    }
    if (section == "Appearance") {
        var pinHint by remember { mutableIntStateOf(0) }
        SettingsLink("Default view", model.calendarPreferences.value.defaultView.label) { appearanceChoice = "Default view" }
        SettingsLink("Week starts", model.weekStart.value.label) { appearanceChoice = "Week starts" }
        WidgetCheckbox("Show event times in Month", model.monthShowsTimes.value) { checked ->
            if (!model.setMonthShowsTimes(checked)) model.message.value = "Could not save Month display setting"
        }
        Text("Times follow your locale: ${com.tinkercobble.ham.data.EventEntryTime.display(java.time.LocalTime.of(15, 30))}", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = {
            val requested = runCatching { DateIconWidget.requestPin(context) }.getOrDefault(false)
            pinHint = if (requested) R.string.date_icon_pin_confirm else R.string.date_icon_pin_manual
        }) { Text(stringResource(R.string.date_icon_add)) }
        if (pinHint != 0) Text(stringResource(pinHint), style = MaterialTheme.typography.bodySmall)
    }
    appearanceChoice?.let { choiceTitle -> AlertDialog(onDismissRequest = { appearanceChoice = null },
        title = { Text(choiceTitle) }, text = { Column {
    if (choiceTitle == "Default view") {
    CalendarView.entries.forEach { choice ->
        Row(Modifier.fillMaxWidth().clickable { model.setDefaultCalendarView(choice); appearanceChoice = null },
            verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = model.calendarPreferences.value.defaultView == choice,
                onClick = { model.setDefaultCalendarView(choice); appearanceChoice = null })
            Text(if (choice == CalendarView.MONTH) "Full month" else choice.label)
        }
    }
    } else {
    WeekStart.entries.forEach { choice ->
        Row(Modifier.fillMaxWidth().clickable { model.setWeekStart(choice); appearanceChoice = null },
            verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = model.weekStart.value == choice, onClick = { model.setWeekStart(choice); appearanceChoice = null })
            Text(choice.label)
        }
    }
    }
        } }, confirmButton = { TextButton(onClick = { appearanceChoice = null }) { Text("Done") } }) }
    if (section == "Offline & pending") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Offline", modifier = Modifier.weight(1f))
        Switch(checked = model.offline.value, onCheckedChange = model::setOffline)
    }
    Text("Use saved calendars without ${BuildConfig.APP_NAME} connecting to Home Assistant, CalDAV, ICS feeds, or update servers. " +
        "Supported remote edits are saved securely on this device and sync after you turn Offline off. " +
        "Android account calendars may still sync through Android settings.",
        style = MaterialTheme.typography.bodySmall)
    }
    if (section == "Backup & settings sync") {
    OutlinedButton(onClick = { backupOpen = true }) { Text("Encrypted local content backup") }
    OutlinedButton(onClick = { syncOpen = true }) { Text("Calendar Settings Sync") }
        Text("Moving from the previous HAM DEV installation? Copy its calendar choices here before signing in. The previous app stays installed.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = {
            try {
                model.importLegacySettings()
                address = model.server.value
                error = ""
            } catch (_: Exception) {
                error = "Could not copy settings. Keep the previous HAM DEV app installed and try again after its migration update."
            }
        }) { Text("Copy settings from previous HAM DEV") }
    }
    if (section == "Home Assistant") {
    if (model.connected.value) {
        Text(if (BuildConfig.DEBUG && model.demoPreview.value)
            "Demo preview — no Home Assistant connection" else "Home Assistant configured: ${model.server.value}")
        SettingsLink("Check connection", "Last successful check: ${model.lastConnection.value?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("MMM d, h:mm a")) ?: "Not recorded"}") { model.refreshConnectionStatus() }
        Button(onClick = model::refresh) { Text("Refresh calendars") }
        SettingsLink("Review discovered calendars", "Show or hide the calendars from this connection") { manageOpen = true }
        OutlinedButton(onClick = { privacyOpen = true }) { Text("Privacy & Connection") }
        Text("Reconnect if Home Assistant asks you to sign in again. Your current connection stays active until sign-in succeeds.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { model.beginAuth(model.server.value) }, enabled = !model.loading.value) {
            Text("Reconnect Home Assistant")
        }
    } else {
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Home Assistant address") },
            placeholder = { Text("https://your-home-assistant.example") }, modifier = Modifier.fillMaxWidth())
        Text("Use HTTPS away from home.", style = MaterialTheme.typography.bodySmall)
        Button(onClick = {
            if (address.trim().startsWith("http://", ignoreCase = true)) showHttpWarning = true
            else model.beginAuth(address)
        }, enabled = !model.loading.value && address.isNotBlank()) { Text("Connect ${BuildConfig.APP_NAME} to Home Assistant") }
    }
    }
    if (section == "Android calendars") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Google Calendar setup", Modifier.weight(1f))
        SetupInfo("Set up editable Google calendars",
            "1. In Android’s account settings, turn on Calendar sync for your Google account.\n\n" +
            "2. Here, tap Connect Android calendars and Allow Android calendar editing.\n\n" +
            "3. In Manage calendars, choose a Google calendar marked Writable. A shared calendar needs edit access from its owner.")
    }
    SettingsLink("Phone account settings", "Manage which Google and other calendars synchronize to Android") {
        context.startActivity(Intent(android.provider.Settings.ACTION_SYNC_SETTINGS))
    }
    Text("Use calendars already synchronized to this device, including Google calendars. ${BuildConfig.APP_NAME} reads events only from calendars you choose; editing needs separate permission and a writable calendar.",
        style = MaterialTheme.typography.bodySmall)
    if (model.androidEnabled.value && model.androidPermissionGranted.value) {
        OutlinedButton(onClick = model::disableAndroidCalendars) { Text("Disconnect Android calendars") }
        if (!model.androidWritePermissionGranted.value) {
            Text("To create events in writable device calendars, allow Android calendar editing. ${BuildConfig.APP_NAME} checks each calendar's access level before writing.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { androidWritePermission.launch(Manifest.permission.WRITE_CALENDAR) }) {
                Text("Allow Android calendar editing")
            }
        } else {
            Text("Create an optional ${BuildConfig.APP_NAME} calendar stored by Android without a calendar sync account. Other calendar apps with permission may see it. Android backup behavior depends on device settings.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = model::createLocalCalendar,
                enabled = !model.loading.value) { Text("Create or find ${BuildConfig.APP_NAME} local calendar") }
            if (model.hamLocalCalendarId.value != null) {
                TextButton(onClick = { removeLocalOpen = true }, enabled = !model.loading.value) {
                    Text("Remove empty ${BuildConfig.APP_NAME} local calendar")
                }
            }
        }
    } else OutlinedButton(onClick = {
        if (model.androidPermissionGranted.value) { model.enableAndroidCalendars(); manageOpen = true }
        else androidCalendarPermission.launch(Manifest.permission.READ_CALENDAR)
    }) { Text("Connect Android calendars") }
    if (model.hasAgendaSource) {
        Text(com.tinkercobble.ham.data.CalendarSourceOverview.counts(model.calendars.value).label(),
            Modifier.padding(top = 12.dp))
    }
    OutlinedButton(onClick = { manageOpen = true }) { Text("Manage calendars and diagnostics") }
    }
    if (section == "Other accounts") {
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    Text("Other calendar accounts", style = MaterialTheme.typography.titleMedium)
    Text("Connect iCloud with an Apple app-specific password, or connect another HTTPS CalDAV server. Enter credentials only on this device.",
        style = MaterialTheme.typography.bodySmall)
    OutlinedButton(onClick = { davKind = DavKind.ICLOUD }) { Text("Connect iCloud Calendar") }
    OutlinedButton(onClick = { davKind = DavKind.CALDAV }) { Text("Connect CalDAV server") }
    model.davAccounts.value.forEach { account ->
        Text("${if (account.kind == DavKind.ICLOUD) "iCloud" else "CalDAV"} · ${account.username}")
        TextButton(onClick = { removeDavId = account.id }, enabled = !model.davBusy.value) {
            Text("Remove this connection")
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    Text("ICS subscriptions", style = MaterialTheme.typography.titleMedium)
    Text("Subscribe to a public or private HTTPS calendar feed. Feeds are read-only; private URLs and optional sign-in details stay encrypted on this device. Each feed remains hidden until you choose it in Manage calendars.",
        style = MaterialTheme.typography.bodySmall)
    OutlinedButton(onClick = { icsConnectOpen = true }) { Text("Add ICS subscription") }
    model.icsSubscriptions.value.forEach { subscription ->
        Text(subscription.name)
        TextButton(onClick = { removeIcsId = subscription.id }, enabled = !model.icsBusy.value) {
            Text("Remove this subscription")
        }
    }
    if (model.icsMessage.value.isNotBlank()) Text(model.icsMessage.value,
        style = MaterialTheme.typography.bodySmall)
    }
    if (section == "Offline & pending") {
    if (model.haPending.value.isNotEmpty()) {
        Text("Pending Home Assistant changes", style = MaterialTheme.typography.titleMedium)
        Text("Creations, edits and removals stay encrypted on this device. " +
            (if (model.offline.value) "${BuildConfig.APP_NAME} pauses server checks until Offline is turned off. "
            else "${BuildConfig.APP_NAME} rechecks the calendar before sending. ") +
            "An uncertain request is never resent automatically.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = model::syncHaPending,
            enabled = !model.haBusy.value && !model.offline.value) {
            Text("Check pending Home Assistant changes")
        }
        model.haPending.value.forEach { pending ->
            val calendar = model.calendars.value.find { it.id == pending.calendarId }
            Text("${pending.operation.name.lowercase().replaceFirstChar { it.uppercase() }} · ${calendar?.name ?: "Unavailable calendar"} · ${pending.title} · ${pending.state.name.lowercase().replace('_', ' ')}",
                style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { discardHaId = pending.id }, enabled = !model.haBusy.value) {
                Text("Discard this pending change")
            }
            if (pending.state == com.tinkercobble.ham.data.HaPendingState.AWAITING_CONFIRMATION) {
                TextButton(onClick = { model.checkUncertainHaPending(pending.id) },
                    enabled = !model.haBusy.value && !model.offline.value) {
                    Text("Check this change on Home Assistant")
                }
                model.haCheckResults.value[pending.id]?.let { result ->
                    Text(result, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { retryHaId = pending.id },
                    enabled = !model.haBusy.value && !model.offline.value) {
                    Text("Review and retry this change")
                }
            }
        }
    }
    if (model.haMessage.value.isNotBlank()) Text(model.haMessage.value,
        style = MaterialTheme.typography.bodySmall)
    if (model.davPending.value.isNotEmpty()) {
        Text("Pending calendar changes", style = MaterialTheme.typography.titleMedium)
        Text("Changes stay encrypted on this device until the calendar server confirms them. " +
            (if (model.offline.value) "${BuildConfig.APP_NAME} pauses synchronization until Offline is turned off. "
            else "${BuildConfig.APP_NAME} retries queued changes when Android allows network work, even while the app is closed. ") +
            "Conflicts stay for your review.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = model::syncDavPending,
            enabled = !model.davBusy.value && !model.offline.value) {
            Text("Synchronize pending changes")
        }
        model.davPending.value.forEach { pending ->
            val calendar = model.calendars.value.find { it.id == pending.calendarId }
            Text("${pending.operation.name.lowercase().replaceFirstChar { it.uppercase() }} · ${calendar?.name ?: "Unavailable calendar"} · ${pending.state.name.lowercase()}",
                style = MaterialTheme.typography.bodySmall)
            if (pending.operation == DavOperation.CREATE && pending.state == DavPendingState.CONFLICT)
                Text("${BuildConfig.APP_NAME} could not safely confirm this creation. Check the calendar for a matching event or an incomplete server read before discarding it or creating another.",
                    style = MaterialTheme.typography.bodySmall)
            if (pending.canReview) TextButton(onClick = {
                if (pending.operation == DavOperation.DELETE) model.reviewDavDeleteConflict(pending.id)
                else model.reviewDavConflict(pending.id)
            }, enabled = !model.davBusy.value) {
                Text(if (pending.operation == DavOperation.DELETE) "Review removal conflict"
                    else "Review title conflict")
            }
            if (pending.canReviewDetails) TextButton(onClick = {
                model.reviewDavDetailsConflict(pending.id)
            }, enabled = !model.davBusy.value) { Text("Review detail conflict") }
            TextButton(onClick = { discardDavId = pending.id }, enabled = !model.davBusy.value) {
                Text("Discard this pending change")
            }
        }
    }
    }
    model.davConflictReview.value?.let { review ->
        AlertDialog(onDismissRequest = model::dismissDavConflictReview,
            title = { Text("Review calendar title conflict") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(review.calendarName)
                Text("Original: ${review.originalTitle}")
                Text("Server now: ${review.serverTitle}")
                Text("Your title: ${review.proposedTitle}")
                Text("Apply your title to the current server event? ${BuildConfig.APP_NAME} will retain its other current details and will only write if it has not changed since this review.")
            } },
            confirmButton = { Button(onClick = { model.applyDavConflictReview(review.id) },
                enabled = !model.davBusy.value) { Text("Apply my title") } },
            dismissButton = { TextButton(onClick = model::dismissDavConflictReview) {
                Text("Keep pending") } })
    }
    model.davDetailsConflictReview.value?.let { review ->
        AlertDialog(onDismissRequest = model::dismissDavDetailsConflictReview,
            title = { Text("Review calendar detail conflict") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${review.eventTitle} · ${review.calendarName}")
                Text("Original location: ${review.originalLocation.ifBlank { "(empty)" }}")
                Text("Server location: ${review.serverLocation.ifBlank { "(empty)" }}")
                Text("Your location: ${review.proposedLocation.ifBlank { "(empty)" }}")
                Text("Original description: ${review.originalDescription.ifBlank { "(empty)" }}")
                Text("Server description: ${review.serverDescription.ifBlank { "(empty)" }}")
                Text("Your description: ${review.proposedDescription.ifBlank { "(empty)" }}")
                Text("Apply your location and description to the current server event? ${BuildConfig.APP_NAME} will retain its other current fields and write only if the resource has not changed since this review.")
            } },
            confirmButton = { Button(onClick = { model.applyDavDetailsConflictReview(review.id) },
                enabled = !model.davBusy.value) { Text("Apply my details") } },
            dismissButton = { TextButton(onClick = model::dismissDavDetailsConflictReview) {
                Text("Keep pending") } })
    }
    model.davDeleteConflictReview.value?.let { review ->
        AlertDialog(onDismissRequest = model::dismissDavDeleteConflictReview,
            title = { Text("Review calendar removal conflict") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(review.calendarName)
                Text(review.eventTitle)
                Text("The server's event content still matches the copy ${BuildConfig.APP_NAME} saved when you requested removal, but its ETag changed. Remove this exact item now? ${BuildConfig.APP_NAME} will check it again and use a conditional request. If its content changes, the removal stays pending.")
            } },
            confirmButton = { Button(onClick = { model.applyDavDeleteConflict(review.id) },
                enabled = !model.davBusy.value) { Text("Remove this item") } },
            dismissButton = { TextButton(onClick = model::dismissDavDeleteConflictReview) {
                Text("Keep pending") } })
    }
    if (model.davMessage.value.isNotBlank()) Text(model.davMessage.value,
        style = MaterialTheme.typography.bodySmall)
    if (setupOpen) AlertDialog(onDismissRequest = { setupOpen = false },
        title = { Text("Add Calendar") },
        text = { Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Connect an existing calendar", style = MaterialTheme.typography.titleMedium)
            Text("Android calendars already synchronized to this device, including Google calendars, need Android calendar permission. ${BuildConfig.APP_NAME} does not sign in to Google separately.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                setupOpen = false
                if (model.androidPermissionGranted.value) { model.enableAndroidCalendars(); manageOpen = true }
                else androidCalendarPermission.launch(Manifest.permission.READ_CALENDAR)
            }) { Text("Android & Google calendars") }
            OutlinedButton(onClick = { setupOpen = false; davKind = DavKind.ICLOUD }) {
                Text("iCloud Calendar") }
            OutlinedButton(onClick = { setupOpen = false; davKind = DavKind.CALDAV }) {
                Text("CalDAV server") }
            OutlinedButton(onClick = { setupOpen = false; section = "Home Assistant" }) {
                Text("Home Assistant")
            }
            OutlinedButton(onClick = { setupOpen = false; icsConnectOpen = true }) {
                Text("ICS subscription (read-only)") }
            HorizontalDivider()
            Text("Create a new calendar", style = MaterialTheme.typography.titleMedium)
            Text("${BuildConfig.APP_NAME} can create a local Android calendar on this device after you allow calendar reading and editing. Google, iCloud and Home Assistant calendars are created in their own services.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                setupOpen = false
                if (model.androidEnabled.value && model.androidWritePermissionGranted.value)
                    model.createLocalCalendar()
                else { section = "Android calendars"; error = "Allow calendar access and editing here, then create the local calendar." }
            }) { Text("Create ${BuildConfig.APP_NAME} local calendar") }
            if (model.calendars.value.isNotEmpty()) OutlinedButton(onClick = {
                setupOpen = false; manageOpen = true
            }) { Text("Manage connected calendars") }
        } },
        confirmButton = { TextButton(onClick = { setupOpen = false }) { Text("Done") } })
    davKind?.let { kind -> DavConnectDialog(kind, model, onClose = { davKind = null }) }
    if (icsConnectOpen) IcsConnectDialog(model, onClose = { icsConnectOpen = false })
    removeIcsId?.let { id -> AlertDialog(onDismissRequest = { removeIcsId = null },
        title = { Text("Remove ICS subscription from ${BuildConfig.APP_NAME}?") },
        text = { Text("${BuildConfig.APP_NAME} will remove this feed address, its encrypted local access details, and its cached events. Other calendars remain intact. The remote calendar is not changed.") },
        confirmButton = { Button(onClick = { model.removeIcs(id); removeIcsId = null }) {
            Text("Remove") } },
        dismissButton = { TextButton(onClick = { removeIcsId = null }) { Text("Cancel") } }) }
    removeDavId?.let { id -> AlertDialog(onDismissRequest = { removeDavId = null },
        title = { Text("Remove calendar account from ${BuildConfig.APP_NAME}?") },
        text = { Text("${BuildConfig.APP_NAME} will remove this account's encrypted local credential, loaded events, and pending calendar changes. Other accounts stay intact. Revoke an iCloud app-specific password separately in your Apple Account if needed.") },
        confirmButton = { Button(onClick = { model.removeDav(id); removeDavId = null }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { removeDavId = null }) { Text("Cancel") } }) }
    discardDavId?.let { id -> AlertDialog(onDismissRequest = { discardDavId = null },
        title = { Text("Discard pending calendar change?") },
        text = { Text("${BuildConfig.APP_NAME} will remove only this unsynchronized change from this device. A change already accepted by a calendar server cannot be undone here.") },
        confirmButton = { Button(onClick = { model.discardDavPending(id); discardDavId = null }) {
            Text("Discard") } },
        dismissButton = { TextButton(onClick = { discardDavId = null }) { Text("Cancel") } }) }
    discardHaId?.let { id -> AlertDialog(onDismissRequest = { discardHaId = null },
        title = { Text("Discard pending Home Assistant change?") },
        text = { Text("${BuildConfig.APP_NAME} will remove only its encrypted pending copy. A request that already reached Home Assistant may still take effect; discarding here cannot undo it.") },
        confirmButton = { Button(onClick = { model.discardHaPending(id); discardHaId = null }) {
            Text("Discard") } },
        dismissButton = { TextButton(onClick = { discardHaId = null }) { Text("Cancel") } }) }
    retryHaId?.let { id ->
        val pending = model.haPending.value.firstOrNull { it.id == id }
        if (pending != null && pending.state ==
            com.tinkercobble.ham.data.HaPendingState.AWAITING_CONFIRMATION) AlertDialog(onDismissRequest = { retryHaId = null },
            title = { Text("Retry this Home Assistant change?") },
            text = { Text(buildString {
                append(model.calendars.value.find { it.id == pending.calendarId }?.name ?: "Unavailable calendar")
                append("\n\n")
                append(if (pending.operation == com.tinkercobble.ham.data.HaOperation.CREATE)
                    "Proposed new event: " else "Original event: ")
                append(pending.title)
                append(" · ")
                append(com.tinkercobble.ham.data.CalendarDisplay.dateTime(pending.originalStart))
                append(" – ")
                append(com.tinkercobble.ham.data.CalendarDisplay.dateTime(pending.originalEnd))
                if (pending.originalLocation.isNotBlank()) append("\nLocation: ${pending.originalLocation}")
                if (pending.originalDescription.isNotBlank()) append("\nDescription: ${pending.originalDescription}")
                when (pending.operation) {
                    com.tinkercobble.ham.data.HaOperation.CREATE -> Unit
                    com.tinkercobble.ham.data.HaOperation.UPDATE -> pending.target?.let { target ->
                        append("\n\nProposed edit: ")
                        append(target.summary)
                        append(" · ")
                        append(com.tinkercobble.ham.data.CalendarDisplay.dateTime(target.start))
                        append(" – ")
                        append(com.tinkercobble.ham.data.CalendarDisplay.dateTime(target.end))
                        if (target.location != pending.originalLocation)
                            append("\nLocation: ${target.location.ifBlank { "(cleared)" }}")
                        if (target.description != pending.originalDescription)
                            append("\nDescription: ${target.description.ifBlank { "(cleared)" }}")
                    }
                    com.tinkercobble.ham.data.HaOperation.DELETE -> append("\n\nProposed: remove this event")
                }
                append("\n\nHAM did not receive a reliable result from the earlier request. Check the calendar in Home Assistant first. If you continue, ${BuildConfig.APP_NAME} will recheck the same account, calendar permission and matching events before sending again. A delayed earlier request could still take effect.")
            }, Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) },
            confirmButton = { Button(onClick = {
                model.retryUncertainHaPending(id); retryHaId = null
            }, enabled = !model.haBusy.value) { Text("Retry after review") } },
            dismissButton = { TextButton(onClick = { retryHaId = null }) { Text("Cancel") } })
    }
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    model.authRequest.value?.let { auth ->
        AlertDialog(onDismissRequest = model::cancelAuth,
            title = { Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AndroidView(factory = { deviceContext -> ImageView(deviceContext).apply {
                    setImageResource(R.mipmap.ic_launcher)
                    contentDescription = "${BuildConfig.APP_NAME} icon"
                } }, modifier = Modifier.size(48.dp))
                Text("Connect ${BuildConfig.APP_NAME}", style = MaterialTheme.typography.titleLarge)
            } }, text = { Column(Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("You're about to allow ${BuildConfig.APP_NAME} to connect to your Home Assistant instance.")
                Text("${BuildConfig.APP_NAME} communicates directly with Home Assistant. Authorization tokens and cached calendar data are encrypted in ${BuildConfig.APP_NAME}'s private storage on this device.")
                Text("Your password is entered on Home Assistant's own sign-in page. ${BuildConfig.APP_NAME} does not store your password or send your Home Assistant credentials or calendar data to TinkerCobble.")
                if (!auth.usesPkce) Text("This Home Assistant version does not advertise PKCE S256. ${BuildConfig.APP_NAME} will use its compatible sign-in flow and validate the one-time response. Your current connection stays active until sign-in succeeds.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } }, confirmButton = { Button(onClick = {
                login.launch(Intent(context, HomeAssistantLoginActivity::class.java)
                    .putExtra(HomeAssistantLoginActivity.EXTRA_AUTHORIZE_URL, auth.authorizeUrl)
                    .putExtra(HomeAssistantLoginActivity.EXTRA_REDIRECT_URI, auth.redirect))
            }) { Text("Continue") } },
            dismissButton = { TextButton(onClick = model::cancelAuth) { Text("Cancel") } })
    }
    if (removeLocalOpen) AlertDialog(onDismissRequest = { removeLocalOpen = false },
        title = { Text("Remove ${BuildConfig.APP_NAME} local calendar?") },
        text = { Text("${BuildConfig.APP_NAME} will remove only its own local Android calendar, and only if it has no events. Other calendars and events stay unchanged.") },
        confirmButton = { Button(onClick = {
            removeLocalOpen = false
            model.removeEmptyLocalCalendar()
        }) { Text("Remove empty calendar") } },
        dismissButton = { TextButton(onClick = { removeLocalOpen = false }) { Text("Cancel") } })
    if (showHttpWarning) AlertDialog(onDismissRequest = { showHttpWarning = false },
        title = { Text("Unencrypted local connection") },
        text = { Text("HTTP traffic is not protected by HTTPS. Continue only if you trust this local network.") },
        confirmButton = { Button(onClick = { showHttpWarning = false; model.beginAuth(address) }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = { showHttpWarning = false }) { Text("Cancel") } })
    if (section == "Updates") {
    if (model.offline.value) SettingsLink("Updates paused while Offline is on", "Open Offline settings") { section = "Offline & pending" }
    Text("Installed: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    Text("Updates", style = MaterialTheme.typography.titleMedium)
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Install verified updates automatically on Wi-Fi", modifier = Modifier.weight(1f))
            Switch(checked = autoInstallUpdates, onCheckedChange = {
                autoInstallUpdates = it
                AutoUpdateScheduler.setEnabled(context, it)
            })
        }
        Text("${BuildConfig.APP_NAME} installs when it is in the background. Android may still ask for approval. " +
            "Automatic installation needs Allow from this source enabled for ${BuildConfig.APP_NAME}.",
            style = MaterialTheme.typography.bodySmall)
    } else {
        Text("${BuildConfig.APP_NAME} checks for updates automatically. This Android version requires approval to install them.",
            style = MaterialTheme.typography.bodySmall)
    }
    OutlinedButton(onClick = {
        checkingUpdate = true
        updateMessage = ""
        scope.launch {
            val result = UpdateService.check(context, manual = true)
            updateMessage = result.message
            result.update?.let(onUpdateAvailable)
            checkingUpdate = false
        }
    }, enabled = !checkingUpdate && !model.offline.value) { Text(if (checkingUpdate) "Checking…" else "Check for updates") }
    if (updateMessage.isNotBlank()) Text(updateMessage)
    }
    }
}

@Composable
private fun DavConnectDialog(kind: DavKind, model: HamViewModel, onClose: () -> Unit) {
    var address by remember(kind) { mutableStateOf(if (kind == DavKind.ICLOUD) DavConnection.ICLOUD_URL else "") }
    var username by remember(kind) { mutableStateOf("") }
    var secret by remember(kind) { mutableStateOf("") }
    fun close() { secret = ""; onClose() }
    AlertDialog(onDismissRequest = ::close,
        title = { Text(if (kind == DavKind.ICLOUD) "Connect iCloud Calendar" else "Connect CalDAV calendar") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (kind == DavKind.ICLOUD) Text("Use an app-specific password created in your Apple Account. Do not enter your main Apple Account password.",
                style = MaterialTheme.typography.bodySmall)
            else OutlinedTextField(address, { address = it }, label = { Text("HTTPS CalDAV server address") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(username, { username = it }, label = { Text("Account email or username") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(secret, { secret = it }, label = { Text("App-specific password") },
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("${BuildConfig.APP_NAME} checks the server directly over HTTPS and encrypts the credential on this device.",
                style = MaterialTheme.typography.bodySmall)
        } },
        confirmButton = { Button(onClick = {
            model.connectDav(kind, address, username, secret, ::close)
        }, enabled = username.isNotBlank() && secret.isNotBlank() &&
            (kind == DavKind.ICLOUD || address.isNotBlank()) && !model.davBusy.value) { Text("Verify and save") } },
        dismissButton = { TextButton(onClick = ::close) { Text("Cancel") } })
}

@Composable
private fun IcsConnectDialog(model: HamViewModel, initialAddress: String = "", onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    fun close() { password = ""; address = ""; onClose() }
    AlertDialog(onDismissRequest = ::close, title = { Text("Add ICS subscription") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Enter the feed address on this device. ${BuildConfig.APP_NAME} checks it directly over HTTPS and stores it encrypted. Some private feeds use a token in their URL; optional username and password are for feeds that require Basic authentication.",
                style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(name, { name = it }, label = { Text("Calendar name") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(address, { address = it }, label = { Text("HTTPS ICS URL") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(username, { username = it }, label = { Text("Username (optional)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(password, { password = it }, label = { Text("Password (optional)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Subscriptions are read-only. ${BuildConfig.APP_NAME} does not follow redirects carrying a private feed URL.",
                style = MaterialTheme.typography.bodySmall)
        } }, confirmButton = { Button(onClick = {
            model.connectIcs(name, address, username, password, ::close)
        }, enabled = name.isNotBlank() && address.isNotBlank() &&
            (username.isBlank() == password.isBlank()) && !model.icsBusy.value) {
            Text("Verify and save")
        } }, dismissButton = { TextButton(onClick = ::close) { Text("Cancel") } })
}

@Composable
private fun ManageCalendarsPage(model: HamViewModel, onBack: () -> Unit,
    onAddCalendar: () -> Unit, focusId: String? = null,
    onFindCalendar: () -> Unit = onAddCalendar) {
    var query by remember(focusId) { mutableStateOf(focusId.orEmpty()) }
    var providerFilter by remember { mutableStateOf<com.tinkercobble.ham.data.CalendarProviderKind?>(null) }
    var visibilityFilter by remember { mutableStateOf("Shown") }
    var colorTarget by remember { mutableStateOf<CalendarSource?>(null) }
    var removeTarget by remember { mutableStateOf<CalendarSource?>(null) }
    var advancedOpen by remember { mutableStateOf(false) }
    var groupsOpen by remember { mutableStateOf(false) }
    var filtersOpen by remember { mutableStateOf(false) }
    var overlapsOpen by remember { mutableStateOf(false) }
    var diagnosticsOpen by remember { mutableStateOf(false) }
    BackHandler(diagnosticsOpen) { diagnosticsOpen = false }
    if (diagnosticsOpen) {
        CalendarDiagnosticsPage(model, onBack = { diagnosticsOpen = false })
        return
    }
    val prefs = model.calendarPreferences.value
    val possibleOverlaps = com.tinkercobble.ham.data.CalendarSourceOverview
        .possibleNameGroups(model.calendars.value)
    val possibleLogicalOverlaps = com.tinkercobble.ham.data.CalendarSourceOverview
        .possibleLogicalGroups(model.calendars.value)
    LazyColumn(Modifier.fillMaxSize()) {
        item { Column {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text("Calendars", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = onAddCalendar) { Text("+ Add Calendar") }
        Text("Visibility, colors, favorites, and your Quick Add default are saved on this device.",
            style = MaterialTheme.typography.bodySmall)
        SettingsLink("Missing a calendar?", "Find hidden calendars or connect its source", onFindCalendar)
        if (model.calendars.value.isEmpty()) SettingsLink("No calendars discovered", "Add a calendar source", onAddCalendar)
        OutlinedButton(onClick = { diagnosticsOpen = true }) { Text("Calendar Connection Diagnostics") }
        SettingsLink("Calendar group", model.activeSavedGroup?.name ?: "All calendars") { groupsOpen = !groupsOpen }
        if (groupsOpen) SavedGroupsSection(model)
        if (model.androidIdentityReviewNeeded.value) {
            Text("An Android calendar changed or could not be identified. ${BuildConfig.APP_NAME} cleared its saved choices to avoid showing or writing to a different calendar. Review your selections and Quick Add default. Your calendar events were not changed.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = model::acknowledgeAndroidIdentityReview) {
                Text("I reviewed my calendars")
            }
        }
        Text(com.tinkercobble.ham.data.CalendarSourceOverview.counts(model.calendars.value).label(),
            style = MaterialTheme.typography.bodySmall)
        if (possibleLogicalOverlaps.isNotEmpty() || possibleOverlaps.isNotEmpty())
            SettingsLink("Possible overlapping calendars", "Review before hiding any copies") { overlapsOpen = !overlapsOpen }
        if (overlapsOpen) {
        if (possibleLogicalOverlaps.isNotEmpty()) Text(
            "${possibleLogicalOverlaps.size} collection-metadata match group(s) need review. " +
                "${BuildConfig.APP_NAME} has not merged or hidden these calendars.",
            style = MaterialTheme.typography.bodySmall)
        if (possibleOverlaps.isNotEmpty()) {
            Text("${possibleOverlaps.size} possible same-name group${if (possibleOverlaps.size == 1) "" else "s"}. Names alone do not prove the calendars are identical. ${BuildConfig.APP_NAME} keeps every source and choice separate.",
                style = MaterialTheme.typography.bodySmall)
            possibleOverlaps.take(5).forEach { group ->
                val providers = group.groupingBy { it.provider }.eachCount().entries
                    .joinToString(", ") { "${it.value} ${it.key.name.replace('_', ' ')}" }
                Text("${group.first().name.trim()}: ${group.size} separate calendars ($providers)",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (possibleOverlaps.size > 5) Text("Search the remaining names below to review their sources.",
                style = MaterialTheme.typography.bodySmall)
        }
        }
        OutlinedTextField(query, { query = it }, label = { Text("Find a calendar") },
            modifier = Modifier.fillMaxWidth())
        SettingsLink("Filter calendars", providerFilter?.name ?: "All sources") { filtersOpen = !filtersOpen }
        if (filtersOpen) {
        Text("Filter by provider", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { providerFilter = null }) { Text("All") }
            TextButton(onClick = { providerFilter = com.tinkercobble.ham.data.CalendarProviderKind.ANDROID }) { Text("Android") }
            TextButton(onClick = { providerFilter = com.tinkercobble.ham.data.CalendarProviderKind.HOME_ASSISTANT }) { Text("HA") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { providerFilter = com.tinkercobble.ham.data.CalendarProviderKind.CALDAV }) { Text("CalDAV") }
            TextButton(onClick = { providerFilter = com.tinkercobble.ham.data.CalendarProviderKind.ICS }) { Text("ICS") }
        }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Shown", "Favorites", "Hidden", "Removed").forEach { filter ->
                TextButton(onClick = { visibilityFilter = filter }) {
                    Text(if (visibilityFilter == filter) "✓ $filter" else filter)
                }
            }
        }
        SettingsLink("Calendar options", "Default, ordering and bulk visibility") { advancedOpen = !advancedOpen }
        if (advancedOpen) {
        if (prefs.defaultId != null) {
            val chosen = model.calendars.value.singleOrNull { it.id == prefs.defaultId }
            Text("Quick Add default: ${chosen?.name ?: "Unavailable on this device"}" +
                if (chosen == null || !chosen.canCreate || !model.isCalendarDisplayed(chosen))
                    " · Choose a visible writable calendar before saving" else "",
                style = MaterialTheme.typography.bodySmall)
        }
        Text("All calendars visibility", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { model.setAllCalendarsVisible(true) }) { Text("Show all") }
            TextButton(onClick = { model.setAllCalendarsVisible(false) }) { Text("Hide all") }
        }
        if (prefs.defaultId != null) TextButton(onClick = {
            model.setCalendarPreferences(prefs.copy(defaultId = null))
        }) { Text("Clear Quick Add default") }
        }
        } }
        val sources = if (visibilityFilter == "Removed")
            model.calendars.value.filter { it.id in prefs.removed }
        else model.availableCalendarSources
        val matches = CalendarSelection.search(sources, query)
            .filter { providerFilter == null || it.provider == providerFilter }
            .filter { source -> when (visibilityFilter) {
                "Favorites" -> source.id in prefs.favorites && model.isCalendarDisplayed(source)
                "Removed" -> true
                "Hidden" -> !model.isCalendarDisplayed(source)
                else -> model.isCalendarDisplayed(source)
            } }
            .sortedWith(compareBy<com.tinkercobble.ham.data.CalendarSource> {
                prefs.order[it.id] ?: Int.MAX_VALUE
            }
                .thenBy { it.name.lowercase() }.thenBy { it.id })
        if (matches.isNotEmpty()) {
            item(key = "management-$visibilityFilter") {
                Text(visibilityFilter, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp))
            }
            items(matches, key = { it.id }) { source ->
                var detailsOpen by remember(source.id) { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    if (visibilityFilter == "Removed") {
                        Text(source.name, fontWeight = FontWeight.SemiBold)
                        Text(source.displaySource, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { model.removeCalendarFromApp(source, false) }) {
                            Text("Restore calendar")
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable {
                            model.setCalendarShown(source, !model.isCalendarDisplayed(source))
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Text(source.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Switch(checked = model.isCalendarDisplayed(source), onCheckedChange = { visible ->
                                model.setCalendarShown(source, visible)
                            })
                        }
                        Text("${source.provider.name.replace('_', ' ')} · ${source.displaySource}",
                            style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { detailsOpen = !detailsOpen }) {
                            Text(if (detailsOpen) "Hide source details" else "Options & source details")
                        }
                        if (detailsOpen) {
                            Text("Create: ${if (source.canCreate) "Reported" else "Not reported"} · " +
                                "Edit: ${if (source.canUpdate) "Reported" else "Not reported"} · " +
                                "Delete: ${if (source.canDelete) "Reported" else "Not reported"}",
                                style = MaterialTheme.typography.bodySmall)

                                Text("Provider ID: ${source.id}", style = MaterialTheme.typography.bodySmall)
                                Text("Permissions come from provider metadata and current device access. " +
                                    "An individual operation may still be refused; these permissions have not been " +
                                    "independently tested for this calendar.",
                                    style = MaterialTheme.typography.bodySmall)
                            Text("Color: ${prefs.colors[source.id] ?: source.haColor ?: "No color supplied by source"}",
                                style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { colorTarget = source }) { Text("Color") }
                                TextButton(onClick = {
                                    model.setCalendarPreferences(prefs.copy(favorites =
                                        if (source.id in prefs.favorites) prefs.favorites - source.id else prefs.favorites + source.id))
                                }) { Text(if (source.id in prefs.favorites) "★ Favorite" else "☆ Favorite") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { model.moveCalendarOrder(source.id, -1) }) { Text("Move up") }
                                TextButton(onClick = { model.moveCalendarOrder(source.id, 1) }) { Text("Move down") }
                            }
                            TextButton(onClick = {
                                model.setCalendarPreferences(prefs.copy(mirrorHidden =
                                    if (source.id in prefs.mirrorHidden) prefs.mirrorHidden - source.id
                                    else prefs.mirrorHidden + source.id))
                            }) {
                                Text(if (source.id in prefs.mirrorHidden) "Show this copy's events" else
                                    "Hide confirmed mirror's events")
                            }
                            Text("Use mirror hiding only after checking that another calendar shows the same events. " +
                                "${BuildConfig.APP_NAME} does not change either source calendar.", style = MaterialTheme.typography.bodySmall)
                            if (source.canCreate) TextButton(onClick = {
                                model.setCalendarPreferences(prefs.copy(defaultId =
                                    if (prefs.defaultId == source.id) null else source.id))
                            }) { Text(if (prefs.defaultId == source.id) "✓ Quick Add default (clear)" else "Set Quick Add default") }
                            TextButton(onClick = { removeTarget = source }) {
                                Text("Remove from app")
                            }
                        }
                    }
                }
                HorizontalDivider()
            }
        }
        if (matches.isEmpty()) item { SettingsLink("No matching calendars", "Find or add the missing calendar", onFindCalendar) }
    }
    removeTarget?.let { source ->
        AlertDialog(onDismissRequest = { removeTarget = null },
            title = { Text("Remove ${source.name} from this app?") },
            text = { Text("Its events stay with the provider. Restore this calendar from Settings → Calendars → Removed.") },
            confirmButton = {
                Button(onClick = {
                    model.removeCalendarFromApp(source, true)
                    removeTarget = null
                }) { Text("Remove from app") }
            },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text("Cancel") } })
    }
    colorTarget?.let { source ->
        val choices = listOf("#007F86", "#B7602A", "#385EA7", "#7753A5", "#3D7E4B", "#B64052")
        AlertDialog(onDismissRequest = { colorTarget = null }, title = { Text("${source.name} color") },
            text = { Column {
                Text("${BuildConfig.APP_NAME} only. The source calendar is not changed.")
                choices.chunked(3).forEach { row -> Row { row.forEach { color ->
                    Surface(onClick = {
                        model.setCalendarPreferences(model.calendarPreferences.value.setColor(source.id, color))
                        colorTarget = null
                    }, color = Color(android.graphics.Color.parseColor(color)),
                        modifier = Modifier.size(52.dp).padding(4.dp), shape = MaterialTheme.shapes.medium) {}
                } } }
                TextButton(onClick = {
                    model.setCalendarPreferences(model.calendarPreferences.value.setColor(source.id, null))
                    colorTarget = null
                }) { Text("Reset to source color") }
            } }, confirmButton = { TextButton(onClick = { colorTarget = null }) { Text("Close") } })
    }
}

@Composable
private fun SavedGroupsSection(model: HamViewModel) {
    var editing by remember { mutableStateOf<com.tinkercobble.ham.data.SavedCalendarGroup?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<com.tinkercobble.ham.data.SavedCalendarGroup?>(null) }
    var error by remember { mutableStateOf(false) }
    val state = model.savedGroups.value
    Text("Saved calendar groups", style = MaterialTheme.typography.titleMedium)
    Text("Choose a group to show only its calendars in Today and Calendar. Group choices do not change Find Time availability or source calendars.",
        style = MaterialTheme.typography.bodySmall)
    if (model.savedGroupStorageError.value) Text("Saved groups could not be opened or saved on this device.",
        color = MaterialTheme.colorScheme.error)
    TextButton(onClick = { model.setActiveSavedGroup(null) },
        enabled = !model.savedGroupStorageError.value) {
        Text(if (state.activeId == null) "✓ All calendars" else "All calendars")
    }
    Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
    state.groups.forEachIndexed { index, group ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { model.setActiveSavedGroup(group.id) },
                enabled = !model.savedGroupStorageError.value, modifier = Modifier.weight(1f)) {
                Text((if (state.activeId == group.id) "✓ " else "") + group.name +
                    " (${group.members.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = { editing = group; editorOpen = true; error = false }) { Text("Edit") }
            TextButton(onClick = { model.moveSavedGroup(group.id, -1) },
                enabled = index > 0) { Text("↑") }
            TextButton(onClick = { model.moveSavedGroup(group.id, 1) },
                enabled = index < state.groups.lastIndex) { Text("↓") }
            TextButton(onClick = { removing = group }) { Text("Remove") }
        }
    }
    }
    OutlinedButton(onClick = { editing = null; editorOpen = true; error = false },
        enabled = model.calendars.value.isNotEmpty() && !model.savedGroupStorageError.value &&
            state.groups.size < 20) { Text("Create group") }
    if (editorOpen) {
        var name by remember(editing?.id, editorOpen) { mutableStateOf(editing?.name.orEmpty()) }
        var selected by remember(editing?.id, editorOpen) {
            val available = model.calendars.value.map { it.id }.toSet()
            mutableStateOf(editing?.members?.map { it.sourceId }?.toSet().orEmpty() intersect available)
        }
        AlertDialog(onDismissRequest = { editorOpen = false },
            title = { Text(if (editing == null) "Create calendar group" else "Edit calendar group") },
            text = { Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text("Group name") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Select only the calendars this group should display. New calendars are never added automatically.",
                    style = MaterialTheme.typography.bodySmall)
                model.availableCalendarSources.forEach { source ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(source.id in selected, onCheckedChange = { checked ->
                            selected = if (checked) selected + source.id else selected - source.id
                        })
                        Column { Text(source.name); Text(source.displaySource, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                if (error) Text("Could not save this group. Check its name and selected calendars.",
                    color = MaterialTheme.colorScheme.error)
            } },
            confirmButton = { Button(onClick = {
                val available = model.calendars.value.map { it.id }.toSet()
                if (model.saveSavedGroup(name, selected intersect available, editing?.id))
                    editorOpen = false else error = true
            }, enabled = name.isNotBlank() && selected.isNotEmpty()) { Text("Save group") } },
            dismissButton = { TextButton(onClick = { editorOpen = false }) { Text("Cancel") } })
    }
    removing?.let { group -> AlertDialog(onDismissRequest = { removing = null },
        title = { Text("Remove saved group?") },
        text = { Text("The group will be removed from ${BuildConfig.APP_NAME}. Source calendars and events stay intact.") },
        confirmButton = { Button(onClick = {
            if (!model.removeSavedGroup(group.id)) error = true
            removing = null
        }) { Text("Remove group") } },
        dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } }) }
}

@Composable
private fun CalendarDiagnosticsPage(model: HamViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val sources = model.availableCalendarSources
    val revision = model.readDiagnosticsRevision.intValue
    var query by remember { mutableStateOf("") }
    var history by remember { mutableStateOf<Map<String, CalendarReadDiagnostic>>(emptyMap()) }
    LaunchedEffect(sources, revision) {
        history = withContext(Dispatchers.IO) {
            runCatching {
                val store = CalendarReadDiagnosticStore(context)
                sources.associate { it.id to store.read(it.id) }
            }.getOrDefault(emptyMap())
        }
    }
    val dateTime = remember { DateTimeFormatter.ofPattern("MMM d, h:mm a")
        .withZone(ZoneId.systemDefault()) }
    val matches = CalendarSelection.search(sources, query)
    Column(Modifier.fillMaxSize()) {
        TextButton(onClick = onBack) { Text("‹ Calendars") }
        Text("Calendar Connection Diagnostics", style = MaterialTheme.typography.headlineSmall)
        Text("Status is recorded on this device for each calendar. Loaded event counts cover ${BuildConfig.APP_NAME}'s current date range; they are not server totals.",
            style = MaterialTheme.typography.bodySmall)
        if (sources.isEmpty()) Text("No calendars discovered yet. Connect a source in Settings, then return to review its read status.",
            style = MaterialTheme.typography.bodySmall)
        if (model.readDiagnosticsUnavailable.value) Text("Recent read status could not be saved.",
            color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = model::refresh, enabled = sources.isNotEmpty() && !model.loading.value) {
            Text("Refresh selected calendars")
        }
        OutlinedTextField(query, { query = it }, label = { Text("Search calendars") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        LazyColumn {
            items(matches, key = { it.id }) { source ->
                val diagnostic = history[source.id]
                val selected = model.isCalendarVisible(source)
                val considered = source.id in model.availabilityIds.value
                val failed = source.id in model.failedCalendars.value
                val cached = model.events.value.count { it.calendarId == source.id }
                val pending = model.haPending.value.count { it.calendarId == source.id } +
                    model.davPending.value.count { it.calendarId == source.id }
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(source.name, style = MaterialTheme.typography.titleMedium)
                    Text("${source.provider.name.replace('_', ' ')} · ${if (selected) "Shown" else "Hidden"} · ${if (considered) "Counts as busy" else "Not used for Find Time"} · ${if (source.canCreate) "Writable" else "Read-only"}")
                    Text("Read: " + when {
                        !selected && !considered -> "Not checked while hidden"
                        source.provider == CalendarProviderKind.ANDROID && !model.androidPermissionGranted.value -> "Android permission required"
                        failed || diagnostic?.latestAttemptSucceeded == false -> "Needs attention"
                        diagnostic?.latestAttemptSucceeded == true -> "Last attempt succeeded"
                        else -> "No read result recorded"
                    })
                    model.failedCalendars.value[source.id]?.let { reason ->
                        Text("This refresh: ${com.tinkercobble.ham.data.CalendarReadError.from(reason).label}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Last successful read: ${diagnostic?.lastSuccess?.let(dateTime::format) ?: "Not recorded"}")
                    if (diagnostic?.lastError != null) Text("Last issue: ${diagnostic.lastError.label}" +
                        (diagnostic.lastErrorAt?.let { " · ${dateTime.format(it)}" } ?: ""))
                    model.davReadDetails.value[source.id]?.takeIf { it.isNotBlank() }?.let {
                        Text("This read: $it", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Loaded events: $cached · Pending changes: $pending")
                }
                HorizontalDivider()
            }
            if (matches.isEmpty() && sources.isNotEmpty()) item { Text("No matching calendars.") }
        }
    }
}

@Composable
private fun PrivacyConnectionPage(model: HamViewModel, onBack: () -> Unit) {
    var pendingAction by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val dateTime = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault())
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("‹ Settings") }
        Text("Privacy & Connection", style = MaterialTheme.typography.headlineMedium)
        Text("Your Home Assistant. Your information.", style = MaterialTheme.typography.titleMedium)
        Text("${BuildConfig.APP_NAME} connects to your Home Assistant to show calendars and tasks. TinkerCobble does not host those records.")
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text("Connection", style = MaterialTheme.typography.titleMedium)
        Text(if (model.connected.value) "Connected" else "Disconnected")
        if (model.connected.value) {
            Text("Server: ${model.server.value}")
            Text(if (ConnectionPolicy.isLocal(model.server.value)) "Local address" else "Remote address")
            Text(if (model.server.value.startsWith("https://")) "HTTPS encrypted connection" else "Local HTTP connection · unencrypted")
            Text("Authorization: ${model.clientId.value}")
            Text("Home Assistant account: not available to ${BuildConfig.APP_NAME}")
        }
        Text("Last successful connection: ${model.lastConnection.value?.let(dateTime::format) ?: "Not recorded"}")
        Text("Last data refresh: ${model.lastSync.value?.let(dateTime::format) ?: "Not recorded"}")
        if (model.connected.value) {
            Button(onClick = model::refreshConnectionStatus, enabled = !model.loading.value) { Text("Refresh connection status") }
            OutlinedButton(onClick = { onBack(); model.beginAuth(model.server.value) }, enabled = !model.loading.value) { Text("Reconnect Home Assistant") }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text("Calendar diagnostics", style = MaterialTheme.typography.titleMedium)
        Text(com.tinkercobble.ham.data.CalendarSourceOverview.counts(model.calendars.value).label())
        Text("Android calendar access: " + when {
            !model.androidPermissionGranted.value -> "read permission off"
            !model.androidEnabled.value -> "read permission on; connection off"
            model.androidWritePermissionGranted.value -> "read and write permissions on"
            else -> "read permission on; write permission off"
        })
        Text("Configured CalDAV/iCloud accounts: ${model.davAccounts.value.size}; ICS feeds: ${model.icsSubscriptions.value.size}")
        Text("Calendar reads needing attention: ${model.failedCalendars.value.size}; pending Home Assistant changes: ${model.haPending.value.size}; pending CalDAV/iCloud changes: ${model.davPending.value.size}")
        Text("These counts describe ${BuildConfig.APP_NAME}'s current device view. A granted Android permission does not make every calendar writable, and a cached source does not prove that its server is reachable.",
            style = MaterialTheme.typography.bodySmall)
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text("On this device", style = MaterialTheme.typography.titleMedium)
        Text("${BuildConfig.APP_NAME} stores your server address and encrypted authorization tokens in private app storage. Android app backup is off.")
        Text("${BuildConfig.APP_NAME} keeps an encrypted copy of loaded calendars and events for offline viewing. Local unscheduled tasks use separate encrypted device storage; Home Assistant tasks stay in memory. Android app backup is off.")
        if (model.connected.value || model.lastSync.value != null) {
            OutlinedButton(onClick = { pendingAction = "clear" }) { Text("Clear loaded information") }
            OutlinedButton(onClick = { pendingAction = "local" }) { Text("Disconnect on this device") }
            OutlinedButton(onClick = { pendingAction = "revoke" }) { Text("Disconnect & request revocation") }
        }
        Text("${BuildConfig.APP_NAME} has no TinkerCobble account, ads, or analytics. Home Assistant integrations and remote-access services may handle data under their own policies.")
        Text("Use HTTPS away from home. Private local HTTP is unencrypted.")
    }
    pendingAction?.let { action ->
        AlertDialog(onDismissRequest = { pendingAction = null },
            title = { Text(if (action == "clear") "Clear loaded information?" else "Disconnect Home Assistant?") },
            text = { Text(when (action) {
                "clear" -> "This clears loaded calendars, events, Home Assistant tasks, and the offline calendar copy on this device. Local unscheduled tasks and Home Assistant records stay intact."
                "revoke" -> "${BuildConfig.APP_NAME} will request token revocation from Home Assistant, then remove this device's connection."
                else -> "This removes this device's connection. The Home Assistant authorization may remain active."
            }) },
            confirmButton = { Button(onClick = {
                when (action) {
                    "clear" -> { model.clearLoadedInformation(); model.message.value = "Loaded information cleared" }
                    "revoke" -> model.disconnect(true)
                    else -> model.disconnect(false)
                }
                pendingAction = null
            }) { Text(if (action == "clear") "Clear" else "Disconnect") } },
            dismissButton = { TextButton(onClick = { pendingAction = null }) { Text("Cancel") } })
    }
}
