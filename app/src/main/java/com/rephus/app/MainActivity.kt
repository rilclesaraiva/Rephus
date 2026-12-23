package com.rephus.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import com.rephus.app.core.AddButton
import com.rephus.app.core.Tab
import com.rephus.app.core.TabPager
import com.rephus.app.features.tasks.TaskDetailScreen
import com.rephus.app.core.TabBar
import com.rephus.app.features.menu.MenuTarget
import com.rephus.app.features.create.CreateScreen
import com.rephus.app.features.create.CreateTarget
import com.rephus.app.features.today.TodayScreen
import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.rephus.app.core.RephusTheme
import com.rephus.app.core.clearFocusOnTapOutside
import com.rephus.app.data.EXTRA_ALARM
import com.rephus.app.data.ClaudeLink
import com.rephus.app.data.EventLog
import com.rephus.app.data.EventType
import com.rephus.app.data.FreeTimeStore
import com.rephus.app.data.InboxStore
import com.rephus.app.data.Routines
import com.rephus.app.data.needsRestart
import com.rephus.app.data.heavyDay
import com.rephus.app.data.tooBig
import java.time.LocalDate
import java.time.ZoneId
import com.rephus.app.data.Task
import com.rephus.app.data.TaskStore
import com.rephus.app.data.AutoWeather
import com.rephus.app.data.Updates
import com.rephus.app.data.Release
import com.rephus.app.data.WEEK_MS
import com.rephus.app.data.MONTH_MS
import com.rephus.app.data.inBackground
import com.rephus.app.features.settings.UpdateNotice
import com.rephus.app.features.settings.AppearanceScreen
import com.rephus.app.features.settings.CareSettingsScreen
import com.rephus.app.features.settings.RemindSettingsScreen
import com.rephus.app.features.settings.SettingsPage
import com.rephus.app.features.settings.SystemScreen
import com.rephus.app.data.AppPrefs
import com.rephus.app.data.goalFor
import com.rephus.app.core.themeIsDark
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import com.rephus.app.data.Intervention
import com.rephus.app.features.focus.FocusScreen
import com.rephus.app.features.decide.DecideScreen
import com.rephus.app.features.magi.MagiScreen
import com.rephus.app.features.magi.MagiSettingsScreen
import com.rephus.app.data.MagiConfigStore
import com.rephus.app.data.Nudges
import com.rephus.app.data.Water
import com.rephus.app.data.HabitStore
import com.rephus.app.data.spentSince
import com.rephus.app.features.care.HabitsSection
import com.rephus.app.features.care.FoodSection
import com.rephus.app.features.care.CareScreen
import com.rephus.app.features.care.WaterSection
import com.rephus.app.features.inbox.InboxScreen
import com.rephus.app.features.menu.MenuScreen
import com.rephus.app.features.now.NowScreen
import com.rephus.app.features.results.ResultsScreen
import com.rephus.app.features.routines.RoutinesScreen
import com.rephus.app.features.settings.AboutScreen
import com.rephus.app.features.settings.ClaudeLogScreen
import com.rephus.app.features.settings.ReleaseScreen
import com.rephus.app.features.settings.ClaudeScreen
import com.rephus.app.features.settings.ProposalsScreen
import com.rephus.app.features.settings.SettingsScreen
import com.rephus.app.features.tasks.TaskEditScreen
import com.rephus.app.features.tasks.TaskListScreen

private enum class Route { NOW, TODAY, CREATE, LIST, EDIT, INBOX, RESULTS, ROUTINES, SETTINGS, SET_LOOK, SET_REMIND, SET_CARE, SET_CLAUDE, PROPOSALS, CLAUDE_LOG, CLAUDE_RELEASE, SET_SYSTEM, ABOUT, CARE, DECIDE, FOCUS, MENU, MAGI, MAGI_SETTINGS, DETAIL }

/** Entry point: the only place that knows every feature and navigates between them. */
class MainActivity : ComponentActivity() {
    private var alarmOpened by mutableIntStateOf(0)
    private var resumed by mutableIntStateOf(0)
    private var theme by mutableStateOf("system")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        theme = AppPrefs(this).theme
        enableEdgeToEdge()
        handle(intent)
        TaskStore(this).rescheduleAll()
        setContent {
            // The bars follow the chosen theme, not only the phone's.
            val dark = themeIsDark(theme, isSystemInDarkTheme())
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            RephusTheme(theme) { Box(Modifier.fillMaxSize().clearFocusOnTapOutside()) { App() } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        EventLog(this).opened()
        ClaudeLink.requestSync(this)
        TaskStore(this).adapt()
        val app = applicationContext
        inBackground({ runCatching { AutoWeather.run(app) } }) {}
        resumed++
    }

    private fun handle(intent: Intent) {
        // Back from the browser with the pairing code (rephus://pair?code=...).
        intent.dataString?.takeIf { it.startsWith("rephus://pair") }?.let { link ->
            val app = applicationContext
            inBackground({ ClaudeLink(app).finishPair(link) }) { ClaudeLink.requestSync(app) }
            return
        }
        if (!intent.getBooleanExtra(EXTRA_ALARM, false)) return
        alarmOpened++
        overLockScreen(true)
    }

    private fun overLockScreen(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(on)
            setTurnScreenOn(on)
        }
    }

    @Composable
    private fun App() {
        val store = remember { TaskStore(applicationContext) }
        var tasks by remember { mutableStateOf(store.all()) }
        DisposableEffect(store) { onDispose(store.observe { tasks = store.all() }) }

        var route by rememberSaveable { mutableStateOf(Route.NOW) }
        var editing by rememberSaveable { mutableIntStateOf(0) }
        // 1 opens the form on "weekdays", 2 on "every N days"; only for a task that does not exist yet.
        var newMode by rememberSaveable { mutableIntStateOf(0) }
        LaunchedEffect(route) { if (route != Route.EDIT) newMode = 0 }
        LaunchedEffect(alarmOpened) { if (alarmOpened > 0) route = Route.NOW }
        // Stay above the lock screen only while something is waiting on the Now screen.
        val waiting = route == Route.NOW && tasks.any { it.pending }
        LaunchedEffect(waiting) { if (!waiting) overLockScreen(false) }

        val inboxStore = remember { InboxStore(applicationContext) }
        var inbox by remember { mutableStateOf(inboxStore.all()) }
        var draft by rememberSaveable { mutableStateOf("") }
        var draftImportant by rememberSaveable { mutableStateOf(false) }

        var showAll by remember { mutableStateOf(false) }
        val restart = remember(tasks, resumed) {
            needsRestart(EventLog(applicationContext).all(), System.currentTimeMillis())
        }
        LaunchedEffect(restart) { if (!restart) showAll = false }
        // Read once per change: what the Now screen may suggest.
        val log = remember(tasks, resumed) { EventLog(applicationContext).all() }
        val routines = remember { Routines(applicationContext) }
        val wakeTitle = stringResource(R.string.on_waking)
        val leaveTitle = stringResource(R.string.get_ready)
        val bedTitle = stringResource(R.string.going_to_bed)

        var permissionAnswers by remember { mutableIntStateOf(0) }
        val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            permissionAnswers++
        }
        val blocked = remember(resumed, permissionAnswers) {
            !getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        }

        var magiQuestion by rememberSaveable { mutableStateOf("") }
        var magiNote by rememberSaveable { mutableStateOf("") }
        var magiDue by rememberSaveable { mutableStateOf(0L) }
        val decideTitle = stringResource(R.string.decide_title)
        val decideStep = stringResource(R.string.decide_step)
        val suggestedNote = stringResource(R.string.magi_suggested_note)

        val updates = remember { Updates(applicationContext) }
        var notice by remember { mutableStateOf<Release?>(null) }
        LaunchedEffect(resumed) {
            notice = updates.toNotify(BuildConfig.VERSION_NAME)
            if (updates.due()) {
                inBackground({ updates.check(BuildConfig.VERSION_NAME) }) {
                    notice = updates.toNotify(BuildConfig.VERSION_NAME)
                }
            }
        }
        // Never on top of an alarm that is waiting for an answer.
        notice?.takeIf { route == Route.NOW && tasks.none { it.pending } }?.let { release ->
            fun close(action: () -> Unit): () -> Unit = { action(); notice = null }
            UpdateNotice(
                release.version, release.url,
                onLater = close { updates.later() },
                onSnoozeWeek = close { updates.snooze(WEEK_MS) },
                onSnoozeMonth = close { updates.snooze(MONTH_MS) },
                onSkip = close { updates.skip(release.version) },
            )
        }

        fun createDecision(question: String, note: String, due: Long) {
            store.add(Task(0, decideTitle.format(question), decideStep, note, 19, 0, emptySet(), important = true, due = due))
            if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            route = Route.NOW
        }

        val fixAlarms = {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
        BackHandler(enabled = route != Route.NOW) {
            route = when (route) {
                Route.ABOUT, Route.MAGI_SETTINGS, Route.SET_LOOK, Route.SET_REMIND, Route.SET_CARE, Route.SET_CLAUDE, Route.SET_SYSTEM -> Route.SETTINGS
                Route.PROPOSALS, Route.CLAUDE_LOG, Route.CLAUDE_RELEASE -> Route.SET_CLAUDE
                Route.MAGI -> Route.DECIDE
                Route.LIST, Route.DETAIL, Route.INBOX, Route.ROUTINES, Route.CARE, Route.DECIDE, Route.FOCUS, Route.SETTINGS -> Route.MENU
                else -> Route.NOW
            }
        }
        val tab = when (route) {
            Route.NOW -> Tab.NOW
            Route.TODAY -> Tab.TODAY
            Route.RESULTS -> Tab.RESULTS
            Route.MENU -> Tab.MENU
            else -> null
        }
        Column(Modifier.fillMaxSize()) {
          Box(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.navigationBars)) {
        @Composable
        fun Screen(r: Route) {
        when (r) {
            Route.NOW -> NowScreen(
                tasks = tasks,
                alarmsBlocked = blocked,
                onFixAlarms = fixAlarms,
                onStart = store::start,
                onFinish = store::finish,
                onRecord = { type, value ->
                    EventLog(applicationContext).add(type, value = value)
                    if (type == EventType.WOKE) routines.wokeUp(wakeTitle)
                },
                restart = restart && !showAll,
                onShowAll = { showAll = true },
                onPostpone = store::postpone,
                onDayChanged = store::dayChanged,
                onOpen = { editing = it; draft = ""; route = Route.DETAIL },
                tooBig = tooBig(tasks, log),
                onEdit = { editing = it; draft = ""; route = Route.EDIT },
                heavyDay = heavyDay(tasks, log, System.currentTimeMillis(), LocalDate.now(), ZoneId.systemDefault()),
                onLighten = store::lighten,
                onKeepMove = store::keepMove,
                onUndoMove = store::undoMove,
            )
            Route.CREATE -> CreateScreen { target ->
                fun form(mode: Int) { editing = 0; draft = ""; draftImportant = false; newMode = mode; route = Route.EDIT }
                when (target) {
                    CreateTarget.ONCE -> form(0)
                    CreateTarget.REPEAT -> form(1)
                    CreateTarget.WAKE, CreateTarget.LEAVE, CreateTarget.SLEEP -> route = Route.ROUTINES
                    CreateTarget.DECIDE -> route = Route.DECIDE
                }
            }
            Route.TODAY -> TodayScreen(tasks, log, onMove = { t, h, mi, d -> store.add(t.copy(hour = h, minute = mi, durationMin = d)) }) { editing = it; draft = ""; route = Route.DETAIL }
            Route.MENU -> MenuScreen(
                inbox = inbox.size,
                tasks = tasks,
                onOpen = { target ->
                    route = when (target) {
                        MenuTarget.INBOX -> Route.INBOX
                        MenuTarget.ALL_TASKS -> Route.LIST
                        MenuTarget.ROUTINES -> Route.ROUTINES
                        MenuTarget.CARE -> Route.CARE
                        MenuTarget.FOCUS -> Route.FOCUS
                        MenuTarget.DECIDE -> Route.DECIDE
                        MenuTarget.SETTINGS -> Route.SETTINGS
                        MenuTarget.ABOUT -> Route.ABOUT
                    }
                },
                onEdit = { editing = it; draft = ""; route = Route.DETAIL },
            )
            Route.LIST -> TaskListScreen(tasks) { editing = it; draft = ""; route = Route.DETAIL }
            Route.EDIT -> TaskEditScreen(
                task = tasks.firstOrNull { it.id == editing },
                initialTitle = draft,
                initialImportant = draftImportant,
                initialMode = newMode,
                onSave = {
                    store.add(it)
                    // A captured item only leaves the inbox once its task is saved.
                    if (draft.isNotEmpty()) {
                        inboxStore.remove(draft)
                        inbox = inboxStore.all()
                        draft = ""
                    }
                    if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    route = Route.NOW
                },
                onDelete = { store.delete(it); route = Route.NOW },
                onDiscard = { draft = ""; route = Route.NOW },
            )
            Route.INBOX -> InboxScreen(
                items = inbox,
                onCapture = { inboxStore.add(it); inbox = inboxStore.all() },
                onRemove = { inboxStore.remove(it); inbox = inboxStore.all() },
                onSchedule = { item, important ->
                    editing = 0; draft = item; draftImportant = important; route = Route.EDIT
                },
            )
            Route.ROUTINES -> {
                // Saving an anchor may need to ask for notifications, then shows the Now screen.
                fun saved() {
                    if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    route = Route.NOW
                }
                val freeStore = remember { FreeTimeStore(applicationContext) }
                var windows by remember { mutableStateOf(freeStore.all()) }
                RoutinesScreen(
                    windows = windows,
                    commuteStep = routines.commuteStep,
                    onCommute = { step, hour, minute, prep, days ->
                        routines.commute(leaveTitle, step, hour, minute, prep, days); saved()
                    },
                    onAddWindow = { freeStore.add(it); windows = freeStore.all(); store.adapt() },
                    onRemoveWindow = { freeStore.remove(it); windows = freeStore.all() },
                    wakeStep = routines.wakeStep,
                    bedtimeStep = routines.bedtimeStep,
                    onWake = { routines.saveWakeStep(it); saved() },
                    onLeave = { step, hour, minute, prep ->
                        routines.leaveAt(leaveTitle, step, hour, minute, prep); saved()
                    },
                    onBedtime = { step, hour, minute -> routines.bedtime(bedTitle, step, hour, minute); saved() },
                )
            }
            Route.RESULTS -> {
                val log = remember { EventLog(applicationContext) }
                var events by remember { mutableStateOf(log.all()) }
                ResultsScreen(
                    events,
                    onClear = { log.clear(); events = emptyList() },
                    onMood = { day, mood -> log.addPastMood(day, mood); events = log.all() },
                )
            }
            Route.CARE -> {
                var changed by remember { mutableIntStateOf(0) }
                val water = remember { Water(applicationContext) }
                val plan = remember(changed, resumed) { water.plan() }
                val drunk = remember(changed, resumed) { water.drunkToday() }
                val habitStore = remember { HabitStore(applicationContext) }
                val habits = remember(changed) { habitStore.all() }
                val careLog = remember { EventLog(applicationContext) }
                val history = remember(changed, resumed) { careLog.all() }
                CareScreen {
                    WaterSection(
                        plan, drunk,
                        onSave = {
                            water.save(it); changed++
                            if (it.on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        onDrink = { water.drink(); changed++ },
                    )
                    HabitsSection(
                        habits,
                        onAdd = { habitStore.add(it); changed++ },
                        onSlip = { habitStore.toggleSlip(it); changed++ },
                        onRemove = { habitStore.remove(it); changed++ },
                    )
                    val today = LocalDate.now()
                    FoodSection(
                        lastMealHours = history.lastOrNull { it.type == EventType.MEAL }
                            ?.let { (System.currentTimeMillis() - it.at) / 3_600_000 },
                        week = spentSince(history, today.minusDays(6)),
                        month = spentSince(history, today.withDayOfMonth(1)),
                        onMeal = { careLog.add(EventType.MEAL); changed++ },
                        onSpend = { careLog.add(EventType.SPEND, value = it.toString()); changed++ },
                    )
                }
            }
            Route.DECIDE -> DecideScreen(
                onAskMagi = { question, note, due ->
                    magiQuestion = question; magiNote = note; magiDue = due; route = Route.MAGI
                },
                onCreate = { question, note, due -> createDecision(question, note, due) },
            )
            Route.MAGI -> MagiScreen(
                proposal = "$magiQuestion\n$magiNote",
                tasks = tasks,
                onCreate = { result -> createDecision(magiQuestion, "$magiNote\n\n$result", magiDue) },
                onSettings = { route = Route.MAGI_SETTINGS },
                onCreateTasks = { list ->
                    // Only what the person tapped; each one is a new task, nothing existing is touched.
                    list.forEach {
                        store.add(
                            Task(
                                0, it.title, it.firstStep.ifBlank { it.title }, suggestedNote.format(magiQuestion),
                                19, 0, emptySet(), due = LocalDate.now().toEpochDay() + it.days,
                            ),
                        )
                    }
                    if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
            Route.MAGI_SETTINGS -> {
                val magiStore = remember { MagiConfigStore(applicationContext) }
                var config by remember { mutableStateOf(magiStore.load()) }
                MagiSettingsScreen(config) { magiStore.save(it); config = it; route = Route.SETTINGS }
            }
            Route.FOCUS -> {
                val focus = remember { Intervention(applicationContext) }
                var changed by remember { mutableIntStateOf(0) }
                val apps = remember { focus.apps() }
                FocusScreen(
                    level = remember(changed) { focus.level },
                    // Read again after coming back from the system screens.
                    canSeeApps = remember(resumed) { focus.canSeeApps() },
                    canCover = remember(resumed) { focus.canCover() },
                    apps = apps,
                    ignored = remember(changed) { focus.ignored },
                    night = remember(changed) { focus.night },
                    onNight = {
                        focus.night = it; changed++
                        if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onLevel = { focus.level = it; changed++ },
                    onAllowUsage = { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    onAllowCover = {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    },
                    onIgnore = { name, ignore -> focus.setIgnored(name, ignore); changed++ },
                )
            }
            Route.SETTINGS -> SettingsScreen(version = BuildConfig.VERSION_NAME) { page ->
                route = when (page) {
                    SettingsPage.LOOK -> Route.SET_LOOK
                    SettingsPage.REMIND -> Route.SET_REMIND
                    SettingsPage.CARE -> Route.SET_CARE
                    SettingsPage.MAGI -> Route.MAGI_SETTINGS
                    SettingsPage.CLAUDE -> Route.SET_CLAUDE
                    SettingsPage.SYSTEM -> Route.SET_SYSTEM
                    SettingsPage.ABOUT -> Route.ABOUT
                }
            }
            Route.SET_LOOK -> AppearanceScreen(theme) { AppPrefs(applicationContext).theme = it; theme = it }
            Route.SET_REMIND -> {
                var changed by remember { mutableIntStateOf(0) }
                val water = remember { Water(applicationContext) }
                val plan = remember(changed) { water.plan() }
                val prefs = remember { AppPrefs(applicationContext) }
                RemindSettingsScreen(
                    warnBefore = remember(changed) { prefs.warnBefore }, onWarnBefore = { prefs.warnBefore = it; changed++; store.rescheduleAll() },
                    warnEnd = remember(changed) { prefs.warnEnd }, onWarnEnd = { prefs.warnEnd = it; changed++; store.rescheduleAll() },
                    dayPlan = remember(changed) { prefs.dayPlan }, onDayPlan = { prefs.dayPlan = it; changed++; Nudges.schedule(applicationContext) },
                    nightSummary = remember(changed) { prefs.nightSummary }, onNightSummary = { prefs.nightSummary = it; changed++; Nudges.schedule(applicationContext) },
                    alarmsBlocked = blocked,
                    onFixAlarms = fixAlarms,
                    onRoutines = { route = Route.ROUTINES },
                    onFocus = { route = Route.FOCUS },
                    waterOn = plan.on,
                    waterGoal = plan.goalFor(LocalDate.now()),
                    onWater = {
                        water.save(plan.copy(on = it)); changed++
                        if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                )
            }
            Route.SET_CARE -> {
                var changed by remember { mutableIntStateOf(0) }
                val water = remember { Water(applicationContext) }
                val plan = remember(changed) { water.plan() }
                CareSettingsScreen(
                    waterOn = plan.on,
                    waterGoal = plan.goalFor(LocalDate.now()),
                    onWater = {
                        water.save(plan.copy(on = it)); changed++
                        if (it && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onOpenCare = { route = Route.CARE },
                )
            }
            Route.SET_CLAUDE -> ClaudeScreen({ route = Route.PROPOSALS }, { route = Route.CLAUDE_LOG }, { route = Route.CLAUDE_RELEASE })
            Route.CLAUDE_LOG -> ClaudeLogScreen()
            Route.CLAUDE_RELEASE -> ReleaseScreen { route = Route.CLAUDE_LOG }
            Route.PROPOSALS -> ProposalsScreen()
            Route.SET_SYSTEM -> SystemScreen(BuildConfig.VERSION_NAME)
            Route.ABOUT -> AboutScreen(version = BuildConfig.VERSION_NAME, buildType = BuildConfig.BUILD_TYPE.uppercase())
            Route.DETAIL -> TaskDetailScreen(tasks.firstOrNull { it.id == editing }, onDone = { store.done(it); route = Route.TODAY }) { editing = it; draft = ""; route = Route.EDIT }
        }
        }
        if (tab != null) TabPager(route, { route = it }, listOf(Route.NOW, Route.TODAY, Route.RESULTS, Route.MENU)) { Screen(it) } else Screen(route)
            if (route == Route.NOW || route == Route.TODAY) {
                AddButton(
                    onClick = { route = Route.CREATE },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                )
            }
          }
          if (tab != null) {
            TabBar(tab) { route = when (it) { Tab.NOW -> Route.NOW; Tab.TODAY -> Route.TODAY; Tab.RESULTS -> Route.RESULTS; Tab.MENU -> Route.MENU } }
          }
        }
    }
}
