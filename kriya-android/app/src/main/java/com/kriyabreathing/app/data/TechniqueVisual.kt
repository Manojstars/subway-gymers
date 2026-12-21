package com.kriyabreathing.app.data

/**
 * v0.8.0 visual upgrade — how each technique is pictured and how
 * its figure moves.
 *
 * Motion families (from the breathing-movement research):
 *  - [F1_SLOW] slow full breaths: fullness eases in/out, holds freeze.
 *  - [F2_STILLNESS] stillness micro-motion: natural breath only,
 *    small swing, the figure barely moves.
 *  - [F3_STAIRCASE] stepped strokes: fullness climbs in steps with
 *    a plateau after each stroke — never a smooth sine.
 *  - [F4_PUMP] rapid equal in/out pumping from the navel
 *    (Breath of Fire, Sat Kriya, Ego Eradicator).
 */
enum class MotionFamily { F1_SLOW, F2_STILLNESS, F3_STAIRCASE, F4_PUMP }

/** How the session figure renders a technique. */
enum class FigureMode {
    /** Inhale/exhale master pair, alpha = eased fullness. */
    CROSSFADE,

    /** One pose render; gentle fullness-driven scale + glow. */
    POSE,

    /** Restricted info-only entry: a still emblem, never animated,
     *  never a depiction of the technique itself. */
    STILL_EMBLEM
}

data class TechniqueVisual(
    val artwork: Artwork,
    val mode: FigureMode,
    val family: MotionFamily
)

/**
 * The per-technique picture map. Every guided technique (plus Sit
 * in Silence and the Long Deep swap) has an explicit entry —
 * guarded by VisualUpgradeTest, which also asserts this map agrees
 * with each [Technique.artwork] record.
 *
 * Mapping (id → artwork · mode · family):
 *  - sitali → POSE_SITALI · POSE · F1
 *  - segmented → BABAJI_HERO · CROSSFADE · F3 (equal strokes)
 *  - eight_stroke → BABAJI_HERO · CROSSFADE · F3
 *  - antar_naad → POSE_ANTARNAAD · POSE · F2 (mantra, natural breath)
 *  - sat_kriya → POSE_SATKRIYA · POSE · F4 (builds 0.5→0.65→0.8 cycles/s)
 *  - one_minute → BABAJI_HERO · CROSSFADE · F1 (hold freezes)
 *  - come_back → POSE_PALMSUP · POSE · F1 (hands at heart, 5-5-5)
 *  - breath_of_fire → BABAJI_HERO · CROSSFADE · F4 (equal in/out;
 *    classic pace 2/s, beginners build gently to 1/s — see Programs)
 *  - hong_sau → BABAJI_HERO · CROSSFADE · F1
 *  - kirtan_kriya → POSE_KIRTAN · POSE · F2
 *  - ego_eradicator → EGOERADICATOR (existing 60° render) · POSE · F4
 *  - laya_yoga → BABAJI_SPINE · POSE · F2 (sound spirals up the spine)
 *  - chakra_anusandhana → BABAJI_SPINE · POSE · F3 (centre by centre)
 *  - sushumna_darshan → BABAJI_SPINE · POSE · F2
 *  - prana_ahuti → POSE_PALMSUP · POSE · F2 (receiving the offering)
 *  - swaroopa_darshan → POSE_PALMSUP · POSE · F2
 *  - golden_egg_dhyana → BABAJI_HERO · CROSSFADE · F2
 *  - utthan → BABAJI_SPINE · POSE · F2 (the rising at the base)
 *  - shambhavi → POSE_SHAMBHAVI · POSE · F2
 *  - trataka → POSE_TRATAKA · POSE · F2
 *  - om_japa_chakras → BABAJI_SPINE · POSE · F3 (Om centre by centre)
 *  - vipareeta_karani → POSE_VIPAREETA · POSE · F1
 *  - sitkari → POSE_SITKARI · POSE · F1
 *  - meditation_basics → POSE_ENERGIZATION · POSE · F1
 *  - silence → POSE_PALMSUP · POSE · F2 (resting palms-up stillness)
 *  - long_deep → BABAJI_HERO · CROSSFADE · F1
 *
 * No guided bhramari or alternate-nostril (nadi) technique exists,
 * so POSE_BHRAMARI / POSE_NADI are registered in [Artwork] but
 * mapped to nothing — inventing a session to use a picture would
 * be backwards.
 *
 * Restricted info-only entries (Aum, Kriya Pranayama, Mahamudra,
 * Navi Kriya, Jyoti Mudra, classical khechari/bandhas, …) all share
 * one still cave emblem via [infoVisual]: no pose, no crossfade,
 * no motion family of their own, nothing that depicts or teaches
 * the practice.
 */
object TechniqueVisuals {

    private val byId: Map<String, TechniqueVisual> = mapOf(
        "sitali" to TechniqueVisual(Artwork.POSE_SITALI, FigureMode.POSE, MotionFamily.F1_SLOW),
        "segmented" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F3_STAIRCASE),
        "eight_stroke" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F3_STAIRCASE),
        "antar_naad" to TechniqueVisual(Artwork.POSE_ANTARNAAD, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "sat_kriya" to TechniqueVisual(Artwork.POSE_SATKRIYA, FigureMode.POSE, MotionFamily.F4_PUMP),
        "one_minute" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F1_SLOW),
        "come_back" to TechniqueVisual(Artwork.POSE_PALMSUP, FigureMode.POSE, MotionFamily.F1_SLOW),
        "breath_of_fire" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F4_PUMP),
        "hong_sau" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F1_SLOW),
        "kirtan_kriya" to TechniqueVisual(Artwork.POSE_KIRTAN, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "ego_eradicator" to TechniqueVisual(Artwork.EGOERADICATOR, FigureMode.POSE, MotionFamily.F4_PUMP),
        "laya_yoga" to TechniqueVisual(Artwork.BABAJI_SPINE, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "chakra_anusandhana" to TechniqueVisual(Artwork.BABAJI_SPINE, FigureMode.POSE, MotionFamily.F3_STAIRCASE),
        "sushumna_darshan" to TechniqueVisual(Artwork.BABAJI_SPINE, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "prana_ahuti" to TechniqueVisual(Artwork.POSE_PALMSUP, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "swaroopa_darshan" to TechniqueVisual(Artwork.POSE_PALMSUP, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "golden_egg_dhyana" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F2_STILLNESS),
        "utthan" to TechniqueVisual(Artwork.BABAJI_SPINE, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "shambhavi" to TechniqueVisual(Artwork.POSE_SHAMBHAVI, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "trataka" to TechniqueVisual(Artwork.POSE_TRATAKA, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "om_japa_chakras" to TechniqueVisual(Artwork.BABAJI_SPINE, FigureMode.POSE, MotionFamily.F3_STAIRCASE),
        "vipareeta_karani" to TechniqueVisual(Artwork.POSE_VIPAREETA, FigureMode.POSE, MotionFamily.F1_SLOW),
        "sitkari" to TechniqueVisual(Artwork.POSE_SITKARI, FigureMode.POSE, MotionFamily.F1_SLOW),
        "meditation_basics" to TechniqueVisual(Artwork.POSE_ENERGIZATION, FigureMode.POSE, MotionFamily.F1_SLOW),
        "silence" to TechniqueVisual(Artwork.POSE_PALMSUP, FigureMode.POSE, MotionFamily.F2_STILLNESS),
        "long_deep" to TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F1_SLOW)
    )

    /** Ids with an explicit visual entry (test completeness check). */
    val mappedIds: Set<String> get() = byId.keys

    fun forId(id: String): TechniqueVisual? = byId[id]

    /**
     * Visual for a guided technique. The fallback (hero crossfade,
     * slow) exists only so an unmapped future technique still
     * renders; VisualUpgradeTest fails until it gets a real entry.
     */
    fun forTechnique(t: Technique): TechniqueVisual =
        byId[t.id] ?: TechniqueVisual(Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F1_SLOW)

    /** Restricted info-only entries: one still emblem for all. */
    fun infoVisual(entry: InfoEntry): TechniqueVisual =
        TechniqueVisual(Artwork.BABAJI_CAVE, FigureMode.STILL_EMBLEM, MotionFamily.F2_STILLNESS)
}


/**
 * v0.8.2 image fit: focal-point crop math, pure and unit-tested.
 *
 * All v0.8.0 renders are square; wide banners (aspect > 1) crop
 * them vertically and tall boxes crop horizontally. A centre crop
 * cuts the head off seated poses (face focal y ≈ 0.17). Given the
 * face focal fraction and the fraction of the image that stays
 * visible along that axis, [bias] returns the Compose
 * BiasAlignment bias (-1 = show the top/left, +1 = bottom/right)
 * that centres the visible window on the focal point, clamped so
 * the window never leaves the image.
 */
object ImageFit {
    fun bias(focal: Float, visibleFraction: Float): Float {
        val visible = visibleFraction.coerceIn(0.05f, 1f)
        if (visible >= 0.999f) return 0f
        // Window start that centres the focal point, clamped in-frame.
        val start = (focal - visible / 2f).coerceIn(0f, 1f - visible)
        return (start / (1f - visible)) * 2f - 1f
    }

    /**
     * Visible fraction of a square-ish image (width/height =
     * [artAspect]) inside a container of [containerAspect] under
     * ContentScale.Crop, as (visibleWidth, visibleHeight).
     */
    fun visibleFraction(containerAspect: Float, artAspect: Float = 1f): Pair<Float, Float> {
        if (containerAspect <= 0f || artAspect <= 0f) return 1f to 1f
        return if (containerAspect > artAspect) {
            // Wider box: full width, cropped height.
            1f to (artAspect / containerAspect).coerceIn(0f, 1f)
        } else {
            // Taller box: full height, cropped width.
            (containerAspect / artAspect).coerceIn(0f, 1f) to 1f
        }
    }
}
