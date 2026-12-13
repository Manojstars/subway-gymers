package com.kriyabreathing.app.platform

/**
 * Process-wide registry of everything that can make sound or keep a
 * session alive (session engine, guide voice, ambience bed).
 *
 * Why this exists: the session engine runs on its own coroutine scope
 * and the voice plays through the application context, so neither is
 * tied to the Activity lifecycle. When the user swipes the app away
 * from recents, Android destroys the Activity but — with a foreground
 * service running — keeps the process alive, and the session would
 * keep speaking headlessly. The foreground service's
 * [android.app.Service.onTaskRemoved] callback (plus `stopWithTask`
 * in the manifest) now calls [terminateAll] so task removal is
 * terminal: every registered stopper runs exactly once, in
 * registration order, and nothing can restart playback afterwards.
 *
 * Pure Kotlin on purpose: the stop semantics are unit-tested on the
 * JVM (see ActiveSessionRegistryTest).
 */
object ActiveSessionRegistry {

    private val stoppers = LinkedHashMap<String, () -> Unit>()

    /** Register (or replace) the stopper for [key], e.g. "engine". */
    @Synchronized
    fun register(key: String, stopper: () -> Unit) {
        stoppers[key] = stopper
    }

    /** Remove the stopper for [key] without running it. */
    @Synchronized
    fun unregister(key: String) {
        stoppers.remove(key)
    }

    /**
     * Run every registered stopper exactly once and clear the
     * registry. Idempotent: a second call runs nothing and returns 0.
     * A stopper that throws never blocks the remaining stoppers —
     * silencing the app must not depend on any single component.
     *
     * @return how many stoppers ran.
     */
    fun terminateAll(): Int {
        val toRun: List<() -> Unit>
        synchronized(this) {
            toRun = stoppers.values.toList()
            stoppers.clear()
        }
        var ran = 0
        for (stopper in toRun) {
            runCatching { stopper() }
            ran++
        }
        return ran
    }

    /** True while at least one stopper is registered (tests/diagnostics). */
    @Synchronized
    fun isArmed(): Boolean = stoppers.isNotEmpty()
}
