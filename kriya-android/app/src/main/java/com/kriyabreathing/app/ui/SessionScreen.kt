package com.kriyabreathing.app.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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

private fun fmt(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

@Composable
fun SessionScreen(
    technique: Technique,
    options: SessionOptions,
    engine: SessionEngine,
    voiceOn: Boolean,
    onToggleVoice: () -> Unit,
    onExit: () -> Unit,
    onFinished: (seconds: Int) -> Unit
) {
    val state by engine.state.collectAsState()
    val context = LocalContext.current

    // Keep the screen awake for the whole practice.
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(state.finished) {
        if (state.finished) onFinished(state.elapsedSeconds)
    }

    val bg = if (technique.paleBackground) KriyaColors.PaleCream else KriyaColors.Cream

    Column(
        Modifier
            .fillMaxSize()
            .background(bg)
            .padding(horizontal = 20.dp)
    ) {
        // ---- Top bar ----
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { engine.stop(); onExit() }) {
                Text("‹", fontSize = 30.sp, color = KriyaColors.BodyBrown)
            }
            Text(
                technique.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                modifier = Modifier.weight(1f), textAlign = TextAlign.Center
            )
            Text(
                fmt((state.totalSeconds - state.elapsedSeconds).coerceAtLeast(0)),
                fontSize = 15.sp, color = KriyaColors.SecondaryBrown
            )
        }

        // ---- Phase pill ----
        Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (state.phaseLabel.isEmpty()) KriyaColors.Taupe
                        else KriyaColors.GoldTint
                    )
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            ) {
                Text(
                    state.phaseLabel.ifEmpty { "Begin" },
                    fontSize = 13.sp, color = KriyaColors.BodyBrown
                )
            }
        }

        // ---- Figure zone with in-scene overlays ----
        val figureWidth = when (technique.artwork) {
            com.kriyabreathing.app.data.Artwork.FRONT -> 0.92f
            else -> 0.56f
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.fillMaxWidth(figureWidth)) {
                FillFigure(
                    artwork = technique.artwork,
                    fill = state.fill,
                    pulse = state.breathPulse,
                    pulseActive = state.pulseActive,
                    running = state.running && !state.paused,
                    modifier = Modifier.fillMaxWidth()
                )
                if (technique.instrument == Instrument.PULSE_COUNTER && state.pulseActive) {
                    NavelRipples(
                        anchors = anchorsFor(technique.artwork),
                        pulse = state.breathPulse,
                        modifier = Modifier.matchParentSize()
                    )
                }
                if (technique.instrument == Instrument.MANTRA_HANDS) {
                    MantraHands(
                        state = state,
                        anchors = anchorsFor(technique.artwork),
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
        }

        // ---- Instrument zone ----
        Box(
            Modifier.fillMaxWidth().height(128.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                technique.id == "silence" -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        fmt(
                            if (state.phaseLabel == "Silence") state.phaseSecondsLeft
                            else (state.totalSeconds - state.elapsedSeconds)
                                .coerceAtLeast(0)
                        ),
                        fontSize = 44.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.HeadingBrown
                    )
                    Text(
                        "of shared stillness remaining",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                    )
                }
                state.calibrating -> CalibrationPad(state, engine)
                technique.instrument == Instrument.STAIRCASE -> Staircase(state)
                technique.instrument == Instrument.TRACKS -> SegmentTracks(state)
                technique.instrument == Instrument.COUNT_RING -> CountRing(state)
                technique.instrument == Instrument.TRIPLE_ARC -> TripleArc(state)
                technique.instrument == Instrument.PULSE_COUNTER ->
                    PulseCounter(state, options.bofPace)
                technique.instrument == Instrument.SAT_CHIPS -> SatChips(state)
                technique.instrument == Instrument.TIDE -> TideLine(state)
                technique.instrument == Instrument.MANTRA_HANDS -> MantraLine(state)
                else -> Spacer(Modifier.height(1.dp))
            }
        }

        // ---- Cue zone ----
        Column(
            Modifier.fillMaxWidth().height(86.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.cue ?: technique.tagline,
                fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown, textAlign = TextAlign.Center
            )
            if (!state.subCue.isNullOrBlank()) {
                Text(
                    text = state.subCue!!,
                    fontSize = 14.sp, color = KriyaColors.SecondaryBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // ---- Controls ----
        LinearProgressIndicator(
            progress = { state.sessionProgress },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = KriyaColors.GoldEnd, trackColor = KriyaColors.Taupe
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onToggleVoice) {
                Text(
                    if (voiceOn) "Voice on" else "Voice off",
                    color = KriyaColors.Ochre, fontSize = 13.sp
                )
            }
            Button(
                onClick = { engine.togglePause() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd
                ),
                modifier = Modifier.size(58.dp)
            ) {
                Text(
                    if (state.paused) "▶" else "❚❚",
                    color = KriyaColors.White, fontSize = 17.sp
                )
            }
            TextButton(onClick = { engine.stop(); onExit() }) {
                Text("End", color = KriyaColors.Ochre, fontSize = 13.sp)
            }
        }
        if (state.restSkippable) {
            TextButton(
                onClick = {
                    if (technique.id == "hong_sau" && state.phaseLabel == "Preparation") {
                        engine.skipSection()
                    } else {
                        engine.skipStep()
                    }
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    when {
                        state.inRest -> "End rest"
                        state.phaseLabel == "Preparation" -> "Skip preparation"
                        else -> "Skip"
                    },
                    color = KriyaColors.SecondaryBrown, fontSize = 13.sp
                )
            }
        }
        Text(
            "Stop any time if you feel dizzy or unwell.",
            fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            textAlign = TextAlign.Center
        )
    }
}

/** Hong-Sau calibration: one big soft target, tapped as each breath begins. */
@Composable
private fun CalibrationPad(state: SessionState, engine: SessionEngine) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = { engine.onCalibrateTap() },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldTint),
            modifier = Modifier.size(104.dp)
        ) {
            Text(
                "Tap when a\nbreath begins",
                color = KriyaColors.HeadingBrown, fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(
                            if (i < state.calibTaps) KriyaColors.GoldEnd
                            else KriyaColors.Taupe
                        )
                )
            }
        }
    }
}

/** Antar Naad's mantra line: the active syllable burns gold. */
@Composable
private fun MantraLine(state: SessionState) {
    if (state.mantraText.isBlank()) {
        Text(
            "SA RE SA SA · SA RANG · HAR RE HAR HAR · HAR RANG",
            fontSize = 15.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center
        )
        return
    }
    val words = state.mantraText.split(" ")
    val active = if (words.size == 4) {
        if (state.mantraSyllable >= 0) state.mantraSyllable % 4 else -1
    } else state.mantraSyllable
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = buildAnnotatedString {
                words.forEachIndexed { i, w ->
                    if (i > 0) append("  ")
                    if (i == active) {
                        withStyle(SpanStyle(color = KriyaColors.GoldEnd)) { append(w) }
                    } else {
                        append(w)
                    }
                }
            },
            fontSize = 23.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        if (words.size == 4 && state.mantraSyllable >= 0) {
            val rep = (state.mantraSyllable / 4).coerceIn(0, 2)
            Row(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(3) { i ->
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (i <= rep) KriyaColors.GoldEnd else KriyaColors.Taupe
                            )
                    )
                }
            }
        }
    }
}

/**
 * The one-time caution gate (research §2): Breath of Fire, Sat Kriya and
 * Come Back to Yourself (the hold). For Sat Kriya it also carries the
 * posture check. Never shown again once acknowledged (unless the app
 * data is reset).
 */
@Composable
fun CautionScreen(
    technique: Technique,
    onUnderstand: () -> Unit,
    onLongDeepInstead: (() -> Unit)?,
    onBack: () -> Unit,
    onNoHoldInstead: (() -> Unit)? = null
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .padding(24.dp)
    ) {
        IconButton(onClick = onBack) {
            Text("‹", fontSize = 30.sp, color = KriyaColors.BodyBrown)
        }
        Text(
            "Before you begin", fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
        )
        Spacer(Modifier.height(10.dp))
        Image(
            painter = painterResource(technique.artwork.artRes),
            contentDescription = technique.name,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop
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
                "Beginners start gently — 1 cycle per second, with rests.",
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
                Text("✦  ", color = KriyaColors.Ochre, fontSize = 14.sp)
                Text(line, fontSize = 15.sp, color = KriyaColors.BodyBrown)
            }
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = onUnderstand,
            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("I understand", color = KriyaColors.White, fontSize = 16.sp)
        }
        if (onLongDeepInstead != null) {
            OutlinedButton(
                onClick = onLongDeepInstead,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text("Choose Long Deep Breathing instead", color = KriyaColors.Ochre)
            }
        }
        if (onNoHoldInstead != null) {
            OutlinedButton(
                onClick = onNoHoldInstead,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text("Practise without the hold instead", color = KriyaColors.Ochre)
            }
        }
    }
}
