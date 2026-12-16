package com.kriyabreathing.app.data

/**
 * Learn path (v0.7.0): the Duolingo-style roadmap logic.
 *
 * The path is one ordered sequence of nodes woven from the existing
 * curriculum: every lesson contributes a Lesson node, a Practice
 * node (when the lesson names a practise technique) and a Talk node
 * (when the lesson names a study Talk). Kriya Talk nodes are woven
 * in after the lineage lesson of Stage 1: today's Kriya Talk, then
 * the always-open Talk with Kriyaba node.
 *
 * Unlock rule (progressive, grandfather-safe): a node is accessible
 * when it is already completed, or when every earlier completable
 * node is completed (it is the current node). Premium gating is
 * unchanged: premium lessons/talks in premium stages still route to
 * the paywall for free practitioners, and closed-door lessons stay
 * open info cards for everyone. A premium-locked node does not
 * block the path for a free practitioner — the current node is the
 * first incomplete node the practitioner can actually open.
 *
 * Completion criteria:
 *  - Lesson: read to the end of the Read tab, or marked complete.
 *  - Practice: the technique session ran to its natural end.
 *  - Talk: listened to the end, or marked complete.
 *  - Kriya Talk: listened to ≥90% (see [KriyaTalks.isHeardAt]).
 *  - Talk with Kriyaba: a doorway, not a task — always open.
 */
enum class PathNodeKind { LESSON, PRACTICE, TALK, KRIYA_TALK, KRIYABA }

enum class PathNodeState { COMPLETED, CURRENT, LOCKED, PREMIUM }

data class PathNode(
    /** Stable id: lesson id, "practice:<lessonId>", "talk:<talkId>",
     *  "kriya-talk:<talkId>", "kriyaba". */
    val id: String,
    val kind: PathNodeKind,
    val stageIndex: Int,
    val stageTitle: String,
    val title: String,
    /** One short meta line for the detail sheet (never on the path). */
    val meta: String,
    val lesson: Lesson? = null,
    val talk: Talk? = null,
    val kriyaTalk: KriyaTalk? = null,
    val techniqueId: String? = null,
    /** True when this node needs Premium for a free practitioner. */
    val premiumGated: Boolean = false,
    /** Closed-door info lessons: open to everyone, never procedural. */
    val closedDoor: Boolean = false
) {
    /** Doorways (Talk with Kriyaba) are never locked or completed. */
    val isDoorway: Boolean get() = kind == PathNodeKind.KRIYABA
}

object LearnPath {

    /** Practice-node completion id for [lessonId]. */
    fun practiceNodeId(lessonId: String): String = "practice:$lessonId"

    /** Talk-node completion id for [talkId]. */
    fun talkNodeId(talkId: String): String = "talk:$talkId"

    /** Kriya Talk node id for [talkId]. */
    fun kriyaTalkNodeId(talkId: String): String = "kriya-talk:$talkId"

    const val KRIYABA_NODE_ID = "kriyaba"

    /**
     * Builds the full node sequence from the curriculum. Kriya Talk
     * nodes are woven in after the Stage 1 lineage lesson
     * ("foundations-5-the-lineage") when present, else at the end of
     * Stage 1.
     */
    fun buildNodes(
        stages: List<LearnStage> = LearnContent.stages,
        kriyaTalks: List<KriyaTalk> = KriyaTalks.all
    ): List<PathNode> {
        val nodes = mutableListOf<PathNode>()
        var kriyaWoven = false
        stages.forEachIndexed { stageIndex, stage ->
            stage.lessons.forEach { lesson ->
                val gated = stage.premium && !lesson.closedDoor
                nodes += PathNode(
                    id = lesson.id,
                    kind = PathNodeKind.LESSON,
                    stageIndex = stageIndex,
                    stageTitle = stage.title,
                    title = lesson.title,
                    meta = if (lesson.closedDoor) "Learned from a teacher · information only"
                    else "${lesson.minutes} min · Read · Listen · Practise · Reflect",
                    lesson = lesson,
                    premiumGated = gated,
                    closedDoor = lesson.closedDoor
                )
                lesson.practiseTechniqueId?.let { techId ->
                    val techName = runCatching { Techniques.byIdOrSilence(techId).name }
                        .getOrDefault("Guided practice")
                    nodes += PathNode(
                        id = practiceNodeId(lesson.id),
                        kind = PathNodeKind.PRACTICE,
                        stageIndex = stageIndex,
                        stageTitle = stage.title,
                        title = techName,
                        meta = "Guided practice · completes when the sitting ends",
                        lesson = lesson,
                        techniqueId = techId,
                        premiumGated = gated
                    )
                }
                lesson.talkId?.let { talkId ->
                    Talks.byId(talkId)?.let { talk ->
                        nodes += PathNode(
                            id = talkNodeId(talk.id),
                            kind = PathNodeKind.TALK,
                            stageIndex = stageIndex,
                            stageTitle = stage.title,
                            title = talk.title,
                            meta = "${talk.series} · about ${talk.minutes} minutes",
                            lesson = lesson,
                            talk = talk,
                            premiumGated = gated || !talk.isFreeShelf
                        )
                    }
                }
                if (!kriyaWoven && lesson.id == "foundations-5-the-lineage") {
                    nodes += kriyaTalkNodes(stageIndex, stage.title, kriyaTalks)
                    kriyaWoven = true
                }
            }
            if (!kriyaWoven && stageIndex == 0) {
                nodes += kriyaTalkNodes(stageIndex, stage.title, kriyaTalks)
                kriyaWoven = true
            }
        }
        // Study Talks no lesson points to still belong on the path —
        // nothing from the old Learn screen is dropped.
        val referenced = stages.flatMap { it.lessons }.mapNotNull { it.talkId }.toSet()
        Talks.all.filter { it.id !in referenced }.forEach { talk ->
            nodes += PathNode(
                id = talkNodeId(talk.id),
                kind = PathNodeKind.TALK,
                stageIndex = stages.size,
                stageTitle = "Talks",
                title = talk.title,
                meta = "${talk.series} · about ${talk.minutes} minutes",
                talk = talk,
                premiumGated = !talk.isFreeShelf
            )
        }
        return nodes
    }

    private fun kriyaTalkNodes(
        stageIndex: Int,
        stageTitle: String,
        kriyaTalks: List<KriyaTalk>
    ): List<PathNode> {
        val out = mutableListOf<PathNode>()
        kriyaTalks.forEachIndexed { index, talk ->
            out += PathNode(
                id = kriyaTalkNodeId(talk.id),
                kind = PathNodeKind.KRIYA_TALK,
                stageIndex = stageIndex,
                stageTitle = stageTitle,
                title = talk.title,
                meta = "Kriya Talk · ${talk.seconds} seconds · Hindi & English voice",
                kriyaTalk = talk,
                premiumGated = !KriyaTalks.isFree(index)
            )
        }
        out += PathNode(
            id = KRIYABA_NODE_ID,
            kind = PathNodeKind.KRIYABA,
            stageIndex = stageIndex,
            stageTitle = stageTitle,
            title = "Talk with Kriyaba",
            meta = "Ask by voice or text · AI companion, grounded in our library"
        )
        return out
    }

    /** True when [node] is completed under the stored progress sets. */
    fun isCompleted(
        node: PathNode,
        completedLessons: Set<String>,
        completedNodes: Set<String>,
        heardKriyaTalks: Set<String>
    ): Boolean = when (node.kind) {
        PathNodeKind.LESSON -> node.id in completedLessons
        PathNodeKind.PRACTICE, PathNodeKind.TALK -> node.id in completedNodes
        PathNodeKind.KRIYA_TALK -> node.kriyaTalk?.id in heardKriyaTalks
        PathNodeKind.KRIYABA -> false
    }

    /**
     * State of every node, in path order. The current node is the
     * first incomplete node the practitioner can open (premium-gated
     * nodes are skipped over for free practitioners so the path
     * never dead-ends at a paywall). Completed nodes stay completed
     * and openable wherever they sit (grandfathering).
     */
    fun states(
        nodes: List<PathNode>,
        completedLessons: Set<String>,
        completedNodes: Set<String>,
        heardKriyaTalks: Set<String>,
        isPremium: Boolean,
        premiumEnabled: Boolean = PremiumConfig.ENABLED
    ): List<PathNodeState> {
        var currentAssigned = false
        return nodes.map { node ->
            when {
                node.isDoorway -> PathNodeState.CURRENT
                isCompleted(node, completedLessons, completedNodes, heardKriyaTalks) ->
                    PathNodeState.COMPLETED
                PremiumConfig.pathNodePaywalled(
                    enabled = premiumEnabled,
                    entitlementPremium = isPremium,
                    premiumGated = node.premiumGated
                ) -> PathNodeState.PREMIUM
                !currentAssigned -> {
                    currentAssigned = true
                    PathNodeState.CURRENT
                }
                else -> PathNodeState.LOCKED
            }
        }
    }

    /** Index of the current (next) node, or -1 when the path is done. */
    fun currentIndex(states: List<PathNodeState>, nodes: List<PathNode>): Int =
        states.indices.firstOrNull { i ->
            states[i] == PathNodeState.CURRENT && !nodes[i].isDoorway
        } ?: -1

    /** Accessible = completed, current, or a doorway. Premium nodes
     *  open the paywall; locked nodes explain themselves. */
    fun isAccessible(state: PathNodeState): Boolean =
        state == PathNodeState.COMPLETED || state == PathNodeState.CURRENT

    /** Completed count / completable count for the progress line. */
    fun progress(
        nodes: List<PathNode>,
        completedLessons: Set<String>,
        completedNodes: Set<String>,
        heardKriyaTalks: Set<String>
    ): Pair<Int, Int> {
        val completable = nodes.filter { !it.isDoorway }
        val done = completable.count {
            isCompleted(it, completedLessons, completedNodes, heardKriyaTalks)
        }
        return done to completable.size
    }
}
