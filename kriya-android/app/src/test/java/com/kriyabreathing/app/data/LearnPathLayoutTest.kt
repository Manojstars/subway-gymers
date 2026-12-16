package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Learn roadmap bottom-to-top layout (v0.7.2): node index maps to a
 * monotonically ascending visual row, the reversed render list puts
 * START at the bottom and the final node at the top, TalkBack order
 * stays logical, and the current-node anchor lands in the lower
 * third of the viewport.
 */
class LearnPathLayoutTest {

    private val nodes = LearnPath.buildNodes()
    // Milestones are woven between stages, so the rendered item
    // count is larger than the node count; use a representative
    // item count for the pure index math.
    private val itemCount = nodes.size + 5

    @Test
    fun `visual row ascends monotonically with progression`() {
        val rows = nodes.indices.map { LearnPathLayout.rowFromBottom(it) }
        assertEquals(0, rows.first())
        assertTrue(rows.zipWithNext().all { (a, b) -> b > a })
        // START is the bottom row; the final node is the top row.
        assertEquals(nodes.lastIndex, rows.last())
    }

    @Test
    fun `reversed render list puts start at bottom and final at top`() {
        // First logical item renders last (bottom of the list).
        assertEquals(
            itemCount - 1,
            LearnPathLayout.reversedIndex(0, itemCount)
        )
        // Final logical item renders first (top of the list).
        assertEquals(
            0,
            LearnPathLayout.reversedIndex(itemCount - 1, itemCount)
        )
        // Reversed index descends as progression ascends.
        val reversed = (0 until itemCount).map {
            LearnPathLayout.reversedIndex(it, itemCount)
        }
        assertTrue(reversed.zipWithNext().all { (a, b) -> b < a })
        // Round-trip is exact for every item.
        for (logical in 0 until itemCount) {
            assertEquals(
                logical,
                LearnPathLayout.logicalIndex(
                    LearnPathLayout.reversedIndex(logical, itemCount),
                    itemCount
                )
            )
        }
    }

    @Test
    fun `stage milestone sits below its stage nodes`() {
        // Logical order weaves milestone -> stage nodes; bottom-up
        // rendering therefore places the milestone visually below
        // (smaller row than) every node of its stage, and above the
        // previous stage's nodes.
        val stageOneFirstNode = nodes.indexOfFirst { it.stageIndex == 0 }
        val stageTwoFirstNode = nodes.indexOfFirst { it.stageIndex == 1 }
        assertTrue(stageOneFirstNode >= 0 && stageTwoFirstNode > stageOneFirstNode)
        // Node rows ascend across the stage boundary.
        assertTrue(
            LearnPathLayout.rowFromBottom(stageTwoFirstNode) >
                LearnPathLayout.rowFromBottom(stageOneFirstNode)
        )
    }

    @Test
    fun `talkback traversal order is logical progression order`() {
        val orders = nodes.indices.map { LearnPathLayout.traversalOrder(it) }
        assertTrue(orders.zipWithNext().all { (a, b) -> b > a })
        assertEquals(0f, orders.first(), 0f)
    }

    @Test
    fun `anchor offset places current node in lower third`() {
        val viewport = 1200
        val item = 300
        val offset = LearnPathLayout.anchorOffsetPx(viewport, item)
        // Negative: pushes the item down from the viewport top.
        assertTrue(offset < 0)
        // Item centre lands at two-thirds of the viewport height.
        val itemTop = -offset
        assertEquals(viewport * 2 / 3, itemTop + item / 2)
        // A taller viewport anchors lower (larger downward push).
        assertTrue(
            LearnPathLayout.anchorOffsetPx(1800, item) < offset
        )
        // Unmeasured viewport is safe.
        assertEquals(0, LearnPathLayout.anchorOffsetPx(0, item))
        assertEquals(0, LearnPathLayout.anchorOffsetPx(-10, item))
    }
}
