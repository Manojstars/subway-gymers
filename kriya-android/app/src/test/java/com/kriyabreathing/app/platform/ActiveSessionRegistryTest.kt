package com.kriyabreathing.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Task-removal stop semantics: everything registered must stop
 * exactly once, a failing stopper must not block the rest, and
 * termination must be idempotent (onTaskRemoved, Activity teardown
 * and composition disposal can all fire for the same close).
 */
class ActiveSessionRegistryTest {

    @Before
    fun setUp() {
        // The registry is a process-wide singleton shared with other
        // test classes; start every test from a drained state.
        ActiveSessionRegistry.terminateAll()
    }

    @Test
    fun terminateAllRunsEveryStopperOnceAndClears() {
        val ran = mutableListOf<String>()
        ActiveSessionRegistry.register("engine") { ran.add("engine") }
        ActiveSessionRegistry.register("voice") { ran.add("voice") }
        ActiveSessionRegistry.register("ambience") { ran.add("ambience") }
        assertTrue(ActiveSessionRegistry.isArmed())

        assertEquals(3, ActiveSessionRegistry.terminateAll())
        assertEquals(listOf("engine", "voice", "ambience"), ran)
        assertFalse(ActiveSessionRegistry.isArmed())

        // Idempotent: a second termination runs nothing.
        assertEquals(0, ActiveSessionRegistry.terminateAll())
        assertEquals(listOf("engine", "voice", "ambience"), ran)
    }

    @Test
    fun throwingStopperDoesNotBlockTheRest() {
        var voiceStopped = false
        ActiveSessionRegistry.register("broken") { throw RuntimeException("boom") }
        ActiveSessionRegistry.register("voice") { voiceStopped = true }

        assertEquals(2, ActiveSessionRegistry.terminateAll())
        assertTrue(voiceStopped)
    }

    @Test
    fun registerReplacesAndUnregisterRemoves() {
        var runs = 0
        ActiveSessionRegistry.register("engine") { runs += 100 }
        ActiveSessionRegistry.register("engine") { runs += 1 }
        ActiveSessionRegistry.register("ambience") { runs += 1000 }
        ActiveSessionRegistry.unregister("ambience")

        assertEquals(1, ActiveSessionRegistry.terminateAll())
        assertEquals(1, runs)
    }

    @Test
    fun terminateAllWithNothingRegisteredIsANoOp() {
        ActiveSessionRegistry.terminateAll() // drain any leftovers
        assertEquals(0, ActiveSessionRegistry.terminateAll())
        assertFalse(ActiveSessionRegistry.isArmed())
    }
}
