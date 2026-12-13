package com.kriyabreathing.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.kriyabreathing.app.billing.BillingManager
import com.kriyabreathing.app.billing.PremiumAccess
import com.kriyabreathing.app.data.ContentPack
import com.kriyabreathing.app.data.DiaryEntry
import com.kriyabreathing.app.data.InfoEntry
import com.kriyabreathing.app.data.Lesson
import com.kriyabreathing.app.data.LibraryAction
import com.kriyabreathing.app.data.LibraryEntry
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.Prefs
import com.kriyabreathing.app.data.SavedRoutine
import com.kriyabreathing.app.data.Talk
import androidx.compose.ui.unit.dp
import com.kriyabreathing.app.data.Talks
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.notifications.PresenceMirror
import com.kriyabreathing.app.notifications.PresenceReminders
import com.kriyabreathing.app.notifications.SitTogetherReminder
import com.kriyabreathing.app.platform.DeepLinks
import com.kriyabreathing.app.platform.SessionCommand
import com.kriyabreathing.app.platform.SessionServiceController
import com.kriyabreathing.app.session.SessionEngine
import com.kriyabreathing.app.session.SessionOptions
import com.kriyabreathing.app.ui.AdaptivePlanScreen
import com.kriyabreathing.app.ui.Ambience
import com.kriyabreathing.app.ui.AskKbScreen
import com.kriyabreathing.app.ui.CalendarScreen
import com.kriyabreathing.app.ui.CautionScreen
import com.kriyabreathing.app.ui.CompletionScreen
import com.kriyabreathing.app.ui.DetailScreen
import com.kriyabreathing.app.ui.DiaryScreen
import com.kriyabreathing.app.ui.HomeScreen
import com.kriyabreathing.app.ui.InfoScreen
import com.kriyabreathing.app.ui.KriyaColors
import com.kriyabreathing.app.ui.KriyaIcons
import com.kriyabreathing.app.ui.KriyaTheme
import com.kriyabreathing.app.ui.LearnHomeScreen
import com.kriyabreathing.app.ui.LessonScreen
import com.kriyabreathing.app.ui.LibraryScreen
import com.kriyabreathing.app.ui.OnboardingScreen
import com.kriyabreathing.app.ui.PaywallV020Screen
import com.kriyabreathing.app.ui.PlanStep
import com.kriyabreathing.app.ui.PostureClassScreen
import com.kriyabreathing.app.ui.PresenceScreen
import com.kriyabreathing.app.ui.RoutinesScreen
import com.kriyabreathing.app.ui.SankalpaScreen
import com.kriyabreathing.app.ui.SessionScreen
import com.kriyabreathing.app.ui.AccountScreen
import com.kriyabreathing.app.ui.SettingsScreen
import com.kriyabreathing.app.ui.SilenceScreen
import com.kriyabreathing.app.ui.SitTogetherScreen
import com.kriyabreathing.app.ui.StatsScreen
import com.kriyabreathing.app.ui.TalkScreen
import com.kriyabreathing.app.ui.UiPrefs
import com.kriyabreathing.app.voice.KriyaVoice
import kotlinx.coroutines.launch
import java.time.LocalDate

private sealed interface Screen {
    data object Home : Screen
    data object Library : Screen
    data object Learn : Screen
    data object Diary : Screen
    data class Detail(val technique: Technique) : Screen
    data class Caution(val technique: Technique, val options: SessionOptions) : Screen
    data class Session(val technique: Technique, val options: SessionOptions) : Screen
    data class Info(val entry: InfoEntry) : Screen
    data object Paywall : Screen
    data class Complete(val techniqueName: String, val seconds: Int, val chainStep: Int = 0) : Screen
    data object Silence : Screen
    data object Routines : Screen
    data object Presence : Screen
    data class LessonDetail(val lesson: Lesson) : Screen
    data class TalkDetail(val talk: Talk) : Screen
    data class PostureClass(val technique: Technique) : Screen
    data object SitTogether : Screen
    data object Sankalpa : Screen
    data object Stats : Screen
    data object Calendar : Screen
    data object Plan : Screen
    data class AskKb(val question: String = "") : Screen
    data object Settings : Screen
    data object Account : Screen
}

private enum class Tab(@StringRes val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, KriyaIcons.Home),
    LIBRARY(R.string.tab_library, KriyaIcons.Library),
    LEARN(R.string.tab_learn, KriyaIcons.Learn),
    DIARY(R.string.tab_diary, KriyaIcons.Diary)
}

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Billing slice contract: cached entitlement before first composition.
        runCatching { PremiumAccess.syncPremiumGate(this) }
        // ContentPack.loadAsync runs in KriyaApp (IO dispatcher) so the
        // first frame never waits on disk; getters serve the bundled
        // Kotlin fallback until the pack lands.
        pendingDeepLink = intent
        setContent { KriyaTheme { KriyaApp(pendingDeepLink) { pendingDeepLink = null } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink = intent
    }

    override fun onDestroy() {
        // Finishing (backing out of the app / closing it) ends any
        // session immediately. Task removal is handled by the
        // foreground service's onTaskRemoved + stopWithTask, and
        // composition disposal below covers every other destroy.
        if (isFinishing) {
            com.kriyabreathing.app.platform.ActiveSessionRegistry.terminateAll()
            runCatching {
                com.kriyabreathing.app.platform.SessionServiceController.stop(this)
            }
        }
        super.onDestroy()
    }
}

@Composable
private fun KriyaApp(deepLink: Intent?, onDeepLinkConsumed: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs(context) }

    val voice = remember { KriyaVoice(context) }
    val engine = remember { SessionEngine(voice) }

    // Task-removal safety net: the engine and voice outlive the
    // Activity (own coroutine scope / application context), so they
    // register stoppers the foreground service runs from
    // onTaskRemoved when the app is swiped from recents. Disposal
    // (Activity destroyed for any reason) stops everything too —
    // closing the app never leaves audio playing.
    DisposableEffect(engine, voice) {
        com.kriyabreathing.app.platform.ActiveSessionRegistry.register("session-engine") {
            engine.stop()
        }
        com.kriyabreathing.app.platform.ActiveSessionRegistry.register("guide-voice") {
            voice.stopSpeaking()
        }
        onDispose {
            com.kriyabreathing.app.platform.ActiveSessionRegistry.unregister("session-engine")
            com.kriyabreathing.app.platform.ActiveSessionRegistry.unregister("guide-voice")
            engine.stop()
            runCatching { SessionServiceController.stop(context) }
            voice.shutdown()
        }
    }

    // Optional account (v0.3.0): Google sign-in for Premium restore
    // identity. Never gates the free core.
    val accountStore = remember { com.kriyabreathing.app.account.AccountStore(context) }
    val googleSignIn = remember { com.kriyabreathing.app.account.GoogleSignInManager(context) }
    val accountProfile by accountStore.profile.collectAsState(initial = null)
    var accountState by remember {
        mutableStateOf<com.kriyabreathing.app.account.AccountState>(
            com.kriyabreathing.app.account.AccountState.SignedOut
        )
    }
    LaunchedEffect(accountProfile) {
        val profile = accountProfile ?: return@LaunchedEffect
        if (profile.isStale(System.currentTimeMillis())) {
            // The sign-in that produced this profile has expired
            // (audit M3): quietly re-authenticate; if that fails,
            // sign out locally rather than trusting a stale identity.
            when (val r = googleSignIn.reauthenticate()) {
                is com.kriyabreathing.app.account.GoogleSignInManager.Result.Success -> {
                    accountStore.save(r.profile)
                    accountState = com.kriyabreathing.app.account.AccountReducer.reduce(
                        accountState,
                        com.kriyabreathing.app.account.AccountEvent.SignInSucceeded(r.profile)
                    )
                }
                else -> {
                    accountStore.clear()
                    accountState = com.kriyabreathing.app.account.AccountState.SignedOut
                }
            }
        } else {
            accountState = com.kriyabreathing.app.account.AccountReducer.reduce(
                accountState,
                com.kriyabreathing.app.account.AccountEvent.SignInSucceeded(profile)
            )
        }
    }

    // Billing (monetization slice): real entitlement drives PremiumGate.
    val billingManager = remember { runCatching { BillingManager(context) }.getOrNull() }
    LaunchedEffect(billingManager) {
        billingManager?.let {
            PremiumAccess.bind(it.entitlement, scope)
            runCatching { it.start() }
        }
    }

    LaunchedEffect(Unit) { runCatching { prefs.migrateDiaryIfNeeded() } }
    LaunchedEffect(Unit) { runCatching { ContentPack.loadAsync(context, scope) } }
    // Recompose pack readers when the async load completes.
    val contentGeneration by ContentPack.loadGeneration.collectAsState()
    @Suppress("UNUSED_EXPRESSION") contentGeneration

    val voiceOn by prefs.voiceOn.collectAsState(initial = true)
    val soundOn by prefs.soundOn.collectAsState(initial = true)
    LaunchedEffect(voiceOn, soundOn) {
        voice.voiceEnabled = voiceOn
        voice.soundEnabled = soundOn
    }

    val totalSessions by prefs.totalSessions.collectAsState(initial = 0)
    val totalMinutes by prefs.totalMinutes.collectAsState(initial = 0)
    val weekDays by prefs.last14Days.collectAsState(initial = emptyList())
    val diaryEntries by prefs.diary.collectAsState(initial = emptyList())
    val userRoutines by prefs.routines.collectAsState(initial = emptyList())
    val silenceMinutes by prefs.silenceMinutes.collectAsState(initial = 10)
    val presenceOn by prefs.presenceOn.collectAsState(initial = false)
    val presenceTimes by prefs.presenceTimes.collectAsState(initial = listOf("07:00", "19:00"))
    val sitTogetherReminder by prefs.sitTogetherReminder.collectAsState(initial = false)
    val completedLessons by prefs.completedLessons.collectAsState(initial = emptySet())
    val onboardingComplete by prefs.onboardingComplete.collectAsState(initial = UiPrefs.onboardingDone(context))
    val goal by prefs.goal.collectAsState(initial = "")
    val preferredSitTime by prefs.preferredSitTime.collectAsState(initial = "07:00")
    val hapticsEnabled by prefs.hapticsEnabled.collectAsState(initial = true)
    val ambienceType by prefs.ambienceType.collectAsState(initial = "none")
    val ambienceVolumePref by prefs.ambienceVolume.collectAsState(initial = 0.5f)
    val voiceVolumePref by prefs.voiceVolume.collectAsState(initial = 1f)
    val voiceSource by prefs.voiceSource.collectAsState(initial = Prefs.VOICE_RECORDED)
    LaunchedEffect(voiceSource) {
        voice.useRecordedVoice = voiceSource != Prefs.VOICE_DEVICE
    }
    // Hindi voice (audit H1): the language preference now actually
    // drives the guide voice. Hindi is a Premium feature
    // (PremiumFeature.HINDI_VOICE_PACK), so the effective language
    // falls back to English when Premium is not active.
    val languageCode by prefs.language.collectAsState(initial = "en")
    val premiumUnlockedNow = PremiumGate.premiumUnlocked
    LaunchedEffect(languageCode, premiumUnlockedNow) {
        voice.language =
            if (languageCode == "hi" && premiumUnlockedNow)
                com.kriyabreathing.app.data.ContentLanguage.HI
            else com.kriyabreathing.app.data.ContentLanguage.EN
    }
    LaunchedEffect(voiceVolumePref) { voice.volume = voiceVolumePref }
    val sankalpaOfferings by prefs.sankalpaOfferings.collectAsState(initial = 0)
    val sankalpaStartAt by prefs.sankalpaStartAt.collectAsState(initial = 0L)
    val funnel by prefs.funnel.collectAsState(initial = null)

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var runCounter by remember { mutableIntStateOf(0) }
    var recordedRun by remember { mutableIntStateOf(-1) }
    var routineQueue by remember { mutableStateOf<List<Pair<Technique, SessionOptions>>>(emptyList()) }
    var routineName by remember { mutableStateOf<String?>(null) }
    var routineSeconds by remember { mutableIntStateOf(0) }
    // Completion-chain rest: silence session that returns to the chain.
    var restReturn by remember { mutableStateOf<Screen.Complete?>(null) }
    // Soft paywall moments (never mid-sit): shown after the completion chain.
    var paywallAfterComplete by remember { mutableStateOf(false) }
    var currentSessionTheme by remember { mutableStateOf<String?>(null) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not, scheduling proceeds */ }

    // R7: a plain-language rationale is shown in-app before the system
    // permission prompt, at the moment the user turns reminders on.
    var showNotificationRationale by remember { mutableStateOf(false) }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            showNotificationRationale = true
        }
    }

    if (showNotificationRationale) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNotificationRationale = false },
            title = { androidx.compose.material3.Text(stringResource(R.string.notification_rationale_title)) },
            text = { androidx.compose.material3.Text(stringResource(R.string.notification_rationale_body)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showNotificationRationale = false
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { androidx.compose.material3.Text(stringResource(R.string.notification_rationale_continue)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showNotificationRationale = false }) {
                    androidx.compose.material3.Text(stringResource(R.string.notification_rationale_not_now))
                }
            }
        )
    }

    fun canStart(technique: Technique): Boolean =
        runCatching { PremiumAccess.canStartTechnique(context, technique.id) }
            .getOrDefault(!PremiumGate.isLocked(technique))

    fun beginSession(technique: Technique, options: SessionOptions) {
        if (technique.id == PremiumAccess.SAT_KRIYA_ID &&
            runCatching { PremiumAccess.canUseSatKriyaTaste(context) }.getOrDefault(false)
        ) {
            runCatching { PremiumAccess.markSatKriyaTasteUsed(context) }
            UiPrefs.setSatKriyaTasteUsed(context)
        }
        runCounter += 1
        currentSessionTheme = options.silenceThemeName
        engine.start(technique, options)
        runCatching { SessionServiceController.start(context, technique.name, technique.id) }
        screen = Screen.Session(technique, options)
    }

    fun openTechnique(technique: Technique) {
        if (canStart(technique)) screen = Screen.Detail(technique) else screen = Screen.Paywall
    }

    fun beginRoutine(routine: SavedRoutine) {
        val segments = routine.segments.mapNotNull { seg ->
            runCatching {
                val tech = Techniques.byIdOrSilence(seg.techniqueId)
                if (!canStart(tech)) null else tech to SessionOptions(minutes = seg.minutes)
            }.getOrNull()
        }
        if (segments.isEmpty()) { screen = Screen.Paywall; return }
        routineName = routine.name
        routineSeconds = 0
        routineQueue = segments.drop(1)
        beginSession(segments.first().first, segments.first().second)
    }

    fun openLibraryEntry(entry: LibraryEntry) {
        when (val action = entry.action) {
            is LibraryAction.Session -> {
                val tech = Techniques.byIdOrSilence(action.techniqueId)
                when {
                    !canStart(tech) -> screen = Screen.Paywall
                    tech.id == "silence" -> beginSession(tech, SessionOptions(minutes = action.minutes))
                    else -> screen = Screen.Detail(tech)
                }
            }
            is LibraryAction.SilenceSit -> {
                if (entry.premium && !PremiumGate.premiumUnlocked) screen = Screen.Paywall
                else beginSession(
                    Techniques.silence,
                    SessionOptions(minutes = action.minutes, silenceThemeName = action.theme.name, silenceThemeLine = action.theme.line)
                )
            }
            is LibraryAction.TalkAction -> Talks.byId(action.talkId)?.let { talk ->
                // Premium gate matches the paywall claim (audit H2):
                // narrated talks are Premium; the 3 Teachings talks free.
                if (!talk.isFreeShelf && !PremiumGate.premiumUnlocked) screen = Screen.Paywall
                else screen = Screen.TalkDetail(talk)
            }
            is LibraryAction.PostureClass -> screen = Screen.PostureClass(Techniques.guidedById(action.techniqueId))
            is LibraryAction.RoutineAction -> beginRoutine(action.routine)
        }
    }

    fun armDailyReminder(time: String) {
        scope.launch {
            prefs.setPreferredSitTime(time)
            prefs.setPresence(true, listOf(time))
        }
        PresenceMirror.save(context, true, listOf(time))
        ensureNotificationPermission()
        PresenceReminders.schedule(context, listOf(time))
    }

    // Deep links (widget / shortcuts / notifications — platform slice contract).
    LaunchedEffect(deepLink) {
        val intent = deepLink ?: return@LaunchedEffect
        when (intent.getStringExtra(DeepLinks.EXTRA_OPEN_ACTION)) {
            DeepLinks.ACTION_HONGSAU_3MIN ->
                beginSession(Techniques.guidedById("hong_sau"), SessionOptions(minutes = 3))
            DeepLinks.ACTION_SILENCE -> screen = Screen.Silence
            DeepLinks.ACTION_SIT_TOGETHER -> screen = Screen.SitTogether
            DeepLinks.ACTION_DIARY -> screen = Screen.Diary
            DeepLinks.ACTION_SESSION -> {
                // Extras can come from any app: validate the id against
                // the shipped catalogue and clamp the length.
                val id = DeepLinks.sanitizedTechniqueId(
                    intent.getStringExtra(DeepLinks.EXTRA_TECHNIQUE_ID)
                )
                val tech = id?.let { runCatching { Techniques.byIdOrSilence(it) }.getOrNull() }
                if (tech != null) {
                    if (canStart(tech)) {
                        beginSession(
                            tech,
                            SessionOptions(
                                minutes = DeepLinks.sanitizedMinutes(
                                    intent.getIntExtra(DeepLinks.EXTRA_MINUTES, 0),
                                    tech.defaultMinutes
                                )
                            )
                        )
                    } else screen = Screen.Paywall
                } else screen = Screen.Home
            }
            DeepLinks.ACTION_HOME -> screen = Screen.Home
        }
        onDeepLinkConsumed()
    }

    // Notification / MediaSession / audio-focus commands drive the engine.
    LaunchedEffect(Unit) {
        SessionServiceController.commands.collect { command ->
            when (command) {
                SessionCommand.PAUSE -> { if (!engine.state.value.paused) engine.togglePause() }
                SessionCommand.RESUME -> { if (engine.state.value.paused) engine.togglePause() }
                SessionCommand.END -> {
                    engine.stop()
                    runCatching { SessionServiceController.stop(context) }
                    routineQueue = emptyList(); routineName = null; restReturn = null
                    screen = Screen.Home
                }
                SessionCommand.DUCK, SessionCommand.UNDUCK -> { /* ambience ducking handled in SessionScreen */ }
            }
        }
    }

    val showOnboarding = !onboardingComplete && totalSessions == 0
    val currentTab = when (screen) {
        Screen.Home -> Tab.HOME
        Screen.Library -> Tab.LIBRARY
        Screen.Learn -> Tab.LEARN
        Screen.Diary -> Tab.DIARY
        else -> null
    }

    Scaffold(
        bottomBar = {
            if (!showOnboarding && currentTab != null) {
                NavigationBar(containerColor = KriyaColors.PaleCream) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = {
                                screen = when (tab) {
                                    Tab.HOME -> Screen.Home
                                    Tab.LIBRARY -> Screen.Library
                                    Tab.LEARN -> Screen.Learn
                                    Tab.DIARY -> Screen.Diary
                                }
                            },
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = KriyaColors.Ochre,
                                selectedTextColor = KriyaColors.HeadingBrown,
                                indicatorColor = KriyaColors.GoldTint,
                                unselectedIconColor = KriyaColors.SecondaryBrown,
                                unselectedTextColor = KriyaColors.SecondaryBrown
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        // Large-screen minimum (A6): content is capped at a readable
        // measure and centred on tablets/foldables instead of
        // stretching edge-to-edge; every screen scrolls vertically,
        // so landscape and large fonts stay usable.
        Box(
            Modifier.fillMaxSize().background(KriyaColors.Cream).padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
        Box(Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            if (showOnboarding) {
                OnboardingScreen(
                    onArmReminder = { time -> armDailyReminder(time) },
                    onBeginTaster = {
                        beginSession(Techniques.guidedById("hong_sau"), SessionOptions(minutes = 3))
                    },
                    onSkip = { screen = Screen.Home },
                    onPersist = { g, time ->
                        scope.launch {
                            if (g.isNotBlank()) prefs.setGoal(g)
                            prefs.setPreferredSitTime(time)
                            prefs.setOnboardingComplete(true)
                        }
                        UiPrefs.setGoal(context, g)
                        UiPrefs.setSitTime(context, time)
                    }
                )
            } else when (val s = screen) {
                is Screen.Home -> HomeScreen(
                    totalSessions = totalSessions,
                    totalMinutes = totalMinutes,
                    onTechnique = { openTechnique(it) },
                    onInfo = { screen = Screen.Info(it) },
                    onPaywall = { screen = Screen.Paywall },
                    weekDays = weekDays,
                    onSilence = { screen = Screen.Silence },
                    onRoutines = { screen = Screen.Routines },
                    onLearn = { screen = Screen.Learn },
                    onDiary = { screen = Screen.Diary },
                    onPresence = { screen = Screen.Presence },
                    onLibrary = { screen = Screen.Library },
                    onSitTogether = { screen = Screen.SitTogether },
                    userRoutines = userRoutines,
                    completedLessons = completedLessons,
                    onboardingDone = onboardingComplete,
                    onBeginSitting = { tech, options -> beginSession(tech, options) },
                    onBeginRoutine = { beginRoutine(it) },
                    onCalendar = { screen = Screen.Calendar },
                    onSankalpa = { screen = Screen.Sankalpa },
                    onStats = { screen = Screen.Stats },
                    onPlan = { screen = Screen.Plan },
                    onAskKb = { screen = Screen.AskKb() },
                    onSettings = { screen = Screen.Settings },
                    goalOverride = goal.ifBlank { null }
                )

                is Screen.Detail -> {
                    BackHandler { screen = Screen.Home }
                    val cautionDone by prefs.cautionDone(s.technique.id).collectAsState(initial = true)
                    DetailScreen(
                        technique = s.technique,
                        onStart = { options ->
                            if (s.technique.cautionGated && !cautionDone) {
                                screen = Screen.Caution(s.technique, options)
                            } else beginSession(s.technique, options)
                        },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.Caution -> {
                    BackHandler { screen = Screen.Detail(s.technique) }
                    CautionScreen(
                        technique = s.technique,
                        onUnderstand = {
                            scope.launch { prefs.setCautionDone(s.technique.id) }
                            beginSession(s.technique, s.options)
                        },
                        onLongDeepInstead = if (s.technique.id == "breath_of_fire") {
                            { beginSession(Techniques.longDeep, SessionOptions()) }
                        } else null,
                        onNoHoldInstead = if (s.technique.id == "come_back") {
                            { beginSession(s.technique, s.options.copy(noHold = true)) }
                        } else null,
                        onBack = { screen = Screen.Detail(s.technique) }
                    )
                }

                is Screen.Session -> {
                    BackHandler {
                        engine.stop()
                        runCatching { SessionServiceController.stop(context) }
                        routineQueue = emptyList(); routineName = null; restReturn = null
                        screen = if (s.technique.id == "silence") Screen.Silence else Screen.Detail(s.technique)
                    }
                    SessionScreen(
                        technique = s.technique,
                        options = s.options,
                        engine = engine,
                        voiceOn = voiceOn,
                        onToggleVoice = { scope.launch { prefs.setVoiceOn(!voiceOn) } },
                        onExit = {
                            runCatching { SessionServiceController.stop(context) }
                            routineQueue = emptyList(); routineName = null; restReturn = null
                            screen = if (s.technique.id == "silence") Screen.Silence else Screen.Detail(s.technique)
                        },
                        onFinished = { seconds ->
                            runCatching { SessionServiceController.stop(context) }
                            if (recordedRun != runCounter) {
                                recordedRun = runCounter
                                scope.launch {
                                    prefs.recordSession(seconds)
                                    if (sankalpaStartAt > 0L) prefs.addSankalpaOffering()
                                }
                                UiPrefs.addSankalpaOffering(context)
                            }
                            val returning = restReturn
                            if (returning != null) {
                                restReturn = null
                                screen = returning.copy(chainStep = 2)
                            } else {
                                val next = routineQueue.firstOrNull()
                                if (next != null) {
                                    routineSeconds += seconds
                                    routineQueue = routineQueue.drop(1)
                                    voice.bell()
                                    beginSession(next.first, next.second)
                                } else {
                                    val name = routineName ?: s.technique.name
                                    val total = routineSeconds + seconds
                                    routineName = null; routineSeconds = 0
                                    // Soft-paywall moments (never mid-sit):
                                    val sessionsAfter = totalSessions + 1
                                    val firstSitTogether = currentSessionTheme == "Sit Together" && !UiPrefs.sitTogetherDone(context)
                                    if (firstSitTogether) UiPrefs.setSitTogetherDone(context)
                                    paywallAfterComplete = !PremiumGate.premiumUnlocked && (
                                        firstSitTogether ||
                                            (sessionsAfter >= 3 && !UiPrefs.paywallAfterThirdShown(context))
                                        )
                                    screen = Screen.Complete(name, total)
                                }
                            }
                        },
                        onVoiceVolume = { v ->
                            voice.volume = v
                            scope.launch {
                                prefs.setVoiceVolume(v)
                                if (v <= 0.02f) prefs.setVoiceOn(false) else if (!voiceOn) prefs.setVoiceOn(true)
                            }
                        },
                        initialHaptics = hapticsEnabled,
                        onHapticsChange = { scope.launch { prefs.setHapticsEnabled(it) } },
                        initialAmbienceType = ambienceType,
                        onAmbienceChange = { a ->
                            scope.launch {
                                prefs.setAmbienceType(Ambience.prefsKey(a))
                                prefs.setAmbienceEnabled(a != Ambience.NONE)
                            }
                        },
                        initialAmbienceVolume = ambienceVolumePref,
                        onAmbienceVolumeChange = { scope.launch { prefs.setAmbienceVolume(it) } },
                        initialVoiceVolume = voiceVolumePref,
                        onPauseToggle = { paused ->
                            runCatching {
                                if (paused) SessionServiceController.pause(context)
                                else SessionServiceController.resume(context)
                            }
                        }
                    )
                }

                is Screen.Info -> {
                    BackHandler { screen = Screen.Home }
                    InfoScreen(entry = s.entry, onBack = { screen = Screen.Home })
                }

                is Screen.Paywall -> {
                    BackHandler { screen = Screen.Home }
                    PaywallV020Screen(
                        onBack = { screen = Screen.Home },
                        billingManager = billingManager,
                        onPremiumUnlocked = { screen = Screen.Home }
                    )
                }

                is Screen.Complete -> {
                    BackHandler { screen = Screen.Home }
                    CompletionScreen(
                        techniqueName = s.techniqueName,
                        seconds = s.seconds,
                        initialChainStep = s.chainStep,
                        onDone = {
                            if (paywallAfterComplete) {
                                paywallAfterComplete = false
                                UiPrefs.setPaywallAfterThirdShown(context)
                                screen = Screen.Paywall
                            } else screen = Screen.Home
                        },
                        onSaveNote = { note ->
                            scope.launch {
                                prefs.addDiaryEntry(
                                    DiaryEntry(System.currentTimeMillis(), s.techniqueName, s.seconds, note)
                                )
                            }
                        },
                        onRestSilence = { minutes ->
                            scope.launch { prefs.incrementChainTaps() }
                            restReturn = s
                            beginSession(
                                Techniques.silence,
                                SessionOptions(minutes = minutes, silenceThemeName = "Rest", silenceThemeLine = "Rest in the silence this sitting opened.")
                            )
                        },
                        onArmTomorrow = {
                            scope.launch { prefs.incrementChainTaps() }
                            UiPrefs.setTomorrowArmed(context, LocalDate.now().plusDays(1).toString())
                            armDailyReminder(preferredSitTime)
                        },
                        onShareBlessing = { scope.launch { prefs.incrementChainTaps() } }
                    )
                }

                is Screen.Silence -> {
                    BackHandler { screen = Screen.Home }
                    SilenceScreen(
                        lastMinutes = silenceMinutes,
                        onBegin = { minutes ->
                            scope.launch { prefs.setSilenceMinutes(minutes) }
                            beginSession(Techniques.silence, SessionOptions(minutes = minutes))
                        },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.Routines -> {
                    BackHandler { screen = Screen.Home }
                    RoutinesScreen(
                        userRoutines = userRoutines,
                        onRun = { beginRoutine(it) },
                        onSaveRoutine = { scope.launch { prefs.saveRoutine(it) } },
                        onDeleteRoutine = { scope.launch { prefs.deleteRoutine(it) } },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.Diary -> {
                    DiaryScreen(
                        entries = diaryEntries,
                        onDelete = { scope.launch { prefs.deleteDiaryEntry(it) } },
                        onDeleteAll = { scope.launch { prefs.deleteAllDiary() } },
                        onBack = { screen = Screen.Home },
                        weekDays = weekDays,
                        completedLessons = completedLessons
                    )
                }

                is Screen.Presence -> {
                    BackHandler { screen = Screen.Home }
                    PresenceScreen(
                        initialOn = presenceOn,
                        initialTimes = presenceTimes,
                        onSave = { on, times ->
                            scope.launch { prefs.setPresence(on, times) }
                            PresenceMirror.save(context, on, times)
                            if (on) {
                                ensureNotificationPermission()
                                PresenceReminders.schedule(context, times)
                            } else PresenceReminders.cancelAll(context)
                            screen = Screen.Home
                        },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.Learn -> {
                    LearnHomeScreen(
                        completed = completedLessons,
                        onLesson = { screen = Screen.LessonDetail(it) },
                        onTalk = { screen = Screen.TalkDetail(it) },
                        onPaywall = { screen = Screen.Paywall },
                        onBack = { screen = Screen.Home },
                        onAskKb = { screen = Screen.AskKb() }
                    )
                }

                is Screen.LessonDetail -> {
                    BackHandler {
                        voice.stopSpeaking()
                        screen = Screen.Learn
                    }
                    LessonScreen(
                        lesson = s.lesson,
                        completed = s.lesson.id in completedLessons,
                        onListen = { voice.speakLong(it) },
                        onStopListening = { voice.stopSpeaking() },
                        onPractise = { techniqueId ->
                            voice.stopSpeaking()
                            val tech = Techniques.byIdOrSilence(techniqueId)
                            openTechnique(tech)
                        },
                        onTalk = { screen = Screen.TalkDetail(it) },
                        onReflect = { note ->
                            scope.launch {
                                prefs.addDiaryEntry(
                                    DiaryEntry(System.currentTimeMillis(), "Learn · ${s.lesson.title}", 0, note)
                                )
                            }
                        },
                        onToggleComplete = { complete ->
                            scope.launch { prefs.setLessonComplete(s.lesson.id, complete) }
                        },
                        onBack = {
                            voice.stopSpeaking()
                            screen = Screen.Learn
                        },
                        onPosture = { tech -> screen = Screen.PostureClass(tech) },
                        onAskKb = { screen = Screen.AskKb(s.lesson.title) }
                    )
                }

                is Screen.TalkDetail -> {
                    BackHandler {
                        voice.stopSpeaking()
                        screen = Screen.Learn
                    }
                    if (!s.talk.isFreeShelf && !PremiumGate.premiumUnlocked) {
                        // Narrated talks are Premium (audit H2) — every
                        // route into a talk passes this gate.
                        LaunchedEffect(s.talk.id) { screen = Screen.Paywall }
                    } else TalkScreen(
                        talk = s.talk,
                        onListen = { voice.playTalk(s.talk.id, it) },
                        onStopListening = { voice.stopSpeaking() },
                        onBack = {
                            voice.stopSpeaking()
                            screen = Screen.Learn
                        }
                    )
                }

                is Screen.Library -> {
                    LibraryScreen(
                        onEntry = { openLibraryEntry(it) },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.PostureClass -> {
                    BackHandler { screen = Screen.Library }
                    PostureClassScreen(
                        technique = s.technique,
                        onPractise = { tech -> openTechnique(tech) },
                        onBack = { screen = Screen.Library }
                    )
                }

                is Screen.SitTogether -> {
                    BackHandler { screen = Screen.Home }
                    SitTogetherScreen(
                        reminderOn = sitTogetherReminder,
                        onToggleReminder = { on ->
                            scope.launch { prefs.setSitTogetherReminder(on) }
                            PresenceMirror.saveSitTogether(context, on)
                            if (on) {
                                ensureNotificationPermission()
                                SitTogetherReminder.schedule(context)
                            } else SitTogetherReminder.cancel(context)
                        },
                        onBeginSharedSit = { minutes ->
                            beginSession(
                                Techniques.silence,
                                SessionOptions(
                                    minutes = minutes,
                                    silenceThemeName = "Sit Together",
                                    silenceThemeLine = "We sit together — one silence, many hearts."
                                )
                            )
                        },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.Sankalpa -> {
                    BackHandler { screen = Screen.Home }
                    SankalpaScreen(
                        onBeginSit = { screen = Screen.Home },
                        onBack = { screen = Screen.Home },
                        prefsOfferings = sankalpaOfferings,
                        prefsStartAtMillis = sankalpaStartAt,
                        onStartSankalpa = {
                            scope.launch { prefs.startSankalpa() }
                            UiPrefs.startSankalpa(context)
                        },
                        onReleaseSankalpa = {
                            // Prefs has no release API yet; restarting clears the count.
                            scope.launch { prefs.startSankalpa() }
                            UiPrefs.clearSankalpa(context)
                        }
                    )
                }

                is Screen.Stats -> {
                    BackHandler { screen = Screen.Home }
                    StatsScreen(
                        totalSessions = totalSessions,
                        totalMinutes = totalMinutes,
                        weekDays = weekDays,
                        diaryCount = diaryEntries.size,
                        lessonsCompleted = completedLessons.size,
                        onSitNow = { screen = Screen.Home },
                        onBack = { screen = Screen.Home },
                        funnel = funnel,
                        sankalpaOfferings = sankalpaOfferings
                    )
                }

                is Screen.Calendar -> {
                    BackHandler { screen = Screen.Home }
                    CalendarScreen(
                        onSitWithDay = { day ->
                            val tech = day.techniqueId?.let {
                                runCatching { Techniques.byIdOrSilence(it) }.getOrNull()
                            }
                            if (tech != null) openTechnique(tech) else screen = Screen.Silence
                        },
                        onBack = { screen = Screen.Home }
                    )
                }

                is Screen.Plan -> {
                    BackHandler { screen = Screen.Home }
                    AdaptivePlanScreen(
                        goal = goal,
                        weekDays = weekDays,
                        onBegin = { step: PlanStep ->
                            val tech = runCatching { Techniques.byIdOrSilence(step.techniqueId) }.getOrNull()
                            if (tech != null) {
                                if (canStart(tech)) {
                                    beginSession(
                                        tech,
                                        SessionOptions(minutes = step.minutes, fadeLevel = step.fadeLevel)
                                    )
                                } else screen = Screen.Paywall
                            } else screen = Screen.Home
                        },
                        onBack = { screen = Screen.Home },
                        completedLessonIds = completedLessons
                    )
                }

                is Screen.AskKb -> {
                    BackHandler { screen = Screen.Learn }
                    AskKbScreen(initialQuestion = s.question, onBack = { screen = Screen.Learn })
                }

                is Screen.Settings -> {
                    BackHandler { screen = Screen.Home }
                    SettingsScreen(
                        isPremium = PremiumGate.premiumUnlocked,
                        voiceOn = voiceOn,
                        soundOn = soundOn,
                        useRecordedVoice = voiceSource != Prefs.VOICE_DEVICE,
                        diaryCount = diaryEntries.size,
                        onToggleVoice = { scope.launch { prefs.setVoiceOn(it) } },
                        onToggleSound = { scope.launch { prefs.setSoundOn(it) } },
                        onVoiceSource = { recorded ->
                            scope.launch {
                                prefs.setVoiceSource(
                                    if (recorded) Prefs.VOICE_RECORDED else Prefs.VOICE_DEVICE
                                )
                            }
                        },
                        onExportDiary = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Kriya Breathing — my diary")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    com.kriyabreathing.app.data.DiaryExport.toText(diaryEntries)
                                )
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(intent, "Export diary")
                                )
                            }
                        },
                        onDeleteDiary = { scope.launch { prefs.deleteAllDiary() } },
                        onDeleteAllData = {
                            scope.launch {
                                // "All my data" includes the optional
                                // Google sign-in profile on this device.
                                googleSignIn.signOut()
                                accountStore.clear()
                                prefs.clearAllData()
                            }
                            runCatching {
                                com.kriyabreathing.app.notifications.PresenceReminders
                                    .cancelAll(context)
                                com.kriyabreathing.app.notifications.SitTogetherReminder
                                    .cancel(context)
                            }
                            screen = Screen.Home
                        },
                        onRestorePurchases = { billingManager?.restorePurchases() },
                        onOpenPaywall = { screen = Screen.Paywall },
                        accountName = accountProfile?.name,
                        onOpenAccount = { screen = Screen.Account },
                        languageCode = languageCode,
                        onSetLanguage = { code ->
                            if (code == "hi" && !PremiumGate.premiumUnlocked) {
                                screen = Screen.Paywall
                            } else {
                                scope.launch { prefs.setLanguage(code) }
                            }
                        },
                        onBack = { screen = Screen.Home },
                        debugPreviewOn = PremiumAccess.debugPreviewEnabled(context),
                        onToggleDebugPreview = { PremiumAccess.setDebugPreview(context, it) }
                    )
                }

                is Screen.Account -> {
                    BackHandler { screen = Screen.Settings }
                    AccountScreen(
                        state = accountState,
                        isConfigured = googleSignIn.isConfigured,
                        onSignIn = {
                            accountState = com.kriyabreathing.app.account.AccountReducer.reduce(
                                accountState,
                                com.kriyabreathing.app.account.AccountEvent.SignInStarted
                            )
                            scope.launch {
                                when (val r = googleSignIn.signIn()) {
                                    is com.kriyabreathing.app.account.GoogleSignInManager.Result.Success -> {
                                        accountStore.save(r.profile)
                                        accountState =
                                            com.kriyabreathing.app.account.AccountReducer.reduce(
                                                accountState,
                                                com.kriyabreathing.app.account.AccountEvent
                                                    .SignInSucceeded(r.profile)
                                            )
                                    }
                                    is com.kriyabreathing.app.account.GoogleSignInManager.Result.Failure ->
                                        accountState =
                                            com.kriyabreathing.app.account.AccountReducer.reduce(
                                                accountState,
                                                com.kriyabreathing.app.account.AccountEvent
                                                    .SignInFailed(r.message)
                                            )
                                    com.kriyabreathing.app.account.GoogleSignInManager.Result.NotConfigured ->
                                        accountState =
                                            com.kriyabreathing.app.account.AccountState.SignedOut
                                }
                            }
                        },
                        onSignOut = {
                            scope.launch {
                                googleSignIn.signOut()
                                accountStore.clear()
                            }
                            accountState = com.kriyabreathing.app.account.AccountReducer.reduce(
                                accountState,
                                com.kriyabreathing.app.account.AccountEvent.SignedOut
                            )
                        },
                        onDeleteAccount = {
                            // Go-Live A3: account + all local data erased;
                            // Play subscriptions are cancelled in Play
                            // (explained in the confirm dialog).
                            scope.launch {
                                googleSignIn.signOut()
                                accountStore.clear()
                                prefs.clearAllData()
                            }
                            runCatching {
                                com.kriyabreathing.app.notifications.PresenceReminders
                                    .cancelAll(context)
                                com.kriyabreathing.app.notifications.SitTogetherReminder
                                    .cancel(context)
                            }
                            accountState = com.kriyabreathing.app.account.AccountReducer.reduce(
                                accountState,
                                com.kriyabreathing.app.account.AccountEvent.AccountDeleted
                            )
                            screen = Screen.Home
                        },
                        onBack = { screen = Screen.Settings }
                    )
                }
            }
        }
        }
    }
}
