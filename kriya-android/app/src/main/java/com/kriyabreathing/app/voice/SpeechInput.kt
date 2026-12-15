package com.kriyabreathing.app.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

/**
 * Voice questions for Talk with Kriyaba (v0.7.0).
 *
 * Recognition runs through the device's speech service
 * (on-device recognizer preferred where the platform offers one).
 * The app never records, stores or sends audio: only the
 * recognised text returns here, and it then flows through the
 * same consent gate as typed questions. A prominent disclosure
 * is shown before first use (Play policy) — see
 * TalkWithKriyabaScreen.
 */
class SpeechInput(context: Context) {

    private val appContext: Context = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    /** True when this device offers a speech recognition service. */
    fun isAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext))

    /**
     * Starts listening in [languageTag] ("hi-IN" / "en-IN").
     * [onPartial] receives live partial transcripts for the caption
     * line; [onFinal] the finished question; [onError] a
     * user-readable failure (no match, busy, network, denied…).
     * Callbacks arrive on the main thread (platform guarantee).
     */
    fun start(
        languageTag: String,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (Int) -> Unit
    ) {
        stop()
        val rec = createRecognizer() ?: run {
            onError(SpeechRecognizer.ERROR_CLIENT)
            return
        }
        recognizer = rec
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                release()
                onError(error)
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                release()
                if (text.isEmpty()) onError(SpeechRecognizer.ERROR_NO_MATCH)
                else onFinal(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (text.isNotEmpty()) onPartial(text)
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Prefer on-device recognition where the service supports
            // it; harmless where it does not.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        runCatching { rec.startListening(intent) }
            .onFailure {
                release()
                onError(SpeechRecognizer.ERROR_CLIENT)
            }
    }

    /** Stops listening and releases the recognizer. */
    fun stop() {
        recognizer?.runCatching { cancel() }
        release()
    }

    private fun release() {
        recognizer?.runCatching { destroy() }
        recognizer = null
    }

    private fun createRecognizer(): SpeechRecognizer? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            runCatching {
                return SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            }
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) return null
        return runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }
            .getOrNull()
    }

    companion object {
        /** Recognition language for the app's content language. */
        fun languageTagFor(hindi: Boolean): String =
            if (hindi) "hi-IN" else "en-IN"

        /** Fallback when the preferred tag has no recognizer support. */
        fun fallbackTag(): String = Locale.getDefault().toLanguageTag()
    }
}
