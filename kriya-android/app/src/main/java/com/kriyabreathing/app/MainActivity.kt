package com.kriyabreathing.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.kriyabreathing.app.ui.BreatheScreen
import com.kriyabreathing.app.ui.ConnectScreen
import com.kriyabreathing.app.ui.WelcomeFlowScreen
import com.kriyabreathing.app.ui.InfoScreen
import com.kriyabreathing.app.ui.KriyaColors
import com.kriyabreathing.app.ui.KriyaTalkPlayerScreen
import com.kriyabreathing.app.ui.KriyaTalkShelfScreen
import com.kriyabreathing.app.ui.TalkWithKriyabaScreen
import com.kriyabreathing.app.ui.todaysSitting
import com.kriyabreathing.app.ui.KriyaIcons
import com.kriyabreathing.app.ui.KriyaMotion
import com.kriyabreathing.app.ui.KriyaTheme
import com.kriyabreathing.app.ui.NavLabel
import com.kriyabreathing.app.ui.ShimmerBar
import com.kriyabreathing.app.ui.navSelectScale
import com.kriyabreathing.app.ui.rememberReducedMotion
import com.kriyabreathing.app.ui.templeGlow
import com.kriyabreathing.app.ui.toContentTransform
import com.kriyabreathing.app.ui.LearnPathScreen
import com.kriyabreathing.app.ui.LessonScreen
import com.kriyabreathing.app.ui.LibraryScreen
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
import java.util.Locale

private sealed interface Screen {
    data object Breathe : Screen
    data object Connect : Screen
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
    data class PostureClass(val technique: Technique, val fromLearn: Boolean = true) : Screen
    data object SitTogether : Screen
    data object Sankalpa : Screen
    data object Stats : Screen
    data object Calendar : Screen
    data object Plan : Screen
    data class AskKb(val question: String = "") : Screen
    data object KriyaTalkShelf : Screen
    data object TalkWithKriyaba : Screen
    data class KriyaTalkPlayer(val talk: com.kriyabreathing.app.data.KriyaTalk) : Screen
    data object Settings : Screen
    data object Account : Screen
}

private enum class Tab(@StringRes val labelRes: Int, val icon: ImageVector) {
    BREATHE(R.string.tab_breathe, KriyaIcons.Breathe),
    LEARN(R.string.tab_learn, KriyaIcons.Learn),
    CONNECT(R.string.tab_connect, KriyaIcons.People)
}

// v0.9.1 motion metadata: identity key (data-class args included,
// so Detail(hong_sau) → Detail(sitali) still transitions), bottom
// -nav index, stack depth and ceremony entry for KriyaMotion.plan.
// BackHandler behaviour is untouched — AnimatedContent only
// animates the swap and stays interruptible (predictive-back
// friendly: the entering screen's handler is registered last).
private fun Screen.motionKey(): String = when (this) {
    is Screen.Detail -> "detail:${technique.id}"
    is Screen.Caution -> "caution:${technique.id}"
    is Screen.Session -> "session:${technique.id}:${options.minutes}:${options.silenceThemeName}"
    is Screen.Info -> "info:${entry.name}"
    is Screen.Complete -> "complete:$techniqueName:$seconds:$chainStep"
    is Screen.LessonDetail -> "lesson:${lesson.id}"
    is Screen.TalkDetail -> "talk:${talk.id}"
    is Screen.PostureClass -> "posture:${technique.id}:$fromLearn"
    is Screen.AskKb -> "askkb:$question"
    is Screen.KriyaTalkPlayer -> "kriyatalk:${talk.id}"
    else -> this::class.simpleName ?: "screen"
}

private fun Screen.tabIndex(): Int? = when (this) {
    Screen.Breathe -> 0
    Screen.Learn -> 1
    Screen.Connect -> 2
    else -> null
}

private fun Screen.depth(): Int = when (this) {
    Screen.Breathe, Screen.Learn, Screen.Connect -> 0
    is Screen.Caution, Screen.TalkWithKriyaba, is Screen.KriyaTalkPlayer,
    Screen.Account -> 2
    is Screen.Session, is Screen.Complete -> 3
    else -> 1
}

private fun Screen.isCeremonyTarget(): Boolean =
    this is Screen.Session || this is Screen.Complete

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Intent?>(null)

    /**
     * v0.7.4: apply the practitioner's chosen language (हिन्दी chip
     * on welcome / Settings) before the first frame, so localized
     * resources (values-hi) surface even on an English-locale
     * phone. No choice stored = the device locale stands. The
     * synchronous mirror lives in [UiPrefs]; Prefs/DataStore stays
     * the source of truth for the guide voice.
     */
    override fun attachBaseContext(newBase: Context) {
        val code = UiPrefs.languageCode(newBase)
        if (code == null) {
            super.attachBaseContext(newBase)
            return
        }
        val locale = Locale(code, "IN")
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLocales(android.os.LocaleList(locale))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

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
    // v0.7.1: while Premium is hidden (PremiumConfig.ENABLED=false)
    // billing stays inert — no Play connection is ever attempted.
    val billingManager = remember {
        if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
            runCatching { BillingManager(context) }.getOrNull()
        else null
    }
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
    // v0.5.0 practitioner profile (name, age band, intention).
    // Sentinel createdAt=-1 marks "not loaded yet" so the welcome
    // flow never flashes for returning practitioners.
    val profile by prefs.profile.collectAsState(
        initial = com.kriyabreathing.app.data.UserProfile(createdAtMillis = -1L)
    )
    val profileLoaded = profile?.createdAtMillis != -1L
    var welcomeSignInError by remember { mutableStateOf<String?>(null) }
    var welcomeSigningIn by remember { mutableStateOf(false) }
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
    // v0.7.4 effective language: the synchronous UiPrefs mirror
    // (set the moment हिन्दी/English is tapped, survives the
    // language-change recreate), else a pre-v0.7.4 Hindi choice in
    // Prefs, else the device locale. Hindi-device elders get the
    // Hindi voice without hunting through Settings.
    var mirrorLanguageCode by remember { mutableStateOf(UiPrefs.languageCode(context)) }
    val deviceLanguageCode = remember {
        if (context.resources.configuration.locales[0].language == "hi") "hi" else "en"
    }
    val effectiveLanguageCode = mirrorLanguageCode
        ?: if (languageCode == "hi") "hi" else deviceLanguageCode
    val effectiveContentLanguage =
        if (effectiveLanguageCode == "hi" && premiumUnlockedNow)
            com.kriyabreathing.app.data.ContentLanguage.HI
        else com.kriyabreathing.app.data.ContentLanguage.EN
    LaunchedEffect(effectiveContentLanguage) {
        voice.language = effectiveContentLanguage
    }
    // One-time migration: a Hindi choice stored before v0.7.4 gets
    // its mirror so the UI locale follows from the next launch.
    LaunchedEffect(languageCode) {
        if (mirrorLanguageCode == null && languageCode == "hi") {
            UiPrefs.setLanguageCode(context, "hi")
            mirrorLanguageCode = "hi"
        }
    }

    /**
     * Apply a language choice everywhere: Prefs (guide voice),
     * UiPrefs mirror (UI locale at attachBaseContext). [recreate]
     * restarts the activity so localized strings render now —
     * used from welcome/Settings only, never mid-session (the
     * session panel switches the voice live; words follow at the
     * next open). Hindi stays Premium-gated exactly as before;
     * while Premium is hidden the gate is open.
     */
    /** Returns false when the Premium gate refused the change. */
    fun applyLanguage(code: String, recreate: Boolean, pendingScreen: String? = null): Boolean {
        if (code == "hi" && !PremiumGate.premiumUnlocked) return false
        if (code == effectiveLanguageCode && mirrorLanguageCode != null) return true
        UiPrefs.setLanguageCode(context, code)
        mirrorLanguageCode = code
        scope.launch { prefs.setLanguage(code) }
        if (recreate) {
            UiPrefs.setPendingScreen(context, pendingScreen)
            (context as? android.app.Activity)?.recreate()
        }
        return true
    }
    LaunchedEffect(voiceVolumePref) { voice.volume = voiceVolumePref }
    val sankalpaOfferings by prefs.sankalpaOfferings.collectAsState(initial = 0)
    val sankalpaStartAt by prefs.sankalpaStartAt.collectAsState(initial = 0L)
    val funnel by prefs.funnel.collectAsState(initial = null)
    // Kriya Talk (v0.6.0): AI companion client (one session per app
    // session), consent + free-question counter, talks heard.
    val kriyabaClient = remember { com.kriyabreathing.app.data.KriyabaClient() }
    val kriyabaConsent by prefs.kriyabaConsent.collectAsState(initial = false)
    val kriyabaUsage by prefs.kriyabaUsage.collectAsState(initial = "" to 0)
    val kriyaTalksHeard by prefs.kriyaTalksHeard.collectAsState(initial = emptySet())
    // v0.7.0: Learn path progress, talk language, mic disclosure.
    val completedPathNodes by prefs.completedPathNodes.collectAsState(initial = emptySet())
    val kriyaTalkLanguage by prefs.kriyaTalkLanguage.collectAsState(
        initial = com.kriyabreathing.app.data.TalkLanguage.HINDI
    )
    val micDisclosureAccepted by prefs.micDisclosureAccepted.collectAsState(initial = false)
    // Practice path node awaiting its session's natural end.
    var pendingPracticeNodeId by remember { mutableStateOf<String?>(null) }

    var screen by remember {
        mutableStateOf<Screen>(
            if (UiPrefs.pendingScreen(context) == "settings") {
                UiPrefs.setPendingScreen(context, null)
                Screen.Settings
            } else Screen.Breathe
        )
    }
    // Anti-slop gate 2026-12-20 (audit L2): diary + account screens are
    // kept out of recents screenshots / screen capture.
    val activity = context as? android.app.Activity
    LaunchedEffect(screen) {
        val secure = screen is Screen.Diary || screen is Screen.Account
        if (secure) activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        else activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
    }
    var settingsReturn by remember { mutableStateOf<Screen>(Screen.Breathe) }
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
            is LibraryAction.PostureClass -> screen = Screen.PostureClass(Techniques.guidedById(action.techniqueId), fromLearn = false)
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
            DeepLinks.ACTION_CONNECT -> screen = Screen.Connect
            DeepLinks.ACTION_LEARN -> screen = Screen.Learn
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
                } else screen = Screen.Breathe
            }
            DeepLinks.ACTION_HOME, DeepLinks.ACTION_BREATHE -> screen = Screen.Breathe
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
                    screen = Screen.Breathe
                }
                SessionCommand.DUCK, SessionCommand.UNDUCK -> { /* ambience ducking handled in SessionScreen */ }
            }
        }
    }

    val welcomeDecision = com.kriyabreathing.app.data.ProfileLogic.welcomeDecision(
        profile = if (profileLoaded) profile else null,
        legacyOnboardingComplete = onboardingComplete,
        totalSessions = totalSessions
    )
    val showWelcome = profileLoaded &&
        welcomeDecision != com.kriyabreathing.app.data.WelcomeDecision.SKIP
    val under18Restricted = profile?.ageGate ==
        com.kriyabreathing.app.data.AgeGate.UNDER_18_RESTRICTED
    val currentTab = when (screen) {
        Screen.Breathe -> Tab.BREATHE
        Screen.Learn -> Tab.LEARN
        Screen.Connect -> Tab.CONNECT
        else -> null
    }
    fun openSettings() {
        settingsReturn = screen
        screen = Screen.Settings
    }

    Scaffold(
        bottomBar = {
            if (!showWelcome && currentTab != null) {
                // v0.9.1: animated indicator colour, icon spring
                // scale and label crossfade — NavigationBarItem
                // semantics/selection unchanged.
                val navReducedMotion = rememberReducedMotion()
                NavigationBar(containerColor = KriyaColors.PaleCream) {
                    Tab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val indicator by androidx.compose.animation.animateColorAsState(
                            targetValue = if (selected) KriyaColors.GoldTint
                                else KriyaColors.PaleCream,
                            animationSpec = if (navReducedMotion)
                                androidx.compose.animation.core.snap()
                            else androidx.compose.animation.core.tween(
                                KriyaMotion.StandardMs, easing = KriyaMotion.Standard
                            ),
                            label = "navIndicator"
                        )
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                screen = when (tab) {
                                    Tab.BREATHE -> Screen.Breathe
                                    Tab.LEARN -> Screen.Learn
                                    Tab.CONNECT -> Screen.Connect
                                }
                            },
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = stringResource(tab.labelRes),
                                    modifier = Modifier.navSelectScale(selected)
                                )
                            },
                            label = {
                                NavLabel(
                                    stringResource(tab.labelRes), selected,
                                    KriyaColors.HeadingBrown, KriyaColors.SecondaryBrown
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = KriyaColors.Ochre,
                                selectedTextColor = KriyaColors.HeadingBrown,
                                indicatorColor = indicator,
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
            Modifier.fillMaxSize().background(KriyaColors.Cream).templeGlow().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
        Box(Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            // v0.9.1: loading → welcome → app crossfades (welcome →
            // Breathe is the ceremony fade+scale); inside the app,
            // every screen swap animates via KriyaMotion.plan.
            // Reduced motion: 120 ms fade only, everywhere.
            val reducedMotion = rememberReducedMotion()
            val phase = when {
                !profileLoaded -> 0
                showWelcome -> 1
                else -> 2
            }
            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    KriyaMotion.plan(
                        fromTab = 0, toTab = 0, fromDepth = 0, toDepth = 0,
                        ceremony = initialState == 1 && targetState == 2,
                        reducedMotion = reducedMotion
                    ).toContentTransform()
                },
                label = "appPhase"
            ) { phaseState ->
            when (phaseState) {
            0 -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    com.kriyabreathing.app.ui.Medallion(sizeDp = 160, breathing = true)
                    // Loading skeleton shimmer (loading state only).
                    androidx.compose.foundation.layout.Spacer(
                        Modifier.padding(top = 20.dp)
                    )
                    ShimmerBar(width = 200.dp)
                    androidx.compose.foundation.layout.Spacer(
                        Modifier.padding(top = 8.dp)
                    )
                    ShimmerBar(width = 140.dp)
                }
            }
            1 -> {
                WelcomeFlowScreen(
                    decision = welcomeDecision,
                    signedInName = accountProfile?.name,
                    googleSub = accountProfile?.sub,
                    signInConfigured = googleSignIn.isConfigured,
                    signInInProgress = welcomeSigningIn,
                    signInError = welcomeSignInError,
                    onSignIn = {
                        welcomeSigningIn = true
                        welcomeSignInError = null
                        scope.launch {
                            when (val r = googleSignIn.signIn()) {
                                is com.kriyabreathing.app.account.GoogleSignInManager.Result.Success -> {
                                    accountStore.save(r.profile)
                                    accountState = com.kriyabreathing.app.account.AccountReducer.reduce(
                                        accountState,
                                        com.kriyabreathing.app.account.AccountEvent.SignInSucceeded(r.profile)
                                    )
                                }
                                is com.kriyabreathing.app.account.GoogleSignInManager.Result.NotConfigured ->
                                    welcomeSignInError = "Google sign-in is not available right now. Continue without an account — nothing is lost."
                                is com.kriyabreathing.app.account.GoogleSignInManager.Result.Failure ->
                                    welcomeSignInError = "Sign-in did not complete. Try again, or continue without an account — your practice is complete either way."
                            }
                            welcomeSigningIn = false
                        }
                    },
                    languageCode = effectiveLanguageCode,
                    onSetLanguage = { code -> applyLanguage(code, recreate = true) },
                    onBreatheFirst = {
                        // v0.7.4: sit now, questions later. The
                        // deferred profile stops the welcome from
                        // nagging; Breathe/Settings carry a gentle
                        // completion prompt instead.
                        scope.launch {
                            // Preserve anything a migration profile
                            // already holds; only mark it deferred.
                            prefs.saveProfile(
                                profile?.copy(
                                    profileDeferred = true,
                                    welcomeComplete = false
                                ) ?: com.kriyabreathing.app.data.ProfileLogic
                                    .deferredProfile(
                                        googleSub = accountProfile?.sub,
                                        nowMillis = System.currentTimeMillis()
                                    )
                            )
                        }
                        UiPrefs.setOnboardingDone(context, true)
                        beginSession(
                            Techniques.guidedById("hong_sau"),
                            SessionOptions(minutes = 3)
                        )
                    },
                    onFinish = { finished ->
                        scope.launch {
                            val toSave = finished.copy(
                                googleSub = if (finished.ageGate ==
                                    com.kriyabreathing.app.data.AgeGate.UNDER_18_RESTRICTED
                                ) null else (accountProfile?.sub ?: finished.googleSub)
                            )
                            prefs.saveProfile(toSave)
                            toSave.intention?.let { prefs.setGoal(it.label) }
                            if (toSave.ageGate ==
                                com.kriyabreathing.app.data.AgeGate.UNDER_18_RESTRICTED &&
                                accountProfile != null
                            ) {
                                // DPDP: under-18 accounts need a guardian.
                                googleSignIn.signOut()
                                accountStore.clear()
                                accountState = com.kriyabreathing.app.account.AccountState.SignedOut
                            }
                        }
                        UiPrefs.setOnboardingDone(context, true)
                        screen = Screen.Breathe
                    }
                )
            }
            else -> AnimatedContent(
                targetState = screen,
                contentKey = { it.motionKey() },
                transitionSpec = {
                    KriyaMotion.plan(
                        fromTab = initialState.tabIndex(),
                        toTab = targetState.tabIndex(),
                        fromDepth = initialState.depth(),
                        toDepth = targetState.depth(),
                        ceremony = targetState.isCeremonyTarget(),
                        reducedMotion = reducedMotion
                    ).toContentTransform()
                },
                label = "screenTransition"
            ) { s ->
            when (s) {
                is Screen.Breathe -> BreatheScreen(
                    profile = profile,
                    onProfile = { openSettings() },
                    totalSessions = totalSessions,
                    totalMinutes = totalMinutes,
                    onTechnique = { openTechnique(it) },
                    onInfo = { screen = Screen.Info(it) },
                    onPaywall = { screen = Screen.Paywall },
                    weekDays = weekDays,
                    onSilence = { screen = Screen.Silence },
                    onRoutines = { screen = Screen.Routines },
                    onLearn = { screen = Screen.Learn },
                    onDiary = { screen = Screen.Connect },
                    onPresence = { screen = Screen.Connect },
                    onLibrary = { screen = Screen.Connect },
                    onSitTogether = { screen = Screen.Connect },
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
                    onSettings = { openSettings() },
                    language = effectiveContentLanguage,
                    onKriyaTalk = { screen = Screen.KriyaTalkShelf },
                    onPlayKriyaTalk = {
                        screen = Screen.KriyaTalkPlayer(
                            com.kriyabreathing.app.data.KriyaTalks.todaysTalk()
                        )
                    },
                    goalOverride = goal.ifBlank { null }
                )

                is Screen.Connect -> ConnectScreen(
                    profile = profile,
                    onProfile = { openSettings() },
                    totalSessions = totalSessions,
                    totalMinutes = totalMinutes,
                    weekDays = weekDays,
                    diaryCount = diaryEntries.size,
                    quote = com.kriyabreathing.app.data.Quotes.forToday(),
                    language = effectiveContentLanguage,
                    onSitTogether = { screen = Screen.SitTogether },
                    onLibrary = { screen = Screen.Library },
                    onDiary = { screen = Screen.Diary },
                    onJourney = { screen = Screen.Stats },
                    onPresence = { screen = Screen.Presence },
                    onShareBlessing = {
                        val q = com.kriyabreathing.app.data.Quotes.forToday()
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "A blessing from Kriyaba")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "\u201C${q.textFor(effectiveContentLanguage)}\u201D\n— Kriyaba, via Kriya Breathing"
                            )
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share blessing"))
                        }
                    }
                )

                is Screen.Detail -> {
                    BackHandler { screen = Screen.Breathe }
                    val cautionDone by prefs.cautionDone(s.technique.id).collectAsState(initial = true)
                    DetailScreen(
                        technique = s.technique,
                        onStart = { options ->
                            if (s.technique.cautionGated && !cautionDone) {
                                screen = Screen.Caution(s.technique, options)
                            } else beginSession(s.technique, options)
                        },
                        onBack = { screen = Screen.Breathe }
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
                        pendingPracticeNodeId = null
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
                            pendingPracticeNodeId = null
                            screen = if (s.technique.id == "silence") Screen.Silence else Screen.Detail(s.technique)
                        },
                        onFinished = { seconds ->
                            runCatching { SessionServiceController.stop(context) }
                            if (recordedRun != runCounter) {
                                recordedRun = runCounter
                                scope.launch {
                                    prefs.recordSession(seconds)
                                    if (sankalpaStartAt > 0L) prefs.addSankalpaOffering()
                                    // v0.7.0: a practice path node completes
                                    // when its sitting ends naturally.
                                    pendingPracticeNodeId?.let { nodeId ->
                                        prefs.markPathNodeComplete(nodeId)
                                    }
                                    pendingPracticeNodeId = null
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
                        keepChromeVisible = profile?.ageBand ==
                            com.kriyabreathing.app.data.AgeBand.AGE_55_64 ||
                            profile?.ageBand ==
                            com.kriyabreathing.app.data.AgeBand.AGE_65_PLUS,
                        languageCode = effectiveLanguageCode,
                        onSetLanguage = { code -> applyLanguage(code, recreate = false) },
                        onPauseToggle = { paused ->
                            runCatching {
                                if (paused) SessionServiceController.pause(context)
                                else SessionServiceController.resume(context)
                            }
                        }
                    )
                }

                is Screen.Info -> {
                    BackHandler { screen = Screen.Breathe }
                    InfoScreen(entry = s.entry, onBack = { screen = Screen.Breathe })
                }

                is Screen.Paywall -> {
                    // v0.7.1: unreachable while Premium is hidden —
                    // any stale navigation lands back on Breathe.
                    if (!com.kriyabreathing.app.data.PremiumConfig.ENABLED) {
                        LaunchedEffect(Unit) { screen = Screen.Breathe }
                    } else {
                        BackHandler { screen = Screen.Breathe }
                        PaywallV020Screen(
                            onBack = { screen = Screen.Breathe },
                            billingManager = billingManager,
                            onPremiumUnlocked = { screen = Screen.Breathe },
                            under18Restricted = under18Restricted
                        )
                    }
                }

                is Screen.Complete -> {
                    BackHandler { screen = Screen.Breathe }
                    CompletionScreen(
                        techniqueName = s.techniqueName,
                        seconds = s.seconds,
                        language = effectiveContentLanguage,
                        initialChainStep = s.chainStep,
                        onDone = {
                            if (paywallAfterComplete) {
                                paywallAfterComplete = false
                                UiPrefs.setPaywallAfterThirdShown(context)
                                screen = Screen.Paywall
                            } else screen = Screen.Breathe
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
                    BackHandler { screen = Screen.Breathe }
                    SilenceScreen(
                        lastMinutes = silenceMinutes,
                        onBegin = { minutes ->
                            scope.launch { prefs.setSilenceMinutes(minutes) }
                            beginSession(Techniques.silence, SessionOptions(minutes = minutes))
                        },
                        onBack = { screen = Screen.Breathe }
                    )
                }

                is Screen.Routines -> {
                    BackHandler { screen = Screen.Breathe }
                    RoutinesScreen(
                        userRoutines = userRoutines,
                        onRun = { beginRoutine(it) },
                        onSaveRoutine = { scope.launch { prefs.saveRoutine(it) } },
                        onDeleteRoutine = { scope.launch { prefs.deleteRoutine(it) } },
                        onBack = { screen = Screen.Breathe }
                    )
                }

                is Screen.Diary -> {
                    DiaryScreen(
                        entries = diaryEntries,
                        onDelete = { scope.launch { prefs.deleteDiaryEntry(it) } },
                        onDeleteAll = { scope.launch { prefs.deleteAllDiary() } },
                        onBack = { screen = Screen.Connect },
                        weekDays = weekDays,
                        completedLessons = completedLessons
                    )
                }

                is Screen.Presence -> {
                    BackHandler { screen = Screen.Connect }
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
                            screen = Screen.Connect
                        },
                        onBack = { screen = Screen.Connect }
                    )
                }

                is Screen.Learn -> {
                    com.kriyabreathing.app.ui.LearnPathScreen(
                        completedLessons = completedLessons,
                        completedNodes = completedPathNodes,
                        heardKriyaTalks = kriyaTalksHeard,
                        onLesson = { screen = Screen.LessonDetail(it) },
                        onPractice = { node ->
                            pendingPracticeNodeId = node.id
                            node.techniqueId?.let { techId ->
                                openTechnique(Techniques.byIdOrSilence(techId))
                            }
                        },
                        onTalk = { screen = Screen.TalkDetail(it) },
                        onPlayKriyaTalk = { talk -> screen = Screen.KriyaTalkPlayer(talk) },
                        onTalkWithKriyaba = { screen = Screen.TalkWithKriyaba },
                        onPaywall = { screen = Screen.Paywall },
                        onBack = { screen = Screen.Breathe },
                        onAskKb = { screen = Screen.AskKb() },
                        profile = profile,
                        onProfile = { openSettings() },
                        onCalendar = { screen = Screen.Calendar },
                        onPosture = { screen = Screen.PostureClass(it, fromLearn = true) }
                    )
                }

                is Screen.LessonDetail -> {
                    BackHandler {
                        voice.stopSpeaking()
                        screen = Screen.Learn
                    }
                    LessonScreen(
                        lesson = s.lesson,
                        language = effectiveContentLanguage,
                        completed = s.lesson.id in completedLessons,
                        onListen = { voice.speakLong(it) },
                        onStopListening = { voice.stopSpeaking() },
                        onPractise = { techniqueId ->
                            voice.stopSpeaking()
                            // v0.7.0: finishing this sitting completes
                            // the lesson's practice path node.
                            pendingPracticeNodeId =
                                com.kriyabreathing.app.data.LearnPath.practiceNodeId(s.lesson.id)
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
                        onListen = { transcript ->
                            // v0.7.0: listening to the end completes
                            // the talk's path node.
                            voice.playTalk(s.talk.id, transcript) {
                                scope.launch {
                                    prefs.markPathNodeComplete(
                                        com.kriyabreathing.app.data.LearnPath.talkNodeId(s.talk.id)
                                    )
                                }
                            }
                        },
                        onStopListening = { voice.stopSpeaking() },
                        onBack = {
                            voice.stopSpeaking()
                            screen = Screen.Learn
                        },
                        completed = com.kriyabreathing.app.data.LearnPath.talkNodeId(s.talk.id) in completedPathNodes,
                        onToggleComplete = { complete ->
                            scope.launch {
                                prefs.setPathNodeComplete(
                                    com.kriyabreathing.app.data.LearnPath.talkNodeId(s.talk.id),
                                    complete
                                )
                            }
                        }
                    )
                }

                is Screen.Library -> {
                    BackHandler { screen = Screen.Connect }
                    LibraryScreen(
                        onEntry = { openLibraryEntry(it) },
                        onBack = { screen = Screen.Connect }
                    )
                }

                is Screen.PostureClass -> {
                    BackHandler { screen = if (s.fromLearn) Screen.Learn else Screen.Library }
                    PostureClassScreen(
                        technique = s.technique,
                        onPractise = { tech -> openTechnique(tech) },
                        onBack = { screen = if (s.fromLearn) Screen.Learn else Screen.Library }
                    )
                }

                is Screen.SitTogether -> {
                    BackHandler { screen = Screen.Connect }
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
                        onBack = { screen = Screen.Connect }
                    )
                }

                is Screen.Sankalpa -> {
                    BackHandler { screen = Screen.Breathe }
                    SankalpaScreen(
                        onBeginSit = { screen = Screen.Breathe },
                        onBack = { screen = Screen.Breathe },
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
                    BackHandler { screen = Screen.Connect }
                    StatsScreen(
                        totalSessions = totalSessions,
                        totalMinutes = totalMinutes,
                        weekDays = weekDays,
                        diaryCount = diaryEntries.size,
                        lessonsCompleted = completedLessons.size,
                        onSitNow = { screen = Screen.Breathe },
                        onBack = { screen = Screen.Connect },
                        funnel = funnel,
                        sankalpaOfferings = sankalpaOfferings,
                        language = effectiveContentLanguage
                    )
                }

                is Screen.Calendar -> {
                    BackHandler { screen = Screen.Learn }
                    CalendarScreen(
                        onSitWithDay = { day ->
                            val tech = day.techniqueId?.let {
                                runCatching { Techniques.byIdOrSilence(it) }.getOrNull()
                            }
                            if (tech != null) openTechnique(tech) else screen = Screen.Silence
                        },
                        onBack = { screen = Screen.Learn }
                    )
                }

                is Screen.Plan -> {
                    BackHandler { screen = Screen.Breathe }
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
                            } else screen = Screen.Breathe
                        },
                        onBack = { screen = Screen.Breathe },
                        completedLessonIds = completedLessons
                    )
                }

                is Screen.AskKb -> {
                    BackHandler { screen = Screen.Learn }
                    AskKbScreen(initialQuestion = s.question, onBack = { screen = Screen.Learn })
                }

                is Screen.KriyaTalkShelf -> {
                    BackHandler { screen = Screen.Learn }
                    KriyaTalkShelfScreen(
                        heardIds = kriyaTalksHeard,
                        isPremium = PremiumGate.premiumUnlocked,
                        onPlayTalk = { talk -> screen = Screen.KriyaTalkPlayer(talk) },
                        onTalkWithKriyaba = { screen = Screen.TalkWithKriyaba },
                        onPaywall = { screen = Screen.Paywall },
                        onBack = { screen = Screen.Learn }
                    )
                }

                is Screen.TalkWithKriyaba -> {
                    BackHandler {
                        voice.stopSpeaking()
                        screen = Screen.KriyaTalkShelf
                    }
                    TalkWithKriyabaScreen(
                        client = kriyabaClient,
                        voice = voice,
                        consent = kriyabaConsent,
                        onConsentChange = { on -> scope.launch { prefs.setKriyabaConsent(on) } },
                        usage = kriyabaUsage,
                        onCountedQuestion = {
                            scope.launch { prefs.recordKriyabaQuestion(LocalDate.now().toString()) }
                        },
                        isPremium = PremiumGate.premiumUnlocked,
                        under18Restricted = under18Restricted,
                        micDisclosureAccepted = micDisclosureAccepted,
                        onMicDisclosureAccepted = {
                            scope.launch { prefs.setMicDisclosureAccepted(true) }
                        },
                        recognitionHindi = effectiveLanguageCode == "hi",
                        // v0.8.1: greeting name + grounded chips context
                        // (today's technique, current Learn stage/lesson).
                        profileName = profile?.displayName.orEmpty(),
                        todayTechniqueName = todaysSitting(
                            totalSessions, weekDays, userRoutines,
                            completedLessons, onboardingComplete, profile
                        ).techniqueId.takeIf { it.isNotBlank() }?.let { id ->
                            runCatching {
                                com.kriyabreathing.app.data.Techniques
                                    .byIdOrSilence(id).name
                            }.getOrNull()
                        }.orEmpty(),
                        learnStageTitle = com.kriyabreathing.app.data.LearnContent.stages
                            .firstOrNull { stage ->
                                stage.lessons.any { it.id !in completedLessons }
                            }?.title.orEmpty(),
                        learnLessonTitle = com.kriyabreathing.app.data.LearnContent.stages
                            .flatMap { it.lessons }
                            .firstOrNull { it.id !in completedLessons }
                            ?.title.orEmpty(),
                        onPaywall = { screen = Screen.Paywall },
                        onBack = {
                            voice.stopSpeaking()
                            screen = Screen.KriyaTalkShelf
                        }
                    )
                }

                is Screen.KriyaTalkPlayer -> {
                    BackHandler { screen = Screen.KriyaTalkShelf }
                    val talkIndex = com.kriyabreathing.app.data.KriyaTalks.all.indexOf(s.talk)
                    if (!com.kriyabreathing.app.data.KriyaTalks.canPlay(talkIndex, PremiumGate.premiumUnlocked)) {
                        // Every route into a talk passes the gate.
                        LaunchedEffect(s.talk.id) { screen = Screen.Paywall }
                    } else KriyaTalkPlayerScreen(
                        talk = s.talk,
                        language = kriyaTalkLanguage,
                        onLanguageChange = { lang ->
                            scope.launch { prefs.setKriyaTalkLanguage(lang) }
                        },
                        onSaveReflection = { note ->
                            scope.launch {
                                prefs.addDiaryEntry(
                                    DiaryEntry(
                                        System.currentTimeMillis(),
                                        "Kriya Talk · ${s.talk.title}",
                                        s.talk.seconds,
                                        note
                                    )
                                )
                            }
                        },
                        onSitWithThis = { techniqueId ->
                            openTechnique(Techniques.byIdOrSilence(techniqueId))
                        },
                        onHeard = { talkId -> scope.launch { prefs.markKriyaTalkHeard(talkId) } },
                        onAllTalks = { screen = Screen.KriyaTalkShelf },
                        onBack = { screen = Screen.KriyaTalkShelf }
                    )
                }

                is Screen.Settings -> {
                    BackHandler { screen = settingsReturn }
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
                            screen = Screen.Breathe
                        },
                        onRestorePurchases = { billingManager?.restorePurchases() },
                        onOpenPaywall = { screen = Screen.Paywall },
                        accountName = accountProfile?.name,
                        onOpenAccount = { screen = Screen.Account },
                        languageCode = effectiveLanguageCode,
                        onSetLanguage = { code ->
                            if (!applyLanguage(code, recreate = true, pendingScreen = "settings")) {
                                screen = Screen.Paywall
                            }
                        },
                        onBack = { screen = settingsReturn },
                        debugPreviewOn = PremiumAccess.debugPreviewEnabled(context),
                        onToggleDebugPreview = { PremiumAccess.setDebugPreview(context, it) },
                        kriyabaConsent = kriyabaConsent,
                        onToggleKriyabaConsent = { on ->
                            if (!on) voice.stopSpeaking()
                            scope.launch { prefs.setKriyabaConsent(on) }
                        },
                        profile = profile,
                        onSaveProfile = { updated ->
                            scope.launch {
                                prefs.saveProfile(updated)
                                updated.intention?.let { prefs.setGoal(it.label) }
                                if (updated.ageGate ==
                                    com.kriyabreathing.app.data.AgeGate.UNDER_18_RESTRICTED &&
                                    accountProfile != null
                                ) {
                                    googleSignIn.signOut()
                                    accountStore.clear()
                                    accountState = com.kriyabreathing.app.account.AccountState.SignedOut
                                }
                            }
                        }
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
                            screen = Screen.Breathe
                        },
                        onBack = { screen = Screen.Settings },
                        under18Restricted = under18Restricted
                    )
                }
            }
            }
            }
            }
        }
        }
    }
}
