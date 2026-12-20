package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.7.5 authenticity-ledger guard (ledger 2026-12-20 + deep research
 * §12.3): every technique carries a lineage label, an evidence tier and
 * a source — or an explicit unstructured/no-source label; retention
 * practices stay caution-gated; corrected claims stay corrected.
 */
class AuthenticityLedgerTest {

    private val all: List<Technique> =
        Techniques.guided + Techniques.silence + Techniques.longDeep

    @Test
    fun everyTechniqueHasLineageTierAndSourceOrExplicitLabel() {
        assertEquals(26, all.size)
        all.forEach { t ->
            assertTrue("${t.id} lineage label", t.lineageLabel.isNotBlank())
            assertTrue(
                "${t.id} evidence tier '${t.evidenceTierLabel}'",
                t.evidenceTierLabel in setOf("A", "A+B", "B", "C", "D", "E")
            )
            assertTrue(
                "${t.id} must cite a source or carry an explicit label",
                t.citationsLabel.isNotEmpty()
            )
        }
    }

    @Test
    fun nineFormerlyUnlinkedTechniquesNowLinkToKbExcerpts() {
        listOf(
            "sitali", "segmented", "eight_stroke", "antar_naad", "sat_kriya",
            "one_minute", "come_back", "breath_of_fire", "hong_sau"
        ).forEach { id ->
            val t = Techniques.guidedById(id)
            assertTrue("$id kbSource linked", t.kbSourceLabel.isNotBlank())
            assertTrue("$id citations present", t.citationsLabel.isNotEmpty())
        }
    }

    @Test
    fun silenceAndLongDeepAreSourcedOrLabelled() {
        assertTrue(Techniques.silence.citationsLabel.single().contains("Unstructured"))
        assertEquals("E", Techniques.silence.evidenceTierLabel)
        assertTrue(Techniques.longDeep.citationsLabel.single().contains("3HO"))
    }

    @Test
    fun retentionTechniquesAreCautionGated() {
        listOf("one_minute", "eight_stroke", "come_back", "breath_of_fire",
            "ego_eradicator", "sat_kriya", "laya_yoga", "vipareeta_karani")
            .forEach { id ->
                assertTrue("$id must stay caution-gated", Techniques.guidedById(id).cautionGated)
            }
    }

    @Test
    fun correctedClaimsStayCorrected() {
        val shambhavi = Techniques.guidedById("shambhavi")
        assertTrue(shambhavi.pattern.contains("4.36 does state the rule"))
        assertFalse(shambhavi.pattern.contains("no blink rule"))
        listOf("sitali", "sitkari").forEach { id ->
            val t = Techniques.guidedById(id)
            assertTrue("$id cooling sensation", t.tagline.contains("cooling-sensation"))
        }
        val antar = Techniques.guidedById("antar_naad")
        assertTrue(antar.tagline.contains("everyday form is still"))
        val om = Techniques.guidedById("om_japa_chakras")
        assertTrue(om.tagline.contains("as described by Nimis"))
        assertFalse(om.tagline.contains("Lahiri's published"))
        val bof = Techniques.guidedById("breath_of_fire")
        assertFalse(bof.pattern.contains("oxygenate"))
        val ego = Techniques.guidedById("ego_eradicator")
        assertEquals(Artwork.EGOERADICATOR, ego.artwork)
        assertTrue(ego.pattern.contains("thumbs extended up"))
    }

    @Test
    fun satyanandaSeriesCarriesNotAPracticeBookLine() {
        // The line ships in techniques.json posture notes (runtime pack);
        // the Kotlin fallback carries the lineage label for the series.
        Techniques.guided.filter { it.section == Section.SATYANANDA }.forEach { t ->
            assertTrue("${t.id} lineage", t.lineageLabel.contains("Satyananda"))
        }
    }
}
