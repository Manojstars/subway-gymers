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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.KriyaTalk
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.LearnPath
import com.kriyabreathing.app.data.Lesson
import com.kriyabreathing.app.data.PathNode
import com.kriyabreathing.app.data.PathNodeKind
import com.kriyabreathing.app.data.PathNodeState
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.Talk
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import kotlinx.coroutines.launch

// =====================================================================
// Learn path (v0.7.0) — Duolingo-style roadmap.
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
// =====================================================================

private val NodeOffsetsDp = listOf(0, 52, 76, 52, 0, -52, -76, -52)
private const val NODE_ROW_DP = 116

private sealed interface PathItem {
    data class Milestone(val stageIndex: Int, val title: String, val subtitle: String) : PathItem
    data class Node(val nodeIndex: Int) : PathItem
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
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<PathNode?>(null) }
    val reducedMotion = rememberReducedMotion()

    // The current step is centred on entry.
    LaunchedEffect(currentIdx) {
        if (currentIdx >= 0) {
            val itemIndex = items.indexOfFirst {
                it is PathItem.Node && it.nodeIndex == currentIdx
            }
            if (itemIndex >= 0) listState.scrollToItem(itemIndex + 1) // +1: header item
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

    Column(Modifier.fillMaxSize().background(KriyaColors.Cream)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)
        ) {
            item {
                SectionHeader(
                    title = "Learn",
                    subtitle = stringResource(R.string.learn_path_subtitle),
                    profileName = profile?.displayName.orEmpty(),
                    onProfile = onProfile
                )
                Text(
                    stringResource(R.string.learn_path_progress, doneCount, totalCount),
                    fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (currentIdx >= 0) {
                    Button(
                        onClick = { selected = nodes[currentIdx] },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KriyaColors.GoldEnd,
                            contentColor = KriyaColors.OnGold
                        ),
                        shape = RoundedCornerShape(Tokens.RadiusPill),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp)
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
                        scope.launch { listState.animateScrollToItem(items.size + 1) }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            itemsIndexed(items) { _, item ->
                when (item) {
                    is PathItem.Milestone -> StageMilestone(
                        stageIndex = item.stageIndex,
                        title = item.title,
                        subtitle = item.subtitle,
                        nodes = nodes,
                        states = states
                    )
                    is PathItem.Node -> {
                        val node = nodes[item.nodeIndex]
                        PathNodeRow(
                            node = node,
                            state = states[item.nodeIndex],
                            nodeIndex = item.nodeIndex,
                            isFirst = item.nodeIndex == 0,
                            isLast = item.nodeIndex == nodes.lastIndex,
                            reducedMotion = reducedMotion,
                            onClick = { selected = node }
                        )
                    }
                }
            }

            item {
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
                            .clickable { onPosture(tech) }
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
                stageIndex = node.stageIndex,
                title = stage?.title ?: node.stageTitle,
                subtitle = stage?.subtitle ?: "Deep talks on Kriya — listen, or read the transcript."
            )
        }
        items += PathItem.Node(index)
    }
    return items
}

@Composable
private fun QuietChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
            .background(KriyaColors.PaleCream)
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(Tokens.RadiusPill))
            .clickable { onClick() }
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
    stageIndex: Int,
    title: String,
    subtitle: String,
    nodes: List<PathNode>,
    states: List<PathNodeState>
) {
    val stageNodes = nodes.indices.filter { nodes[it].stageIndex == stageIndex && !nodes[it].isDoorway }
    val done = stageNodes.count { states[it] == PathNodeState.COMPLETED }
    Column(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 4.dp)) {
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
    isFirst: Boolean,
    isLast: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val offsetDp = NodeOffsetsDp[nodeIndex % NodeOffsetsDp.size]
    val prevOffsetDp = NodeOffsetsDp[(nodeIndex - 1).mod(NodeOffsetsDp.size)]
    val nextOffsetDp = NodeOffsetsDp[(nodeIndex + 1) % NodeOffsetsDp.size]
    val reached = state == PathNodeState.COMPLETED || state == PathNodeState.CURRENT
    val lineColor = if (reached) KriyaColors.GoldIcon else KriyaColors.Taupe

    val pulseAlpha = if (state == PathNodeState.CURRENT && !reducedMotion && !node.isDoorway) {
        val transition = rememberInfiniteTransition(label = "nodePulse")
        val a by transition.animateFloat(
            initialValue = 0.35f, targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "nodePulseAlpha"
        )
        a
    } else 0.9f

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
            }
            .clickable { onClick() }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val ownX = centerX + offsetDp.dp.toPx()
            val prevX = centerX + prevOffsetDp.dp.toPx()
            val nextX = centerX + nextOffsetDp.dp.toPx()
            val midY = size.height * 0.36f
            val path = Path().apply {
                if (isFirst) {
                    moveTo(ownX, midY)
                } else {
                    moveTo(prevX, -size.height * 0.14f)
                    quadraticBezierTo(prevX, midY, ownX, midY)
                }
                if (!isLast) {
                    quadraticBezierTo(ownX, size.height * 0.86f, nextX, size.height * 1.14f)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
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
                        fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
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
                        Modifier.size(78.dp).clip(CircleShape)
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
                modifier = Modifier.width(168.dp).padding(top = 6.dp)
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
                    contentScale = ContentScale.Crop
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
