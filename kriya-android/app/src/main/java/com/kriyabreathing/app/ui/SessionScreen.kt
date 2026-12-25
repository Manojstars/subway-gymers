package com.kriyabreathing.app.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.data.Instrument
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.anchorsFor
import com.kriyabreathing.app.session.SessionEngine
import com.kriyabreathing.app.session.SessionOptions
import com.kriyabreathing.app.session.SessionState
import kotlinx.coroutines.delay

private fun fmt(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

/**
 * Dark Temple session scene (J1#1/#5/#6): near-black warm scene by
 * default, medallion radial bloom, chrome auto-fades after 4s (tap to
 * reveal), darshan opening ceremony, breath haptics, ambient beds with
 * voice ducking, Voice/Ambience sliders, TalkBack live regions.
 * Cream scene remains one tap away (remembered).
 */
@Composable
fun SessionScreen(
    technique: Technique,
    options: SessionOptions,
    engine: SessionEngine,
    voiceOn: Boolean,
    onToggleVoice: () -> Unit,
    onExit: () -> Unit,
    onFinished: (seconds: Int) -> Unit,
    onVoiceVolume: (Float) -> Unit = {},
    // Prefs-backed settings (platform slice owns storage; UI falls back to UiPrefs)
    initialHaptics: Boolean? = null,
    onHapticsChange: (Boolean) -> Unit = {},
    initialAmbienceType: String? = null,
    onAmbienceChange: (Ambience) -> Unit = {},
    initialAmbienceVolume: Float? = null,
    onAmbienceVolumeChange: (Float) -> Unit = {},
    initialVoiceVolume: Float? = null,
    onPauseToggle: (paused: Boolean) -> Unit = {},
    // v0.7.4: 55+ profiles keep the controls steady (no auto-hide);
    // language can be switched from the sound panel mid-sit.
    keepChromeVisible: Boolean = false,
    languageCode: String = "en",
    onSetLanguage: (String) -> Unit = {}
) {
    val state by engine.state.collectAsState()
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()

    var dark by remember { mutableStateOf(UiPrefs.sessionDark(context)) }
    var chromeVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var showSoundPanel by remember { mutableStateOf(false) }
    // v0.7.4 first-session hint: one-time, dismissible, and outside
    // the auto-hiding chrome so it cannot vanish before it is read.
    var showHint by remember { mutableStateOf(!UiPrefs.sessionHintSeen(context)) }

    // v0.7.1 panel-exit fix: system Back closes an open panel
    // first — it must never exit the session from under a panel
    // (SessionPanelLogic). The session keeps running throughout.
    BackHandler(enabled = showSoundPanel) {
        if (com.kriyabreathing.app.session.SessionPanelLogic.backAction(showSoundPanel) ==
            com.kriyabreathing.app.session.SessionPanelLogic.BackAction.CLOSE_PANEL
        ) {
            showSoundPanel = false
            interactionTick++
        }
    }
    var hapticsOn by remember { mutableStateOf(initialHaptics ?: UiPrefs.hapticsOn(context)) }
    var ambience by remember { mutableStateOf(Ambience.fromKey(initialAmbienceType ?: UiPrefs.ambience(context))) }
    var ambienceVolume by remember { mutableStateOf(initialAmbienceVolume ?: UiPrefs.ambienceVolume(context)) }
    var voiceVolume by remember { mutableStateOf(initialVoiceVolume ?: UiPrefs.voiceVolume(context)) }
    var darshanDone by remember { mutableStateOf(false) }
    // v0.9.0 world chanting: environment + procedural chant that
    // breathe with Babaji (WorldChanting / WorldChantingSynth).
    var worldOn by remember { mutableStateOf(UiPrefs.worldChantingOn(context)) }
    var worldLevel by remember { mutableStateOf(UiPrefs.worldChantingLevel(context)) }
    var ambienceMuted by remember { mutableStateOf(UiPrefs.ambienceMuted(context)) }
    var voiceDucked by remember { mutableStateOf(false) }
    val worldSynth = remember { WorldChantingSynth() }
    DisposableEffect(worldSynth) {
        com.kriyabreathing.app.platform.ActiveSessionRegistry.register("world-chanting") {
            worldSynth.stop()
        }
        onDispose {
            com.kriyabreathing.app.platform.ActiveSessionRegistry.unregister("world-chanting")
            worldSynth.stop()
        }
    }

    val ambiencePlayer = remember { AmbiencePlayer(context) }
    DisposableEffect(ambiencePlayer) {
        // The ambience bed loops on its own MediaPlayer: register it
        // so task removal (service onTaskRemoved) cuts it too, even
        // if composition disposal somehow lags.
        com.kriyabreathing.app.platform.ActiveSessionRegistry.register("ambience") {
            ambiencePlayer.stop()
        }
        onDispose {
            com.kriyabreathing.app.platform.ActiveSessionRegistry.unregister("ambience")
            ambiencePlayer.stop()
        }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(state.finished) { if (state.finished) onFinished(state.elapsedSeconds) }

    // Darshan opening ceremony: ~2s bloom, then the scene settles.
    LaunchedEffect(Unit) { delay(if (reducedMotion) 400 else 2200); darshanDone = true }

    // Chrome auto-fade after 4s of stillness; any tap brings it
    // back. v0.7.4: never auto-hide while paused (that is when the
    // practitioner is reaching for the controls) or for 55+
    // profiles (keepChromeVisible).
    LaunchedEffect(interactionTick, showSoundPanel, state.paused, keepChromeVisible) {
        chromeVisible = true
        delay(Tokens.ChromeFadeDelayMs)
        if (com.kriyabreathing.app.session.SessionPanelLogic.chromeMayAutoHide(
                panelOpen = showSoundPanel,
                paused = state.paused,
                keepChromeVisible = keepChromeVisible
            )
        ) {
            chromeVisible = false
        }
    }

    // Ambience follows the session; ducks under voice cues. When the
    // session is not running (ended, backed out, finished) the bed
    // stops outright — it must never loop on after the session.
    LaunchedEffect(ambience, state.running, state.paused, ambienceMuted) {
        when {
            ambienceMuted -> ambiencePlayer.pause()
            state.running && !state.paused -> ambiencePlayer.play(ambience, ambienceVolume)
            state.paused -> ambiencePlayer.pause()
            else -> ambiencePlayer.stop()
        }
    }
    LaunchedEffect(ambienceVolume) { ambiencePlayer.setVolume(ambienceVolume) }
    LaunchedEffect(state.cue) {
        if (state.cue != null) {
            voiceDucked = true
            ambiencePlayer.duck(true)
            delay(1600)
            ambiencePlayer.duck(false)
            voiceDucked = false
        }
    }

    // World-chanting synth follows the session exactly: starts
    // with the sit, hushes on pause/mute/off, stops at the end.
    // It never outlives the session (registry + dispose above).
    LaunchedEffect(worldOn, ambienceMuted, state.running, state.paused) {
        when {
            !state.running -> worldSynth.stop()
            worldOn && !ambienceMuted && !state.paused -> worldSynth.start()
            else -> worldSynth.hush()
        }
    }
    // Breath-synced gain, pushed on the same clock as the figure.
    SideEffect {
        if (worldOn && !ambienceMuted && state.running && !state.paused) {
            worldSynth.update(
                settings = com.kriyabreathing.app.session.WorldAmbienceSettings(
                    enabled = worldOn, level = worldLevel, muted = ambienceMuted
                ),
                breath = com.kriyabreathing.app.session.BreathMotionState(
                    fullness = state.breathFullness,
                    airflow = state.breathAirflow,
                    amplitude = state.breathAmplitude,
                    kind = state.breathKind
                ),
                ducked = voiceDucked,
                reducedMotion = reducedMotion
            )
        } else {
            worldSynth.hush()
        }
    }
    // Soft temple bell only where the breath turns through a hold.
    var previousBreathKind by remember {
        mutableStateOf(com.kriyabreathing.app.session.BreathKind.STILL)
    }
    LaunchedEffect(state.breathKind) {
        if (worldOn && !ambienceMuted && state.running && !state.paused &&
            com.kriyabreathing.app.session.WorldChanting.shouldBell(
                previousBreathKind, state.breathKind
            )
        ) {
            worldSynth.bell(worldLevel)
        }
        previousBreathKind = state.breathKind
    }

    // Breath haptics: phase transitions + count beats (eyes-closed practice).
    LaunchedEffect(state.phaseLabel, state.segmentInhale, state.ombPhase) {
        if (hapticsOn && state.running && !state.paused) BreathHaptics.phasePulse(context)
    }
    LaunchedEffect(state.cycleCount) {
        if (hapticsOn && state.running && !state.paused && state.cycleCount > 0) BreathHaptics.countBeat(context)
    }

    // v0.9.1: cream ↔ dark-temple crossfade on key surfaces
    // (300 ms ceremony; reduced motion instant). Breath timing,
    // world chanting and figure motion are untouched.
    val sceneSpec = if (reducedMotion)
        androidx.compose.animation.core.snap<Color>()
    else tween<Color>(KriyaMotion.CeremonyMs, easing = KriyaMotion.Standard)
    val bg by androidx.compose.animation.animateColorAsState(
        if (dark) DarkTemple.Bg
        else if (technique.paleBackground) KriyaColors.PaleCream else KriyaColors.Cream,
        sceneSpec, label = "sceneBg"
    )
    val bgRaised by androidx.compose.animation.animateColorAsState(
        if (dark) DarkTemple.BgRaised else KriyaColors.Cream,
        sceneSpec, label = "sceneBgRaised"
    )
    val ink by androidx.compose.animation.animateColorAsState(
        if (dark) DarkTemple.Text else KriyaColors.HeadingBrown,
        sceneSpec, label = "sceneInk"
    )
    val muted by androidx.compose.animation.animateColorAsState(
        if (dark) DarkTemple.Muted else KriyaColors.SecondaryBrown,
        sceneSpec, label = "sceneMuted"
    )
    val accent by androidx.compose.animation.animateColorAsState(
        if (dark) DarkTemple.Gold else KriyaColors.Ochre,
        sceneSpec, label = "sceneAccent"
    )

    val darshanScale by animateFloatAsState(
        targetValue = if (darshanDone) 1f else 0.92f,
        animationSpec = tween(if (reducedMotion) 1 else KriyaMotion.CeremonyMs, easing = KriyaMotion.Emphasized),
        label = "darshanScale"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(bgRaised, bg),
                    radius = 1400f
                )
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                interactionTick++
                // v0.7.1: tapping the scene outside an open panel
                // closes the panel (the panel itself consumes its
                // own taps); otherwise the tap shows the chrome.
                if (com.kriyabreathing.app.session.SessionPanelLogic.tapOutsideDismisses(showSoundPanel)) {
                    showSoundPanel = false
                } else if (!chromeVisible) chromeVisible = true
            }
    ) {
        // v0.9.0: the world itself breathes behind Babaji —
        // temple, hills, mist, rays and motes on the session clock.
        WorldChantingEnvironment(
            breath = com.kriyabreathing.app.session.BreathMotionState(
                fullness = state.breathFullness,
                airflow = state.breathAirflow,
                amplitude = state.breathAmplitude,
                kind = state.breathKind
            ),
            running = state.running,
            dark = dark,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp)
                .semantics { contentDescription = "${technique.name} session. ${state.phaseLabel}. ${state.cue ?: ""}" }
        ) {
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(KriyaMotion.StandardMs, easing = KriyaMotion.Decelerate)),
                exit = fadeOut(tween(KriyaMotion.StandardMs, easing = KriyaMotion.Accelerate))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { engine.stop(); onExit() }) {
                        Icon(KriyaIcons.Back, contentDescription = "Leave session", tint = ink)
                    }
                    Text(
                        technique.name, fontFamily = KriyaFonts.Display, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, color = ink,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center
                    )
                    Text(
                        fmt((state.totalSeconds - state.elapsedSeconds).coerceAtLeast(0)),
                        fontSize = 15.sp, color = muted,
                        modifier = Modifier.semantics { contentDescription = "Time remaining ${fmt((state.totalSeconds - state.elapsedSeconds).coerceAtLeast(0))}" }
                    )
                    // v0.7.1: scene theme toggle lives at the top
                    // (Manu: "put it in the top"), beside the timer.
                    IconButton(onClick = {
                        dark = !dark; UiPrefs.setSessionDark(context, dark); interactionTick++
                    }) {
                        Icon(
                            if (dark) KriyaIcons.Sun else KriyaIcons.Moon,
                            contentDescription = if (dark) "Use the cream scene" else "Use the dark temple scene",
                            tint = accent
                        )
                    }
                }
            }

            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp))
                        .background(if (dark) DarkTemple.BgCard else KriyaColors.GoldTint)
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = state.phaseLabel.ifEmpty { "Begin" },
                        transitionSpec = {
                            KriyaMotion.plan(
                                fromTab = 0, toTab = 0, fromDepth = 0, toDepth = 0,
                                reducedMotion = reducedMotion
                            ).toContentTransform()
                        },
                        label = "phaseLabel"
                    ) { phaseText ->
                        Text(
                            phaseText,
                            fontSize = 13.sp,
                            color = if (dark) DarkTemple.Text else KriyaColors.BodyBrown
                        )
                    }
                }
            }

            // v0.8.0: the figure comes from the TechniqueVisuals
            // map — inhale/exhale crossfade for slow/staircase/pump
            // breaths, the pose render for pose techniques, glow
            // and motes kept. Square renders take the wide box;
            // any tall art keeps the narrow one.
            val visual = com.kriyabreathing.app.data.TechniqueVisuals.forTechnique(technique)
            val figureWidth = if (visual.artwork.aspect >= 0.9f) 0.92f else 0.56f
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.fillMaxWidth(figureWidth).graphicsLayer {
                        scaleX = darshanScale; scaleY = darshanScale
                    }
                ) {
                    SessionFigure(
                        visual = visual,
                        breath = com.kriyabreathing.app.session.BreathMotionState(
                            fullness = state.breathFullness,
                            airflow = state.breathAirflow,
                            amplitude = state.breathAmplitude,
                            kind = state.breathKind
                        ),
                        pulse = state.breathPulse,
                        pulseActive = state.pulseActive,
                        running = state.running && !state.paused,
                        modifier = Modifier.fillMaxSize(),
                        onDark = dark
                    )
                    if (technique.instrument == Instrument.PULSE_COUNTER && state.pulseActive) {
                        NavelRipples(anchorsFor(visual.artwork), state.breathPulse, Modifier.matchParentSize(), dark)
                    }
                    if (technique.instrument == Instrument.MANTRA_HANDS) {
                        MantraHands(state, anchorsFor(visual.artwork), Modifier.matchParentSize(), dark)
                    }
                }
                if (!darshanDone) {
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Babaji, be with me in this practice.",
                            fontFamily = KriyaFonts.Display, fontSize = 17.sp,
                            color = if (dark) DarkTemple.Gold else KriyaColors.Ochre,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
                when {
                    technique.id == "silence" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            fmt(if (state.phaseLabel == "Silence") state.phaseSecondsLeft else (state.totalSeconds - state.elapsedSeconds).coerceAtLeast(0)),
                            fontSize = 44.sp, fontWeight = FontWeight.SemiBold, color = ink,
                            modifier = Modifier.semantics { contentDescription = "Silence time remaining" }
                        )
                        Text("of shared stillness remaining", fontSize = 12.sp, color = muted)
                    }
                    state.calibrating -> CalibrationPad(state, engine, dark)
                    technique.instrument == Instrument.STAIRCASE -> Staircase(state, onDark = dark)
                    technique.instrument == Instrument.TRACKS -> SegmentTracks(state, onDark = dark)
                    technique.instrument == Instrument.COUNT_RING -> CountRing(state, onDark = dark)
                    technique.instrument == Instrument.TRIPLE_ARC -> TripleArc(state, onDark = dark)
                    technique.instrument == Instrument.PULSE_COUNTER -> PulseCounter(state, options.bofPace, onDark = dark)
                    technique.instrument == Instrument.SAT_CHIPS -> SatChips(state, onDark = dark)
                    technique.instrument == Instrument.TIDE -> TideLine(state, onDark = dark)
                    technique.instrument == Instrument.MANTRA_HANDS -> MantraLine(state, dark)
                    else -> Spacer(Modifier.height(1.dp))
                }
            }

            Column(
                Modifier.fillMaxWidth().heightIn(min = 82.dp).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.cue ?: technique.tagline,
                    fontFamily = KriyaFonts.Display, fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold, color = ink, textAlign = TextAlign.Center
                )
                if (!state.subCue.isNullOrBlank()) {
                    Text(
                        text = state.subCue!!, fontSize = 14.sp, color = muted,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(KriyaMotion.StandardMs, easing = KriyaMotion.Decelerate)),
                exit = fadeOut(tween(KriyaMotion.StandardMs, easing = KriyaMotion.Accelerate))
            ) {
                Column {
                    AnimatedVisibility(
                        visible = showSoundPanel,
                        enter = fadeIn(tween(KriyaMotion.StandardMs, easing = KriyaMotion.Decelerate)) +
                            androidx.compose.animation.scaleIn(
                                tween(KriyaMotion.StandardMs, easing = KriyaMotion.Emphasized),
                                initialScale = KriyaMotion.EnterScale
                            ),
                        exit = fadeOut(tween(KriyaMotion.MicroMs, easing = KriyaMotion.Accelerate)) +
                            androidx.compose.animation.scaleOut(
                                tween(KriyaMotion.MicroMs, easing = KriyaMotion.Emphasized),
                                targetScale = KriyaMotion.ExitScale
                            )
                    ) {
                        SoundPanel(
                            dark = dark,
                            onClose = { showSoundPanel = false; interactionTick++ },
                            voiceOn = voiceOn,
                            onToggleVoice = onToggleVoice,
                            voiceVolume = voiceVolume,
                            onVoiceVolume = { v ->
                                voiceVolume = v; UiPrefs.setVoiceVolume(context, v); onVoiceVolume(v); interactionTick++
                            },
                            ambience = ambience,
                            onAmbience = { a -> ambience = a; UiPrefs.setAmbience(context, a.key); onAmbienceChange(a); interactionTick++ },
                            ambienceVolume = ambienceVolume,
                            onAmbienceVolume = { v -> ambienceVolume = v; UiPrefs.setAmbienceVolume(context, v); onAmbienceVolumeChange(v); interactionTick++ },
                            hapticsOn = hapticsOn,
                            onHaptics = { on -> hapticsOn = on; UiPrefs.setHapticsOn(context, on); onHapticsChange(on); interactionTick++ },
                            languageCode = languageCode,
                            onSetLanguage = { code -> onSetLanguage(code); interactionTick++ },
                            worldOn = worldOn,
                            onWorldOn = { on -> worldOn = on; UiPrefs.setWorldChantingOn(context, on); interactionTick++ },
                            worldLevel = worldLevel,
                            onWorldLevel = { v -> worldLevel = v; UiPrefs.setWorldChantingLevel(context, v); interactionTick++ },
                            ambienceMuted = ambienceMuted,
                            onAmbienceMuted = { m -> ambienceMuted = m; UiPrefs.setAmbienceMuted(context, m); interactionTick++ }
                        )
                    }
                    LinearProgressIndicator(
                        progress = { state.sessionProgress },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = if (dark) DarkTemple.Gold else KriyaColors.GoldIcon,
                        trackColor = if (dark) DarkTemple.Outline else KriyaColors.Taupe
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showSoundPanel = !showSoundPanel; interactionTick++ }) {
                            Icon(
                                KriyaIcons.Music,
                                contentDescription = if (showSoundPanel) "Hide sound controls" else "Sound, ambience and haptics",
                                tint = accent
                            )
                        }
                        Button(
                            onClick = { engine.togglePause(); onPauseToggle(!state.paused); interactionTick++ },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (dark) DarkTemple.Gold else KriyaColors.GoldEnd,
                                contentColor = KriyaColors.OnGold
                            ),
                            modifier = Modifier.size(58.dp).semantics {
                                contentDescription = if (state.paused) "Resume" else "Pause"
                            }
                        ) {
                            Icon(if (state.paused) KriyaIcons.Play else KriyaIcons.Pause, contentDescription = null)
                        }
                        // v0.7.1: End hides while the sound panel is
                        // open — it must never be the panel's exit.
                        if (com.kriyabreathing.app.session.SessionPanelLogic.showEndControl(showSoundPanel)) {
                            // v0.7.4: End is a proper >=48dp button,
                            // not a tiny text link an elder can miss.
                            OutlinedButton(
                                onClick = { engine.stop(); onExit() },
                                modifier = Modifier.heightIn(min = 48.dp)
                                    .semantics { contentDescription = "End session" },
                                shape = RoundedCornerShape(Tokens.RadiusPill),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = accent
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, accent)
                            ) {
                                Text(
                                    androidx.compose.ui.res.stringResource(
                                        com.kriyabreathing.app.R.string.session_end
                                    ),
                                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (state.restSkippable && !showSoundPanel) {
                        TextButton(
                            onClick = {
                                if (technique.id == "hong_sau" && state.phaseLabel == "Preparation") engine.skipSection() else engine.skipStep()
                                interactionTick++
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                when {
                                    state.inRest -> "End rest"
                                    state.phaseLabel == "Preparation" -> "Skip preparation"
                                    else -> "Skip"
                                },
                                color = muted, fontSize = 13.sp
                            )
                        }
                    }
                    Text(
                        "Stop any time if you feel dizzy or unwell. Tap the scene to show controls.",
                        fontSize = 11.sp, color = muted,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (showHint) {
            Row(
                // Top-anchored: never covers Pause/End at the bottom.
                Modifier.align(Alignment.TopCenter)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .padding(top = 72.dp)
                    .clip(RoundedCornerShape(Tokens.RadiusCard))
                    .background(if (dark) DarkTemple.BgRaised else KriyaColors.PaleCream)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        com.kriyabreathing.app.R.string.session_hint
                    ),
                    fontSize = 13.sp, color = ink, modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        showHint = false
                        UiPrefs.setSessionHintSeen(context)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            com.kriyabreathing.app.R.string.session_hint_dismiss
                        ),
                        color = accent, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundPanel(
    dark: Boolean,
    onClose: () -> Unit,
    voiceOn: Boolean,
    onToggleVoice: () -> Unit,
    voiceVolume: Float,
    onVoiceVolume: (Float) -> Unit,
    ambience: Ambience,
    onAmbience: (Ambience) -> Unit,
    ambienceVolume: Float,
    onAmbienceVolume: (Float) -> Unit,
    hapticsOn: Boolean,
    onHaptics: (Boolean) -> Unit,
    languageCode: String = "en",
    onSetLanguage: (String) -> Unit = {},
    worldOn: Boolean = true,
    onWorldOn: (Boolean) -> Unit = {},
    worldLevel: Float = 0.55f,
    onWorldLevel: (Float) -> Unit = {},
    ambienceMuted: Boolean = false,
    onAmbienceMuted: (Boolean) -> Unit = {}
) {
    val ink = if (dark) DarkTemple.Text else KriyaColors.HeadingBrown
    val muted = if (dark) DarkTemple.Muted else KriyaColors.SecondaryBrown
    Column(
        Modifier.fillMaxWidth().padding(bottom = 10.dp)
            .heightIn(max = 460.dp).verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(Tokens.RadiusCard))
            .background(if (dark) DarkTemple.BgRaised else KriyaColors.PaleCream)
            // The panel consumes its own taps so only a true
            // outside tap dismisses it (v0.7.1 panel-exit fix).
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(14.dp)
    ) {
        // Panel header with a visible close (X) — closing never
        // ends the session (v0.7.1, Manu's phone test).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Sound & ambience", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = ink, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(
                    KriyaIcons.Close,
                    contentDescription = "Close sound controls",
                    tint = ink
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (voiceOn) KriyaIcons.Voice else KriyaIcons.VoiceOff, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            Text(" Voice", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onToggleVoice) { Text(if (voiceOn) "On" else "Off", color = if (dark) DarkTemple.Gold else KriyaColors.Ochre) }
        }
        Slider(
            value = voiceVolume, onValueChange = onVoiceVolume,
            modifier = Modifier.semantics { contentDescription = "Voice volume" },
            colors = SliderDefaults.colors(thumbColor = KriyaColors.GoldIcon, activeTrackColor = KriyaColors.GoldIcon)
        )
        Text("Ambience", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink, modifier = Modifier.padding(top = 6.dp))
        KriyaChipFlow(Modifier.padding(top = 6.dp)) {
            Ambience.entries.forEach { a ->
                KriyaFilterChip(
                    a.label,
                    selected = ambience == a, onClick = { onAmbience(a) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KriyaColors.GoldTint,
                        selectedLabelColor = KriyaColors.HeadingBrown,
                        containerColor = if (dark) DarkTemple.BgCard else KriyaColors.PaleCream,
                        labelColor = ink
                    )
                )
            }
        }
        Slider(
            value = ambienceVolume, onValueChange = onAmbienceVolume,
            modifier = Modifier.semantics { contentDescription = "Ambience volume" },
            colors = SliderDefaults.colors(thumbColor = KriyaColors.GoldIcon, activeTrackColor = KriyaColors.GoldIcon)
        )
        Text("The bed softens under the voice, and your balance is remembered.", fontSize = 11.sp, color = muted)
        Row(
            Modifier.padding(top = 10.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                androidx.compose.ui.res.stringResource(
                    com.kriyabreathing.app.R.string.world_chanting
                ),
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = ink, modifier = Modifier.weight(1f)
            )
            Switch(
                checked = worldOn, onCheckedChange = onWorldOn,
                modifier = Modifier.semantics {
                    contentDescription = "World chanting"
                    stateDescription = if (worldOn) "On" else "Off"
                },
                colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldIcon)
            )
        }
        Text(
            androidx.compose.ui.res.stringResource(
                com.kriyabreathing.app.R.string.world_chanting_note
            ),
            fontSize = 11.sp, color = muted
        )
        Slider(
            value = worldLevel, onValueChange = onWorldLevel,
            enabled = worldOn && !ambienceMuted,
            modifier = Modifier.heightIn(min = 48.dp).semantics {
                contentDescription = "World chanting level"
            },
            colors = SliderDefaults.colors(thumbColor = KriyaColors.GoldIcon, activeTrackColor = KriyaColors.GoldIcon)
        )
        Row(
            Modifier.heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                androidx.compose.ui.res.stringResource(
                    com.kriyabreathing.app.R.string.ambience_mute
                ),
                fontSize = 14.sp, color = ink, modifier = Modifier.weight(1f)
            )
            Switch(
                checked = ambienceMuted, onCheckedChange = onAmbienceMuted,
                modifier = Modifier.semantics {
                    contentDescription = "Mute ambience"
                    stateDescription = if (ambienceMuted) "Muted" else "Not muted"
                },
                colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldIcon)
            )
        }
        Text(
            androidx.compose.ui.res.stringResource(
                com.kriyabreathing.app.R.string.ambience_mute_note
            ),
            fontSize = 11.sp, color = muted
        )
        Row(Modifier.padding(top = 8.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Breath haptics", fontSize = 14.sp, color = ink, modifier = Modifier.weight(1f))
            Switch(
                checked = hapticsOn, onCheckedChange = onHaptics,
                colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldIcon)
            )
        }
        Text("A soft pulse at each phase and count — for eyes-closed practice.", fontSize = 11.sp, color = muted)
        // v0.7.4: guide-voice language where the voice is controlled.
        // Switching is live for the voice; it never restarts the sit.
        Text(
            androidx.compose.ui.res.stringResource(
                com.kriyabreathing.app.R.string.session_language
            ),
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ink,
            modifier = Modifier.padding(top = 14.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("hi" to "हिन्दी", "en" to "English").forEach { (code, label) ->
                val selected = languageCode == code
                TextButton(
                    onClick = { onSetLanguage(code) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(Tokens.RadiusPill))
                        .background(
                            if (selected) KriyaColors.GoldTint
                            else if (dark) DarkTemple.BgCard else KriyaColors.PaleCream
                        )
                        .semantics {
                            contentDescription = label
                            stateDescription = if (selected) "Selected" else "Not selected"
                        }
                ) {
                    Text(
                        label, fontSize = 15.sp, color = ink,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
        Text(
            androidx.compose.ui.res.stringResource(
                com.kriyabreathing.app.R.string.session_language_note
            ),
            fontSize = 11.sp, color = muted, modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun CalibrationPad(state: SessionState, engine: SessionEngine, dark: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = { engine.onCalibrateTap() },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = if (dark) DarkTemple.BgCard else KriyaColors.GoldTint),
            modifier = Modifier.size(104.dp).semantics { contentDescription = "Tap when a breath begins" }
        ) {
            Text(
                "Tap when a\nbreath begins",
                color = if (dark) DarkTemple.Text else KriyaColors.HeadingBrown,
                fontSize = 13.sp, textAlign = TextAlign.Center
            )
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier.size(9.dp).clip(CircleShape).background(
                        if (i < state.calibTaps) (if (dark) DarkTemple.Gold else KriyaColors.GoldIcon) else if (dark) DarkTemple.Outline else KriyaColors.Taupe
                    )
                )
            }
        }
    }
}

@Composable
private fun MantraLine(state: SessionState, dark: Boolean) {
    val muted = if (dark) DarkTemple.Muted else KriyaColors.SecondaryBrown
    val ink = if (dark) DarkTemple.Text else KriyaColors.HeadingBrown
    if (state.mantraText.isBlank()) {
        Text("SA RE SA SA · SA RANG · HAR RE HAR HAR · HAR RANG", fontSize = 15.sp, color = muted, textAlign = TextAlign.Center)
        return
    }
    val words = state.mantraText.split(" ")
    val active = if (words.size == 4) { if (state.mantraSyllable >= 0) state.mantraSyllable % 4 else -1 } else state.mantraSyllable
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = buildAnnotatedString {
                words.forEachIndexed { i, w ->
                    if (i > 0) append("  ")
                    if (i == active) withStyle(SpanStyle(color = if (dark) DarkTemple.Gold else KriyaColors.Ochre)) { append(w) } else append(w)
                }
            },
            fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = ink
        )
        if (words.size == 4 && state.mantraSyllable >= 0) {
            val rep = (state.mantraSyllable / 4).coerceIn(0, 2)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { i ->
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (i <= rep) (if (dark) DarkTemple.Gold else KriyaColors.GoldIcon) else if (dark) DarkTemple.Outline else KriyaColors.Taupe))
                }
            }
        }
    }
}

@Composable
fun CautionScreen(
    technique: Technique,
    onUnderstand: () -> Unit,
    onLongDeepInstead: (() -> Unit)?,
    onBack: () -> Unit,
    onNoHoldInstead: (() -> Unit)? = null
) {
    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream).padding(24.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(KriyaIcons.Back, contentDescription = "Back", tint = KriyaColors.BodyBrown)
        }
        Text("Before you begin", fontFamily = KriyaFonts.Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
        Spacer(Modifier.height(10.dp))
        val cautionArt = com.kriyabreathing.app.data.TechniqueVisuals.forTechnique(technique).artwork
        PoseFitImage(
            artRes = cautionArt.artRes,
            contentDescription = technique.name,
            heightDp = 220,
            focalX = cautionArt.focalX,
            focalY = cautionArt.focalY
        )
        Spacer(Modifier.height(16.dp))
        val lines = when (technique.id) {
            "come_back" -> listOf(
                "This meditation holds the breath in for 5 seconds each round.",
                "If you are pregnant, or have a heart or blood-pressure condition, skip the hold — or check with your doctor first.",
                "You can switch to the no-hold version (5 in · 5 out) below, or any time from the technique screen.",
                "If you feel dizzy at any point, let go of the pattern and breathe normally."
            )
            "breath_of_fire" -> listOf(
                "Avoid Breath of Fire during pregnancy and menstruation.",
                "Stop at once if you feel dizzy, light-headed or unwell.",
                "If you have a medical condition, check with your healthcare provider first.",
                "Beginners build gently to 1 cycle per second, with rests.",
                "When in doubt, 3HO itself advises Long Deep Breathing instead."
            )
            "sat_kriya" -> listOf(
                "Sit on your heels in Rock Pose — use a cushion under the ankles or between the heels if your knees complain.",
                "Arms overhead hugging the ears; fingers interlaced, index fingers pointing up.",
                "Avoid strong navel pumping during pregnancy; use a gentler pull with high blood pressure.",
                "Build duration gradually over weeks — never jump to long sessions.",
                "The relaxation afterwards is part of the practice, not optional."
            )
            else -> listOf("Stop any time if you feel dizzy or unwell.")
        }
        lines.forEach { line ->
            Row(Modifier.padding(vertical = 5.dp)) {
                Icon(KriyaIcons.Spark, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                Text(line, fontSize = 15.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        GoldPrimaryButton("I understand") { onUnderstand() }
        if (onLongDeepInstead != null) {
            OutlinedButton(
                onClick = onLongDeepInstead,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(Tokens.RadiusPill)
            ) { Text("Choose Long Deep Breathing instead", color = KriyaColors.Ochre) }
        }
        if (onNoHoldInstead != null) {
            OutlinedButton(
                onClick = onNoHoldInstead,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 52.dp),
                shape = RoundedCornerShape(Tokens.RadiusPill)
            ) { Text("Practise without the hold instead", color = KriyaColors.Ochre) }
        }
    }
}
