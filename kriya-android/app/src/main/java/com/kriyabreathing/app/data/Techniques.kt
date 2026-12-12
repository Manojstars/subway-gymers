package com.kriyabreathing.app.data

import com.kriyabreathing.app.R

/** Which in-scene instrument a guided session shows over/around the figure. */
enum class Instrument {
    NONE, STAIRCASE, TRACKS, COUNT_RING, TRIPLE_ARC, PULSE_COUNTER, SAT_CHIPS, TIDE, MANTRA_HANDS
}

/** Which premium artwork a technique's session figure uses. */
enum class Artwork(val artRes: Int, val maskRes: Int) {
    FRONT(R.drawable.art_front, R.drawable.mask_front),
    SATKRIYA(R.drawable.art_satkriya, R.drawable.mask_satkriya),
    ANTARNAAD(R.drawable.art_antarnaad, R.drawable.mask_antarnaad)
}

/**
 * Anchor points inside an artwork, as fractions of its width/height —
 * where particles are born and glows are registered (Guiding Module v2).
 */
data class Anchors(
    val navel: Pair<Float, Float>,
    val heart: Pair<Float, Float>,
    val crown: Pair<Float, Float>,
    val fillBase: Float,   // y fraction where the gold fill starts (figure base)
    val fillTop: Float     // y fraction the fill can rise to (upper chest)
)

fun anchorsFor(art: Artwork): Anchors = when (art) {
    // Measured on Manu's square medallion artwork (2026-12-11):
    // crown of the head ~0.055, heart centre ~0.48, navel ~0.635,
    // lotus-cloth base ~0.93; fill rises to the upper chest ~0.38.
    Artwork.FRONT -> Anchors(
        navel = 0.50f to 0.635f, heart = 0.50f to 0.480f, crown = 0.50f to 0.100f,
        fillBase = 0.930f, fillTop = 0.380f
    )
    Artwork.SATKRIYA -> Anchors(
        navel = 0.50f to 0.628f, heart = 0.50f to 0.508f, crown = 0.50f to 0.045f,
        fillBase = 0.955f, fillTop = 0.455f
    )
    Artwork.ANTARNAAD -> Anchors(
        navel = 0.50f to 0.685f, heart = 0.50f to 0.543f, crown = 0.50f to 0.255f,
        fillBase = 0.925f, fillTop = 0.495f
    )
}

enum class Section(val title: String) {
    KUNDALINI("Kundalini Kriyas"),
    YOGANANDA("The Yogananda Path")
}

data class Technique(
    val id: String,
    val name: String,
    val section: Section,
    val difficulty: String,
    val tagline: String,
    val pattern: String,               // one-paragraph pattern summary for the detail screen
    val artwork: Artwork,
    val instrument: Instrument,
    val cautionGated: Boolean = false,
    val defaultMinutes: Int,
    val minuteOptions: List<Int>,
    val paleBackground: Boolean = false
)

data class InfoEntry(
    val id: String,
    val name: String,
    val whatItIs: String,
    val whyNotGuided: String,
    val howToLearn: String
)

/**
 * Subscription gate (UI only in v0.1.0 — no billing integrated yet).
 * Free set per product decision: 8 Stroke, Sitali, Hong-Sau.
 * When RevenueCat / Play Billing lands, flip [premiumUnlocked] from the
 * entitlement check in this one place; nothing else needs restructuring.
 */
object PremiumGate {
    @Volatile var premiumUnlocked: Boolean = false
    val freeIds = setOf("eight_stroke", "sitali", "hong_sau")
    fun isLocked(t: Technique): Boolean = t.id !in freeIds && !premiumUnlocked
}

object Techniques {

    val guided: List<Technique> = listOf(
        Technique(
            id = "sitali", name = "Sitali Pranayama", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "The cooling breath — counted, not timed",
            pattern = "Curl your tongue into a tube and sip the air in through it; " +
                "close the mouth and breathe out through the nose. Practised as counted " +
                "breaths: 26 to begin. If you can't curl your tongue, use the Sitkari " +
                "version — sip through gently clenched teeth.",
            artwork = Artwork.FRONT, instrument = Instrument.COUNT_RING,
            defaultMinutes = 3, minuteOptions = listOf(3)
        ),
        Technique(
            id = "segmented", name = "Segmented Breath 4:4", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "Equal strokes in, equal strokes out",
            pattern = "Breathe in through the nose in 4 equal strokes with a tiny pause " +
                "between each, then out in 4 equal strokes. Ratios from the KRI manual: " +
                "4:4 for clarity, 8:8 for calm, 4 in : 8 out for letting go.",
            artwork = Artwork.FRONT, instrument = Instrument.TRACKS,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 11)
        ),
        Technique(
            id = "eight_stroke", name = "Eight Stroke Breath", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "Eight strokes in, one long breath out",
            pattern = "Inhale through the nose in 8 equal strokes, filling the lungs " +
                "step by step, then exhale in one deep, powerful stroke. Taught for " +
                "energy and stress release. Start with 3–7 minutes; the traditional " +
                "practice is 11.",
            artwork = Artwork.FRONT, instrument = Instrument.STAIRCASE,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 7, 11)
        ),
        Technique(
            id = "antar_naad", name = "Antar Naad Meditation", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "The full-moon mantra meditation",
            pattern = "A mantra-and-mudra meditation — no breath counting; your breath " +
                "stays natural. Palms together at the navel rise on SA RE SA SA and open " +
                "like a lotus at the brow on SA RANG, then float back down on " +
                "HAR RE HAR HAR. The practice Imagine Yoga Academy never skips on a full moon.",
            artwork = Artwork.ANTARNAAD, instrument = Instrument.MANTRA_HANDS,
            defaultMinutes = 11, minuteOptions = listOf(11, 31), paleBackground = true
        ),
        Technique(
            id = "sat_kriya", name = "Sat Kriya", section = Section.KUNDALINI,
            difficulty = "Beginner–Intermediate", tagline = "The essential Kundalini practice",
            pattern = "Kneel on your heels in Rock Pose, arms overhead, fingers interlaced " +
                "with the index fingers pointing up. Chant SAT as you pull the navel in " +
                "and up, NAAM as you release — about 8 chants per 10 seconds. Rest " +
                "afterwards for at least as long as you practised.",
            artwork = Artwork.SATKRIYA, instrument = Instrument.SAT_CHIPS,
            cautionGated = true,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 11), paleBackground = true
        ),
        Technique(
            id = "one_minute", name = "One-Minute Breath", section = Section.KUNDALINI,
            difficulty = "Graded", tagline = "One breath per minute — built up in levels",
            pattern = "The advanced benchmark breath: 20 seconds in, 20 held, 20 out. " +
                "Nobody starts there — build up through the levels: 5-5-5, 10-10-10, " +
                "15-15-15, then the full 20-20-20. The hold must always feel soft; " +
                "release it any time.",
            artwork = Artwork.FRONT, instrument = Instrument.TRIPLE_ARC,
            defaultMinutes = 5, minuteOptions = listOf(3, 5, 11), paleBackground = true
        ),
        Technique(
            id = "come_back", name = "Come Back to Yourself", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "Come back to yourself — four breaths a minute",
            pattern = "From Imagine Yoga Academy's Come Back to Yourself series — for " +
                "the moment a comment lands wrong, or an old thought surfaces out of " +
                "nowhere. Sit tall, gaze at the tip of your nose, hands at the centre " +
                "of your chest: thumb tips touching, each fingertip touching its match, " +
                "a little space between the palms. Inhale 5 seconds, hold 5, exhale 5. " +
                "Start with a few rounds and add more day by day. If you are pregnant " +
                "or have a heart or blood-pressure condition, skip the hold — use the " +
                "no-hold version (5 in · 5 out) — or check with your doctor first.",
            artwork = Artwork.FRONT, instrument = Instrument.TRIPLE_ARC,
            cautionGated = true,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 7, 11)
        ),
        Technique(
            id = "breath_of_fire", name = "Breath of Fire", section = Section.KUNDALINI,
            difficulty = "Intermediate", tagline = "Powered from the navel — equal in, equal out",
            pattern = "Rapid, even, continuous breathing through the nose, driven by the " +
                "navel: it pulls in and up on the exhale and releases on the inhale. " +
                "Beginners start at 1 cycle per second, in rounds with rests. When in " +
                "doubt, 3HO itself advises Long Deep Breathing instead.",
            artwork = Artwork.FRONT, instrument = Instrument.PULSE_COUNTER,
            cautionGated = true,
            defaultMinutes = 5, minuteOptions = listOf(5)
        ),
        Technique(
            id = "hong_sau", name = "Hong-Sau", section = Section.YOGANANDA,
            difficulty = "Beginner", tagline = "The app follows your breath — never the reverse",
            pattern = "The concentration technique of the Yogananda path. Do not control " +
                "the breath at all: watch its natural flow, mentally chanting Hong as it " +
                "flows in and Sau as it flows out. The app first learns your own rhythm " +
                "from three taps, then simply keeps you company at your pace.",
            artwork = Artwork.FRONT, instrument = Instrument.TIDE,
            defaultMinutes = 10, minuteOptions = listOf(10, 15, 20), paleBackground = true
        )
    )

    fun guidedById(id: String): Technique = guided.first { it.id == id }

    /** Sit in Silence — silent Dhyana with Babaji (panel selection). Free, always. */
    val silence = Technique(
        id = "silence", name = "Sit in Silence", section = Section.YOGANANDA,
        difficulty = "All levels", tagline = "Silent Dhyana — sit with Babaji",
        pattern = "No counting, no mantra, no control of the breath. Sit tall, " +
            "let the breath flow naturally, and rest your attention gently at " +
            "the point between the eyebrows. When the mind wanders, return " +
            "gently — that returning is the practice. A bowl marks the " +
            "threshold of silence, and another brings you back.",
        artwork = Artwork.FRONT, instrument = Instrument.NONE,
        defaultMinutes = 10, minuteOptions = listOf(5, 10, 15, 20, 30, 45, 60),
        paleBackground = true
    )

    fun byIdOrSilence(id: String): Technique =
        if (id == "silence") silence else guidedById(id)

    /**
     * Posture & preparation card shown before every technique (panel
     * selection): the shared foundation, then the technique's own specifics.
     */
    fun postureFor(t: Technique): List<String> {
        val shared = listOf(
            "Sit tall with the spine straight but not rigid — on a chair with feet flat, or cross-legged on a cushion.",
            "Chin very slightly tucked, shoulders soft and dropped, chest open.",
            "Hands rest in the lap, palms up or down, or in the technique's mudra where one is given.",
            "The no-hold kindness: skip any breath hold if you are pregnant, have high blood pressure or a heart condition, or feel dizzy — simply breathe normally and continue."
        )
        val specific = when (t.id) {
            "sitali" -> listOf(
                "Curl the tongue into a tube if you can; if not, use Sitkari — sip through gently clenched teeth.",
                "Keep the sip slow and cool; never gasp."
            )
            "eight_stroke", "segmented" -> listOf(
                "Breathe only through the nose; the strokes are equal and unforced, like climbing steps."
            )
            "antar_naad" -> listOf(
                "Palms together at the navel to begin; let the shoulders stay soft as the hands rise and open."
            )
            "sat_kriya" -> listOf(
                "Rock Pose: sit on your heels, cushion under the ankles or between the heels if the knees complain.",
                "Arms overhead hugging the ears, fingers interlaced, index fingers pointing up.",
                "Avoid strong navel pumping during pregnancy; gentler pull with high blood pressure."
            )
            "one_minute" -> listOf(
                "The hold must always feel soft — release it early the moment it strains.",
                "Begin at Level 1; move up only after a week of comfortable practice."
            )
            "come_back" -> listOf(
                "Hands at the centre of the chest: thumb tips touching, each fingertip touching its match, a little space between the palms.",
                "Gaze rests at the tip of the nose; use the no-hold version whenever the hold is not right for you."
            )
            "breath_of_fire" -> listOf(
                "The navel drives the breath: it pulls in and up on the exhale, releases on the inhale. Equal in, equal out, no pauses.",
                "Avoid during pregnancy and menstruation; stop at once if dizzy."
            )
            "hong_sau" -> listOf(
                "Eyes closed, gaze gently lifted to the point between the eyebrows.",
                "Do not control the breath at all — watch it as you would watch a river."
            )
            "silence" -> listOf(
                "Eyes closed, gaze resting between the eyebrows; the breath is left completely natural."
            )
            else -> emptyList()
        }
        return shared + specific
    }

    /** The swap 3HO itself recommends when Breath of Fire isn't right for you. */
    val longDeep = Technique(
        id = "long_deep", name = "Long Deep Breathing", section = Section.KUNDALINI,
        difficulty = "Beginner", tagline = "The gentle alternative to Breath of Fire",
        pattern = "Slow, deep breathing through the nose — in for 4, out for 6.",
        artwork = Artwork.FRONT, instrument = Instrument.NONE,
        defaultMinutes = 3, minuteOptions = listOf(3)
    )

    val infoEntries: List<InfoEntry> = listOf(
        InfoEntry(
            id = "aum", name = "Aum Technique",
            whatItIs = "The third technique of the Yogananda path, practised after " +
                "Energization and Hong-Sau are established: listening for the inner Aum " +
                "sound — described publicly as heard first in the right ear, then in " +
                "both ears, then throughout the body.",
            whyNotGuided = "Ananda — the most open publisher in this lineage — explicitly " +
                "declines to publish the how-to, saying it is best learned from a " +
                "qualified instructor in person. If the lineage's own teachers won't " +
                "print the steps, this app won't invent them.",
            howToLearn = "Through the SRF/YSS Lessons path, or Ananda's Kriya preparation courses."
        ),
        InfoEntry(
            id = "kriya_pranayama", name = "Kriya Pranayama",
            whatItIs = "The central technique of the path — an advanced Raja Yoga " +
                "pranayama said to revolve the life current up and down the spine, " +
                "transmitted Babaji → Lahiri Mahasaya → Sri Yukteswar → Yogananda.",
            whyNotGuided = "It is initiation-only by the tradition's explicit, published " +
                "rule: SRF gives it to Lessons students who apply after a preliminary " +
                "period of study and practice. Leaked third-party manuals exist online; " +
                "they were deliberately not used here and will never become app content.",
            howToLearn = "SRF/YSS Lessons, then application for Kriya initiation " +
                "(about 8 months of Lessons study, per YSS)."
        ),
        InfoEntry(
            id = "mahamudra", name = "Mahamudra",
            whatItIs = "A posture-and-bandha practice taught inside the path — students " +
                "learn it alongside the Aum Technique, after discipleship, before Kriya " +
                "initiation.",
            whyNotGuided = "It is lineage-gated teaching, and third-party descriptions " +
                "mix hatha-style versions that vary by school — there is no single " +
                "public authoritative pattern to guide from.",
            howToLearn = "Within SRF/Ananda Kriya preparation, from a teacher."
        ),
        InfoEntry(
            id = "navi_kriya", name = "Navi Kriya",
            whatItIs = "A navel-centre practice of the Kriya path involving repeated Om " +
                "chanting focused at the navel, with the breath left natural and " +
                "uncontrolled — explicitly not synchronised with the chanting.",
            whyNotGuided = "It is a pillar of initiation practice, and even the published " +
                "counts conflict between sources. Guiding it would mean teaching an " +
                "initiation technique from contested secondary numbers.",
            howToLearn = "Through the Kriya initiation path (SRF/YSS, Ananda)."
        ),
        InfoEntry(
            id = "jyoti_mudra", name = "Jyoti Mudra",
            whatItIs = "“Jyoti” means inner light. Yogananda's preferred name for Yoni " +
                "Mudra: sealing the senses with the fingers, with an upward gaze, to " +
                "perceive inner light and the Om sound after Kriya practice.",
            whyNotGuided = "An initiation-context practice involving pressure at the " +
                "eyes and, in some forms, breath retention — never a beginner " +
                "screen-guided entry, independent of the access question.",
            howToLearn = "Within the Kriya path, from a teacher."
        )
    )

    fun infoById(id: String): InfoEntry = infoEntries.first { it.id == id }
}
