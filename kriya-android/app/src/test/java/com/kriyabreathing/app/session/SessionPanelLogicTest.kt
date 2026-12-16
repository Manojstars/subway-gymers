package com.kriyabreathing.app.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Session panel exit rules (v0.7.1, Manu's phone test): Back and
 * tap-outside close the sound panel first; End is never the
 * panel's exit; the session keeps running throughout.
 */
class SessionPanelLogicTest {

    @Test
    fun `back closes the panel before it can exit the session`() {
        assertEquals(
            SessionPanelLogic.BackAction.CLOSE_PANEL,
            SessionPanelLogic.backAction(panelOpen = true)
        )
        assertEquals(
            SessionPanelLogic.BackAction.EXIT_SESSION,
            SessionPanelLogic.backAction(panelOpen = false)
        )
    }

    @Test
    fun `tap outside dismisses only an open panel`() {
        assertTrue(SessionPanelLogic.tapOutsideDismisses(panelOpen = true))
        assertFalse(SessionPanelLogic.tapOutsideDismisses(panelOpen = false))
    }

    @Test
    fun `end control hides while a panel is open`() {
        assertFalse(SessionPanelLogic.showEndControl(panelOpen = true))
        assertTrue(SessionPanelLogic.showEndControl(panelOpen = false))
    }

    @Test
    fun `chrome never auto-hides an open panel`() {
        assertFalse(SessionPanelLogic.chromeMayAutoHide(panelOpen = true))
        assertTrue(SessionPanelLogic.chromeMayAutoHide(panelOpen = false))
    }
}
