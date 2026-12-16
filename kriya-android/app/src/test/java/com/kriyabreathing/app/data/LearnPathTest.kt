package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Learn path (v0.7.0): node weaving, progressive unlock with
 * grandfathering, premium interaction, and completion criteria.
 */
class LearnPathTest {

    private val nodes = LearnPath.buildNodes()

    private fun states(
        lessons: Set<String> = emptySet(),
        pathNodes: Set<String> = emptySet(),
        heard: Set<String> = emptySet(),
        premium: Boolean = false,
        // v0.7.1: premium-state assertions run with Premium enabled;
        // the shipped build hides Premium (see PremiumConfigTest).
        premiumEnabled: Boolean = true
    ) = LearnPath.states(nodes, lessons, pathNodes, heard, premium, premiumEnabled)

    @Test
    fun `path weaves lessons, practices, talks and kriya talk nodes`() {
        assertTrue(nodes.isNotEmpty())
        assertEquals(PathNodeKind.LESSON, nodes.first().kind)
        assertTrue(nodes.any { it.kind == PathNodeKind.PRACTICE })
        assertTrue(nodes.any { it.kind == PathNodeKind.TALK })
        assertTrue(nodes.any { it.kind == PathNodeKind.KRIYA_TALK })
        assertTrue(nodes.any { it.isDoorway })
        // Every lesson appears exactly once as a lesson node.
        val lessonNodes = nodes.filter { it.kind == PathNodeKind.LESSON }
        assertEquals(LearnContent.allLessons().size, lessonNodes.size)
        // Every study Talk appears (referenced or trailing).
        val talkNodes = nodes.filter { it.kind == PathNodeKind.TALK }
        assertEquals(Talks.all.size, talkNodes.size)
        // Node ids are unique.
        assertEquals(nodes.size, nodes.map { it.id }.toSet().size)
    }

    @Test
    fun `kriya talk nodes sit inside stage one after the lineage lesson`() {
        val lineage = nodes.indexOfFirst { it.id == "foundations-5-the-lineage" }
        val kriya = nodes.indexOfFirst { it.kind == PathNodeKind.KRIYA_TALK }
        val doorway = nodes.indexOfFirst { it.isDoorway }
        assertTrue(lineage >= 0)
        assertTrue(kriya > lineage)
        assertEquals(kriya + 1, doorway)
        assertEquals(0, nodes[kriya].stageIndex)
    }

    @Test
    fun `fresh path starts at the first lesson and locks the rest`() {
        val s = states()
        assertEquals(PathNodeState.CURRENT, s[0])
        assertEquals(0, LearnPath.currentIndex(s, nodes))
        // The second completable node is locked, not current.
        val second = nodes.indices.first { it > 0 && !nodes[it].isDoorway }
        assertEquals(PathNodeState.LOCKED, s[second])
        // The doorway is always open.
        val doorway = nodes.indexOfFirst { it.isDoorway }
        assertTrue(LearnPath.isAccessible(s[doorway]))
    }

    @Test
    fun `completing the current node advances the path`() {
        val first = nodes[0]
        val s = states(lessons = setOf(first.id))
        assertEquals(PathNodeState.COMPLETED, s[0])
        val next = LearnPath.currentIndex(s, nodes)
        assertTrue(next > 0)
        assertEquals(PathNodeState.CURRENT, s[next])
    }

    @Test
    fun `practice nodes complete through the path-node set`() {
        val practice = nodes.first { it.kind == PathNodeKind.PRACTICE }
        assertFalse(
            LearnPath.isCompleted(practice, emptySet(), emptySet(), emptySet())
        )
        assertTrue(
            LearnPath.isCompleted(practice, emptySet(), setOf(practice.id), emptySet())
        )
        // Its lesson completing does not complete the practice.
        assertFalse(
            LearnPath.isCompleted(
                practice, setOf(practice.lesson!!.id), emptySet(), emptySet()
            )
        )
    }

    @Test
    fun `grandfathering keeps later completions open`() {
        // A returning practitioner finished lesson 3 but not lesson 1:
        // lesson 3 stays completed/accessible, lesson 1 is current.
        val lesson3 = nodes.filter { it.kind == PathNodeKind.LESSON }[2]
        val s = states(lessons = setOf(lesson3.id))
        val idx3 = nodes.indexOf(lesson3)
        assertEquals(PathNodeState.COMPLETED, s[idx3])
        assertTrue(LearnPath.isAccessible(s[idx3]))
        assertEquals(0, LearnPath.currentIndex(s, nodes))
    }

    @Test
    fun `premium stages gate free practitioners without dead-ending the path`() {
        val s = states(premium = false)
        val premiumLesson = nodes.first {
            it.kind == PathNodeKind.LESSON && it.premiumGated
        }
        assertEquals(PathNodeState.PREMIUM, s[nodes.indexOf(premiumLesson)])
        // Closed-door lessons in premium stages stay open info cards.
        val closedDoor = nodes.firstOrNull { it.closedDoor && it.stageIndex > 0 }
        if (closedDoor != null) {
            assertTrue(s[nodes.indexOf(closedDoor)] != PathNodeState.PREMIUM)
        }
        // For a premium practitioner the same node is on the path.
        val sp = states(premium = true)
        assertTrue(sp[nodes.indexOf(premiumLesson)] != PathNodeState.PREMIUM)
    }

    @Test
    fun `kriya talk node completes when the talk is heard`() {
        val node = nodes.first { it.kind == PathNodeKind.KRIYA_TALK }
        assertFalse(LearnPath.isCompleted(node, emptySet(), emptySet(), emptySet()))
        assertTrue(
            LearnPath.isCompleted(
                node, emptySet(), emptySet(), setOf(node.kriyaTalk!!.id)
            )
        )
    }

    @Test
    fun `progress counts completable nodes only`() {
        val (done, total) = LearnPath.progress(nodes, emptySet(), emptySet(), emptySet())
        assertEquals(0, done)
        assertEquals(nodes.count { !it.isDoorway }, total)
        val (done2, _) = LearnPath.progress(
            nodes, setOf(nodes[0].id), emptySet(), emptySet()
        )
        assertEquals(1, done2)
    }
}
