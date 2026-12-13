package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Audit H2: the paywall sells the full Talks library, so the gate
 * must match the claim — the 3 original Teachings talks are the
 * free shelf, the narrated library is Premium.
 */
class TalksGateTest {

    @Test
    fun `exactly the three original teachings talks are free`() {
        val free = Talks.all.filter { it.isFreeShelf }
        assertEquals(3, free.size)
        assertTrue(free.all { it.audioStatus == "tts" })
    }

    @Test
    fun `narrated talks are premium in the library`() {
        val talkEntries = Library.entries.filter { it.action is LibraryAction.TalkAction }
        assertEquals(Talks.all.size, talkEntries.size)
        talkEntries.forEach { entry ->
            val talk = Talks.byId((entry.action as LibraryAction.TalkAction).talkId)!!
            assertEquals(
                "talk ${talk.id} premium flag must match free-shelf rule",
                !talk.isFreeShelf, entry.premium
            )
        }
    }
}
