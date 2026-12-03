package com.kriyabreathing.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import com.kriyabreathing.app.data.InfoEntry
import com.kriyabreathing.app.data.Prefs
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.session.SessionEngine
import com.kriyabreathing.app.session.SessionOptions
import com.kriyabreathing.app.ui.CautionScreen
import com.kriyabreathing.app.ui.CompletionScreen
import com.kriyabreathing.app.ui.DetailScreen
import com.kriyabreathing.app.ui.HomeScreen
import com.kriyabreathing.app.ui.InfoScreen
import com.kriyabreathing.app.ui.KriyaTheme
import com.kriyabreathing.app.ui.PaywallScreen
import com.kriyabreathing.app.ui.SessionScreen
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

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var runCounter by remember { mutableIntStateOf(0) }
    var recordedRun by remember { mutableIntStateOf(-1) }

    fun beginSession(technique: Technique, options: SessionOptions) {
        runCounter += 1
        engine.start(technique, options)
        screen = Screen.Session(technique, options)
    }

    when (val s = screen) {
        is Screen.Home -> HomeScreen(
            totalSessions = totalSessions,
            totalMinutes = totalMinutes,
            onTechnique = { screen = Screen.Detail(it) },
            onInfo = { screen = Screen.Info(it) },
            onPaywall = { screen = Screen.Paywall }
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
                onBack = { screen = Screen.Detail(s.technique) }
            )
        }

        is Screen.Session -> {
            BackHandler {
                engine.stop()
                screen = Screen.Detail(s.technique)
            }
            SessionScreen(
                technique = s.technique,
                options = s.options,
                engine = engine,
                voiceOn = voiceOn,
                onToggleVoice = { scope.launch { prefs.setVoiceOn(!voiceOn) } },
                onExit = { screen = Screen.Detail(s.technique) },
                onFinished = { seconds ->
                    if (recordedRun != runCounter) {
                        recordedRun = runCounter
                        scope.launch { prefs.recordSession(seconds) }
                    }
                    screen = Screen.Complete(s.technique.name, seconds)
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
                onDone = { screen = Screen.Home }
            )
        }
    }
}
