package com.kriyabreathing.app.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.ContentLanguage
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
class KriyaVoice(context: Context) : VoiceOutput {

    var voiceEnabled: Boolean = true
    var soundEnabled: Boolean = true

    /**
     * Content language for spoken cues and long-form listening
     * (v0.2.0). Hindi uses bundled Hindi Calming Shawl clips first,
     * then Hindi TTS, then the English bundled clip. Set from the
     * language preference by the UI layer; defaults to English.
     */
    var language: ContentLanguage = ContentLanguage.EN

    /** Voice gain for bundled clips and TTS, 0f..1f (Voice slider). */
    var volume: Float = 1f
        set(value) {
            field = value.coerceIn(0f, 1f)
            cuePlayer?.runCatching { setVolume(field, field) }
        }

    private fun ttsParams(): Bundle = Bundle().apply {
        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
    }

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
    /**
     * When false, bundled recorded clips are skipped and every cue is
     * spoken by on-device TTS (Settings > Guide voice). This is the
     * licence-safe fallback for the recorded voice pack.
     */
    var useRecordedVoice: Boolean = true

    override fun speak(text: String) {
        if (!voiceEnabled || text.isBlank()) return
        if (language == ContentLanguage.HI) {
            // Bundled Hindi Calming Shawl clip first (v0.2.0 Hindi pack).
            val hindiRes = if (useRecordedVoice) CueAudio.hindiResFor(text) else null
            if (hindiRes != null && playCue(hindiRes)) return
            val hindi = CueAudio.hindiFor(text)
            if (hindi != null && ttsReady) {
                speakHindi(hindi)
                return
            }
            // No Hindi text: fall through to the English bundled clip.
        }
        val res = if (useRecordedVoice) CueAudio.resFor(text) else null
        if (res != null && playCue(res)) return
        if (ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, ttsParams(), "kriya-cue")
        }
    }

    /** Speaks Hindi text with a Hindi TTS voice when available. */
    private fun speakHindi(text: String) {
        stopCue()
        val hindiVoice = tts.voices?.filter { it.locale.language == "hi" }
            ?.maxByOrNull { it.quality }
        if (hindiVoice != null) {
            tts.voice = hindiVoice
            tts.language = hindiVoice.locale
        } else {
            tts.language = Locale("hi", "IN")
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, ttsParams(), "kriya-cue-hi")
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
                setVolume(volume, volume)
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
    override fun call(text: String) = speak(text)

    /**
     * Reads a long text (a Learn lesson or a talk transcript) aloud via
     * device TTS, sentence-chunked and queued. Bundled cue audio is for
     * session cues; long-form listening is TTS by design.
     */
    fun speakLong(text: String) = speakLong(text, language)

    /**
     * Plays a talk's bundled Calming Shawl narration (talk_<id> raw
     * resource) when present; otherwise falls back to TTS reading of
     * the transcript. Hindi listening stays on Hindi TTS (talk
     * narrations are English renders).
     */
    fun playTalk(talkId: String, transcript: String) {
        playTalk(talkId, transcript) {}
    }

    /**
     * [playTalk] with a completion callback (v0.7.0: Talk path nodes
     * complete when the listening finishes). [onDone] fires on the
     * main thread when narration/TTS ends; it does not fire when
     * speech is stopped early.
     */
    fun playTalk(talkId: String, transcript: String, onDone: () -> Unit) {
        if (!voiceEnabled) { onDone(); return }
        if (language == ContentLanguage.EN && useRecordedVoice) {
            val resName = "talk_" + talkId.replace('-', '_')
            val res = appContext.resources.getIdentifier(resName, "raw", appContext.packageName)
            if (res != 0 && playCueWithDone(res, onDone)) return
        }
        speakSentences(transcript, onSentence = { _, _ -> }, onDone = onDone)
    }

    private fun playCueWithDone(res: Int, onDone: () -> Unit): Boolean {
        return runCatching {
            stopCue()
            if (ttsReady) tts.stop()
            var fired = false
            cuePlayer = MediaPlayer.create(appContext, res)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setVolume(volume, volume)
                setOnCompletionListener {
                    stopCue()
                    if (!fired) { fired = true; onDone() }
                }
                start()
            }
            cuePlayer != null
        }.getOrDefault(false)
    }

    /**
     * Long-form listening in an explicit [language]: Hindi uses a
     * Hindi TTS voice (for lesson Listen scripts in Hindi), English
     * uses the configured calm English voice.
     */
    fun speakLong(text: String, language: ContentLanguage) {
        if (!voiceEnabled || !ttsReady || text.isBlank()) return
        stopCue()
        if (language == ContentLanguage.HI) {
            val hindiVoice = tts.voices?.filter { it.locale.language == "hi" }
                ?.maxByOrNull { it.quality }
            if (hindiVoice != null) {
                tts.voice = hindiVoice
                tts.language = hindiVoice.locale
            } else {
                tts.language = Locale("hi", "IN")
            }
        } else {
            configureVoice()
        }
        val chunks = text.replace("\n", " ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        chunks.forEachIndexed { i, chunk ->
            tts.speak(
                chunk,
                if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                ttsParams(), "kriya-long-$i"
            )
        }
    }

    // ------------------------------------------------- Kriyaba replies (v0.6.0)
    // Sentence-by-sentence speech for AI replies, so the caption
    // line under the stage can follow the voice. Callbacks are
    // generation-guarded: stopSpeaking() (or a newer reply) silences
    // every pending callback from an older one.
    private val mainHandler = Handler(Looper.getMainLooper())
    private var sentenceGeneration = 0
    private var onSentence: ((Int, String) -> Unit)? = null
    private var onSentencesDone: (() -> Unit)? = null
    private var sentenceListenerInstalled = false

    /**
     * Speaks [text] sentence by sentence, reporting each sentence as
     * it starts ([onSentence]) and completion ([onDone]) on the main
     * thread. A reply written in Devanagari is read with a Hindi
     * voice (an English voice cannot read it); otherwise the
     * configured calm English voice speaks. Device TTS by design —
     * AI replies have no bundled clips.
     */
    fun speakSentences(
        text: String,
        onSentence: (index: Int, sentence: String) -> Unit,
        onDone: () -> Unit
    ) {
        if (!voiceEnabled || text.isBlank()) { onDone(); return }
        stopCue()
        sentenceGeneration += 1
        val generation = sentenceGeneration
        this.onSentence = onSentence
        this.onSentencesDone = onDone
        if (!ttsReady) { onDone(); return }
        installSentenceListener()
        val hindi = text.any { it in '\u0900'..'\u097F' }
        if (hindi) {
            val hindiVoice = tts.voices?.filter { it.locale.language == "hi" }
                ?.maxByOrNull { it.quality }
            if (hindiVoice != null) {
                tts.voice = hindiVoice
                tts.language = hindiVoice.locale
            } else {
                tts.language = Locale("hi", "IN")
            }
        } else {
            configureVoice()
        }
        val sentences = text.replace("\n", " ")
            .split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (sentences.isEmpty()) { onDone(); return }
        currentSentences = sentences
        lastSentenceIndex = sentences.lastIndex
        sentences.forEachIndexed { i, sentence ->
            tts.speak(
                sentence,
                if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                ttsParams(), "kriyaba-sent-$generation-$i"
            )
        }
        // If the engine rejects every utterance (no voice), the
        // listener's onError path completes the callbacks.
    }

    // ------------------------------------------------- Streaming speech (v0.7.0)
    // Sentences are enqueued as they stream from the server and
    // spoken in order; [onStreamSentence] fires as each starts (the
    // caption follows the voice) and [onStreamDrained] when the
    // queue empties after [endStream]. Barge-in: [stopSpeaking]
    // bumps the generation and silences everything.
    private var streamActive = false
    private var streamEnded = false
    private var streamPending = 0
    private var streamIndex = 0
    private var streamGeneration = 0
    private var onStreamSentence: ((Int, String) -> Unit)? = null
    private var onStreamDrained: (() -> Unit)? = null
    private val streamSentences = mutableListOf<String>()

    /**
     * Opens a streaming reply: Kriyaba's warmest voice at a natural
     * conversational rate (0.95, natural pitch). Device TTS by
     * design for now — server TTS is a later phase.
     */
    fun beginStream(
        onStreamSentence: (index: Int, sentence: String) -> Unit,
        onDrained: () -> Unit
    ) {
        stopCue()
        sentenceGeneration += 1
        streamGeneration = sentenceGeneration
        streamActive = true
        streamEnded = false
        streamPending = 0
        streamIndex = 0
        streamSentences.clear()
        this.onStreamSentence = onStreamSentence
        onStreamDrained = onDrained
        onSentence = null
        onSentencesDone = null
        if (ttsReady) {
            installSentenceListener()
            configureKriyabaVoice(hindi = false)
        }
    }

    /** Enqueues one streamed sentence for speech. */
    fun enqueueStreamSentence(sentence: String) {
        val text = sentence.trim()
        if (!streamActive || text.isEmpty()) return
        val index = streamIndex++
        streamSentences.add(text)
        if (!voiceEnabled || !ttsReady) {
            // Voice off / engine missing: captions still advance.
            val gen = streamGeneration
            mainHandler.post {
                if (gen == streamGeneration && streamActive) {
                    onStreamSentence?.invoke(index, text)
                    streamPending = (streamPending - 1).coerceAtLeast(0)
                    maybeDrainStream()
                }
            }
            streamPending += 1
            return
        }
        configureKriyabaVoice(hindi = text.any { it in '\u0900'..'\u097F' })
        streamPending += 1
        tts.speak(
            text,
            TextToSpeech.QUEUE_ADD,
            ttsParams(), "kriyaba-sent-$streamGeneration-$index"
        )
    }

    /** Marks the stream complete; drained fires when speech ends. */
    fun endStream() {
        if (!streamActive) return
        streamEnded = true
        maybeDrainStream()
    }

    private fun maybeDrainStream() {
        if (streamActive && streamEnded && streamPending <= 0) {
            streamActive = false
            val drained = onStreamDrained
            onStreamSentence = null
            onStreamDrained = null
            configureVoice() // restore the calm cue voice
            drained?.invoke()
        }
    }

    /**
     * Kriyaba's conversational voice: warmest available voice for
     * the sentence's language, rate 0.95, natural pitch. A
     * Devanagari sentence is read with a Hindi voice.
     */
    private fun configureKriyabaVoice(hindi: Boolean) {
        if (!ttsReady) return
        if (hindi) {
            val hindiVoice = tts.voices?.filter { it.locale.language == "hi" }
                ?.maxByOrNull { it.quality }
            if (hindiVoice != null) {
                tts.voice = hindiVoice
                tts.language = hindiVoice.locale
            } else {
                tts.language = Locale("hi", "IN")
            }
        } else {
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
                tts.language = Locale("en", "IN")
            }
        }
        tts.setSpeechRate(0.95f)
        tts.setPitch(1.0f)
    }

    private fun installSentenceListener() {
        if (sentenceListenerInstalled) return
        sentenceListenerInstalled = true
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val (gen, index) = parseSentenceId(utteranceId) ?: return
                mainHandler.post {
                    if (gen != sentenceGeneration) return@post
                    if (streamActive && gen == streamGeneration) {
                        onStreamSentence?.invoke(
                            index, streamSentences.getOrElse(index) { "" }
                        )
                    } else {
                        onSentence?.invoke(index, currentSentences.getOrElse(index) { "" })
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                val (gen, index) = parseSentenceId(utteranceId) ?: return
                mainHandler.post {
                    if (gen != sentenceGeneration) return@post
                    if (streamActive && gen == streamGeneration) {
                        streamPending = (streamPending - 1).coerceAtLeast(0)
                        maybeDrainStream()
                    } else if (index == lastSentenceIndex) {
                        val done = onSentencesDone
                        onSentence = null; onSentencesDone = null
                        done?.invoke()
                    }
                }
            }

            @Deprecated("Deprecated in API 21; kept for older engines")
            override fun onError(utteranceId: String?) {
                val (gen, _) = parseSentenceId(utteranceId) ?: return
                mainHandler.post {
                    if (gen != sentenceGeneration) return@post
                    if (streamActive && gen == streamGeneration) {
                        streamPending = (streamPending - 1).coerceAtLeast(0)
                        maybeDrainStream()
                    } else {
                        val done = onSentencesDone
                        onSentence = null; onSentencesDone = null
                        done?.invoke()
                    }
                }
            }
        })
    }

    private var lastSentenceIndex = 0
    private var currentSentences: List<String> = emptyList()

    private fun parseSentenceId(utteranceId: String?): Pair<Int, Int>? {
        val parts = utteranceId?.split("-") ?: return null
        if (parts.size != 4 || parts[0] != "kriyaba" || parts[1] != "sent") return null
        val gen = parts[2].toIntOrNull() ?: return null
        val index = parts[3].toIntOrNull() ?: return null
        return gen to index
    }

    // SoundPool streams currently sounding (bells, breath sounds).
    // Tracked so stopSpeaking() can cut a bell mid-ring instead of
    // leaving it to decay after the session has ended.
    private val activeStreams = mutableSetOf<Int>()

    private fun playStream(soundId: Int, volume: Float) {
        val stream = pool.play(soundId, volume, volume, 1, 0, 1f)
        if (stream != 0) {
            synchronized(activeStreams) { activeStreams.add(stream) }
        }
    }

    override fun breathSound(inhale: Boolean) {
        if (!soundEnabled) return
        playStream(if (inhale) breathIn else breathOut, 0.7f)
    }

    override fun bell(end: Boolean) {
        if (!soundEnabled) return
        playStream(if (end) bowlEnd else bowlChime, 0.9f)
    }

    override fun stopSpeaking() {
        // Invalidate any sentence-speech callbacks (Kriyaba replies).
        sentenceGeneration += 1
        onSentence = null
        onSentencesDone = null
        // Barge-in: a live stream is silenced with everything else.
        streamActive = false
        streamEnded = false
        streamPending = 0
        onStreamSentence = null
        onStreamDrained = null
        if (ttsReady) configureVoice()
        stopCue()
        if (ttsReady) tts.stop()
        synchronized(activeStreams) {
            activeStreams.forEach { runCatching { pool.stop(it) } }
            activeStreams.clear()
        }
    }

    fun shutdown() {
        stopSpeaking()
        tts.stop()
        tts.shutdown()
        pool.release()
    }
}
