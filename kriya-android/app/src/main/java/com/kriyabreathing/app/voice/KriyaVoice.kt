package com.kriyabreathing.app.voice

import android.content.Context
import android.media.AudioAttributes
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

    fun speak(text: String) {
        if (voiceEnabled && ttsReady && text.isNotBlank()) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kriya-cue")
        }
    }

    /** Short rhythmic calls (SAT / NAAM / stroke counts) — never queued up. */
    fun call(text: String) = speak(text)

    fun breathSound(inhale: Boolean) {
        if (!soundEnabled) return
        pool.play(if (inhale) breathIn else breathOut, 0.7f, 0.7f, 1, 0, 1f)
    }

    fun bell(end: Boolean = false) {
        if (!soundEnabled) return
        pool.play(if (end) bowlEnd else bowlChime, 0.9f, 0.9f, 1, 0, 1f)
    }

    fun stopSpeaking() {
        if (ttsReady) tts.stop()
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
        pool.release()
    }
}
