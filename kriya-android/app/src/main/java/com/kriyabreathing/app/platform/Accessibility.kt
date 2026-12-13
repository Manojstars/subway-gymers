package com.kriyabreathing.app.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * TalkBack support for the UI slice (v0.2.0). The session screen is
 * owned by the UI slice; these helpers + labels are the platform
 * contract it applies:
 *  - breath phase changes are polite live regions, so a blind
 *    practitioner hears "Breathe in… Breathe out…" without touching,
 *  - session controls carry explicit button roles + labels,
 *  - purely decorative art (breath glow, air particles) is hidden from
 *    accessibility services instead of announced as noise.
 */
object A11yLabels {
    const val SESSION_PAUSE = "Pause session"
    const val SESSION_RESUME = "Resume session"
    const val SESSION_END = "End session"
    const val SESSION_SKIP = "Skip this part"
    const val BREATH_IN = "Breathe in"
    const val BREATH_OUT = "Breathe out"
    const val BREATH_HOLD = "Hold, soft and without strain"
    const val BREATH_REST = "Rest. Let the breath flow naturally."
    const val SESSION_COMPLETE = "Session complete. Namaste."
    const val FIGURE_DECORATIVE = "Babaji breathing with you — follow his breath"
    const val WIDGET_SIT_NOW = "Sit now — begin a three-minute Hong-Sau"
    const val WIDGET_OPEN = "Open Kriya Breathing"

    /** Spoken phase label for a Step phaseLabel value. */
    fun phaseLabel(phaseLabel: String, inhale: Boolean): String = when {
        phaseLabel.contains("hold", ignoreCase = true) -> BREATH_HOLD
        phaseLabel.contains("rest", ignoreCase = true) ||
            phaseLabel.contains("still", ignoreCase = true) -> BREATH_REST
        inhale -> BREATH_IN
        else -> BREATH_OUT
    }
}

/** Announce breath-phase changes politely as they happen. */
fun Modifier.breathPhaseLiveRegion(label: String): Modifier = this.semantics {
    liveRegion = LiveRegionMode.Polite
    contentDescription = label
}

/** Mark a control as a button with an explicit spoken label. */
fun Modifier.sessionControl(label: String): Modifier = this.semantics {
    role = Role.Button
    contentDescription = label
}

/** Hide purely decorative content from accessibility services. */
fun Modifier.decorative(): Modifier = this.clearAndSetSemantics { }
