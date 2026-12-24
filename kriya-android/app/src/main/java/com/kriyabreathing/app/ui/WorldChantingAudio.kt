package com.kriyabreathing.app.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.kriyabreathing.app.session.BreathMotionState
import com.kriyabreathing.app.session.WorldAmbienceSettings
import com.kriyabreathing.app.session.WorldChanting
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural world-chanting synth (v0.9.0) — licence-safe by
 * construction: every sample is generated in code at runtime.
 * No audio files, no recordings, no cloned or sampled voices.
 * Full provenance: WORLD-CHANTING-AUDIO-PROVENANCE.md.
 *
 * Layers, all synthesised:
 *  - Distant Om-like chant swell: 136.1 Hz fundamental with
 *    harmonic partials and a slow ±0.15% detuned chorus pair,
 *    gain following [WorldChanting.effectiveGain] (inhale swell,
 *    exhale resolve, hold rest, ducked under voice cues).
 *  - Nature bed: deterministic LCG white noise through a
 *    one-pole low-pass (soft air/water), very low, slow LFO.
 *  - Temple bell at hold transitions: inharmonic partials
 *    (1, 2.76, 5.4) with exponential decay, triggered only via
 *    [WorldChanting.shouldBell].
 *
 * One streaming AudioTrack (22.05 kHz mono PCM16) on a daemon
 * thread; targets are @Volatile writes from the UI, gains are
 * one-pole smoothed per sample so nothing clicks. Master gain
 * is capped by [WorldChanting.MAX_GAIN] — always gentle, always
 * under the guide voice. Stop is terminal and idempotent;
 * the session registers it with ActiveSessionRegistry so task
 * removal cuts it with everything else.
 */
class WorldChantingSynth {

    @Volatile private var targetGain = 0f
    @Volatile private var bellGain = 0f
    @Volatile private var running = false
    @Volatile private var generation = 0
    private var thread: Thread? = null

    /** Push the current breath/settings; cheap, call every frame. */
    fun update(
        settings: WorldAmbienceSettings,
        breath: BreathMotionState,
        ducked: Boolean,
        reducedMotion: Boolean
    ) {
        targetGain = WorldChanting.effectiveGain(settings, breath, ducked, reducedMotion)
    }

    /** Soft temple bell for a hold transition (gain scaled by level). */
    fun bell(level: Float) {
        bellGain = (0.10f * level.coerceIn(0f, 1f)).coerceIn(0f, 0.10f)
    }

    fun start() {
        if (running) return
        running = true
        val gen = ++generation
        thread = Thread({ runLoop(gen) }, "world-chanting-synth").apply {
            isDaemon = true
            start()
        }
    }

    /** Fade target to silence without tearing the track down (pause). */
    fun hush() {
        targetGain = 0f
        bellGain = 0f
    }

    fun stop() {
        generation++
        running = false
        targetGain = 0f
        bellGain = 0f
        thread = null
    }

    private fun runLoop(gen: Int) {
        val sampleRate = 22_050
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) { if (gen == generation) running = false; return }
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuffer, sampleRate / 2))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: run { if (gen == generation) running = false; return }

        // Chant partials: fundamental + harmonics, formant-weighted.
        val partials = doubleArrayOf(1.0, 2.0, 3.0, 4.0)
        val partialGains = doubleArrayOf(1.0, 0.42, 0.20, 0.09)
        val baseHz = 136.1
        val phases = DoubleArray(partials.size * 2) // chorus pair per partial
        var bellPhase = DoubleArray(3)
        var bellEnv = 0.0
        var bellLevel = 0.0
        var gain = 0.0
        var natureState = 0.0
        var lcg = 0x2545F4914F6CDD1DL
        var sampleIndex = 0L
        val chunk = ShortArray(1024)

        runCatching { track.play() }
        try {
            while (running && gen == generation) {
                for (i in chunk.indices) {
                    // One-pole gain smoothing (~0.4 s) — swells, never steps.
                    gain += (targetGain - gain) * 0.00012
                    val t = sampleIndex.toDouble() / sampleRate
                    // Slow breathing LFO on the chorus width only.
                    val detune = 0.0015 * sin(2.0 * PI * 0.07 * t)
                    var chant = 0.0
                    for (p in partials.indices) {
                        val f = baseHz * partials[p]
                        phases[p * 2] += 2.0 * PI * f * (1.0 - detune) / sampleRate
                        phases[p * 2 + 1] += 2.0 * PI * f * (1.0 + detune) / sampleRate
                        chant += partialGains[p] * 0.5 *
                            (sin(phases[p * 2]) + sin(phases[p * 2 + 1]))
                    }
                    chant /= 1.71 // normalise partial sum

                    // Nature bed: LCG noise, one-pole low-pass, slow swell.
                    lcg = lcg * 6364136223846793005L + 1442695040888963407L
                    val white = ((lcg ushr 33).toDouble() / (1L shl 31).toDouble()) - 1.0
                    natureState += (white - natureState) * 0.012
                    val nature = natureState * 2.4 *
                        (0.7 + 0.3 * sin(2.0 * PI * 0.05 * t))

                    // Temple bell: triggered envelope, inharmonic partials.
                    val requested = bellGain.toDouble()
                    if (requested > 0.0 && bellEnv <= 0.001) {
                        bellEnv = 1.0
                        bellLevel = requested
                        bellPhase = DoubleArray(3)
                        bellGain = 0f
                    }
                    var bellSample = 0.0
                    if (bellEnv > 0.001) {
                        val bellHz = 660.0
                        val ratios = doubleArrayOf(1.0, 2.76, 5.4)
                        val gains = doubleArrayOf(1.0, 0.32, 0.10)
                        for (p in ratios.indices) {
                            bellPhase[p] += 2.0 * PI * bellHz * ratios[p] / sampleRate
                            bellSample += gains[p] * sin(bellPhase[p])
                        }
                        bellSample *= bellEnv * bellLevel / 1.42
                        bellEnv *= exp(-1.0 / (sampleRate * 0.9)) // ~2.5 s ring
                    }

                    val mixed = gain * (chant * 0.85 + nature * 0.30) + bellSample
                    val clamped = mixed.coerceIn(-0.9, 0.9)
                    chunk[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                    sampleIndex++
                }
                val written = runCatching {
                    track.write(chunk, 0, chunk.size, AudioTrack.WRITE_BLOCKING)
                }.getOrDefault(-1)
                if (written < 0) break
            }
        } finally {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
            // A restarted synth (routine chain) owns `running` now;
            // an old thread must not switch the new one off.
            if (gen == generation) running = false
        }
    }
}
