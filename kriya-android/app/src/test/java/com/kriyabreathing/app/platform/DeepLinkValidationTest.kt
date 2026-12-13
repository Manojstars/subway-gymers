package com.kriyabreathing.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinkValidationTest {

    @Test
    fun knownIdsPass() {
        assertEquals("hong_sau", DeepLinks.sanitizedTechniqueId("hong_sau"))
        assertEquals("silence", DeepLinks.sanitizedTechniqueId("silence"))
        assertEquals("sat_kriya", DeepLinks.sanitizedTechniqueId("sat_kriya"))
    }

    @Test
    fun unknownAndHostileIdsRejected() {
        assertNull(DeepLinks.sanitizedTechniqueId(null))
        assertNull(DeepLinks.sanitizedTechniqueId(""))
        assertNull(DeepLinks.sanitizedTechniqueId("not_a_technique"))
        assertNull(DeepLinks.sanitizedTechniqueId("../../etc/passwd"))
        assertNull(DeepLinks.sanitizedTechniqueId("hong_sau; DROP"))
        // Initiation-only info entries are not session targets.
        assertNull(DeepLinks.sanitizedTechniqueId("kriya_pranayama"))
        assertNull(DeepLinks.sanitizedTechniqueId("aum"))
    }

    @Test
    fun idsAreNormalised() {
        assertEquals("hong_sau", DeepLinks.sanitizedTechniqueId("  HONG_SAU "))
    }

    @Test
    fun catalogueIsNonEmptyAndCoversShortcuts() {
        assertTrue(DeepLinks.KNOWN_TECHNIQUE_IDS.contains("hong_sau"))
        assertTrue(DeepLinks.KNOWN_TECHNIQUE_IDS.contains("silence"))
        assertTrue(DeepLinks.KNOWN_TECHNIQUE_IDS.size >= 20)
    }

    @Test
    fun minutesClamped() {
        assertEquals(3, DeepLinks.sanitizedMinutes(3, 10))
        assertEquals(10, DeepLinks.sanitizedMinutes(0, 10))
        assertEquals(10, DeepLinks.sanitizedMinutes(-5, 10))
        assertEquals(120, DeepLinks.sanitizedMinutes(9999, 10))
        assertEquals(1, DeepLinks.sanitizedMinutes(1, 10))
    }
}
