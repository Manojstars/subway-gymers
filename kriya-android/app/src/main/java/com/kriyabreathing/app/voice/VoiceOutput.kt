package com.kriyabreathing.app.voice

/**
 * The slice of the guide voice the session engine drives. Extracted
 * as an interface so the engine's stop behaviour is unit-testable on
 * the JVM with a fake (see SessionEngineStopTest); [KriyaVoice] is
 * the production implementation.
 */
interface VoiceOutput {
    /** Speak a cue (bundled clip first, device TTS fallback). */
    fun speak(text: String)

    /** Short rhythmic call (SAT / NAAM / stroke counts). */
    fun call(text: String)

    /** Singing-bowl bell; [end] selects the closing bell. */
    fun bell(end: Boolean = false)

    /** Soft breath sound for a slow inhale/exhale. */
    fun breathSound(inhale: Boolean)

    /**
     * Silence everything now: stop the current cue clip, flush TTS,
     * and cut any bell/breath stream still sounding. Idempotent.
     */
    fun stopSpeaking()
}
