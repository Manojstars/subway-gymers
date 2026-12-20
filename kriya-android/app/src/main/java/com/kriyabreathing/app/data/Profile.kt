package com.kriyabreathing.app.data

import org.json.JSONObject

/**
 * Practitioner profile (v0.5.0): what Kriyaba calls you, your age
 * band, and what brought you to Kriya. Collected once in the welcome
 * flow, stored only on this device (encrypted at rest — see
 * [Prefs.saveProfile]), editable in Settings → Profile, and erased
 * with account deletion / delete-all-data.
 *
 * Age is a band, never a birth date (privacy minimisation). The
 * under-18 band routes to DPDP-compliant handling: no account, no
 * Premium purchase, no data beyond local preferences — free practice
 * remains fully available. There is no fake consent flow; a parent
 * or guardian route is explained in words only.
 */
enum class AgeBand(val id: String, val label: String) {
    UNDER_18("under_18", "Under 18"),
    AGE_18_24("18_24", "18–24"),
    AGE_25_34("25_34", "25–34"),
    AGE_35_44("35_44", "35–44"),
    AGE_45_54("45_54", "45–54"),
    AGE_55_64("55_64", "55–64"),
    AGE_65_PLUS("65_plus", "65+"),
    UNSPECIFIED("unspecified", "Prefer not to say");

    companion object {
        fun fromId(id: String?): AgeBand =
            entries.firstOrNull { it.id == id } ?: UNSPECIFIED
    }
}

enum class Intention(val id: String, val label: String, val hint: String) {
    CALM_MIND("calm_mind", "Calm mind", "Settle a busy mind, one breath at a time."),
    DEEPER_MEDITATION("deeper_meditation", "Deeper meditation", "Go inward — stillness before technique."),
    LEARN_PATH("learn_path", "Learn the path", "Walk the Kriya path in order, with the lineage."),
    DAILY_DISCIPLINE("daily_discipline", "Daily discipline", "A steady daily sitting, kept gently.");

    companion object {
        fun fromId(id: String?): Intention? =
            entries.firstOrNull { it.id == id }
    }
}

/** How the app must treat this practitioner (DPDP age handling). */
enum class AgeGate {
    /** Adult (or age not stated): account + Premium available. */
    STANDARD,

    /** Under 18: free practice only; account/Premium need a parent
     *  or guardian. Nothing beyond local preferences is stored. */
    UNDER_18_RESTRICTED
}

data class UserProfile(
    /** What Kriyaba calls you. Blank = "prefer not to say". */
    val preferredName: String = "",
    val ageBand: AgeBand = AgeBand.UNSPECIFIED,
    val intention: Intention? = null,
    /** Google `sub` when signed in — the entitlement-identity seam. */
    val googleSub: String? = null,
    /** True once the welcome flow has been completed (or migrated). */
    val welcomeComplete: Boolean = false,
    /**
     * v0.7.4 "Breathe first": the practitioner skipped the welcome
     * questions to sit straight away. The welcome flow must not nag
     * on every launch; a gentle completion prompt lives on Breathe /
     * in Settings until the profile is saved there (which clears
     * this flag and sets [welcomeComplete]).
     */
    val profileDeferred: Boolean = false,
    val createdAtMillis: Long = 0L
) {
    val ageGate: AgeGate
        get() = if (ageBand == AgeBand.UNDER_18) AgeGate.UNDER_18_RESTRICTED
        else AgeGate.STANDARD

    /** Gentler defaults: shorter sits, energizing practices last. */
    val prefersGentle: Boolean
        get() = ageBand == AgeBand.AGE_55_64 ||
            ageBand == AgeBand.AGE_65_PLUS ||
            ageBand == AgeBand.UNDER_18

    val displayName: String get() = preferredName.trim()
}

/** JSON codec for [UserProfile] (stored encrypted; see Prefs). */
object ProfileCodec {

    fun encode(profile: UserProfile): String {
        val o = JSONObject()
        o.put("name", profile.preferredName)
        o.put("ageBand", profile.ageBand.id)
        o.put("intention", profile.intention?.id ?: "")
        o.put("googleSub", profile.googleSub ?: "")
        o.put("welcomeComplete", profile.welcomeComplete)
        o.put("profileDeferred", profile.profileDeferred)
        o.put("createdAt", profile.createdAtMillis)
        return o.toString()
    }

    /** Returns null for blank/corrupt input — never throws. */
    fun decode(raw: String?): UserProfile? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            UserProfile(
                preferredName = o.optString("name"),
                ageBand = AgeBand.fromId(o.optString("ageBand")),
                intention = Intention.fromId(o.optString("intention")),
                googleSub = o.optString("googleSub").ifBlank { null },
                welcomeComplete = o.optBoolean("welcomeComplete", false),
                profileDeferred = o.optBoolean("profileDeferred", false),
                createdAtMillis = o.optLong("createdAt", 0L)
            )
        }.getOrNull()
    }
}

/** What the first-run experience should do on this launch. */
enum class WelcomeDecision {
    /** Fresh install: full welcome flow (sign-in → name → age → intention). */
    SHOW_WELCOME,

    /** v0.4.x upgrade with practice history but no profile: show the
     *  name/age flow once, prefilled from the Google profile. */
    SHOW_MIGRATION,

    /** Profile exists: straight into Breathe. */
    SKIP
}

/** The four Breathe shelves (v0.5.0 IA). */
enum class BreatheCategory(val title: String, val subtitle: String) {
    FOUNDATIONS("Foundations", "Begin here — the breath learns you first"),
    ENERGIZING("Energizing", "Wake the body, move the prana"),
    DEEPENING("Deepening", "Inward practices for a steadier seat"),
    STILLNESS("Stillness", "Rest in the silence the breath opens")
}

object ProfileLogic {

    fun welcomeDecision(
        profile: UserProfile?,
        legacyOnboardingComplete: Boolean,
        totalSessions: Int
    ): WelcomeDecision = when {
        // Completed — or deferred via "Breathe first" (v0.7.4):
        // never re-gate the first breath behind the questions.
        profile != null && (profile.welcomeComplete || profile.profileDeferred) ->
            WelcomeDecision.SKIP
        profile != null -> WelcomeDecision.SHOW_MIGRATION
        legacyOnboardingComplete || totalSessions > 0 -> WelcomeDecision.SHOW_MIGRATION
        else -> WelcomeDecision.SHOW_WELCOME
    }

    /** "Good morning, Manu" — or without a name when none was given. */
    fun greeting(hourOfDay: Int, profile: UserProfile?): String {
        val base = when (hourOfDay) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Welcome"
        }
        val name = profile?.displayName.orEmpty()
        return if (name.isBlank()) base else "$base, $name"
    }

    /** "Welcome, Manu" for the end of the welcome flow. */
    fun welcomeLine(profile: UserProfile?): String {
        val name = profile?.displayName.orEmpty()
        return if (name.isBlank()) "Welcome" else "Welcome, $name"
    }

    fun categoryOf(techniqueId: String): BreatheCategory = when (techniqueId) {
        "hong_sau", "meditation_basics", "long_deep", "sitali",
        "sitkari", "segmented", "eight_stroke" -> BreatheCategory.FOUNDATIONS
        "breath_of_fire", "sat_kriya", "ego_eradicator", "utthan",
        "vipareeta_karani" -> BreatheCategory.ENERGIZING
        "shambhavi", "trataka", "silence" -> BreatheCategory.STILLNESS
        else -> BreatheCategory.DEEPENING
    }

    /** Shelf order follows the practitioner's intention; gentle
     *  profiles always meet Energizing last. */
    fun categoryOrder(profile: UserProfile?): List<BreatheCategory> {
        val base = when (profile?.intention) {
            Intention.CALM_MIND -> listOf(
                BreatheCategory.STILLNESS, BreatheCategory.FOUNDATIONS,
                BreatheCategory.DEEPENING, BreatheCategory.ENERGIZING
            )
            Intention.DEEPER_MEDITATION -> listOf(
                BreatheCategory.DEEPENING, BreatheCategory.STILLNESS,
                BreatheCategory.FOUNDATIONS, BreatheCategory.ENERGIZING
            )
            Intention.LEARN_PATH -> listOf(
                BreatheCategory.FOUNDATIONS, BreatheCategory.DEEPENING,
                BreatheCategory.STILLNESS, BreatheCategory.ENERGIZING
            )
            Intention.DAILY_DISCIPLINE -> listOf(
                BreatheCategory.FOUNDATIONS, BreatheCategory.ENERGIZING,
                BreatheCategory.STILLNESS, BreatheCategory.DEEPENING
            )
            null -> listOf(
                BreatheCategory.FOUNDATIONS, BreatheCategory.ENERGIZING,
                BreatheCategory.DEEPENING, BreatheCategory.STILLNESS
            )
        }
        return if (profile?.prefersGentle == true) {
            base.filter { it != BreatheCategory.ENERGIZING } + BreatheCategory.ENERGIZING
        } else base
    }

    /** Techniques of one shelf, ordered for this practitioner:
     *  gentle profiles see shorter, non-caution practices first. */
    fun orderedTechniques(
        techniques: List<Technique>,
        category: BreatheCategory,
        profile: UserProfile?
    ): List<Technique> {
        val inCategory = techniques.filter { categoryOf(it.id) == category }
        if (profile?.prefersGentle != true) return inCategory
        return inCategory.sortedWith(
            compareBy<Technique> { it.cautionGated }.thenBy { it.defaultMinutes }
        )
    }

    /** Gentler default length for 55+ and under-18 profiles. */
    fun defaultMinutesFor(technique: Technique, profile: UserProfile?): Int {
        if (profile?.prefersGentle != true) return technique.defaultMinutes
        val shortest = technique.minuteOptions.minOrNull() ?: technique.defaultMinutes
        return minOf(technique.defaultMinutes, maxOf(shortest, 3))
    }

    /**
     * The profile saved when a practitioner chooses "Breathe first,
     * tell Kriyaba later" on the welcome screen (v0.7.4): no name,
     * no age band (age stays [AgeBand.UNSPECIFIED] — never assumed
     * adult for account purposes beyond what already exists), no
     * intention. [googleSub] is kept only when an account already
     * exists; declaring under-18 later still signs it out.
     */
    fun deferredProfile(googleSub: String?, nowMillis: Long): UserProfile = UserProfile(
        preferredName = "",
        ageBand = AgeBand.UNSPECIFIED,
        intention = null,
        googleSub = googleSub,
        welcomeComplete = false,
        profileDeferred = true,
        createdAtMillis = nowMillis
    )

    /**
     * v0.7.4 de-duplicated "Sit now" row: a small curated set
     * (today's pick first, then the head of each shelf in the
     * practitioner's intention order) instead of repeating every
     * technique that the category shelves below already list.
     * Every technique stays reachable in its shelf; this row is
     * only a shortcut. Gentle profiles keep Energizing last via
     * [categoryOrder].
     */
    fun sitNowPicks(
        techniques: List<Technique>,
        profile: UserProfile?,
        todayTechniqueId: String? = null,
        count: Int = 6
    ): List<Technique> {
        val byId = techniques.associateBy { it.id }
        val picks = mutableListOf<Technique>()
        fun add(t: Technique?) {
            if (t != null && picks.none { it.id == t.id }) picks += t
        }
        add(todayTechniqueId?.let { byId[it] })
        add(byId[intentionPick(profile).first])
        for (category in categoryOrder(profile)) {
            add(orderedTechniques(techniques, category, profile).firstOrNull())
        }
        for (category in categoryOrder(profile)) {
            for (t in orderedTechniques(techniques, category, profile)) {
                if (picks.size >= count) break
                add(t)
            }
        }
        val chosen = picks.take(count)
        if (chosen.size < 2) return chosen
        // Keep today's pick first; the rest follow shelf order so a
        // gentle profile never meets Energizing mid-row.
        val order = categoryOrder(profile)
        val rest = chosen.drop(1).sortedBy { order.indexOf(categoryOf(it.id)) }
        return listOf(chosen.first()) + rest
    }

    /** The intention-shaped fallback pick for Today's Sitting. */
    fun intentionPick(profile: UserProfile?): Pair<String, Int> = when {
        profile?.prefersGentle == true -> "long_deep" to 5
        profile?.intention == Intention.CALM_MIND -> "sitali" to 5
        profile?.intention == Intention.DEEPER_MEDITATION -> "hong_sau" to 11
        profile?.intention == Intention.LEARN_PATH -> "hong_sau" to 5
        profile?.intention == Intention.DAILY_DISCIPLINE -> "eight_stroke" to 5
        else -> "hong_sau" to 5
    }
}

/**
 * The v0.5.0 information architecture: every route belongs to
 * exactly one of the three sections (or is a global surface —
 * session player, paywall, settings — reachable from all three).
 * [IaMappingTest] asserts total coverage so no v0.4.0 screen can
 * be dropped silently.
 */
enum class AppSection { BREATHE, LEARN, CONNECT, GLOBAL }

object IaMap {
    /** route name → section. Keys mirror MainActivity's Screen names. */
    val routes: Map<String, AppSection> = mapOf(
        // Breathe
        "Breathe" to AppSection.BREATHE,
        "Detail" to AppSection.BREATHE,
        "Caution" to AppSection.BREATHE,
        "Silence" to AppSection.BREATHE,
        "Routines" to AppSection.BREATHE,
        "Sankalpa" to AppSection.BREATHE,
        "Plan" to AppSection.BREATHE,
        "Info" to AppSection.BREATHE,
        // Learn
        "Learn" to AppSection.LEARN,
        "LessonDetail" to AppSection.LEARN,
        "TalkDetail" to AppSection.LEARN,
        "PostureClass" to AppSection.LEARN,
        "Calendar" to AppSection.LEARN,
        "AskKb" to AppSection.LEARN,
        // Kriya Talk (v0.6.0): shelf, conversation, player
        "KriyaTalkShelf" to AppSection.LEARN,
        "TalkWithKriyaba" to AppSection.LEARN,
        "KriyaTalkPlayer" to AppSection.LEARN,
        // Connect
        "Connect" to AppSection.CONNECT,
        "SitTogether" to AppSection.CONNECT,
        "Library" to AppSection.CONNECT,
        "Diary" to AppSection.CONNECT,
        "Stats" to AppSection.CONNECT,
        "Presence" to AppSection.CONNECT,
        // Global surfaces
        "Session" to AppSection.GLOBAL,
        "Complete" to AppSection.GLOBAL,
        "Paywall" to AppSection.GLOBAL,
        "Settings" to AppSection.GLOBAL,
        "Account" to AppSection.GLOBAL,
        "Welcome" to AppSection.GLOBAL
    )

    fun sectionOf(route: String): AppSection? = routes[route]
}
