package com.kriyabreathing.app.ui

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.kriyabreathing.app.R

/** Ambient sound beds (J1#6): bundled generated loops, MediaPlayer-based. */
enum class Ambience(val key: String, val label: String, val resId: Int?) {
    NONE("none", "Silence", null),
    TANPURA("tanpura", "Tanpura", R.raw.amb_tanpura),
    BELLS("bells", "Temple bells", R.raw.amb_bells),
    RAIN("rain", "Rain", R.raw.amb_rain);
    companion object {
        fun fromKey(key: String): Ambience = when (key) {
            "temple_bells" -> BELLS
            else -> entries.firstOrNull { it.key == key } ?: NONE
        }
        /** Key stored in Prefs.ambienceType (platform slice vocabulary). */
        fun prefsKey(a: Ambience): String = if (a == BELLS) "temple_bells" else a.key
    }
}

/**
 * Looping ambience player with voice ducking. Ducking lowers the bed
 * while a voice cue is speaking; the session screen calls [duck] on cue
 * changes (the voice engine itself is owned by another slice — see
 * UI-INTEGRATION-NOTES-V020.md for the exact hook to wire).
 */
class AmbiencePlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var current: Ambience = Ambience.NONE
    private var volume: Float = 0.5f
    private var ducked: Boolean = false

    fun play(ambience: Ambience, volume: Float) {
        this.volume = volume
        if (ambience == Ambience.NONE) { stop(); return }
        if (ambience == current && player != null) { applyVolume(); return }
        stop()
        val res = ambience.resId ?: return
        runCatching {
            player = MediaPlayer.create(context, res)?.apply {
                isLooping = true
                start()
            }
            current = ambience
            applyVolume()
        }
    }

    fun setVolume(volume: Float) { this.volume = volume; applyVolume() }
    fun duck(on: Boolean) { ducked = on; applyVolume() }
    fun pause() { runCatching { player?.pause() } }
    fun resume() { runCatching { player?.start() } }
    fun stop() { runCatching { player?.stop() }; runCatching { player?.release() }; player = null; current = Ambience.NONE }

    private fun applyVolume() {
        val v = (volume * if (ducked) 0.25f else 1f).coerceIn(0f, 1f)
        runCatching { player?.setVolume(v, v) }
    }
}

/** Breath haptics (J1#6). Defensive: no-ops if VIBRATE permission absent. */
object BreathHaptics {
    fun phasePulse(context: Context) = vibrate(context, longArrayOf(0, 28), intArrayOf(0, 70))
    fun countBeat(context: Context) = vibrate(context, longArrayOf(0, 16), intArrayOf(0, 45))
    fun completionPulse(context: Context) = vibrate(context, longArrayOf(0, 40, 90, 60), intArrayOf(0, 80, 0, 110))

    private fun vibrate(context: Context, timings: LongArray, amplitudes: IntArray) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION") vibrator.vibrate(timings, -1)
            }
        }
    }
}

/** Reduced-motion: system animator scale == 0 (Master Prompt §4). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}
