package com.kriyabreathing.app.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.Library
import com.kriyabreathing.app.data.LibraryAction
import com.kriyabreathing.app.data.LibraryCategory
import com.kriyabreathing.app.data.LibraryEntry
import com.kriyabreathing.app.data.SitTogether
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
private fun libraryChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = KriyaColors.GoldTint,
    selectedLabelColor = KriyaColors.HeadingBrown,
    containerColor = KriyaColors.PaleCream,
    labelColor = KriyaColors.BodyBrown
)

@Composable
private fun LibraryTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            androidx.compose.material3.Icon(KriyaIcons.Back, contentDescription = "Back", tint = KriyaColors.BodyBrown)
        }
        Text(
            title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
    }
}

// --------------------------------------------------------- Satsang Library
/** Artwork for a library tile (v0.6.1): techniques carry their own
 *  treatment (tradition art + accent + instrument glyph); silent sits,
 *  talks and routines each get their own art + category glyph — no two
 *  shelves look identical. */
private fun entryTechnique(entry: LibraryEntry): Technique? = when (val a = entry.action) {
    is LibraryAction.Session -> runCatching { Techniques.byIdOrSilence(a.techniqueId) }.getOrNull()
    is LibraryAction.PostureClass -> runCatching { Techniques.guidedById(a.techniqueId) }.getOrNull()
    else -> null
}

private fun entryArtRes(entry: LibraryEntry): Int = when (entry.action) {
    is LibraryAction.TalkAction -> R.drawable.art_classic
    is LibraryAction.SilenceSit -> R.drawable.art_calm
    is LibraryAction.RoutineAction -> R.drawable.art_kriyaba_golden
    else -> R.drawable.art_front
}

private fun entryAccent(entry: LibraryEntry): androidx.compose.ui.graphics.Color =
    entryTechnique(entry)?.let { techniqueAccent(it) } ?: when (entry.category) {
        LibraryCategory.SILENT -> androidx.compose.ui.graphics.Color(0xFF44548C)
        LibraryCategory.TALKS -> androidx.compose.ui.graphics.Color(0xFF7C4A6E)
        LibraryCategory.ROUTINES -> androidx.compose.ui.graphics.Color(0xFF3F6B34)
        LibraryCategory.POSTURE -> androidx.compose.ui.graphics.Color(0xFF3E7C6B)
        LibraryCategory.GUIDED -> KriyaColors.GoldIcon
    }

@Composable
private fun CategoryGlyph(category: LibraryCategory, color: androidx.compose.ui.graphics.Color) {
    androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
        val w = size.width; val h = size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        when (category) {
            LibraryCategory.SILENT -> { // crescent moon
                val p = androidx.compose.ui.graphics.Path().apply {
                    addArc(androidx.compose.ui.geometry.Rect(w * 0.12f, h * 0.08f, w * 0.92f, h * 0.92f), 110f, 290f)
                    arcTo(androidx.compose.ui.geometry.Rect(w * 0.34f, h * 0.08f, w * 1.06f, h * 0.92f), 55f, -290f, false)
                    close()
                }
                drawPath(p, color)
            }
            LibraryCategory.TALKS -> { // sound arcs
                for (i in 0 until 3) {
                    val inset = w * (0.12f + i * 0.17f)
                    drawArc(color, startAngle = -55f, sweepAngle = 110f, useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(w - 2 * inset, h - 2 * inset), style = stroke)
                }
                drawCircle(color, w * 0.07f, androidx.compose.ui.geometry.Offset(w * 0.30f, h * 0.5f))
            }
            LibraryCategory.ROUTINES -> { // linked circles
                drawCircle(color, w * 0.26f, androidx.compose.ui.geometry.Offset(w * 0.36f, h * 0.5f), style = stroke)
                drawCircle(color, w * 0.26f, androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.5f), style = stroke)
            }
            LibraryCategory.POSTURE -> { // mountain seat
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.08f, h * 0.82f); lineTo(w * 0.5f, h * 0.22f); lineTo(w * 0.92f, h * 0.82f); close()
                }
                drawPath(p, color, style = stroke)
            }
            LibraryCategory.GUIDED -> {
                drawCircle(color, w * 0.30f, center, style = stroke)
                drawCircle(color, w * 0.08f, center)
            }
        }
    }
}

@Composable
private fun EntryArtwork(entry: LibraryEntry, sizeDp: Int) {
    val technique = entryTechnique(entry)
    if (technique != null) {
        TechniqueArtwork(technique, sizeDp)
        return
    }
    val accent = entryAccent(entry)
    Box(Modifier.size(sizeDp.dp)) {
        Image(
            painter = painterResource(entryArtRes(entry)),
            contentDescription = entry.title,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
                .border(2.dp, accent, CircleShape),
            contentScale = ContentScale.Crop,
            // Routine art is the 4:5 golden figure in a square
            // circle — bias to its face focal (y=0.22) so the
            // crown survives the crop; square art is exact-fit.
            alignment = if (entry.action is LibraryAction.RoutineAction) androidx.compose.ui.BiasAlignment(0f, -0.55f)
            else androidx.compose.ui.BiasAlignment(0f, -0.35f)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape)
                .background(KriyaColors.PaleCream)
                .border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            CategoryGlyph(entry.category, accent)
        }
    }
}

@Composable
fun LibraryScreen(
    onEntry: (LibraryEntry) -> Unit,
    onBack: () -> Unit
) {
    var category by remember { mutableStateOf<LibraryCategory?>(null) }
    var duration by remember { mutableStateOf<String?>(null) }
    var lengthOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val results = Library.filter(
        category = category,
        maxMinutes = when (duration) { "short" -> 5; "mid" -> 20; else -> null },
        minMinutes = when (duration) { "mid" -> 10; "long" -> 30; else -> null },
        query = query
    )
    val searching = query.isNotBlank() || category != null || duration != null

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        LibraryTopBar("Satsang Library", onBack)
        Text(
            "Sittings, talks and classes — led by their artwork.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 4.dp)
        )
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search the library") },
            leadingIcon = { androidx.compose.material3.Icon(KriyaIcons.Search, contentDescription = null, tint = KriyaColors.Ochre) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        androidx.compose.material3.Icon(KriyaIcons.Close, contentDescription = "Clear search", tint = KriyaColors.Ochre)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            singleLine = true
        )
        // FlowRow chips (v0.6.1): intrinsic widths, overflow flows to
        // the next line — a chip can never squeeze into a letter column.
        KriyaChipFlow(Modifier.padding(top = 12.dp)) {
            KriyaFilterChip("All", selected = category == null, onClick = { category = null }, colors = libraryChipColors())
            LibraryCategory.entries.forEach { cat ->
                KriyaFilterChip(cat.title, selected = category == cat, onClick = { category = cat }, colors = libraryChipColors())
            }
        }
        // One primary filter row (categories). Length lives behind a
        // single disclosure chip so the screen breathes (v0.6.1 density fix).
        val durationOptions = listOf(
            null to "Any length", "short" to "≤ 5 min",
            "mid" to "10–20 min", "long" to "30+ min"
        )
        val durationLabel = durationOptions.firstOrNull { it.first == duration }?.second ?: "Any length"
        KriyaChipFlow(Modifier.padding(top = 8.dp)) {
            KriyaFilterChip(
                "Length · $durationLabel",
                selected = duration != null,
                onClick = { lengthOpen = !lengthOpen },
                colors = libraryChipColors()
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = lengthOpen) {
            KriyaChipFlow(Modifier.padding(top = 8.dp)) {
                durationOptions.forEach { (value, label) ->
                    KriyaFilterChip(
                        label,
                        selected = duration == value,
                        onClick = { duration = value; lengthOpen = false },
                        colors = libraryChipColors()
                    )
                }
            }
        }

        if (!searching) {
            // Artwork shelves, one per category (J1#7).
            LibraryCategory.entries.forEach { cat ->
                val shelf = Library.entries.filter { it.category == cat }
                if (shelf.isEmpty()) return@forEach
                Text(
                    cat.title, fontFamily = KriyaFonts.Display, fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(shelf) { shelfIndex, entry ->
                        val (cardTitle, ratio) = splitTitleRatio(entry.title)
                        Card(
                            // Fixed height: every card in the shelf aligns —
                            // title, description, meta and badge rows line up.
                            modifier = Modifier.staggeredAppear(shelfIndex).width(168.dp).height(228.dp).kriyaClickable { onEntry(entry) },
                            colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                            shape = RoundedCornerShape(Tokens.RadiusCard)
                        ) {
                            Column(Modifier.fillMaxSize().padding(12.dp)) {
                                EntryArtwork(entry, 72)
                                Text(
                                    cardTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                    color = KriyaColors.HeadingBrown,
                                    minLines = 2, maxLines = 2,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                                // One-line descriptor (v0.6.1 density fix):
                                // artwork, title, one line, duration — calm.
                                Text(
                                    entry.description, fontSize = 11.sp, color = KriyaColors.BodyBrown,
                                    minLines = 1, maxLines = 1,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                                Row(
                                    Modifier.padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${entry.minutes} min", fontSize = 11.sp, color = KriyaColors.Ochre, maxLines = 1, softWrap = false)
                                    if (ratio != null) RatioPill(ratio, entryAccent(entry))
                                }
                                Spacer(Modifier.weight(1f))
                                // Reserved badge row: same height whether or
                                // not the entry is Premium.
                                Box(Modifier.height(24.dp), contentAlignment = Alignment.CenterStart) {
                                    if (entry.premium) PremiumBadge()
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (results.isEmpty()) {
                EmptyState(
                    "Nothing on this shelf yet",
                    "No sitting matches that search. Try a shorter word, or clear the filters to browse every shelf.",
                    "Clear search & filters"
                ) { query = ""; category = null; duration = null }
            }
            results.forEachIndexed { resultIndex, entry ->
                Card(
                    modifier = Modifier.staggeredAppear(resultIndex).fillMaxWidth().padding(vertical = 4.dp)
                        .kriyaClickable { onEntry(entry) },
                    colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        EntryArtwork(entry, 52)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            val (rowTitle, rowRatio) = splitTitleRatio(entry.title)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    rowTitle, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                    color = KriyaColors.HeadingBrown, maxLines = 2,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (rowRatio != null) RatioPill(rowRatio, entryAccent(entry))
                            }
                            Text(
                                entry.description, fontSize = 12.sp, color = KriyaColors.BodyBrown,
                                maxLines = 1,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                "${entry.category.title} · ${entry.minutes} min",
                                fontSize = 11.sp, color = KriyaColors.Ochre,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (entry.premium) PremiumBadge() else androidx.compose.material3.Icon(KriyaIcons.Forward, contentDescription = "Open", tint = KriyaColors.Ochre)
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

// ------------------------------------------------------ Posture class card
@Composable
fun PostureClassScreen(
    technique: Technique,
    onPractise: (Technique) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        LibraryTopBar("Posture & preparation", onBack)
        Text(
            technique.name, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "Sit well first — the posture is half the practice.",
            fontSize = 14.sp, color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 2.dp)
        )
        Techniques.postureFor(technique).forEachIndexed { index, line ->
            Row(Modifier.padding(top = 14.dp)) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .background(KriyaColors.GoldTint),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                    )
                }
                Text(
                    line, fontSize = 15.sp, color = KriyaColors.BodyBrown,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onPractise(technique) },
            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Practise ${technique.name}", color = KriyaColors.OnGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(26.dp))
    }
}

// ------------------------------------------------------------ Sit Together
@Composable
fun SitTogetherScreen(
    reminderOn: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onBeginSharedSit: (minutes: Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(ZonedDateTime.now(SitTogether.ZONE)) }
    var gathering by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now(SitTogether.ZONE)
            delay(1000)
        }
    }
    val next = SitTogether.nextSit(now)
    val gatherOpens = next.start.minusMinutes(SitTogether.GATHER_MINUTES.toLong())
    val canGather = next.inProgress || !now.isBefore(gatherOpens)

    // When the gathering countdown reaches the scheduled minute, begin.
    LaunchedEffect(gathering, now) {
        if (gathering && !now.isBefore(next.start)) {
            gathering = false
            onBeginSharedSit(SitTogether.remainingMinutes(next, now))
        }
    }

    val istFmt = remember {
        DateTimeFormatter.ofPattern("EEEE d MMM · h:mm a 'IST'")
    }
    val localFmt = remember {
        DateTimeFormatter.ofPattern("h:mm a")
    }
    val localStart = next.start.withZoneSameInstant(ZoneId.systemDefault())

    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        LibraryTopBar("Sit Together", onBack)
        // v0.8.0 Sit Together scene header.
        SceneHeaderImage(
            artRes = R.drawable.art_scene_sittogether,
            contentDescription = "Practitioners sitting together in shared silence",
            heightDp = 200,
            focalX = 0.5f, focalY = 0.34f,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "One silence, many hearts",
            fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            textAlign = TextAlign.Center
        )
        Text(
            "Twice a week we sit at the same hour — Sunday 6:30 AM and Wednesday 7:30 PM IST — in shared silence, wherever we are.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (next.inProgress) "We are sitting now" else "Next shared sit",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre
                )
                Text(
                    istFmt.format(next.start), fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    "your time: ${localFmt.format(localStart)} · ${SitTogether.SIT_MINUTES} minutes",
                    fontSize = 13.sp, color = KriyaColors.BodyBrown
                )
                Text(
                    SitTogether.countdownText(next, now),
                    fontSize = 15.sp, color = KriyaColors.Ochre,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        if (gathering) {
            Text(
                "Gathering… the bowl will sound at ${localFmt.format(localStart)} and we begin together.",
                fontSize = 14.sp, color = KriyaColors.BodyBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { gathering = false },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Step away", color = KriyaColors.Ochre)
            }
        } else if (canGather) {
            // Gathering window / in progress: joining is primary.
            Button(
                onClick = {
                    if (next.inProgress) {
                        onBeginSharedSit(SitTogether.remainingMinutes(next, now))
                    } else {
                        gathering = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    if (next.inProgress) "Join the silence now"
                    else "Sit together now",
                    color = KriyaColors.OnGold, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (next.inProgress) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        com.kriyabreathing.app.R.string.sit_together_joining
                    ),
                    fontSize = 13.sp, color = KriyaColors.BodyBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        } else {
            // Off-hours (v0.7.4): no inert disabled button. The
            // primary action is setting the reminder for the next
            // sit shown above (time + countdown); gathering opens
            // 5 minutes before. No live room is promised.
            Button(
                onClick = { onToggleReminder(!reminderOn) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    androidx.compose.ui.res.stringResource(
                        if (reminderOn)
                            com.kriyabreathing.app.R.string.sit_together_reminder_on
                        else com.kriyabreathing.app.R.string.sit_together_remind
                    ),
                    color = KriyaColors.OnGold, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                androidx.compose.ui.res.stringResource(
                    com.kriyabreathing.app.R.string.sit_together_gather_note
                ),
                fontSize = 13.sp, color = KriyaColors.BodyBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Sit Together is a shared silence. At the same hour, practitioners " +
                "everywhere begin the same 30-minute sit — no chat, no video, " +
                "just the bowl, the silence, and knowing others are sitting too.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 10.dp)
        )
        Row(
            Modifier.padding(top = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Remind me 10 minutes before each sit", fontSize = 14.sp,
                color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
            )
            Switch(
                checked = reminderOn,
                onCheckedChange = { onToggleReminder(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KriyaColors.White,
                    checkedTrackColor = KriyaColors.GoldIcon
                )
            )
        }
        Spacer(Modifier.height(26.dp))
    }
}
