package com.kriyabreathing.app.session

import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.platform.ActiveSessionRegistry
import com.kriyabreathing.app.voice.VoiceOutput
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The store-approval stop behaviour: once a session is stopped —
 * back-out, End, notification End, or task removal via
 * [ActiveSessionRegistry.terminateAll] — the tick loop is dead, the
 * voice is silenced, and nothing speaks again afterwards.
 */
class SessionEngineStopTest {

    private class FakeVoice : VoiceOutput {
        var speakCount = 0
        var bellCount = 0
        var stopCount = 0
        override fun speak(text: String) { speakCount++ }
        override fun call(text: String) { speakCount++ }
        override fun bell(end: Boolean) { bellCount++ }
        override fun breathSound(inhale: Boolean) {}
        override fun stopSpeaking() { stopCount++ }
    }

    private fun newEngine(voice: FakeVoice) =
        SessionEngine(voice, Dispatchers.Unconfined)

    @Test
    fun stopBeforeStartIsSafeAndIdempotent() {
        val voice = FakeVoice()
        val engine = newEngine(voice)
        engine.stop()
        engine.stop()
        engine.stop()
        assertFalse(engine.isRunning())
        assertFalse(engine.state.value.running)
        assertFalse(engine.state.value.finished)
        assertTrue(voice.stopCount >= 1)
    }

    @Test
    fun stopSilencesVoiceAndNothingSpeaksAfterwards() {
        val voice = FakeVoice()
        val engine = newEngine(voice)
        engine.start(Techniques.silence, SessionOptions(minutes = 1))
        assertTrue(engine.isRunning())

        engine.stop()
        assertFalse(engine.isRunning())
        assertFalse(engine.state.value.running)
        val speaksAtStop = voice.speakCount
        val bellsAtStop = voice.bellCount
        assertTrue(voice.stopCount >= 1)

        // Give a leaked tick loop every chance to betray itself.
        Thread.sleep(150)
        assertEquals(speaksAtStop, voice.speakCount)
        assertEquals(bellsAtStop, voice.bellCount)
        assertFalse(engine.isRunning())
    }

    @Test
    fun repeatedStopAfterStartStaysStopped() {
        val voice = FakeVoice()
        val engine = newEngine(voice)
        engine.start(Techniques.silence, SessionOptions(minutes = 1))
        engine.stop()
        engine.stop()
        engine.stop()
        assertFalse(engine.isRunning())
        assertEquals(SessionState(), engine.state.value)
    }

    @Test
    fun taskRemovalTerminateAllStopsEngineAndVoiceExactlyOnce() {
        val voice = FakeVoice()
        val engine = newEngine(voice)
        // Mirrors the MainActivity registration.
        ActiveSessionRegistry.register("session-engine") { engine.stop() }
        ActiveSessionRegistry.register("guide-voice") { voice.stopSpeaking() }
        engine.start(Techniques.silence, SessionOptions(minutes = 1))
        assertTrue(engine.isRunning())

        // What SessionForegroundService.onTaskRemoved does.
        assertEquals(2, ActiveSessionRegistry.terminateAll())
        assertFalse(engine.isRunning())
        assertFalse(engine.state.value.running)
        val stopsAfterRemoval = voice.stopCount
        assertTrue(stopsAfterRemoval >= 1)

        // A second teardown signal (Activity destroy after task
        // removal) must not re-run anything.
        assertEquals(0, ActiveSessionRegistry.terminateAll())
        assertEquals(stopsAfterRemoval, voice.stopCount)

        Thread.sleep(120)
        assertFalse(engine.isRunning())
    }

    @Test
    fun togglePauseWhenIdleIsANoOp() {
        val voice = FakeVoice()
        val engine = newEngine(voice)
        engine.togglePause()
        assertFalse(engine.state.value.paused)
        assertFalse(engine.isRunning())
    }

    @Test
    fun startAfterStopRunsAgainOnlyOnExplicitStart() {
        val voice = FakeVoice()
        val engine = newEngine(voice)
        engine.start(Techniques.silence, SessionOptions(minutes = 1))
        engine.stop()
        assertFalse(engine.isRunning())
        engine.start(Techniques.silence, SessionOptions(minutes = 1))
        assertTrue(engine.isRunning())
        engine.stop()
        assertFalse(engine.isRunning())
    }
}
