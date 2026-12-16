package com.kriyabreathing.app.billing

import android.content.Context
import com.kriyabreathing.app.BuildConfig
import com.kriyabreathing.app.data.PremiumGate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Adapter between the billing slice and the existing one-place gate
 * (data/PremiumGate, which this slice must not edit).
 *
 * Parent integration (see launch/BILLING-INTEGRATION.md):
 *  1. In MainActivity.onCreate, BEFORE setContent:
 *       PremiumAccess.syncPremiumGate(this)
 *     so the first composition already knows the cached entitlement.
 *  2. After creating BillingManager:
 *       PremiumAccess.bind(billingManager.entitlement, scope)
 *     so every entitlement change flips PremiumGate.premiumUnlocked.
 *  3. billingManager.start() — auto-restores purchases on launch.
 *
 * Nothing else in the app changes: PremiumGate.isLocked() keeps
 * working exactly as before, now driven by real entitlement.
 */
object PremiumAccess {

    /**
     * Synchronous premium check from the on-device cache.
     *
     * Debug builds only: a developer/reviewer preview flag (set from
     * Settings in debug builds) also counts as premium so Premium
     * screens can be exercised and screenshot-tested without Play
     * products. [BuildConfig.DEBUG] is false in every release build,
     * so a shipped build can never honour this flag — production
     * Premium comes only from Play purchases (licence testers use
     * Play test purchases; see launch/REVIEWER-ACCESS.md).
     */
    fun isPremium(context: Context): Boolean =
        com.kriyabreathing.app.data.PremiumConfig.effectivePremium(
            entitlementPremium = EntitlementCache.read(context).isPremium ||
                debugPreviewEnabled(context)
        )

    /** True only in debug builds with the preview flag set. */
    fun debugPreviewEnabled(context: Context): Boolean =
        BuildConfig.DEBUG && EntitlementCache.debugPreview(context)

    /** Debug-only preview toggle (no-op in release builds). */
    fun setDebugPreview(context: Context, on: Boolean) {
        if (!BuildConfig.DEBUG) return
        EntitlementCache.setDebugPreview(context, on)
        PremiumGate.premiumUnlocked = isPremium(context)
    }

    /** Pushes the cached entitlement into PremiumGate (call pre-composition). */
    fun syncPremiumGate(context: Context) {
        PremiumGate.premiumUnlocked = isPremium(context)
    }

    /** Keeps PremiumGate in step with live entitlement changes. */
    fun bind(entitlement: StateFlow<Entitlement>, scope: CoroutineScope) {
        scope.launch {
            entitlement.collect { PremiumGate.premiumUnlocked = it.isPremium }
        }
    }

    // ------------------------------------------------------- free tier
    // Panel red line: the daily sitting is never gated. These rules are
    // the single source the UI slices consult; PremiumGate.freeIds
    // remains the technique-level authority and must stay in sync.

    /** Techniques free forever, at all lengths (mirrors PremiumGate.freeIds). */
    val FREE_TECHNIQUE_IDS: Set<String> = PremiumGate.freeIds

    /** Features that are always free, premium or not. */
    enum class AlwaysFree {
        DAILY_SITTING,          // Today's Sitting + Sit in Silence timer (5–60 min)
        DAILY_QUOTE,
        DIARY,                  // spiritual diary + 7-day average
        LEARN_STAGE_1,
        PRESENCE_REMINDERS,
        SIT_TOGETHER,           // synchronized group sits
        MORNING_ROUTINE,        // one curated Morning routine
        FREE_TECHNIQUES         // 8 Stroke, Sitali, Hong-Sau
    }

    /** Depth that Premium sells (Judge 3 split). */
    enum class PremiumFeature {
        FULL_TECHNIQUE_LIBRARY, // Sat Kriya, Breath of Fire, One-Minute Breath levels, 31-min Antar Naad…
        LEARN_STAGES_2_TO_4,
        FULL_TALKS_LIBRARY,
        UNLIMITED_ROUTINES,     // + Evening routine
        THEMED_SIT_PACKS,
        OFFLINE_TALK_DOWNLOADS,
        HINDI_VOICE_PACK,
        SACRED_CALENDAR_DEPTH
    }

    fun techniqueRequiresPremium(techniqueId: String, isPremium: Boolean): Boolean =
        com.kriyabreathing.app.data.PremiumConfig.ENABLED &&
            techniqueId !in FREE_TECHNIQUE_IDS && !isPremium

    fun featureRequiresPremium(feature: PremiumFeature, isPremium: Boolean): Boolean =
        com.kriyabreathing.app.data.PremiumConfig.ENABLED && !isPremium

    // ------------------------------------------------- Sat Kriya taste
    // Judge 3: one free "first Sat Kriya" taste session so monthly-
    // curious users feel Premium before paying. The UI slice decides
    // when to offer it (never mid-sit, always dismissible); this helper
    // owns the eligibility rule and the used-flag.

    const val SAT_KRIYA_ID: String = "sat_kriya"

    /** True when the one-time free Sat Kriya taste may be offered. */
    fun canUseSatKriyaTaste(context: Context): Boolean =
        com.kriyabreathing.app.data.PremiumConfig.ENABLED &&
            !isPremium(context) && !EntitlementCache.satKriyaTasteUsed(context)

    /** Call when the taste session actually starts (not when offered). */
    fun markSatKriyaTasteUsed(context: Context) {
        EntitlementCache.markSatKriyaTasteUsed(context)
    }

    /**
     * Gate check for starting a technique, taste included:
     * returns true when the session may start without the paywall.
     * Starting Sat Kriya via the taste must be followed by
     * [markSatKriyaTasteUsed] from the UI slice.
     */
    fun canStartTechnique(context: Context, techniqueId: String): Boolean = when {
        !techniqueRequiresPremium(techniqueId, isPremium(context)) -> true
        techniqueId == SAT_KRIYA_ID && canUseSatKriyaTaste(context) -> true
        else -> false
    }
}
