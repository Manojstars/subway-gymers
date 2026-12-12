package com.kriyabreathing.app.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import com.kriyabreathing.app.R
import java.util.Locale

/**
 * Guiding Module v2 is VOICE-FIRST: a practice must be followable with the
 * eyes closed. This class owns:
 *  - spoken phase cues via Android TTS — preferring an en-IN voice, then
 *    en-US, best available offline quality, at a slow unhurried rate;
 *  - soft breath sounds on slow inhales/exhales;
 *  - singing-bowl bells at phase changes, session start and completion.
 * All audio uses the media stream, so the device volume keys control it.
 */
class KriyaVoice(context: Context) {

    var voiceEnabled: Boolean = true
    var soundEnabled: Boolean = true

    private val appContext: Context = context.applicationContext
    private var cuePlayer: MediaPlayer? = null

    private var ttsReady = false

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) configureVoice()
    }

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val breathIn = pool.load(context, R.raw.breath_in, 1)
    private val breathOut = pool.load(context, R.raw.breath_out, 1)
    private val bowlChime = pool.load(context, R.raw.bowl_chime, 1)
    private val bowlEnd = pool.load(context, R.raw.bowl_end, 1)

    /** Slow, calm voice. Prefers Indian English (the app's home audience),
     *  falls back to US English; offline voices only, best quality first. */
    private fun configureVoice() {
        val voices = tts.voices?.filter { it.locale.language == "en" } ?: emptyList()
        val chosen = voices
            .filter { it.locale.country == "IN" && !it.isNetworkConnectionRequired }
            .maxByOrNull { it.quality }
            ?: voices.filter { !it.isNetworkConnectionRequired }.maxByOrNull { it.quality }
            ?: voices.maxByOrNull { it.quality }
        if (chosen != null) {
            tts.voice = chosen
            tts.language = chosen.locale
        } else {
            tts.language = Locale.US
        }
        tts.setSpeechRate(0.82f)
        tts.setPitch(0.95f)
    }

    /**
     * Speaks a cue. Pre-rendered Calming Shawl audio (CueAudio) is the
     * primary voice — identical on every phone; device TTS is only the
     * fallback for text with no bundled clip.
     */
    fun speak(text: String) {
        if (!voiceEnabled || text.isBlank()) return
        val res = CueAudio.resFor(text)
        if (res != null && playCue(res)) return
        if (ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kriya-cue")
        }
    }

    private fun playCue(res: Int): Boolean {
        return runCatching {
            stopCue()
            if (ttsReady) tts.stop()
            cuePlayer = MediaPlayer.create(appContext, res)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setOnCompletionListener { stopCue() }
                start()
            }
            cuePlayer != null
        }.getOrDefault(false)
    }

    private fun stopCue() {
        cuePlayer?.runCatching { stop() }
        cuePlayer?.release()
        cuePlayer = null
    }

    /** Short rhythmic calls (SAT / NAAM / stroke counts) — never queued up. */
    fun call(text: String) = speak(text)

    /**
     * Reads a long text (a Learn lesson or a talk transcript) aloud via
     * device TTS, sentence-chunked and queued. Bundled cue audio is for
     * session cues; long-form listening is TTS by design.
     */
    fun speakLong(text: String) {
        if (!voiceEnabled || !ttsReady || text.isBlank()) return
        stopCue()
        val chunks = text.replace("\n", " ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        chunks.forEachIndexed { i, chunk ->
            tts.speak(
                chunk,
                if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null, "kriya-long-$i"
            )
        }
    }

    fun breathSound(inhale: Boolean) {
        if (!soundEnabled) return
        pool.play(if (inhale) breathIn else breathOut, 0.7f, 0.7f, 1, 0, 1f)
    }

    fun bell(end: Boolean = false) {
        if (!soundEnabled) return
        pool.play(if (end) bowlEnd else bowlChime, 0.9f, 0.9f, 1, 0, 1f)
    }

    fun stopSpeaking() {
        stopCue()
        if (ttsReady) tts.stop()
    }

    fun shutdown() {
        stopCue()
        tts.stop()
        tts.shutdown()
        pool.release()
    }
}
