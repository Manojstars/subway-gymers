package com.kriyabreathing.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.KriyaTalk
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.LearnPath
import com.kriyabreathing.app.data.LearnPathLayout
import com.kriyabreathing.app.data.Lesson
import com.kriyabreathing.app.data.PathNode
import com.kriyabreathing.app.data.PathNodeKind
import com.kriyabreathing.app.data.PathNodeState
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.Talk
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// =====================================================================
// Learn path (v0.7.0; bottom-to-top v0.7.2) — Duolingo-style roadmap.
//
// Design brief (Master Prompt §1): Learn is a winding path of quiet
// steps — one node, one action, almost no text until tapped. The
// current step pulses gold; completed steps carry a check; locked
// steps rest dimmed. Stage milestones break the path into chapters.
// Tokens: Temple Gold family (KriyaColors); the path line is gold
// where walked, taupe where not. States: empty progress, current,
// completed, locked, premium, path-complete. Reduced motion: no
// pulse, static ring. TalkBack: every node announces stage, kind,
// title and state.
//
// v0.7.2 (Manu: "Learn module from bottom, the roadmap goes from
// bottom to top"): the header stays fixed at the top; the roadmap
// body renders in reverse so START rests at the bottom and the
// path climbs upward — completed trail below the current node,
// locked steps above. Entry anchors the current node in the lower
// third of the viewport so the path ahead rises above it. Logical
// order, unlock rules and TalkBack traversal (START first) are
// unchanged; see LearnPathLayout for the index/anchor math.
// =====================================================================

private val NodeOffsetsDp = listOf(0, 52, 76, 52, 0, -52, -76, -52)
private const val NODE_ROW_DP = 116

private sealed interface PathItem {
    val logicalIndex: Int

    data class Milestone(
        override val logicalIndex: Int,
        val stageIndex: Int,
        val title: String,
        val subtitle: String
    ) : PathItem

    data class Node(
        override val logicalIndex: Int,
        val nodeIndex: Int
    ) : PathItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnPathScreen(
    completedLessons: Set<String>,
    completedNodes: Set<String>,
    heardKriyaTalks: Set<String>,
    onLesson: (Lesson) -> Unit,
    onPractice: (PathNode) -> Unit,
    onTalk: (Talk) -> Unit,
    onPlayKriyaTalk: (KriyaTalk) -> Unit,
    onTalkWithKriyaba: () -> Unit,
    onPaywall: () -> Unit,
    onBack: () -> Unit,
    onAskKb: () -> Unit = {},
    profile: com.kriyabreathing.app.data.UserProfile? = null,
    onProfile: () -> Unit = {},
    onCalendar: () -> Unit = {},
    onPosture: (Technique) -> Unit = {}
) {
    val isPremium = PremiumGate.premiumUnlocked
    val nodes = remember { LearnPath.buildNodes() }
    val states = remember(completedLessons, completedNodes, heardKriyaTalks, isPremium) {
        LearnPath.states(nodes, completedLessons, completedNodes, heardKriyaTalks, isPremium)
    }
    val currentIdx = LearnPath.currentIndex(states, nodes)
    val (doneCount, totalCount) = LearnPath.progress(
        nodes, completedLessons, completedNodes, heardKriyaTalks
    )
    val items = remember(nodes) { buildPathItems(nodes) }
    // Bottom-to-top: the roadmap body renders in reverse inside a
    // normal top-down list (final node at the top, START at the
    // bottom). Logical order is preserved in each item.
    val displayItems = remember(items) { items.reversed() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<PathNode?>(null) }
    val reducedMotion = rememberReducedMotion()
    val density = LocalDensity.current

    // Render-list index of the current node, or -1 when the path
    // is complete.
    fun currentDisplayIndex(): Int {
        if (currentIdx < 0) return -1
        val logical = items.indexOfFirst {
            it is PathItem.Node && it.nodeIndex == currentIdx
        }
        return if (logical < 0) -1
        else LearnPathLayout.reversedIndex(logical, items.size)
    }

    suspend fun anchorOffsetPx(): Int {
        val viewport = snapshotFlow { listState.layoutInfo.viewportSize.height }
            .first { it > 0 }
        val itemPx = with(density) { NODE_ROW_DP.dp.roundToPx() }
        return LearnPathLayout.anchorOffsetPx(viewport, itemPx)
    }

    // On entry (and when completion advances the path) the current
    // step anchors in the lower third of the viewport, the path
    // ahead rising above it — no blank void for a new practitioner.
    LaunchedEffect(currentIdx) {
        val displayIndex = currentDisplayIndex()
        if (displayIndex >= 0) {
            listState.scrollToItem(displayIndex, anchorOffsetPx())
        }
    }

    fun openNode(node: PathNode) {
        val state = states[nodes.indexOf(node)]
        when {
            node.isDoorway -> onTalkWithKriyaba()
            state == PathNodeState.PREMIUM -> onPaywall()
            state == PathNodeState.LOCKED -> selected = node
            else -> when (node.kind) {
                PathNodeKind.LESSON -> node.lesson?.let(onLesson)
                PathNodeKind.PRACTICE -> onPractice(node)
                PathNodeKind.TALK -> node.talk?.let(onTalk)
                PathNodeKind.KRIYA_TALK -> node.kriyaTalk?.let(onPlayKriyaTalk)
                PathNodeKind.KRIYABA -> onTalkWithKriyaba()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream).templeGlow()
            .semantics { isTraversalGroup = true }
    ) {
        // Header stays fixed at the top (v0.7.2); only the roadmap
        // body below it reverses to climb bottom-to-top.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .semantics { traversalIndex = -1f }
        ) {
                SectionHeader(
                    title = "Learn",
                    subtitle = stringResource(R.string.learn_path_subtitle),
                    profileName = profile?.displayName.orEmpty(),
                    onProfile = onProfile
                )
                // v0.8.0 Learn scene header.
                SceneHeaderImage(
                    artRes = R.drawable.art_scene_learn,
                    heightDp = 120,
                    focalX = 0.25f, focalY = 0.21f,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    stringResource(R.string.learn_path_progress, doneCount, totalCount),
                    fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                    modifier = Modifier.padding(top = 4.dp)
                )
                // v0.9.1: progress path draw-in (header bar animates
                // to the walked fraction; decorative — the text
                // above carries the numbers for TalkBack).
                val pathProgress by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (totalCount == 0) 0f
                        else doneCount.toFloat() / totalCount.toFloat(),
                    animationSpec = if (reducedMotion)
                        androidx.compose.animation.core.snap()
                    else tween(KriyaMotion.CeremonyMs, easing = KriyaMotion.Emphasized),
                    label = "pathProgress"
                )
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { pathProgress },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clearAndSetSemantics { },
                    color = KriyaColors.GoldIcon,
                    trackColor = KriyaColors.Taupe
                )
                if (currentIdx >= 0) {
                    val continuePress = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Button(
                        interactionSource = continuePress,
                        // v0.7.4: Continue goes straight into the
                        // current step — no intermediate sheet. The
                        // sheet remains for locked/completed nodes.
                        onClick = { openNode(nodes[currentIdx]) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KriyaColors.GoldEnd,
                            contentColor = KriyaColors.OnGold
                        ),
                        shape = RoundedCornerShape(Tokens.RadiusPill),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp).kriyaPressScale(continuePress)
                    ) {
                        Text(
                            stringResource(R.string.learn_path_continue),
                            fontWeight = FontWeight.SemiBold, fontSize = 16.sp
                        )
                    }
                } else {
                    Text(
                        stringResource(R.string.learn_path_done_title),
                        fontFamily = KriyaFonts.Display, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        stringResource(R.string.learn_path_done_body),
                        fontSize = 13.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuietChip(KriyaIcons.Question, stringResource(R.string.learn_path_ask_library)) { onAskKb() }
                    QuietChip(KriyaIcons.Calendar, stringResource(R.string.learn_path_calendar)) { onCalendar() }
                    QuietChip(KriyaIcons.Lotus, stringResource(R.string.learn_path_posture)) {
                        // Posture & preparation sits at the base of
                        // the path (last item in the reversed list).
                        scope.launch { listState.animateScrollToItem(items.size) }
                    }
                }
                Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth()
                .padding(horizontal = 20.dp)
                .semantics {
                    isTraversalGroup = true
                    traversalIndex = 0f
                }
        ) {
            itemsIndexed(
                displayItems,
                key = { _, item -> item.logicalIndex }
            ) { _, item ->
                when (item) {
                    is PathItem.Milestone -> StageMilestone(
                        logicalIndex = item.logicalIndex,
                        stageIndex = item.stageIndex,
                        title = item.title,
                        subtitle = item.subtitle,
                        nodes = nodes,
                        states = states
                    )
                    is PathItem.Node -> {
                        val node = nodes[item.nodeIndex]
                        val nextState = states.getOrNull(item.nodeIndex + 1)
                        PathNodeRow(
                            node = node,
                            state = states[item.nodeIndex],
                            nodeIndex = item.nodeIndex,
                            logicalIndex = item.logicalIndex,
                            isFirst = item.nodeIndex == 0,
                            isLast = item.nodeIndex == nodes.lastIndex,
                            nextReached = nextState == PathNodeState.COMPLETED ||
                                nextState == PathNodeState.CURRENT ||
                                nodes.getOrNull(item.nodeIndex + 1)?.isDoorway == true,
                            reducedMotion = reducedMotion,
                            onClick = {
                                // Current step (and the Kriyaba
                                // doorway) opens directly; locked,
                                // completed and Premium nodes keep
                                // their explanatory sheet.
                                if (node.isDoorway ||
                                    states[item.nodeIndex] == PathNodeState.CURRENT
                                ) openNode(node) else selected = node
                            }
                        )
                    }
                }
            }

            // Base of the path: posture & preparation, below START.
            // TalkBack reaches it after the path (logical order).
            item {
              Column(
                Modifier.semantics {
                    traversalIndex = items.size.toFloat()
                }
              ) {
                Text(
                    stringResource(R.string.learn_path_posture),
                    fontFamily = KriyaFonts.Display, fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 26.dp)
                )
                Text(
                    "Sit well before you breathe well.",
                    fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Techniques.guided.take(6).forEach { tech ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tokens.RadiusCard))
                            .background(KriyaColors.PaleCream)
                            .kriyaClickable { onPosture(tech) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                tech.name, fontWeight = FontWeight.SemiBold,
                                color = KriyaColors.HeadingBrown, fontSize = 15.sp
                            )
                            Text(
                                "Posture & preparation class", fontSize = 12.sp,
                                color = KriyaColors.SecondaryBrown
                            )
                        }
                        Icon(
                            KriyaIcons.Forward,
                            contentDescription = "Open posture class for ${tech.name}",
                            tint = KriyaColors.Ochre
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(26.dp))
              }
            }
        }
    }

    selected?.let { node ->
        val state = states[nodes.indexOf(node)]
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            containerColor = KriyaColors.PaleCream
        ) {
            NodeSheet(
                node = node,
                state = state,
                onPrimary = {
                    selected = null
                    openNode(node)
                },
                onClose = { selected = null }
            )
        }
    }
}

private fun buildPathItems(nodes: List<PathNode>): List<PathItem> {
    val items = mutableListOf<PathItem>()
    var lastStage = -1
    nodes.forEachIndexed { index, node ->
        if (node.stageIndex != lastStage) {
            lastStage = node.stageIndex
            val stage = LearnContent.stages.getOrNull(node.stageIndex)
            items += PathItem.Milestone(
                logicalIndex = items.size,
                stageIndex = node.stageIndex,
                title = stage?.title ?: node.stageTitle,
                subtitle = stage?.subtitle ?: "Deep talks on Kriya — listen, or read the transcript."
            )
        }
        items += PathItem.Node(logicalIndex = items.size, nodeIndex = index)
    }
    return items
}

@Composable
private fun QuietChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
            .background(KriyaColors.PaleCream)
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(Tokens.RadiusPill))
            .kriyaClickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(16.dp))
        Text(
            "  $label", fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.BodyBrown, maxLines = 1
        )
    }
}

@Composable
private fun StageMilestone(
    logicalIndex: Int,
    stageIndex: Int,
    title: String,
    subtitle: String,
    nodes: List<PathNode>,
    states: List<PathNodeState>
) {
    val stageNodes = nodes.indices.filter { nodes[it].stageIndex == stageIndex && !nodes[it].isDoorway }
    val done = stageNodes.count { states[it] == PathNodeState.COMPLETED }
    // Bottom-to-top: the milestone sits below its stage's nodes, so
    // the chapter break is the larger gap underneath it (toward the
    // previous stage), with a short rise into the first node above.
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp)
            .semantics {
                traversalIndex = LearnPathLayout.traversalOrder(logicalIndex)
            }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
                    .background(KriyaColors.GoldTint)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    stringResource(R.string.learn_path_stage, stageIndex + 1),
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "$done / ${stageNodes.size}",
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown
            )
        }
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            subtitle, fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun PathNodeRow(
    node: PathNode,
    state: PathNodeState,
    nodeIndex: Int,
    logicalIndex: Int,
    isFirst: Boolean,
    isLast: Boolean,
    nextReached: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val offsetDp = NodeOffsetsDp[nodeIndex % NodeOffsetsDp.size]
    val prevOffsetDp = NodeOffsetsDp[(nodeIndex - 1).mod(NodeOffsetsDp.size)]
    val nextOffsetDp = NodeOffsetsDp[(nodeIndex + 1) % NodeOffsetsDp.size]
    val reached = state == PathNodeState.COMPLETED || state == PathNodeState.CURRENT
    // Bottom-to-top trail: gold below (walked), taupe above until
    // the next step is reached.
    val lowerLineColor = if (reached) KriyaColors.GoldIcon else KriyaColors.Taupe
    val upperLineColor = if (nextReached) KriyaColors.GoldIcon else KriyaColors.Taupe

    // v0.9.1: pulse on the motion token (1200 ms, emphasized
    // easing, alpha + ring scale); reduced motion = steady ring.
    // The infinite transition exists only on the current node.
    var pulseScale = 1f
    val pulseAlpha = if (state == PathNodeState.CURRENT && !reducedMotion && !node.isDoorway) {
        val transition = rememberInfiniteTransition(label = "nodePulse")
        val a by transition.animateFloat(
            initialValue = 0.35f, targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                tween(KriyaMotion.PulseMs, easing = KriyaMotion.Emphasized),
                RepeatMode.Reverse
            ),
            label = "nodePulseAlpha"
        )
        val sc by transition.animateFloat(
            initialValue = 1f, targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                tween(KriyaMotion.PulseMs, easing = KriyaMotion.Emphasized),
                RepeatMode.Reverse
            ),
            label = "nodePulseScale"
        )
        pulseScale = sc
        a
    } else 0.9f
    // Path draw-in on first composition of the row (ceremony
    // duration, stagger-capped by node order); reduced = whole.
    var drawn by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            kotlinx.coroutines.delay(
                KriyaMotion.staggerDelayMs(nodeIndex).toLong()
            )
            drawn = true
        }
    }
    val drawProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (drawn) 1f else 0f,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.snap()
            else tween(KriyaMotion.CeremonyMs, easing = KriyaMotion.Emphasized),
        label = "pathDrawIn"
    )

    val kindLabel = stringResource(
        when (node.kind) {
            PathNodeKind.LESSON -> R.string.learn_path_node_lesson
            PathNodeKind.PRACTICE -> R.string.learn_path_node_practice
            PathNodeKind.TALK -> R.string.learn_path_node_talk
            PathNodeKind.KRIYA_TALK -> R.string.learn_path_node_kriya_talk
            PathNodeKind.KRIYABA -> R.string.learn_path_node_kriyaba
        }
    )
    val stateLabel = stringResource(
        when {
            node.isDoorway -> R.string.learn_path_current
            state == PathNodeState.COMPLETED -> R.string.learn_path_completed
            state == PathNodeState.CURRENT -> R.string.learn_path_current
            state == PathNodeState.PREMIUM -> R.string.learn_path_premium_body
            else -> R.string.learn_path_locked
        }
    )
    val description = "${node.stageTitle}, $kindLabel: ${node.title}. $stateLabel"

    Box(
        Modifier.fillMaxWidth().height(NODE_ROW_DP.dp)
            .semantics {
                contentDescription = description
                role = Role.Button
                // TalkBack walks the logical progression (START
                // first) even though the path renders bottom-up.
                traversalIndex = LearnPathLayout.traversalOrder(logicalIndex)
            }
            .clickable { onClick() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val ownX = centerX + offsetDp.dp.toPx()
            val prevX = centerX + prevOffsetDp.dp.toPx()
            val nextX = centerX + nextOffsetDp.dp.toPx()
            // Circle centre: pill/spacer (24dp) + half the 64dp node.
            val midY = 56.dp.toPx()
            val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            // Lower segment: previous step (below) climbs into this
            // node. START has nothing below it.
            if (!isFirst) {
                val lower = Path().apply {
                    moveTo(prevX, size.height * 1.14f)
                    quadraticBezierTo(prevX, midY, ownX, midY)
                }
                drawPath(
                    path = partialPath(lower, drawProgress),
                    color = lowerLineColor, style = stroke
                )
            }
            // Upper segment: this node climbs toward the next step
            // (above). The final node has nothing above it.
            if (!isLast) {
                val upper = Path().apply {
                    moveTo(ownX, midY)
                    quadraticBezierTo(ownX, -size.height * 0.14f, nextX, -size.height * 0.14f)
                }
                drawPath(
                    path = partialPath(upper, drawProgress),
                    color = upperLineColor, style = stroke
                )
            }
        }

        Column(
            Modifier.align(Alignment.TopCenter).offset(x = offsetDp.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state == PathNodeState.CURRENT && !node.isDoorway) {
                Box(
                    Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
                        .background(KriyaColors.GoldEnd)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        stringResource(R.string.learn_path_start).uppercase(),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.OnGold
                    )
                }
                Spacer(Modifier.height(4.dp))
            } else {
                Spacer(Modifier.height(24.dp))
            }

            Box(contentAlignment = Alignment.Center) {
                if (state == PathNodeState.CURRENT && !node.isDoorway) {
                    Box(
                        Modifier.size(78.dp)
                            .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                            .clip(CircleShape)
                            .border(3.dp, KriyaColors.GoldIcon.copy(alpha = pulseAlpha), CircleShape)
                    )
                }
                NodeCircle(node = node, state = state)
            }

            Text(
                node.title,
                fontSize = 13.sp,
                fontWeight = if (state == PathNodeState.CURRENT) FontWeight.SemiBold else FontWeight.Normal,
                color = when (state) {
                    PathNodeState.LOCKED -> KriyaColors.SecondaryBrown
                    else -> KriyaColors.HeadingBrown
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                // Soft cream backdrop: the climbing curve passes
                // behind the label without striking through it.
                modifier = Modifier.width(168.dp).padding(top = 6.dp)
                    .background(
                        KriyaColors.Cream.copy(alpha = 0.88f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .alpha(if (state == PathNodeState.LOCKED) 0.75f else 1f)
            )
        }
    }
}

@Composable
private fun NodeCircle(node: PathNode, state: PathNodeState) {
    val fill = when {
        node.isDoorway -> DarkTemple.Bg
        state == PathNodeState.COMPLETED -> KriyaColors.GoldEnd
        state == PathNodeState.CURRENT -> KriyaColors.PaleCream
        state == PathNodeState.PREMIUM -> KriyaColors.GoldTint
        else -> KriyaColors.Taupe
    }
    val glyphTint = when {
        node.isDoorway -> DarkTemple.Gold
        state == PathNodeState.COMPLETED -> KriyaColors.OnGold
        state == PathNodeState.LOCKED -> KriyaColors.SecondaryBrown
        else -> KriyaColors.GoldIcon
    }
    Box(
        Modifier.size(64.dp).clip(CircleShape).background(fill)
            .border(
                width = if (state == PathNodeState.CURRENT) 3.dp else 1.5.dp,
                color = when {
                    node.isDoorway -> DarkTemple.Gold
                    state == PathNodeState.LOCKED -> KriyaColors.OutlineStrong
                    else -> KriyaColors.GoldIcon
                },
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        when (node.kind) {
            PathNodeKind.KRIYA_TALK, PathNodeKind.KRIYABA -> {
                Image(
                    painter = painterResource(R.drawable.art_kriyaba_golden),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    // Golden art is 4:5 in a square node: bias up
                    // so the crown is not clipped by the circle.
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.55f)
                )
                if (node.kind == PathNodeKind.KRIYABA) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape)
                            .background(KriyaColors.GoldEnd)
                            .border(1.5.dp, KriyaColors.PaleCream, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            KriyaIcons.Mic, contentDescription = null,
                            tint = KriyaColors.OnGold, modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            else -> Icon(
                when (node.kind) {
                    PathNodeKind.LESSON -> KriyaIcons.Learn
                    PathNodeKind.PRACTICE -> KriyaIcons.Lotus
                    else -> KriyaIcons.Voice
                },
                contentDescription = null, tint = glyphTint, modifier = Modifier.size(28.dp)
            )
        }
        if (state == PathNodeState.COMPLETED) {
            Box(
                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape)
                    .background(KriyaColors.Success)
                    .border(1.5.dp, KriyaColors.PaleCream, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    KriyaIcons.Check, contentDescription = null,
                    tint = KriyaColors.White, modifier = Modifier.size(12.dp)
                )
            }
        }
        if (state == PathNodeState.LOCKED || state == PathNodeState.PREMIUM) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape)
                    .background(KriyaColors.PaleCream)
                    .border(1.5.dp, KriyaColors.Taupe, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    KriyaIcons.Lock, contentDescription = null,
                    tint = KriyaColors.SecondaryBrown, modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun NodeSheet(
    node: PathNode,
    state: PathNodeState,
    onPrimary: () -> Unit,
    onClose: () -> Unit
) {
    val kindLabel = stringResource(
        when (node.kind) {
            PathNodeKind.LESSON -> R.string.learn_path_node_lesson
            PathNodeKind.PRACTICE -> R.string.learn_path_node_practice
            PathNodeKind.TALK -> R.string.learn_path_node_talk
            PathNodeKind.KRIYA_TALK -> R.string.learn_path_node_kriya_talk
            PathNodeKind.KRIYABA -> R.string.learn_path_node_kriyaba
        }
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                kindLabel.uppercase(),
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
            )
            Spacer(Modifier.width(8.dp))
            when {
                state == PathNodeState.COMPLETED -> Text(
                    stringResource(R.string.learn_path_completed),
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Success
                )
                state == PathNodeState.PREMIUM -> PremiumBadge()
                node.closedDoor -> Text(
                    "Closed door", fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                )
            }
        }
        Text(
            node.title, fontFamily = KriyaFonts.Display, fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            node.meta, fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 4.dp)
        )
        when (state) {
            PathNodeState.LOCKED -> Text(
                stringResource(R.string.learn_path_locked_body),
                fontSize = 14.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 12.dp)
            )
            PathNodeState.PREMIUM -> Text(
                stringResource(R.string.learn_path_premium_body),
                fontSize = 14.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 12.dp)
            )
            else -> {}
        }
        Spacer(Modifier.height(18.dp))
        when (state) {
            PathNodeState.LOCKED -> OutlinedButton(
                onClick = onClose,
                shape = RoundedCornerShape(Tokens.RadiusPill),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(stringResource(R.string.learn_path_close), color = KriyaColors.Ochre)
            }
            PathNodeState.PREMIUM -> Button(
                onClick = onPrimary,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold
                ),
                shape = RoundedCornerShape(Tokens.RadiusPill),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(stringResource(R.string.learn_path_see_premium), fontWeight = FontWeight.SemiBold)
            }
            else -> Button(
                onClick = onPrimary,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold
                ),
                shape = RoundedCornerShape(Tokens.RadiusPill),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    stringResource(
                        when (node.kind) {
                            PathNodeKind.LESSON ->
                                if (state == PathNodeState.COMPLETED) R.string.learn_path_continue_lesson
                                else R.string.learn_path_begin_lesson
                            PathNodeKind.PRACTICE -> R.string.learn_path_begin_practice
                            PathNodeKind.TALK -> R.string.learn_path_listen_talk
                            PathNodeKind.KRIYA_TALK -> R.string.learn_path_open_talk
                            PathNodeKind.KRIYABA -> R.string.learn_path_talk_kriyaba
                        }
                    ),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.learn_path_close), color = KriyaColors.SecondaryBrown)
        }
        Spacer(Modifier.height(14.dp))
    }
}


/** First [fraction] of [path] by arc length (path draw-in). */
private fun partialPath(path: Path, fraction: Float): Path {
    if (fraction >= 1f) return path
    if (fraction <= 0f) return Path()
    val measure = PathMeasure()
    measure.setPath(path, false)
    val out = Path()
    measure.getSegment(0f, measure.length * fraction, out, true)
    return out
}
