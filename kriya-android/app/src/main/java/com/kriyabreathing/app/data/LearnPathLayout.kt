package com.kriyabreathing.app.data

/**
 * Learn roadmap layout (v0.7.2): the path climbs bottom-to-top
 * (Manu, 2026-12-16: "Learn module from bottom, the roadmap goes
 * from bottom to top").
 *
 * The curriculum keeps one logical order — START first, final node
 * last — and unlock/completion logic in [LearnPath] is unchanged.
 * Only the visual layout reverses: logical index 0 sits at the
 * bottom of the scrollable path and each later step sits above the
 * one before it, so the completed trail rests below the current
 * node and locked steps rise above it.
 *
 * The screen renders the item list in reverse inside a normal
 * top-down LazyColumn (header fixed above it). These helpers are
 * the pure index/anchor math behind that rendering, unit-tested
 * without Compose.
 */
object LearnPathLayout {

    /**
     * Visual row of a logical item, counting from the bottom of the
     * path: logical 0 (START / first milestone) is row 0 at the
     * bottom, and the row grows monotonically with progression.
     */
    fun rowFromBottom(logicalIndex: Int): Int = logicalIndex

    /**
     * Index of a logical item inside the reversed (top-down render)
     * list: the final logical item renders first (at the top), the
     * first logical item renders last (at the bottom).
     */
    fun reversedIndex(logicalIndex: Int, itemCount: Int): Int =
        itemCount - 1 - logicalIndex

    /** Inverse of [reversedIndex]. */
    fun logicalIndex(reversedIndex: Int, itemCount: Int): Int =
        itemCount - 1 - reversedIndex

    /**
     * Accessibility traversal order: logical progression order,
     * START first, regardless of visual position.
     */
    fun traversalOrder(logicalIndex: Int): Float = logicalIndex.toFloat()

    /**
     * Scroll offset for anchoring an item in the lower third of the
     * viewport inside the top-down reversed list, so the path ahead
     * rises above the current node. LazyColumn's scrollToItem puts
     * the item top at the viewport top; a negative offset pushes it
     * down by that many pixels. The item centre lands at two-thirds
     * of the viewport height. Returns 0 when the viewport is not
     * measured yet or too small to anchor meaningfully.
     */
    fun anchorOffsetPx(viewportHeightPx: Int, itemHeightPx: Int): Int {
        if (viewportHeightPx <= 0 || itemHeightPx < 0) return 0
        val targetTopPx = (viewportHeightPx * 2 / 3) - (itemHeightPx / 2)
        return -targetTopPx.coerceAtLeast(0)
    }
}
