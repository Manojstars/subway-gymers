package com.kriyabreathing.app.data

import com.kriyabreathing.app.R

/** Which in-scene instrument a guided session shows over/around the figure. */
enum class Instrument {
    NONE, STAIRCASE, TRACKS, COUNT_RING, TRIPLE_ARC, PULSE_COUNTER, SAT_CHIPS, TIDE, MANTRA_HANDS
}

/**
 * Which artwork a technique's session figure / card / detail uses.
 *
 * v0.8.0 visual upgrade: the ultra-realistic master set (Babaji hero,
 * inhale/exhale crossfade pair, close-up, cave, spine-of-light), a
 * pose render per pose technique, and three scene renders join the
 * earlier artwork. [maskRes] is the silhouette mask the glow is
 * clipped to; only the pre-v0.8.0 tall/front art has one — the new
 * square renders carry their own light, so their glow is a soft
 * unclipped radial (null mask). [aspect] is width/height of the
 * bundled render, so the figure box never distorts it.
 */
enum class Artwork(
    val artRes: Int,
    val maskRes: Int? = null,
    val aspect: Float = 1f,
    /** Face focal point as a fraction of the render (v0.8.2,
     *  measured on the bundled artwork). Crop placements bias
     *  toward it so the face stays in the upper third and is
     *  never the part a wide banner cuts off. */
    val focalX: Float = 0.5f,
    val focalY: Float = 0.20f
) {
    // Earlier artwork (kept: medallion, share card, caution, library).
    FRONT(R.drawable.art_front, R.drawable.mask_front, focalY = 0.25f),
    SATKRIYA(R.drawable.art_satkriya, R.drawable.mask_satkriya, 0.5f, focalY = 0.30f),
    ANTARNAAD(R.drawable.art_antarnaad, R.drawable.mask_antarnaad, 0.5f, focalY = 0.34f),
    EGOERADICATOR(R.drawable.art_egoeradicator, R.drawable.mask_egoeradicator, focalY = 0.19f),
    GOLDEN(R.drawable.art_kriyaba_golden, aspect = 0.8f, focalY = 0.22f),
    CLASSIC(R.drawable.art_classic, focalY = 0.24f),
    CALM(R.drawable.art_calm, focalY = 0.25f),
    PEAK(R.drawable.art_peak, focalY = 0.25f),
    // v0.8.0 Babaji master set.
    BABAJI_HERO(R.drawable.art_babaji_hero, focalY = 0.17f),
    BABAJI_INHALE(R.drawable.art_babaji_inhale, focalY = 0.17f),
    BABAJI_EXHALE(R.drawable.art_babaji_exhale, focalY = 0.17f),
    BABAJI_CLOSEUP(R.drawable.art_babaji_closeup, focalY = 0.30f),
    BABAJI_CAVE(R.drawable.art_babaji_cave, focalX = 0.36f, focalY = 0.38f),
    BABAJI_SPINE(R.drawable.art_babaji_spine, focalX = 0.66f, focalY = 0.17f),
    // v0.8.0 pose renders. POSE_NADI / POSE_BHRAMARI have no guided
    // technique yet (no alternate-nostril or bhramari session exists);
    // they are registered so the asset is addressable when one lands,
    // and are deliberately mapped to nothing today.
    POSE_SATKRIYA(R.drawable.art_pose_satkriya, focalY = 0.30f),
    POSE_ANTARNAAD(R.drawable.art_pose_antarnaad, focalY = 0.19f),
    POSE_KIRTAN(R.drawable.art_pose_kirtan, focalY = 0.18f),
    POSE_NADI(R.drawable.art_pose_nadi, focalY = 0.18f),
    POSE_BHRAMARI(R.drawable.art_pose_bhramari, focalY = 0.18f),
    POSE_SITALI(R.drawable.art_pose_sitali, focalY = 0.18f),
    POSE_SITKARI(R.drawable.art_pose_sitkari, focalY = 0.18f),
    POSE_SHAMBHAVI(R.drawable.art_pose_shambhavi, focalY = 0.17f),
    POSE_TRATAKA(R.drawable.art_pose_trataka, focalY = 0.17f),
    POSE_VIPAREETA(R.drawable.art_pose_vipareeta, focalX = 0.30f, focalY = 0.72f),
    POSE_PALMSUP(R.drawable.art_pose_palmsup, focalY = 0.17f),
    POSE_ENERGIZATION(R.drawable.art_pose_energization, focalY = 0.17f),
    // v0.8.0 scene renders (screen headers, never session figures).
    SCENE_SITTOGETHER(R.drawable.art_scene_sittogether, focalY = 0.34f),
    SCENE_DIARY(R.drawable.art_scene_diary, focalX = 0.73f, focalY = 0.27f),
    SCENE_LEARN(R.drawable.art_scene_learn, focalX = 0.25f, focalY = 0.21f)
}

/**
 * Anchor points inside an artwork, as fractions of its width/height —
 * where particles are born and glows are registered (Guiding Module v2).
 */
data class Anchors(
    val navel: Pair<Float, Float>,
    val heart: Pair<Float, Float>,
    val crown: Pair<Float, Float>,
    /** Where the breath enters/leaves — air motes stream to and from here (v0.3.0). */
    val nose: Pair<Float, Float>,
    val fillBase: Float,   // legacy gold-fill anchors (v0.2.0); the breathing figure no longer fills
    val fillTop: Float
)

fun anchorsFor(art: Artwork): Anchors = when (art) {
    // Re-measured on the v0.4.0 artwork (2026-12-13) with overlay
    // verification (artwork-v040/final/debug_*_anchors.png):
    // FRONT re-measured 2026-12-13 after panel-iteration artwork:
    // crown 0.157, nose 0.251, heart-light 0.470, navel 0.624.
    Artwork.FRONT -> Anchors(
        navel = 0.50f to 0.624f, heart = 0.497f to 0.470f, crown = 0.50f to 0.157f,
        nose = 0.50f to 0.251f,
        fillBase = 0.860f, fillTop = 0.370f
    )
    Artwork.SATKRIYA -> Anchors(
        navel = 0.50f to 0.648f, heart = 0.50f to 0.505f, crown = 0.50f to 0.057f,
        nose = 0.50f to 0.367f,
        fillBase = 0.940f, fillTop = 0.430f
    )
    // v0.8.2 re-measured on the bundled renders (grid overlay):
    // the v0.8.0 centred estimates sat ~0.15 of the frame too low,
    // so glow/motes registered on the belly instead of the heart.
    Artwork.EGOERADICATOR -> Anchors(
        navel = 0.50f to 0.56f, heart = 0.50f to 0.40f, crown = 0.50f to 0.08f,
        nose = 0.50f to 0.19f,
        fillBase = 0.92f, fillTop = 0.35f
    )
    Artwork.ANTARNAAD -> Anchors(
        navel = 0.50f to 0.620f, heart = 0.50f to 0.500f, crown = 0.50f to 0.275f,
        nose = 0.50f to 0.345f,
        fillBase = 0.812f, fillTop = 0.440f
    )
    // Seated square renders: crown ~0.05, nose ~0.17, heart-light
    // ~0.37, navel ~0.54 (hero/inhale/exhale and the seated poses).
    Artwork.BABAJI_HERO, Artwork.BABAJI_INHALE, Artwork.BABAJI_EXHALE,
    Artwork.POSE_PALMSUP, Artwork.POSE_SHAMBHAVI, Artwork.POSE_TRATAKA -> Anchors(
        navel = 0.50f to 0.54f, heart = 0.50f to 0.37f, crown = 0.50f to 0.05f,
        nose = 0.50f to 0.17f,
        fillBase = 0.90f, fillTop = 0.30f
    )
    Artwork.POSE_KIRTAN, Artwork.POSE_NADI, Artwork.POSE_BHRAMARI,
    Artwork.POSE_SITALI, Artwork.POSE_SITKARI -> Anchors(
        navel = 0.50f to 0.55f, heart = 0.50f to 0.39f, crown = 0.50f to 0.06f,
        nose = 0.50f to 0.18f,
        fillBase = 0.90f, fillTop = 0.32f
    )
    // Hands to the face: heart-light sits a little lower.
    Artwork.POSE_ANTARNAAD -> Anchors(
        navel = 0.50f to 0.56f, heart = 0.50f to 0.42f, crown = 0.50f to 0.07f,
        nose = 0.50f to 0.19f,
        fillBase = 0.90f, fillTop = 0.34f
    )
    // Arms overhead: the whole figure sits lower in frame.
    Artwork.POSE_SATKRIYA -> Anchors(
        navel = 0.50f to 0.59f, heart = 0.50f to 0.45f, crown = 0.50f to 0.23f,
        nose = 0.50f to 0.31f,
        fillBase = 0.92f, fillTop = 0.38f
    )
    // Standing figure: heart/navel higher than the seated poses.
    Artwork.POSE_ENERGIZATION -> Anchors(
        navel = 0.50f to 0.43f, heart = 0.50f to 0.31f, crown = 0.50f to 0.09f,
        nose = 0.50f to 0.17f,
        fillBase = 0.95f, fillTop = 0.26f
    )
    // Profile spine-of-light: figure right of centre.
    Artwork.BABAJI_SPINE -> Anchors(
        navel = 0.68f to 0.54f, heart = 0.68f to 0.37f, crown = 0.68f to 0.04f,
        nose = 0.63f to 0.16f,
        fillBase = 0.90f, fillTop = 0.30f
    )
    // Inverted pose: head low-left, heart mid-frame.
    Artwork.POSE_VIPAREETA -> Anchors(
        navel = 0.52f to 0.70f, heart = 0.38f to 0.72f, crown = 0.18f to 0.72f,
        nose = 0.24f to 0.74f,
        fillBase = 0.85f, fillTop = 0.60f
    )
    // Close-up: face fills the frame, chest at the bottom edge.
    Artwork.BABAJI_CLOSEUP -> Anchors(
        navel = 0.50f to 0.95f, heart = 0.50f to 0.80f, crown = 0.50f to 0.05f,
        nose = 0.50f to 0.30f,
        fillBase = 0.98f, fillTop = 0.70f
    )
    // Cave emblem: figure left-of-centre, smaller in frame.
    Artwork.BABAJI_CAVE -> Anchors(
        navel = 0.36f to 0.62f, heart = 0.36f to 0.52f, crown = 0.36f to 0.31f,
        nose = 0.36f to 0.38f,
        fillBase = 0.85f, fillTop = 0.45f
    )
    // Scene renders (headers, never breathing figures).
    Artwork.SCENE_SITTOGETHER -> Anchors(
        navel = 0.50f to 0.58f, heart = 0.50f to 0.47f, crown = 0.50f to 0.27f,
        nose = 0.50f to 0.34f,
        fillBase = 0.85f, fillTop = 0.40f
    )
    Artwork.SCENE_DIARY -> Anchors(
        navel = 0.73f to 0.58f, heart = 0.73f to 0.44f, crown = 0.73f to 0.18f,
        nose = 0.71f to 0.27f,
        fillBase = 0.88f, fillTop = 0.38f
    )
    Artwork.SCENE_LEARN -> Anchors(
        navel = 0.25f to 0.52f, heart = 0.25f to 0.37f, crown = 0.25f to 0.13f,
        nose = 0.25f to 0.21f,
        fillBase = 0.85f, fillTop = 0.32f
    )
    // Earlier medallion art (front measured separately above).
    Artwork.GOLDEN -> Anchors(
        navel = 0.50f to 0.52f, heart = 0.50f to 0.38f, crown = 0.50f to 0.13f,
        nose = 0.50f to 0.22f,
        fillBase = 0.90f, fillTop = 0.32f
    )
    Artwork.CLASSIC, Artwork.CALM, Artwork.PEAK -> Anchors(
        navel = 0.50f to 0.58f, heart = 0.50f to 0.42f, crown = 0.50f to 0.12f,
        nose = 0.50f to 0.25f,
        fillBase = 0.90f, fillTop = 0.35f
    )
}

enum class Section(val title: String) {
    KUNDALINI("Kundalini Kriyas"),
    YOGANANDA("The Yogananda Path"),
    SATYANANDA("Satyananda Kriyas"),
    CLASSICAL("Classical Hatha"),
    LAHIRI("Lahiri Tradition")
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
    val paleBackground: Boolean = false,
    /** PUBLIC-DETAILED | PUBLIC-DESCRIBED | INITIATION-ONLY (guided = PUBLIC-DETAILED only). */
    val accessTag: String = "PUBLIC-DETAILED",
    /** Knowledge Base file this session was produced from. */
    val kbSource: String = "",
    /** Published sources behind the session pattern. */
    val citations: List<String> = emptyList(),
    /** Technique-specific posture/safety lines (in addition to postureFor's shared card). */
    val postureNotes: List<String> = emptyList(),
    /** How the session scales (Short/Standard/Long) in one line. */
    val scalingNote: String = "",
    /** Lineage label shown on the detail screen (authenticity ledger, v0.7.5). */
    val lineage: String = "",
    /** Evidence tier A–E (ledger): A classical text · B living-lineage publication ·
     *  C KB excerpt only · D modern secondary author · E nothing (explicitly labelled). */
    val evidenceTier: String = ""
) {
    /** Lineage with provenance fallback for the Kotlin-bundled records. */
    val lineageLabel: String get() = lineage.ifBlank { TechniqueProvenance.lineageOf(id, section) }
    val evidenceTierLabel: String get() = evidenceTier.ifBlank { TechniqueProvenance.tierOf(id) }
    val kbSourceLabel: String get() = kbSource.ifBlank { TechniqueProvenance.kbSourceOf(id) }
    val citationsLabel: List<String> get() = citations.ifEmpty { TechniqueProvenance.citationsOf(id) }
}

/**
 * Authenticity-ledger provenance (v0.7.5): every guided technique carries a
 * lineage label, an evidence tier and a source — or an explicit
 * "unstructured / no single source" label (Sit in Silence, tier E).
 * techniques.json carries the same fields; this map covers the
 * Kotlin-bundled fallback records (incl. silence + long_deep).
 */
object TechniqueProvenance {
    private data class Entry(val lineage: String, val tier: String, val kb: String, val cites: List<String>)
    private val entries: Map<String, Entry> = mapOf(
        "sitali" to Entry("Kundalini Yoga (3HO/KRI)", "B", "techniques/kundalini-3ho/sitali-pranayama.md", listOf("3HO, 'Pranayam: A Complete Guide to Yogic Breathing' (3ho.org)", "Praana, Praanee, Praanayam (KRI, 2006)")),
        "segmented" to Entry("Kundalini Yoga (KRI)", "B", "techniques/kundalini-3ho/segmented-breath.md", listOf("Praana, Praanee, Praanayam (KRI, 2006) — segmented-breath ratio table; advanced ratios 8:4 and 4:1 withheld in this app")),
        "eight_stroke" to Entry("Kundalini Yoga (KRI)", "B", "techniques/kundalini-3ho/eight-stroke-breath.md", listOf("Praana, Praanee, Praanayam (KRI, 2006) — the book whose finishing sequence holds 15–20 seconds with shoulder rolls", "Eight-Stroke Breath lineage sheet (Yogi Bhajan excerpt)")),
        "antar_naad" to Entry("Kundalini Yoga (as taught by Imagine Yoga Academy)", "C", "techniques/kundalini-3ho/antar-naad.md", listOf("As taught by Imagine Yoga Academy (full-moon teaching; weakest provenance in the app — no KRI manual source found)")),
        "sat_kriya" to Entry("Kundalini Yoga (3HO/KRI)", "B", "techniques/kundalini-3ho/sat-kriya.md", listOf("3HO / KRI Sadhana Guidelines — Sat Kriya (about 8 chants per 10 seconds)")),
        "one_minute" to Entry("Kundalini Yoga (3HO)", "B", "techniques/kundalini-3ho/one-minute-breath.md", listOf("3HO guide to One-Minute Breath (Akal Pranayam) — 5-5-5 to 20-20-20 progression")),
        "come_back" to Entry("Kundalini Yoga (as taught by Imagine Yoga Academy)", "C", "techniques/kundalini-3ho/come-back-to-yourself.md", listOf("As taught by Imagine Yoga Academy ('Come Back to Yourself' series) — no KRI/3HO original found; credited to the academy by name")),
        "breath_of_fire" to Entry("Kundalini Yoga (3HO)", "B", "techniques/kundalini-3ho/breath-of-fire.md", listOf("3HO, Breath of Fire guidance (2–3 cycles/sec published; app builds beginners gently to 1/sec)")),
        "hong_sau" to Entry("Babaji–Yogananda lineage (SRF/Ananda public teaching)", "B", "techniques/yogananda-lineage/hong-sau.md", listOf("SRF public Hong-Sau instruction (yogananda.org)", "Ananda, Hong-Sau Technique of Concentration (public instruction)")),
        "kirtan_kriya" to Entry("Kundalini Yoga (KRI)", "B", "techniques/kundalini-3ho/kirtan-kriya.md", listOf("Library of Teachings record 'Kirtan Kriya' (© The Teachings of Yogi Bhajan)", "The Aquarian Teacher (KRI Level One), meditations")),
        "ego_eradicator" to Entry("Kundalini Yoga (KRI)", "B", "techniques/kundalini-3ho/ego-eradicator.md", listOf("The Aquarian Teacher (KRI Level One), p. 337", "Sadhana Guidelines (KRI)")),
        "laya_yoga" to Entry("Kundalini Yoga (KRI)", "B", "techniques/kundalini-3ho/laya-yoga-kriya.md", listOf("KRI-licensed teaching sheet 'Laya Yoga Kundalini Mantra' (© 2008, The Teachings of Yogi Bhajan)", "Imagine Academy Kundalini Yoga Teacher Training handout 'Laya Yoga Meditation'")),
        "chakra_anusandhana" to Entry("Satyananda / Bihar School", "B", "techniques/satyananda/chakra-anusandhana.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14")),
        "sushumna_darshan" to Entry("Satyananda / Bihar School", "B", "techniques/satyananda/sushumna-darshan.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14")),
        "prana_ahuti" to Entry("Satyananda / Bihar School", "B", "techniques/satyananda/prana-ahuti.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14")),
        "swaroopa_darshan" to Entry("Satyananda / Bihar School", "B", "techniques/satyananda/swaroopa-darshan.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14")),
        "golden_egg_dhyana" to Entry("Satyananda / Bihar School", "B", "techniques/satyananda/dhyana-kriya-satyananda.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14 ('The Practice of Dhyana')")),
        "utthan" to Entry("Satyananda / Bihar School", "B", "techniques/satyananda/utthan.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14")),
        "shambhavi" to Entry("Classical Hatha", "A", "techniques/classical/shambhavi-mudra.md", listOf("Gheranda Samhita 3.64", "Hatha Yoga Pradipika ch. 4 (description of the gaze)")),
        "trataka" to Entry("Classical Hatha", "A", "techniques/classical/trataka.md", listOf("Hatha Yoga Pradipika 2.31", "Gheranda Samhita 1.53")),
        "om_japa_chakras" to Entry("Lahiri tradition (as described by Ennio Nimis)", "D", "techniques/lahiri-tradition/om-japa-in-the-chakras.md", listOf("Ennio Nimis, Kriya Yoga: Synthesis of a Personal Experience (freely published, kriyayogainfo.net)")),
        "vipareeta_karani" to Entry("Satyananda / Bihar School · Classical Hatha", "A+B", "techniques/satyananda/vipareeta-karani-mudra.md", listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 9 & 13–14", "Hatha Yoga Pradipika 3.79–81 (classical form, guru-taught)")),
        "sitkari" to Entry("Kundalini Yoga (3HO/KRI)", "B", "techniques/kundalini-3ho/sitali-pranayama.md", listOf("3HO, 'Pranayam: A Complete Guide to Yogic Breathing' (3ho.org)", "Praana, Praanee, Praanayam (KRI, 2006)")),
        "meditation_basics" to Entry("Babaji–Yogananda lineage (SRF public teaching)", "B", "techniques/yogananda-lineage/beginner-meditation-basics.md", listOf("SRF public beginner instruction (yogananda.org, 'How to Meditate' / beginner pages)")),
        "silence" to Entry("Babaji–Yogananda lineage · unstructured sit", "E", "", listOf("Unstructured sit — no single source; the stillness that closes Yogananda-path practice, labelled as such")),
        "long_deep" to Entry("Kundalini Yoga (3HO/KRI)", "B", "", listOf("3HO / KRI yogic-breathing guidance — Long Deep Breathing, the tradition's own substitute for Breath of Fire")),
    )
    fun lineageOf(id: String, section: Section): String =
        entries[id]?.lineage ?: when (section) {
            Section.KUNDALINI -> "Kundalini Yoga (3HO/KRI)"
            Section.YOGANANDA -> "Babaji–Yogananda lineage"
            Section.SATYANANDA -> "Satyananda / Bihar School"
            Section.CLASSICAL -> "Classical Hatha"
            Section.LAHIRI -> "Lahiri tradition"
        }
    fun tierOf(id: String): String = entries[id]?.tier ?: "E"
    fun kbSourceOf(id: String): String = entries[id]?.kb ?: ""
    fun citationsOf(id: String): List<String> = entries[id]?.cites ?: emptyList()
}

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
    /**
     * Real Play entitlement, written by the billing slice
     * (PremiumAccess). Read through [premiumUnlocked], which
     * applies [PremiumConfig]: while Premium is hidden
     * (v0.7.1) every gate reads open.
     */
    @Volatile private var entitlementPremium: Boolean = false

    var premiumUnlocked: Boolean
        get() = PremiumConfig.effectivePremium(entitlementPremium = entitlementPremium)
        set(value) { entitlementPremium = value }

    val freeIds = setOf("eight_stroke", "sitali", "hong_sau")
    fun isLocked(t: Technique): Boolean = PremiumConfig.isTechniqueLocked(
        entitlementPremium = entitlementPremium,
        techniqueId = t.id,
        freeIds = freeIds
    )
}

object Techniques {

    val guided: List<Technique> = listOf(
        Technique(
            id = "sitali", name = "Sitali Pranayama", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "The cooling-sensation breath — counted, not timed",
            pattern = "Curl your tongue into a tube and sip the air in through it; " +
                "close the mouth and breathe out through the nose. Practised as counted " +
                "breaths: 26 to begin. If you can't curl your tongue, use the Sitkari " +
                "version — sip through gently clenched teeth.",
            artwork = Artwork.POSE_SITALI, instrument = Instrument.COUNT_RING,
            defaultMinutes = 3, minuteOptions = listOf(3)
        ),
        Technique(
            id = "segmented", name = "Segmented Breath 4:4", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "Equal strokes in, equal strokes out",
            pattern = "Breathe in through the nose in 4 equal strokes with a tiny pause " +
                "between each, then out in 4 equal strokes. Ratios from the KRI manual: " +
                "4:4 for clarity, 8:8 for calm, 4 in : 8 out for letting go.",
            artwork = Artwork.BABAJI_HERO, instrument = Instrument.TRACKS,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 11)
        ),
        Technique(
            id = "eight_stroke", name = "Eight Stroke Breath", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "Eight strokes in, one long breath out",
            pattern = "Inhale through the nose in 8 equal strokes, filling the lungs " +
                "step by step, then exhale in one deep, powerful stroke. Taught for " +
                "energy and stress release. Start with 3–7 minutes; the traditional " +
                "practice is 11.",
            artwork = Artwork.BABAJI_HERO, instrument = Instrument.STAIRCASE,
            cautionGated = true,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 7, 11)
        ),
        Technique(
            id = "antar_naad", name = "Antar Naad Meditation", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "The full-moon mantra meditation — everyday form is still",
            pattern = "A mantra-and-mudra meditation — no breath counting; your breath " +
                "stays natural. Palms together at the navel rise on SA RE SA SA and open " +
                "like a lotus at the brow on SA RANG, then float back down on " +
                "HAR RE HAR HAR. The practice Imagine Yoga Academy never skips on a full moon.",
            artwork = Artwork.POSE_ANTARNAAD, instrument = Instrument.MANTRA_HANDS,
            defaultMinutes = 11, minuteOptions = listOf(11, 31), paleBackground = true
        ),
        Technique(
            id = "sat_kriya", name = "Sat Kriya", section = Section.KUNDALINI,
            difficulty = "Beginner–Intermediate", tagline = "The essential Kundalini practice",
            pattern = "Kneel on your heels in Rock Pose, arms overhead, fingers interlaced " +
                "with the index fingers pointing up. Chant SAT as you pull the navel in " +
                "and up, NAAM as you release — about 8 chants per 10 seconds. Rest " +
                "afterwards for at least as long as you practised.",
            artwork = Artwork.POSE_SATKRIYA, instrument = Instrument.SAT_CHIPS,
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
            artwork = Artwork.BABAJI_HERO, instrument = Instrument.TRIPLE_ARC,
            cautionGated = true,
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
            artwork = Artwork.POSE_PALMSUP, instrument = Instrument.TRIPLE_ARC,
            cautionGated = true,
            defaultMinutes = 3, minuteOptions = listOf(3, 5, 7, 11)
        ),
        Technique(
            id = "breath_of_fire", name = "Breath of Fire", section = Section.KUNDALINI,
            difficulty = "Intermediate", tagline = "Powered from the navel — equal in, equal out",
            pattern = "Rapid, even, continuous breathing through the nose, driven by the " +
                "navel: it pulls in and up on the exhale and releases on the inhale. " +
                "Beginners build gently to 1 cycle per second, in rounds with rests. When in " +
                "doubt, 3HO itself advises Long Deep Breathing instead.",
            artwork = Artwork.BABAJI_HERO, instrument = Instrument.PULSE_COUNTER,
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
            artwork = Artwork.BABAJI_HERO, instrument = Instrument.TIDE,
            defaultMinutes = 10, minuteOptions = listOf(10, 15, 20), paleBackground = true
        ),
        Technique(
            id = "kirtan_kriya", name = "Kirtan Kriya", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "Saa Taa Naa Maa — the sound current in three voices",
            pattern = "Chant the five primal sounds Saa Taa Naa Maa while touching thumb to each fingertip in turn — index, middle, ring, little. The practice moves through three voices: aloud, then a strong whisper, then silent vibration for twice as long, then whisper and aloud again to return. Visualise the sound entering at the crown and projecting out through the brow point.",
            artwork = Artwork.POSE_KIRTAN, instrument = Instrument.MANTRA_HANDS,
            cautionGated = false,
            defaultMinutes = 11, minuteOptions = listOf(11, 31),
            paleBackground = true,
            kbSource = "techniques/kundalini-3ho/kirtan-kriya.md",
            citations = listOf("Library of Teachings record 'Kirtan Kriya' (© The Teachings of Yogi Bhajan)", "The Aquarian Teacher (KRI Level One), meditations"),
            postureNotes = listOf("Wrists rest on the knees, arms straight, hands in Gyan Mudra to begin.", "On Saa touch thumb to index finger; Taa to middle; Naa to ring; Maa to little finger — firm, continuous pressure.", "Eyes closed, attention at the brow point. Keep the sequence exact rather than improvising."),
            scalingNote = "The five voices scale proportionally: aloud 1 part, whisper 1 part, silent 2 parts, whisper 1 part, aloud 1 part."
        ),
        Technique(
            id = "ego_eradicator", name = "Ego Eradicator", section = Section.KUNDALINI,
            difficulty = "Intermediate", tagline = "Arms at sixty degrees, Breath of Fire — three bright minutes",
            pattern = "Sit tall and raise the arms to a 60-degree angle, fingertips curled onto the pads at the base of the fingers, thumbs extended up toward the sky (the current KRI form). Breathe Breath of Fire, powerful and continuous, eyes closed at the brow point. One to three minutes is the standard class prescription; beginners start at one.",
            artwork = Artwork.EGOERADICATOR, instrument = Instrument.PULSE_COUNTER,
            cautionGated = true,
            defaultMinutes = 3, minuteOptions = listOf(1, 3, 5),
            paleBackground = true,
            kbSource = "techniques/kundalini-3ho/ego-eradicator.md",
            citations = listOf("The Aquarian Teacher (KRI Level One), p. 337", "Sadhana Guidelines (KRI)"),
            postureNotes = listOf("Arms at 60 degrees — the angle matters more than perfect height; lower the arms briefly if the shoulders give sharp pain.", "Breath of Fire cautions apply in full: avoid in pregnancy and menstruation per 3HO guidance; stop if dizzy."),
            scalingNote = "Rounds scale with session scale: Short 1 minute, Standard 2 rounds, Long 3 rounds, each followed by rest."
        ),
        Technique(
            id = "laya_yoga", name = "Laya Yoga Kriya", section = Section.KUNDALINI,
            difficulty = "Intermediate", tagline = "Ek Ong Kaar — the mantra that spirals from base to crown",
            pattern = "With palms together at the heart, chant Ek Ong Kaar, Saa Taa Naa Maa, Siree Whaa Hay Guroo. On Ek, pull the navel in lightly and hold; on each final 'uh', lift the diaphragm firmly — the sound is the result of the movement, not a separate word. Relax the navel on Hay Guroo, visualising the sound spiralling up the spine and out the crown in three and a half turns. Begin with 3–7 minutes and build slowly.",
            artwork = Artwork.BABAJI_SPINE, instrument = Instrument.MANTRA_HANDS,
            cautionGated = true,
            defaultMinutes = 7, minuteOptions = listOf(3, 7, 11, 31),
            paleBackground = true,
            kbSource = "techniques/kundalini-3ho/laya-yoga-kriya.md",
            citations = listOf("KRI-licensed teaching sheet 'Laya Yoga Kundalini Mantra' (© 2008, The Teachings of Yogi Bhajan)", "Imagine Academy Kundalini Yoga Teacher Training handout 'Laya Yoga Meditation'"),
            postureNotes = listOf("Palms together at the centre of the chest; chin level, spine elongated — a light neck lock only, never forced.", "Sustained navel and diaphragm work: build duration gradually; stop if dizzy or strained."),
            scalingNote = "Mantra cycles run to the chosen minutes; the guided-to-silent fade quiets the voice marks as practice matures."
        ),
        Technique(
            id = "chakra_anusandhana", name = "Chakra Anusandhana", section = Section.SATYANANDA,
            difficulty = "Beginner", tagline = "Awareness travels the centres — up the front, down the spine",
            pattern = "From the Satyananda kriya series: fix awareness at mooladhara, then ascend through the frontal passage, mentally naming each contact point — mooladhara, swadhisthana, manipura, anahata, vishuddhi, ajna, bindu — and descend through the spinal passage naming each centre again. Concentration is not forced; awareness keeps moving. Ascent and descent together make one round.",
            artwork = Artwork.BABAJI_SPINE, instrument = Instrument.STAIRCASE,
            cautionGated = false,
            defaultMinutes = 11, minuteOptions = listOf(5, 11, 21),
            paleBackground = true,
            kbSource = "techniques/satyananda/chakra-anusandhana.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14"),
            postureNotes = listOf("Sit in a meditative posture, body relaxed; the book begins this first-group kriya with eyes open — soft gaze, or closed if steadier.", "Awareness moves quickly and lightly; do not strain to 'feel' a centre."),
            scalingNote = "Rounds repeat to the chosen minutes; Short slows the naming, Long quickens it as the book directs."
        ),
        Technique(
            id = "sushumna_darshan", name = "Sushumna Darshan", section = Section.SATYANANDA,
            difficulty = "Intermediate", tagline = "Drawing the centres — the spine seen from within",
            pattern = "Breath and awareness are unrelated in this kriya: breathe normally while you build each centre as if drawing with a pencil — mooladhara a square with triangle and four petals, swadhisthana a crescent circle of six petals, manipura a fiery triangle of ten, anahata two interlaced triangles of twelve, vishuddhi a nectar drop of sixteen, ajna an Om of two petals, bindu a crescent with a tiny circle, sahasrara a thousand-petalled circle. Finally, try to see all the centres at one glance.",
            artwork = Artwork.BABAJI_SPINE, instrument = Instrument.STAIRCASE,
            cautionGated = false,
            defaultMinutes = 15, minuteOptions = listOf(11, 15, 21),
            paleBackground = true,
            kbSource = "techniques/satyananda/sushumna-darshan.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14"),
            postureNotes = listOf("Eyes closed; breathing completely normal — do not link the breath to the drawing.", "If a centre will not form, rest awareness at its place and move on; the drawing is an offering, not a test."),
            scalingNote = "The guided drawing plays once, then stillness holds to the chosen minutes; Long repeats the drawing more slowly."
        ),
        Technique(
            id = "prana_ahuti", name = "Prana Ahuti", section = Section.SATYANANDA,
            difficulty = "Beginner", tagline = "The offering — prana received at the crown, flowing down the spine",
            pattern = "Sit with eyes closed, breathing normally. Feel the soft touch of a divine hand resting on your head, infusing subtle prana into body and mind; the prana travels down from sahasrara through the spinal passage — perhaps as a wave of coolness, warmth, or a stream of light. When it has reached mooladhara, rest; the book moves on immediately to the next kriya, and so does this session, into stillness.",
            artwork = Artwork.POSE_PALMSUP, instrument = Instrument.TIDE,
            cautionGated = false,
            defaultMinutes = 11, minuteOptions = listOf(5, 11, 15),
            paleBackground = true,
            kbSource = "techniques/satyananda/prana-ahuti.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14"),
            postureNotes = listOf("Eyes closed, spine tall and soft; the breath is left completely natural.", "Whatever you feel — or do not feel — is received without grasping; sensations are the tradition's description, not a requirement."),
            scalingNote = "One guided descent, then stillness; Long offers a second slower descent before the stillness."
        ),
        Technique(
            id = "swaroopa_darshan", name = "Swaroopa Darshan", section = Section.SATYANANDA,
            difficulty = "Beginner", tagline = "Steady as a rock — the body stills, the breath remains",
            pattern = "Become aware of the physical body, completely motionless, steady like a rock. Then also become aware of the natural breath, watching its constant flow while the body stays steady. As the body stiffens of its own accord, awareness shifts completely to the breathing. The session guides the settling, then leaves you with the breath in silence.",
            artwork = Artwork.POSE_PALMSUP, instrument = Instrument.NONE,
            cautionGated = false,
            defaultMinutes = 11, minuteOptions = listOf(5, 11, 15),
            paleBackground = true,
            kbSource = "techniques/satyananda/swaroopa-darshan.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14"),
            postureNotes = listOf("Sit so still that stillness itself becomes the object; adjust once at the start, then let the body be.", "If discomfort becomes pain, move gently and re-settle — steadiness is never punishment."),
            scalingNote = "Guided settling, then breath-watching stillness to the chosen minutes."
        ),
        Technique(
            id = "golden_egg_dhyana", name = "Dhyana — The Golden Egg", section = Section.SATYANANDA,
            difficulty = "Intermediate", tagline = "The closing meditation of the Satyananda series — light taking form",
            pattern = "The final kriya of the Satyananda series: you have realised your astral body as a single point of light. Look closer — it takes the form of a golden egg, luminous and glowing intensely, yet giving off no rays. As you watch, it expands and takes the shape of your own body, made of glowing light: your causal self, as the tradition describes it. Rest in this meditation; the series ends here.",
            artwork = Artwork.BABAJI_HERO, instrument = Instrument.TIDE,
            cautionGated = false,
            defaultMinutes = 15, minuteOptions = listOf(11, 15, 21),
            paleBackground = true,
            kbSource = "techniques/satyananda/dhyana-kriya-satyananda.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14 ('The Practice of Dhyana')"),
            postureNotes = listOf("Eyes closed; let the image arise rather than forcing it — a point of light is enough to begin.", "Receive the tradition's description as its own; rest in whatever stillness comes."),
            scalingNote = "Guided forming of the image, then long stillness; the fade removes even the opening words."
        ),
        Technique(
            id = "utthan", name = "Utthan", section = Section.SATYANANDA,
            difficulty = "Intermediate", tagline = "The rising — the coiled energy stirs at the base",
            pattern = "Awareness rests at mooladhara: visualise a dark shivalingam of smoky substance, circled by a red baby snake. The snake tries to uncoil and move upward through sushumna, hissing as it struggles, its tail fixed at the base while head and body rise and fall back. The tradition teaches that after some time the body may contract, followed by a sensation of bliss. Breathe normally throughout; this is visualisation, not force.",
            artwork = Artwork.BABAJI_SPINE, instrument = Instrument.STAIRCASE,
            cautionGated = false,
            defaultMinutes = 11, minuteOptions = listOf(5, 11, 15),
            paleBackground = true,
            kbSource = "techniques/satyananda/utthan.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 13–14"),
            postureNotes = listOf("Eyes closed throughout; breathing normal and unrelated to the image.", "If the imagery feels intense, open the eyes, breathe slowly, and rest — return another day."),
            scalingNote = "Guided visualisation, then stillness; Short keeps the image at the base only."
        ),
        Technique(
            id = "shambhavi", name = "Shambhavi Mudra", section = Section.CLASSICAL,
            difficulty = "Beginner", tagline = "The gaze rests between the eyebrows — attention on the Self within",
            pattern = "The classical seal: fix the gaze softly between the eyebrows, eyes open and gently seeing outward while attention rests within, as the Gheranda Samhita describes it. Hatha Yoga Pradipika 4.36 does state the rule — gaze steady, without blinking — and this app softens it deliberately: blink naturally whenever you need, and the session alternates gaze and eye-rest so the practice stays kind.",
            artwork = Artwork.POSE_SHAMBHAVI, instrument = Instrument.NONE,
            cautionGated = true,
            defaultMinutes = 5, minuteOptions = listOf(3, 5, 11),
            paleBackground = true,
            kbSource = "techniques/classical/shambhavi-mudra.md",
            citations = listOf("Gheranda Samhita 3.64", "Hatha Yoga Pradipika ch. 4 (description of the gaze)"),
            postureNotes = listOf("Gaze between the eyebrows without crossing or straining the eyes; the attention matters, not the eye position.", "Avoid with glaucoma or eye strain; rest the eyes at every eye-rest step, and stop if the eyes ache."),
            scalingNote = "Gaze and rest alternate; Long lengthens the gaze steps gradually, never past comfort."
        ),
        Technique(
            id = "trataka", name = "Trataka — Steady Gazing", section = Section.CLASSICAL,
            difficulty = "Beginner", tagline = "One small mark, one steady gaze — the classical cleansing of sight",
            pattern = "The Hatha Yoga Pradipika and Gheranda Samhita describe gazing steadily, without blinking, at a small mark until tears flow — neither text names a candle; the candle is a modern choice. This app guides a gentle adaptation: gaze softly at one small point, blink whenever you must, and rest the eyes between rounds. Tears are never the goal here; steadiness is.",
            artwork = Artwork.POSE_TRATAKA, instrument = Instrument.COUNT_RING,
            cautionGated = true,
            defaultMinutes = 5, minuteOptions = listOf(3, 5, 7),
            paleBackground = true,
            kbSource = "techniques/classical/trataka.md",
            citations = listOf("Hatha Yoga Pradipika 2.31", "Gheranda Samhita 1.53"),
            postureNotes = listOf("Choose a small, still point at eye level — a dot on the wall is perfect; no flame is required.", "Blink freely and rest the eyes between rounds; avoid with eye conditions, and stop if the eyes burn or ache."),
            scalingNote = "Rounds of gaze and rest; Short uses two rounds, Long five, always with full eye-rests between."
        ),
        Technique(
            id = "om_japa_chakras", name = "Om Japa in the Chakras", section = Section.LAHIRI,
            difficulty = "Intermediate", tagline = "Om at each centre — as described by Nimis",
            pattern = "As described by Ennio Nimis in his freely published account of Lahiri-tradition practice: rest awareness at each centre in turn — mooladhara to sahasrara — repeating Om mentally at each, with attention finally steady at the brow centre. The breath is left natural; this is mental japa, not breath control. The sources describe a deep silence settling afterwards, which Lahiri called Paravastha; the session ends by resting in that stillness.",
            artwork = Artwork.BABAJI_SPINE, instrument = Instrument.STAIRCASE,
            cautionGated = false,
            defaultMinutes = 15, minuteOptions = listOf(11, 15, 21),
            paleBackground = true,
            kbSource = "techniques/lahiri-tradition/om-japa-in-the-chakras.md",
            citations = listOf("Ennio Nimis, Kriya Yoga: Synthesis of a Personal Experience (freely published, kriyayogainfo.net)"),
            postureNotes = listOf("Attention held gently at each centre in turn; the caution in the sources is about correctness of focus, never force.", "The breath stays natural throughout — if you notice yourself controlling it, simply return to the Om."),
            scalingNote = "Ascent and descent of the centres repeat to the chosen minutes, closing with stillness."
        ),
        Technique(
            id = "vipareeta_karani", name = "Vipareeta Karani", section = Section.SATYANANDA,
            difficulty = "Intermediate", tagline = "Legs raised, breath flowing upward — the inverted seal, supported",
            pattern = "The first kriya of the Satyananda series, in its supported modern form: lie on your back with legs raised and supported, trunk inclined, chin free of the chest. Breathe slowly; on the inhalation, feel the current flowing up from manipura to vishuddhi, and exhale as comfortably as you wish. The classical verses describe a fuller inversion learned from a guru; this session keeps the gentle supported form, with no breath hold.",
            artwork = Artwork.POSE_VIPAREETA, instrument = Instrument.TIDE,
            cautionGated = true,
            defaultMinutes = 5, minuteOptions = listOf(3, 5, 11),
            paleBackground = true,
            kbSource = "techniques/satyananda/vipareeta-karani-mudra.md",
            citations = listOf("Swami Satyananda Saraswati, Kundalini Tantra (Bihar School of Yoga), Ch. 9 & 13–14", "Hatha Yoga Pradipika 3.79–81 (classical form, guru-taught)"),
            postureNotes = listOf("Legs supported by a wall or cushions; the neck stays free and the chin never presses the chest.", "Avoid inversions with uncontrolled blood pressure, glaucoma, neck problems, or pregnancy; come down slowly and rest."),
            scalingNote = "Slow breath cycles to the chosen minutes, closing with a lying rest."
        ),
        Technique(
            id = "sitkari", name = "Sitkari Pranayama", section = Section.KUNDALINI,
            difficulty = "Beginner", tagline = "The cooling-sensation breath through the teeth — counted, gentle, complete",
            pattern = "Sitkari is Sitali's companion for those who cannot curl the tongue: sip the air in through gently clenched teeth, feeling its coolness, then close the mouth and breathe out through the nose. Practised as counted breaths — 26 to begin — exactly as the published Kundalini sources dose the cooling breaths. Keep every sip slow; never gasp.",
            artwork = Artwork.POSE_SITKARI, instrument = Instrument.COUNT_RING,
            cautionGated = false,
            defaultMinutes = 3, minuteOptions = listOf(3, 5),
            paleBackground = false,
            kbSource = "techniques/kundalini-3ho/sitali-pranayama.md",
            citations = listOf("3HO, 'Pranayam: A Complete Guide to Yogic Breathing' (3ho.org)", "Praana, Praanee, Praanayam (KRI, 2006)"),
            postureNotes = listOf("Teeth gently clenched, lips parted just enough to sip; the sip is slow and cool.", "Avoid cooling breaths in very cold weather or with respiratory irritation; stop if dizzy."),
            scalingNote = "Counted breaths scale like Sitali: Short 13, Standard 26, Long 52."
        ),
        Technique(
            id = "meditation_basics", name = "Meditation Basics", section = Section.YOGANANDA,
            difficulty = "Beginner", tagline = "SRF's public foundation — pray, release tension, watch the breath",
            pattern = "The public beginner sequence of the Yogananda path: settle into the meditation posture, offer a prayer from the heart, then cast off tension — inhale while tensing the whole body and clenching the fists, then relax everything at once. Then simply watch the natural breath with attention at the point between the eyebrows. This is the foundation on which Hong-Sau and the later techniques are built.",
            artwork = Artwork.POSE_ENERGIZATION, instrument = Instrument.TIDE,
            cautionGated = false,
            defaultMinutes = 10, minuteOptions = listOf(5, 10, 15),
            paleBackground = true,
            kbSource = "techniques/yogananda-lineage/beginner-meditation-basics.md",
            citations = listOf("SRF public beginner instruction (yogananda.org, 'How to Meditate' / beginner pages)"),
            postureNotes = listOf("Straight, armless chair with feet flat, or cross-legged on a cushion; spine erect, hands palms-up where thighs meet abdomen.", "Tense only as much as is comfortable; with injuries, tense gently or simply breathe and release."),
            scalingNote = "Tense-and-release three times, then breath-watching to the chosen minutes, closing in stillness."
        )
    )

    fun guidedById(id: String): Technique = guided.first { it.id == id }

    /** Sit in Silence — silent Dhyana with Babaji (panel selection). Free, always. */
    val silence = Technique(
        id = "silence", name = "Sit in Silence", section = Section.YOGANANDA,
        difficulty = "All levels", tagline = "Silent Dhyana — an unstructured sit with Babaji",
        pattern = "No counting, no mantra, no control of the breath. Sit tall, " +
            "let the breath flow naturally, and rest your attention gently at " +
            "the point between the eyebrows. When the mind wanders, return " +
            "gently — that returning is the practice. A bowl marks the " +
            "threshold of silence, and another brings you back.",
        artwork = Artwork.POSE_PALMSUP, instrument = Instrument.NONE,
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
            else -> t.postureNotes
        }
        return shared + specific
    }

    /** All guided sessions including Sit in Silence (24 guided + silence). */
    fun allSessions(): List<Technique> = guided + silence

    /** Guided sessions of one section, in library order. */
    fun bySection(section: Section): List<Technique> = guided.filter { it.section == section }

    /** The swap 3HO itself recommends when Breath of Fire isn't right for you. */
    val longDeep = Technique(
        id = "long_deep", name = "Long Deep Breathing", section = Section.KUNDALINI,
        difficulty = "Beginner", tagline = "The gentle alternative to Breath of Fire",
        pattern = "Slow, deep breathing through the nose — in for 4, out for 6.",
        artwork = Artwork.BABAJI_HERO, instrument = Instrument.NONE,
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
        ),
        InfoEntry(
            id = "khechari_classical", name = "Khechari Mudra (classical)",
            whatItIs = "The 'sky-moving seal' of the classical texts: the tongue turned back toward the soft palate, described in the Hatha Yoga Pradipika and Gheranda Samhita with elaborate claims and embedded in the texts' own secrecy and guru-transmission framing. Some Satyananda kriyas assume it as a component.",
            whyNotGuided = "The classical form involves progressive tongue practices the texts themselves place under a guru's instruction, and even the folded-tongue form is an advanced component, not a beginner screen-guided entry. Practices in this app that assume khechari are described in Learn, never guided.",
            howToLearn = "With a qualified Hatha or Satyananda-tradition teacher, in person, over time."
        ),
        InfoEntry(
            id = "maha_bandha_classical", name = "Maha Bandha & the Bandhas (classical)",
            whatItIs = "The three classical locks — mula (root), uddiyana (abdominal), jalandhara (throat) — and their combination, Maha Bandha, described in Hatha Yoga Pradipika ch. 3 and the Gheranda Samhita as directing prana into sushumna during breath retention.",
            whyNotGuided = "The bandhas are retention practices: they are applied on held breath, with real cautions for blood pressure, heart conditions, hernia and pregnancy. This app's no-hold kindness rules them out of guided sessions; they are described here so the classical map is honest and complete.",
            howToLearn = "With a qualified Hatha Yoga teacher who can watch your retention capacity develop gradually."
        ),
        InfoEntry(
            id = "shatkarma_classical", name = "Shatkarma — the Six Cleansings (classical)",
            whatItIs = "The six cleansing actions of the Hatha texts — dhauti, basti, neti, trataka, nauli and kapalabhati — presented in the Hatha Yoga Pradipika and Gheranda Samhita as preparations for pranayama, several involving water, cloth, or strong abdominal action.",
            whyNotGuided = "Most shatkarmas are physical procedures needing supervision, hygiene care and individual screening; the Bihar School itself teaches the advanced forms under supervision. Only trataka's gentle gazing is guided here, in a softened adaptation; the rest are described, not guided.",
            howToLearn = "With a qualified teacher in the Bihar School or classical Hatha tradition."
        ),
        InfoEntry(
            id = "sodarshan_described", name = "Sodarshan Chakra Kriya (described)",
            whatItIs = "One of the three master practices of the Kundalini tradition as published by KRI: inhale through the left nostril, suspend the breath while mentally chanting Wha-Hay Guroo sixteen times with three navel pumps per repetition, then exhale through the right nostril.",
            whyNotGuided = "Its heart is a long breath suspension with 48 navel pumps — an advanced retention practice. KRI's own guidance builds it gradually from five minutes under a teacher's eye. It is described in Learn's Stage 2 so the map is complete, and left to in-person teaching.",
            howToLearn = "With a KRI-certified Kundalini Yoga teacher."
        )
    )

    fun infoById(id: String): InfoEntry = infoEntries.first { it.id == id }
}
