package com.kriyabreathing.app.platform

import android.content.Context
import android.content.Intent
import com.kriyabreathing.app.MainActivity

/**
 * Deep-link intent contract (v0.2.0). Shortcuts, the Glance widget,
 * notifications and workers all open MainActivity with these extras;
 * the UI slice reads them in MainActivity (onCreate + onNewIntent)
 * and routes to the matching screen/session.
 *
 * Extra keys:
 *  - [EXTRA_OPEN_ACTION]: one of the ACTION_* values below.
 *  - [EXTRA_TECHNIQUE_ID]: technique id (e.g. "hong_sau", "silence").
 *  - [EXTRA_MINUTES]: suggested session length in minutes (Int).
 */
object DeepLinks {

    const val EXTRA_OPEN_ACTION = "open_action"
    const val EXTRA_TECHNIQUE_ID = "technique_id"
    const val EXTRA_MINUTES = "minutes"

    const val ACTION_HOME = "open_home"
    const val ACTION_HONGSAU_3MIN = "open_hongsau_3min"
    const val ACTION_SILENCE = "open_silence"
    const val ACTION_SIT_TOGETHER = "open_sit_together"
    const val ACTION_DIARY = "open_diary"
    const val ACTION_SESSION = "open_session"
    // v0.5.0 three-section IA (Breathe / Learn / Connect)
    const val ACTION_BREATHE = "open_breathe"
    const val ACTION_LEARN = "open_learn"
    const val ACTION_CONNECT = "open_connect"

    fun intent(
        context: Context,
        action: String,
        techniqueId: String? = null,
        minutes: Int? = null
    ): Intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(EXTRA_OPEN_ACTION, action)
        .apply {
            techniqueId?.let { putExtra(EXTRA_TECHNIQUE_ID, it) }
            minutes?.let { putExtra(EXTRA_MINUTES, it) }
        }

    fun hongSau3Min(context: Context): Intent =
        intent(context, ACTION_HONGSAU_3MIN, techniqueId = "hong_sau", minutes = 3)

    fun silence(context: Context): Intent =
        intent(context, ACTION_SILENCE, techniqueId = "silence")

    fun sitTogether(context: Context): Intent =
        intent(context, ACTION_SIT_TOGETHER)

    fun diary(context: Context): Intent =
        intent(context, ACTION_DIARY)

    fun session(context: Context, techniqueId: String?): Intent =
        intent(context, ACTION_SESSION, techniqueId = techniqueId)

    // ------------------------------------------------------- validation
    // Intent extras can be supplied by any app on the device, so the
    // UI must never trust them blindly: technique ids are checked
    // against the catalogue the app itself ships, and minutes are
    // clamped to the range the session UI supports.

    /**
     * Every technique id a deep link may legitimately name — derived
     * from the shipped catalogue itself, so it can never drift from
     * the techniques the app actually contains.
     */
    val KNOWN_TECHNIQUE_IDS: Set<String> by lazy {
        com.kriyabreathing.app.data.Techniques.guided.map { it.id }.toSet() +
            setOf(
                com.kriyabreathing.app.data.Techniques.silence.id,
                com.kriyabreathing.app.data.Techniques.longDeep.id
            )
    }

    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 120

    /**
     * Returns [raw] only when it names a technique this build ships;
     * null otherwise (callers route home). Pure and unit-tested.
     */
    fun sanitizedTechniqueId(raw: String?): String? =
        raw?.trim()?.lowercase()?.takeIf { it in KNOWN_TECHNIQUE_IDS }

    /** Clamps a requested session length into the supported range. */
    fun sanitizedMinutes(raw: Int, default: Int): Int =
        if (raw <= 0) default.coerceIn(MIN_MINUTES, MAX_MINUTES)
        else raw.coerceIn(MIN_MINUTES, MAX_MINUTES)
}
