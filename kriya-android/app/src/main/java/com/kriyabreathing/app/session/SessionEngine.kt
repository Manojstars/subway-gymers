package com.kriyabreathing.app.session

import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.voice.VoiceOutput
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Flexible session scaling (panel selection): the same technique, shorter or longer. */
enum class SessionScale { SHORT, STANDARD, LONG }

/** User choices made on the detail screen, handed to the engine. */
data class SessionOptions(
    val minutes: Int = 3,
    val scale: SessionScale = SessionScale.STANDARD,
    val ratioIn: Int = 4,
    val ratioOut: Int = 4,
    val ombLevel: Int = 2,          // One-Minute Breath level 1..4 → 5/10/15/20 s phases
    val bofPace: Float = 1f,        // Breath of Fire target cycles/sec (rounds ramp up to it)
    val breathCount: Int = 26,      // Sitali counted breaths
    val sitkari: Boolean = false,
    val noHold: Boolean = false,    // Come Back to Yourself: 5-in/5-out variant, hold skipped
    val chantAloud: Boolean = true, // Antar Naad: speak the mantra vs silent guidance
    val silenceThemeName: String? = null,  // Sit in Silence theme (Library)
    val silenceThemeLine: String? = null,
    val fadeLevel: Programs.FadeLevel = Programs.FadeLevel.FULL_GUIDED
)

enum class StepKind { BREATH, PULSE, MANTRA, REST, STILLNESS, CALIBRATE }

/**
 * One timed unit of a session program. The engine interpolates [fillFrom] →
 * [fillTo] across the step (smoothstepped for breath steps), fires [voiceStart]
 * and timed [voiceMarks], and publishes everything the instruments need.
 */
data class Step(
    val kind: StepKind = StepKind.BREATH,
    val millis: Long,
    val cue: String? = null,
    val subCue: String? = null,
    val phaseLabel: String = "",
    val voiceStart: String? = null,
    val voiceMarks: List<Pair<Long, String>> = emptyList(),
    val breathSound: Int = 0,               // 1 = inhale sound, -1 = exhale sound
    val bellAtStart: Boolean = false,
    val fillFrom: Float = 0f,
    val fillTo: Float = 0f,
    val segmentIndex: Int = -1,
    val segmentCount: Int = 0,
    val segmentInhale: Boolean = true,
    val countValue: Int = 0,
    val countTotal: Int = 0,
    val roundLabel: String = "",
    val pulseRate: Float = 0f,              // cycles / second (PULSE steps)
    val pulseCalls: List<String> = emptyList(),  // spoken at cycle start / half (Sat Kriya)
    val pulseCueA: String = "",             // cue shown in first half of a pulse cycle
    val pulseCueB: String = "",             // cue shown in second half
    val ombPhase: Int = -1,                 // One-Minute Breath: 0 in · 1 hold · 2 out
    val mantraText: String = "",
    val mantraSyllables: Int = 0,
    val handFrom: Float = -1f,              // Antar Naad hand journey start (0 navel → 1 brow)
    val handTo: Float = -1f,
    val skippable: Boolean = false,
    val skipAfterFraction: Float = 0f       // skip unlocks after this fraction (rest = 0.5)
)

data class SessionState(
    val running: Boolean = false,
    val finished: Boolean = false,
    val paused: Boolean = false,
    val phaseLabel: String = "",
    val cue: String? = null,
    val subCue: String? = null,
    val fill: Float = 0f,
    val breathPulse: Float = 0f,        // 0..1 position inside a pulse cycle
    val pulseActive: Boolean = false,
    val handJourney: Float = 0f,
    val mantraText: String = "",
    val mantraSyllable: Int = -1,
    val segmentIndex: Int = -1,
    val segmentCount: Int = 0,
    val segmentInhale: Boolean = true,
    val cycleCount: Int = 0,
    val cycleLabel: String = "",
    val ombPhase: Int = -1,
    val phaseElapsedSec: Float = 0f,
    val phaseProgress: Float = 0f,
    val phaseSecondsLeft: Int = 0,
    val sessionProgress: Float = 0f,
    val elapsedSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val inRest: Boolean = false,
    val restSkippable: Boolean = false,
    val calibrating: Boolean = false,
    val calibTaps: Int = 0,
    val inhalePhase: Boolean = true,
    // v0.3.0: Babaji's breath, derived from the same step clock (BreathMotion).
    val breathFullness: Float = 0.15f,
    val breathAirflow: Float = 0f,
    val breathAmplitude: Float = 1f,
    val breathKind: BreathKind = BreathKind.STILL
)

/**
 * The session engine. It is deliberately UI-independent: it owns a program of
 * steps, a single tick loop, and a [StateFlow] the Compose screens render.
 * When background audio is added, this class moves into a foreground
 * service unchanged — the UI already only observes [state].
 */
class SessionEngine(
    private val voice: VoiceOutput,
    dispatcher: CoroutineDispatcher = Dispatchers.Main
) {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var job: Job? = null

    @Volatile private var pauseRequested = false
    @Volatile private var skipStepRequested = false
    @Volatile private var skipSectionRequested = false

    // Hong-Sau calibration: wall-clock taps recorded by the UI.
    private val calibTapTimes = mutableListOf<Long>()
    // Uncalibrated fallback: one natural 11 s cycle (5.5/min),
    // never a forced fast rhythm (v0.8.2; was 5.5 s ≈ 11/min).
    @Volatile private var calibCycleMs: Long = 11_000L

    // Breath of Fire: cycles accumulate across rehearsal + work rounds.
    private var pulseCycleBase = 0

    fun onCalibrateTap() {
        calibTapTimes.add(System.nanoTime())
    }

    fun togglePause() {
        if (_state.value.running) pauseRequested = !pauseRequested
    }

    /** End the current step early (prep skip, stillness skip). */
    fun skipStep() { skipStepRequested = true }

    /** Abandon the rest of the current section (e.g. all Hong-Sau prep). */
    fun skipSection() { skipSectionRequested = true; skipStepRequested = true }

    /**
     * Stop the session terminally: cancel the tick loop, silence the
     * voice (cue clip, TTS and any bell still ringing) and reset to
     * the idle state. Idempotent — safe to call from back-out, the
     * End button, the notification, task removal and teardown alike,
     * any number of times. Nothing restarts after stop() except an
     * explicit start().
     */
    fun stop() {
        pauseRequested = false
        skipStepRequested = false
        skipSectionRequested = false
        job?.cancel()
        job = null
        voice.stopSpeaking()
        _state.value = SessionState()
    }

    /** True while a session tick loop is alive (tests/diagnostics). */
    fun isRunning(): Boolean = job?.isActive == true

    fun start(technique: Technique, options: SessionOptions) {
        stop()
        pauseRequested = false
        skipStepRequested = false
        skipSectionRequested = false
        calibTapTimes.clear()
        calibCycleMs = 11_000L
        pulseCycleBase = 0

        // Babaji presence ritual (panel selection): every session opens with
        // darshan before the medallion and closes with a dedication.
        val basePlan = Programs.buildWithFade(technique, options, options.fadeLevel)
        val plan = Plan(
            preSteps = listOf(invocationStep()) + basePlan.preSteps,
            cycleSteps = basePlan.cycleSteps,
            limitMs = basePlan.limitMs,
            postSteps = basePlan.postSteps + dedicationStep(),
            dynamicCycles = basePlan.dynamicCycles,
            totalMs = basePlan.totalMs + RITUAL_MS * 2
        )
        val totalMs = plan.totalMs

        job = scope.launch {
            // The session's own Job from the coroutine context — not
            // the outer `job` field, which is only assigned after
            // launch returns (with an unconfined dispatcher the block
            // starts running before the assignment lands).
            val selfJob = coroutineContext[Job]
            fun activeNow(): Boolean = selfJob?.isActive == true

            val sessionBegin = System.nanoTime()
            var pausedShift = 0L

            suspend fun runStep(step: Step, practiceClock: PracticeClock?) {
                skipStepRequested = false
                if (step.bellAtStart) voice.bell()
                step.voiceStart?.let { voice.speak(it) }
                if (step.breathSound != 0) voice.breathSound(step.breathSound > 0)

                var begin = System.nanoTime()
                val firedMarks = BooleanArray(step.voiceMarks.size)
                var lastPulseCycle = -1
                var lastPulseHalf = -1
                val isCalibrate = step.kind == StepKind.CALIBRATE
                if (isCalibrate) calibTapTimes.clear()

                while (true) {
                    if (!activeNow()) return
                    if (skipStepRequested || skipSectionRequested) break

                    if (pauseRequested) {
                        val frozenAt = System.nanoTime()
                        _state.value = _state.value.copy(paused = true)
                        voice.stopSpeaking()
                        while (activeNow() && pauseRequested) delay(60)
                        val shift = System.nanoTime() - frozenAt
                        begin += shift
                        pausedShift += shift
                        if (!activeNow()) return
                        _state.value = _state.value.copy(paused = false)
                    }

                    val now = System.nanoTime()
                    val elapsedMs = (now - begin) / 1_000_000
                    val sessionElapsedMs = (now - sessionBegin - pausedShift) / 1_000_000
                    practiceClock?.add(elapsedMs)

                    // Calibration completes on the third tap.
                    if (isCalibrate && calibTapTimes.size >= 3) {
                        val t = calibTapTimes
                        val cycles = (t[1] - t[0]) / 1_000_000 to (t[2] - t[1]) / 1_000_000
                        calibCycleMs = ((cycles.first + cycles.second) / 2)
                            .coerceIn(2_500L, 15_000L)
                        voice.speak("Thank you. I have your rhythm.")
                        break
                    }

                    val progress = if (step.millis > 0)
                        (elapsedMs.toFloat() / step.millis).coerceIn(0f, 1f) else 1f

                    // Timed voice marks (mantra repetitions).
                    step.voiceMarks.forEachIndexed { i, (atMs, text) ->
                        if (!firedMarks[i] && elapsedMs >= atMs) {
                            firedMarks[i] = true
                            voice.speak(text)
                        }
                    }

                    // Fill + pulse computation.
                    var fill = lerp(step.fillFrom, step.fillTo, smooth(progress))
                    var pulse = 0f
                    var cycleCount = _state.value.cycleCount
                    if (step.kind == StepKind.PULSE && step.pulseRate > 0f) {
                        val cyclePos = (elapsedMs * step.pulseRate / 1000f)
                        pulse = cyclePos % 1f
                        val cycleIdx = cyclePos.toInt()
                        fill = step.fillTo +
                            (if (pulse < 0.5f) pulse else 1f - pulse) * 0.07f
                        cycleCount = step.countValue + pulseCycleBase + cycleIdx + 1
                        // Rhythmic voice calls: cycle start + half cycle.
                        if (step.pulseCalls.size == 2) {
                            val half = if (pulse < 0.48f) 0 else 1
                            if (cycleIdx != lastPulseCycle || half != lastPulseHalf) {
                                if (cycleIdx != lastPulseCycle && half == 0) {
                                    voice.call(step.pulseCalls[0])
                                } else if (half == 1 && lastPulseHalf == 0) {
                                    voice.call(step.pulseCalls[1])
                                }
                                lastPulseCycle = cycleIdx
                                lastPulseHalf = half
                            }
                            _state.value = _state.value.copy(
                                cue = if (half == 0) step.pulseCueA else step.pulseCueB
                            )
                        }
                    }

                    val hand = if (step.handFrom >= 0f)
                        lerp(step.handFrom, step.handTo, smooth(progress))
                    else _state.value.handJourney

                    val syllable = if (step.mantraSyllables > 0) {
                        val perSyllable = step.millis.toFloat() / step.mantraSyllables
                        (elapsedMs / perSyllable).toInt().coerceAtMost(step.mantraSyllables - 1)
                    } else -1

                    val skippableNow = step.skippable && progress >= step.skipAfterFraction

                    // Babaji's breath rides the same clock as cues and haptics.
                    val breath = BreathMotion.fromStep(step, progress, elapsedMs)

                    _state.value = _state.value.copy(
                        running = true,
                        phaseLabel = step.phaseLabel,
                        cue = step.cue ?: _state.value.cue,
                        subCue = step.subCue ?: _state.value.subCue,
                        fill = fill,
                        breathPulse = pulse,
                        pulseActive = step.kind == StepKind.PULSE,
                        handJourney = hand,
                        mantraText = step.mantraText,
                        mantraSyllable = syllable,
                        segmentIndex = step.segmentIndex,
                        segmentCount = step.segmentCount,
                        segmentInhale = step.segmentInhale,
                        cycleCount = if (step.countValue > 0) step.countValue else cycleCount,
                        cycleLabel = when {
                            step.roundLabel.isNotEmpty() -> step.roundLabel
                            step.countTotal > 0 -> "Breath ${step.countValue} / ${step.countTotal}"
                            else -> _state.value.cycleLabel
                        },
                        ombPhase = step.ombPhase,
                        phaseElapsedSec = elapsedMs / 1000f,
                        phaseProgress = progress,
                        phaseSecondsLeft = (((step.millis - elapsedMs).coerceAtLeast(0) + 999) / 1000).toInt(),
                        sessionProgress = (sessionElapsedMs.toFloat() / totalMs).coerceIn(0f, 1f),
                        elapsedSeconds = (sessionElapsedMs / 1000).toInt(),
                        inRest = step.kind == StepKind.REST,
                        restSkippable = skippableNow,
                        calibrating = isCalibrate,
                        calibTaps = calibTapTimes.size,
                        inhalePhase = step.fillTo >= step.fillFrom,
                        breathFullness = breath.fullness,
                        breathAirflow = breath.airflow,
                        breathAmplitude = breath.amplitude,
                        breathKind = breath.kind
                    )

                    if (elapsedMs >= step.millis) break
                    delay(16)
                }

                // Pulse cycles carry over into the next round's counter.
                if (step.kind == StepKind.PULSE && step.pulseRate > 0f) {
                    pulseCycleBase += (step.millis * step.pulseRate / 1000f).toInt()
                }
            }

            voice.bell()
            _state.value = SessionState(
                running = true, totalSeconds = (totalMs / 1000).toInt()
            )

            // Pre-steps (settle / prep / calibration) — a section the user may
            // abandon, except calibration, which the practice depends on.
            for (step in plan.preSteps) {
                if (skipSectionRequested && step.kind != StepKind.CALIBRATE) continue
                if (step.kind == StepKind.CALIBRATE) skipSectionRequested = false
                runStep(step, null)
            }
            skipSectionRequested = false

            // Practice cycles until the time limit (or the fixed program ends).
            if (plan.cycleSteps.isNotEmpty()) {
                val clock = PracticeClock()
                val limit = plan.limitMs
                if (plan.dynamicCycles) {
                    // Hong-Sau: rhythm learned in calibration.
                    val inMs = (calibCycleMs * 0.42f).toLong()
                    val outMs = (calibCycleMs * 0.58f).toLong()
                    val dyn = Programs.hongSauCycles(inMs, outMs)
                    while (activeNow() && (limit == null || clock.elapsedMs < limit)) {
                        for (step in dyn) {
                            if (limit != null && clock.elapsedMs >= limit) break
                            runStep(step, clock)
                        }
                    }
                } else {
                    while (activeNow() && (limit == null || clock.elapsedMs < limit)) {
                        for (step in plan.cycleSteps) {
                            if (limit != null && clock.elapsedMs >= limit) break
                            runStep(step, clock)
                        }
                        if (limit == null) break   // fixed-count programs run one pass
                    }
                }
            }

            for (step in plan.postSteps) runStep(step, null)

            val totalSeconds = ((System.nanoTime() - sessionBegin - pausedShift) / 1_000_000_000L).toInt()
            voice.speak("Namaste.")
            voice.bell(end = true)
            _state.value = SessionState(
                running = false, finished = true,
                elapsedSeconds = totalSeconds,
                totalSeconds = (totalMs / 1000).toInt(),
                sessionProgress = 1f
            )
        }
    }

    private fun invocationStep() = Step(
        millis = RITUAL_MS, phaseLabel = "Darshan",
        cue = "Babaji, be with me in this practice",
        subCue = "Let this sitting be an offering",
        voiceStart = "Babaji, be with me in this practice. Let this sitting be an offering.",
        bellAtStart = true,
        fillFrom = 0.08f, fillTo = 0.35f
    )

    private fun dedicationStep() = Step(
        millis = RITUAL_MS, phaseLabel = "Dedication",
        cue = "May the fruits of this practice bless all beings",
        subCue = "Namaste",
        voiceStart = "May the fruits of this practice bless all beings. Namaste.",
        fillFrom = 0.12f, fillTo = 0.05f
    )

    private companion object {
        const val RITUAL_MS = 10_000L
    }

    /** Accumulates practice-phase time (pauses excluded by the step loop). */
    private class PracticeClock {
        var elapsedMs: Long = 0L
        private var lastTickMs: Long = -1L
        fun add(stepElapsedMs: Long) {
            if (lastTickMs >= 0) elapsedMs += (stepElapsedMs - lastTickMs).coerceAtLeast(0)
            lastTickMs = stepElapsedMs
        }
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun smooth(t: Float) = t * t * (3f - 2f * t)
}

/** A built session: pre-steps, repeating practice cycles, post-steps. */
class Plan(
    val preSteps: List<Step> = emptyList(),
    val cycleSteps: List<Step> = emptyList(),
    val limitMs: Long? = null,
    val postSteps: List<Step> = emptyList(),
    val dynamicCycles: Boolean = false,
    val totalMs: Long = 1L
)
