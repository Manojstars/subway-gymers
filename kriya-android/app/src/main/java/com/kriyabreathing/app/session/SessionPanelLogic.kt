package com.kriyabreathing.app.session

/**
 * Session overlay-panel exit logic (v0.7.1, Manu's phone test:
 * the sound/ambience panel was "hard to exit" and End exited the
 * breathing itself).
 *
 * Pure decisions, unit-tested; SessionScreen wires them to
 * BackHandler, the panel close button and tap-outside.
 *
 * Rules:
 *  - Back with a panel open closes the panel, never the session.
 *  - Tap outside an open panel closes the panel.
 *  - The session End control is hidden while a panel is open, so
 *    it can never be mistaken for the panel's exit.
 *  - The session keeps running throughout.
 */
object SessionPanelLogic {

    enum class BackAction { CLOSE_PANEL, EXIT_SESSION }

    fun backAction(panelOpen: Boolean): BackAction =
        if (panelOpen) BackAction.CLOSE_PANEL else BackAction.EXIT_SESSION

    /** True when a scene tap should dismiss the open panel. */
    fun tapOutsideDismisses(panelOpen: Boolean): Boolean = panelOpen

    /** End is offered only when no panel is open. */
    fun showEndControl(panelOpen: Boolean): Boolean = !panelOpen

    /**
     * Chrome auto-hide rules (v0.7.4): never hide an open panel,
     * never hide while paused (the practitioner is looking for the
     * controls), and never hide for profiles that asked for steady
     * controls (55+ — see SessionScreen's keepChromeVisible).
     */
    fun chromeMayAutoHide(
        panelOpen: Boolean,
        paused: Boolean = false,
        keepChromeVisible: Boolean = false
    ): Boolean = !panelOpen && !paused && !keepChromeVisible
}
