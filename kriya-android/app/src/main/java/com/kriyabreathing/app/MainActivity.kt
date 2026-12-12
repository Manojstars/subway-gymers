package com.kriyabreathing.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.kriyabreathing.app.data.DiaryEntry
import com.kriyabreathing.app.data.InfoEntry
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.Lesson
import com.kriyabreathing.app.data.LibraryAction
import com.kriyabreathing.app.data.LibraryEntry
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.Prefs
import com.kriyabreathing.app.data.SavedRoutine
import com.kriyabreathing.app.data.Talk
import com.kriyabreathing.app.data.Talks
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.notifications.PresenceMirror
import com.kriyabreathing.app.notifications.PresenceReminders
import com.kriyabreathing.app.notifications.SitTogetherReminder
import com.kriyabreathing.app.session.SessionEngine
import com.kriyabreathing.app.session.SessionOptions
import com.kriyabreathing.app.ui.CautionScreen
import com.kriyabreathing.app.ui.CompletionScreen
import com.kriyabreathing.app.ui.DetailScreen
import com.kriyabreathing.app.ui.DiaryScreen
import com.kriyabreathing.app.ui.HomeScreen
import com.kriyabreathing.app.ui.InfoScreen
import com.kriyabreathing.app.ui.KriyaTheme
import com.kriyabreathing.app.ui.LearnHomeScreen
import com.kriyabreathing.app.ui.LessonScreen
import com.kriyabreathing.app.ui.LibraryScreen
import com.kriyabreathing.app.ui.PaywallScreen
import com.kriyabreathing.app.ui.PostureClassScreen
import com.kriyabreathing.app.ui.PresenceScreen
import com.kriyabreathing.app.ui.RoutinesScreen
import com.kriyabreathing.app.ui.SessionScreen
import com.kriyabreathing.app.ui.SilenceScreen
import com.kriyabreathing.app.ui.SitTogetherScreen
import com.kriyabreathing.app.ui.TalkScreen
import com.kriyabreathing.app.voice.KriyaVoice
import kotlinx.coroutines.launch

private sealed interface Screen {
    data object Home : Screen
    data class Detail(val technique: Technique) : Screen
    data class Caution(val technique: Technique, val options: SessionOptions) : Screen
    data class Session(val technique: Technique, val options: SessionOptions) : Screen
    data class Info(val entry: InfoEntry) : Screen
    data object Paywall : Screen
    data class Complete(val techniqueName: String, val seconds: Int) : Screen
    data object Silence : Screen
    data object Routines : Screen
    data object Diary : Screen
    data object Presence : Screen
    data object Learn : Screen
    data class LessonDetail(val lesson: Lesson) : Screen
    data class TalkDetail(val talk: Talk) : Screen
    data object Library : Screen
    data class PostureClass(val technique: Technique) : Screen
    data object SitTogether : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KriyaTheme { KriyaApp() } }
    }
}

@Composable
private fun KriyaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs(context) }

    val voice = remember { KriyaVoice(context) }
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }
    val engine = remember { SessionEngine(voice) }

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
    val presenceTimes by prefs.presenceTimes.collectAsState(
        initial = listOf("07:00", "19:00")
    )
    val sitTogetherReminder by prefs.sitTogetherReminder.collectAsState(initial = false)
    val completedLessons by prefs.completedLessons.collectAsState(initial = emptySet())

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var runCounter by remember { mutableIntStateOf(0) }
    var recordedRun by remember { mutableIntStateOf(-1) }

    // Routine chaining: remaining segments + accumulated seconds.
    var routineQueue by remember { mutableStateOf<List<Pair<Technique, SessionOptions>>>(emptyList()) }
    var routineName by remember { mutableStateOf<String?>(null) }
    var routineSeconds by remember { mutableIntStateOf(0) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not, scheduling proceeds; Android simply won't show */ }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun beginSession(technique: Technique, options: SessionOptions) {
        runCounter += 1
        engine.start(technique, options)
        screen = Screen.Session(technique, options)
    }

    fun beginRoutine(routine: SavedRoutine) {
        val segments = routine.segments.mapNotNull { seg ->
            runCatching {
                val tech = Techniques.byIdOrSilence(seg.techniqueId)
                if (PremiumGate.isLocked(tech)) null
                else tech to SessionOptions(minutes = seg.minutes)
            }.getOrNull()
        }
        if (segments.isEmpty()) {
            screen = Screen.Paywall
            return
        }
        routineName = routine.name
        routineSeconds = 0
        routineQueue = segments.drop(1)
        beginSession(segments.first().first, segments.first().second)
    }

    fun openLibraryEntry(entry: LibraryEntry) {
        when (val action = entry.action) {
            is LibraryAction.Session -> {
                val tech = Techniques.byIdOrSilence(action.techniqueId)
                if (PremiumGate.isLocked(tech)) {
                    screen = Screen.Paywall
                } else if (tech.id == "silence") {
                    beginSession(tech, SessionOptions(minutes = action.minutes))
                } else {
                    screen = Screen.Detail(tech)
                }
            }
            is LibraryAction.SilenceSit -> {
                if (entry.premium && !PremiumGate.premiumUnlocked) {
                    screen = Screen.Paywall
                } else {
                    beginSession(
                        Techniques.silence,
                        SessionOptions(
                            minutes = action.minutes,
                            silenceThemeName = action.theme.name,
                            silenceThemeLine = action.theme.line
                        )
                    )
                }
            }
            is LibraryAction.TalkAction -> {
                Talks.byId(action.talkId)?.let { screen = Screen.TalkDetail(it) }
            }
            is LibraryAction.PostureClass -> {
                screen = Screen.PostureClass(Techniques.guidedById(action.techniqueId))
            }
            is LibraryAction.RoutineAction -> beginRoutine(action.routine)
        }
    }

    when (val s = screen) {
        is Screen.Home -> HomeScreen(
            totalSessions = totalSessions,
            totalMinutes = totalMinutes,
            onTechnique = { screen = Screen.Detail(it) },
            onInfo = { screen = Screen.Info(it) },
            onPaywall = { screen = Screen.Paywall },
            weekDays = weekDays,
            onSilence = { screen = Screen.Silence },
            onRoutines = { screen = Screen.Routines },
            onLearn = { screen = Screen.Learn },
            onDiary = { screen = Screen.Diary },
            onPresence = { screen = Screen.Presence },
            onLibrary = { screen = Screen.Library },
            onSitTogether = { screen = Screen.SitTogether }
        )

        is Screen.Detail -> {
            BackHandler { screen = Screen.Home }
            val cautionDone by prefs.cautionDone(s.technique.id)
                .collectAsState(initial = true)
            DetailScreen(
                technique = s.technique,
                onStart = { options ->
                    if (s.technique.cautionGated && !cautionDone) {
                        screen = Screen.Caution(s.technique, options)
                    } else {
                        beginSession(s.technique, options)
                    }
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
                routineQueue = emptyList()
                routineName = null
                screen = if (s.technique.id == "silence") Screen.Silence
                else Screen.Detail(s.technique)
            }
            SessionScreen(
                technique = s.technique,
                options = s.options,
                engine = engine,
                voiceOn = voiceOn,
                onToggleVoice = { scope.launch { prefs.setVoiceOn(!voiceOn) } },
                onExit = {
                    routineQueue = emptyList()
                    routineName = null
                    screen = if (s.technique.id == "silence") Screen.Silence
                    else Screen.Detail(s.technique)
                },
                onFinished = { seconds ->
                    if (recordedRun != runCounter) {
                        recordedRun = runCounter
                        scope.launch { prefs.recordSession(seconds) }
                    }
                    val next = routineQueue.firstOrNull()
                    if (next != null) {
                        routineSeconds += seconds
                        routineQueue = routineQueue.drop(1)
                        voice.bell()
                        beginSession(next.first, next.second)
                    } else {
                        val name = routineName ?: s.technique.name
                        val total = routineSeconds + seconds
                        routineName = null
                        routineSeconds = 0
                        screen = Screen.Complete(name, total)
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
            PaywallScreen(onBack = { screen = Screen.Home })
        }

        is Screen.Complete -> {
            BackHandler { screen = Screen.Home }
            CompletionScreen(
                techniqueName = s.techniqueName,
                seconds = s.seconds,
                onDone = { screen = Screen.Home },
                onSaveNote = { note ->
                    scope.launch {
                        prefs.addDiaryEntry(
                            DiaryEntry(
                                atMillis = System.currentTimeMillis(),
                                practiceName = s.techniqueName,
                                seconds = s.seconds,
                                note = note
                            )
                        )
                    }
                }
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
            BackHandler { screen = Screen.Home }
            DiaryScreen(
                entries = diaryEntries,
                onDelete = { scope.launch { prefs.deleteDiaryEntry(it) } },
                onBack = { screen = Screen.Home }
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
                    } else {
                        PresenceReminders.cancelAll(context)
                    }
                    screen = Screen.Home
                },
                onBack = { screen = Screen.Home }
            )
        }

        is Screen.Learn -> {
            BackHandler { screen = Screen.Home }
            LearnHomeScreen(
                completed = completedLessons,
                onLesson = { screen = Screen.LessonDetail(it) },
                onTalk = { screen = Screen.TalkDetail(it) },
                onPaywall = { screen = Screen.Paywall },
                onBack = { screen = Screen.Home }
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
                    if (PremiumGate.isLocked(tech)) {
                        screen = Screen.Paywall
                    } else {
                        screen = Screen.Detail(tech)
                    }
                },
                onTalk = { screen = Screen.TalkDetail(it) },
                onReflect = { note ->
                    scope.launch {
                        prefs.addDiaryEntry(
                            DiaryEntry(
                                atMillis = System.currentTimeMillis(),
                                practiceName = "Learn · ${s.lesson.title}",
                                seconds = 0,
                                note = note
                            )
                        )
                    }
                },
                onToggleComplete = { complete ->
                    scope.launch { prefs.setLessonComplete(s.lesson.id, complete) }
                },
                onBack = {
                    voice.stopSpeaking()
                    screen = Screen.Learn
                }
            )
        }

        is Screen.TalkDetail -> {
            BackHandler {
                voice.stopSpeaking()
                screen = Screen.Learn
            }
            TalkScreen(
                talk = s.talk,
                onListen = { voice.speakLong(it) },
                onStopListening = { voice.stopSpeaking() },
                onBack = {
                    voice.stopSpeaking()
                    screen = Screen.Learn
                }
            )
        }

        is Screen.Library -> {
            BackHandler { screen = Screen.Home }
            LibraryScreen(
                onEntry = { openLibraryEntry(it) },
                onBack = { screen = Screen.Home }
            )
        }

        is Screen.PostureClass -> {
            BackHandler { screen = Screen.Library }
            PostureClassScreen(
                technique = s.technique,
                onPractise = { tech ->
                    if (PremiumGate.isLocked(tech)) {
                        screen = Screen.Paywall
                    } else {
                        screen = Screen.Detail(tech)
                    }
                },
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
                    } else {
                        SitTogetherReminder.cancel(context)
                    }
                },
                onBeginSharedSit = { minutes ->
                    beginSession(
                        Techniques.silence,
                        SessionOptions(
                            minutes = minutes,
                            silenceThemeName = "Sit Together",
                            silenceThemeLine =
                                "We sit together — one silence, many hearts."
                        )
                    )
                },
                onBack = { screen = Screen.Home }
            )
        }
    }
}
