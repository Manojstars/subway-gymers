package com.kriyabreathing.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.FileProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.DayStat
import com.kriyabreathing.app.data.DiaryEntry
import com.kriyabreathing.app.data.DiaryExport
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.Lesson
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.ReflectionCompanion
import com.kriyabreathing.app.data.ReflectionEntry
import com.kriyabreathing.app.data.Quote
import com.kriyabreathing.app.data.RoutineSegment
import com.kriyabreathing.app.data.Routines
import com.kriyabreathing.app.data.SavedRoutine
import com.kriyabreathing.app.data.Talk
import com.kriyabreathing.app.data.Talks
import com.kriyabreathing.app.data.Techniques
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
private fun panelChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = KriyaColors.GoldTint,
    selectedLabelColor = KriyaColors.HeadingBrown,
    containerColor = KriyaColors.PaleCream,
    labelColor = KriyaColors.BodyBrown
)

@Composable
private fun BackTopBar(title: String, onBack: () -> Unit) {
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

@Composable
private fun GoldButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(26.dp)
    ) {
        Text(text, color = KriyaColors.OnGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------- Daily quote
@Composable
fun QuoteCard(
    quote: Quote,
    language: com.kriyabreathing.app.data.ContentLanguage =
        com.kriyabreathing.app.data.ContentLanguage.EN
) {
    // v0.9.1 glass panel: translucent surface + gold hairline
    // over the temple glow; ink contrast unchanged (see Motion.kt).
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        colors = CardDefaults.cardColors(
            containerColor = KriyaColors.PaleCream.copy(alpha = 0.82f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, KriyaColors.GoldIcon.copy(alpha = 0.35f)
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "KRIYABA'S WORD FOR TODAY · ${quote.category.uppercase()}",
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.Ochre
            )
            Text(
                // v0.7.4: Hindi daily quote surfaces when Hindi is
                // chosen (the 40 translations already existed).
                quote.textFor(language), fontFamily = KriyaFonts.Display, fontSize = 16.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// ------------------------------------------------------------ Weekly view
/**
 * The gentle 7-day view (panel selection): sittings offered, a forgiving
 * rolling average, and a trend-responding line. No streaks, no pressure.
 */
@Composable
fun WeeklyView(days: List<DayStat>) {
    if (days.size < 14) return
    val last7 = days.takeLast(7)
    val prev7 = days.take(7)
    val sittings = last7.sumOf { it.sittings }
    val minutes = last7.sumOf { it.minutes }
    val prevSittings = prev7.sumOf { it.sittings }
    val maxMinutes = maxOf(1, last7.maxOf { it.minutes })
    val trendLine = when {
        sittings == 0 ->
            "Whenever you are ready, the cushion is waiting. One sitting is enough to begin again."
        sittings > prevSittings ->
            "Your practice is deepening — $sittings sittings offered this week."
        sittings >= 3 ->
            "Steady and sincere — $sittings sittings offered this week."
        else ->
            "A quiet week, and that is alright — $sittings sittings offered. The next one is whenever you choose."
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Your week with Kriyaba", fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
            )
            Text(
                trendLine, fontSize = 13.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().height(72.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                last7.forEach { day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .width(22.dp)
                                .height((8 + 44 * day.minutes / maxMinutes).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (day.minutes > 0) KriyaColors.GoldIcon
                                    else KriyaColors.Taupe
                                )
                        )
                        Text(
                            day.date.dayOfWeek.name.take(1), fontSize = 11.sp,
                            color = KriyaColors.SecondaryBrown,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Text(
                "7-day average: ${"%.1f".format(minutes / 7f)} min a day · $minutes minutes this week",
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

// --------------------------------------------------------- Sit in Silence
@Composable
fun SilenceScreen(
    lastMinutes: Int,
    onBegin: (Int) -> Unit,
    onBack: () -> Unit
) {
    var minutes by remember { mutableStateOf(lastMinutes) }
    val silenceContext = androidx.compose.ui.platform.LocalContext.current
    var ambience by remember { mutableStateOf(Ambience.fromKey(UiPrefs.ambience(silenceContext))) }
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        BackTopBar("Sit in Silence", onBack)
        Box(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Medallion(sizeDp = 190, breathing = true)
        }
        Text(
            "Silent Dhyana — sit with Babaji",
            fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            textAlign = TextAlign.Center
        )
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Before you sit", fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                )
                listOf(
                    "Sit tall, spine straight but not rigid. Shoulders soft, chin slightly tucked.",
                    "Let the breath flow naturally — do not control it, do not count it.",
                    "Rest your attention gently at the point between the eyebrows.",
                    "When the mind wanders, return gently. That returning is the practice.",
                    "A bowl will mark the threshold of silence, and another will bring you back."
                ).forEach { line ->
                    Row(Modifier.padding(top = 8.dp)) {
                        androidx.compose.material3.Icon(KriyaIcons.Spark, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(13.dp).padding(top = 2.dp))
                        Text(line, fontSize = 14.sp, color = KriyaColors.BodyBrown)
                    }
                }
            }
        }
        Text(
            "How long will you sit?", fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
        )
        KriyaChipFlow {
            Techniques.silence.minuteOptions.forEach { m ->
                KriyaFilterChip("$m", selected = minutes == m, onClick = { minutes = m }, colors = panelChipColors())
            }
        }
        Text(
            "minutes", fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            "Sound bed (optional)", fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
        )
        KriyaChipFlow {
            Ambience.entries.forEach { a ->
                KriyaFilterChip(
                    a.label,
                    selected = ambience == a,
                    onClick = { ambience = a; UiPrefs.setAmbience(silenceContext, a.key) },
                    colors = panelChipColors()
                )
            }
        }
        Text(
            "A tanpura drone, sparse bells, or rain under your silence. The Dark Temple scene opens when you begin.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(22.dp))
        GoldButton("Begin sitting") { onBegin(minutes) }
        Text(
            "The screen will stay awake while you sit.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)
        )
    }
}

// --------------------------------------------------------------- Routines
@Composable
fun RoutinesScreen(
    userRoutines: List<SavedRoutine>,
    onRun: (SavedRoutine) -> Unit,
    onSaveRoutine: (SavedRoutine) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        BackTopBar("Sadhana routines", onBack)
        Text(
            "One tap, and the sittings flow in order — a bowl marks each threshold. Lengthen any segment; the teacher's order stays.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )

        Routines.curated.forEach { routine ->
            CuratedRoutineCard(routine, onRun)
        }

        if (userRoutines.isNotEmpty()) {
            Text(
                "Your routines", fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)
            )
            userRoutines.forEach { routine ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            routine.name, fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown
                        )
                        Text(
                            Routines.describe(routine), fontSize = 13.sp,
                            color = KriyaColors.BodyBrown,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Row(
                            Modifier.padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onRun(routine) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KriyaColors.GoldEnd
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Begin", color = KriyaColors.OnGold)
                            }
                            TextButton(onClick = { onDeleteRoutine(routine.name) }) {
                                Text("Remove", color = KriyaColors.Ochre)
                            }
                        }
                    }
                }
            }
        }

        RoutineBuilder(onSaveRoutine)
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun CuratedRoutineCard(routine: SavedRoutine, onRun: (SavedRoutine) -> Unit) {
    val minutes = remember(routine.name) {
        mutableStateMapOf<Int, Int>().apply {
            routine.segments.forEachIndexed { i, s -> put(i, s.minutes) }
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                routine.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown
            )
            routine.segments.forEachIndexed { index, seg ->
                val name = runCatching {
                    Techniques.byIdOrSilence(seg.techniqueId).name
                }.getOrDefault(seg.techniqueId)
                Text(
                    "${index + 1}. $name", fontSize = 14.sp,
                    color = KriyaColors.BodyBrown,
                    modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                )
                KriyaChipFlow {
                    listOf(3, 5, 10, 15, 20).forEach { m ->
                        KriyaFilterChip("$m min", selected = minutes[index] == m, onClick = { minutes[index] = m }, colors = panelChipColors())
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            GoldButton("Begin ${routine.name}") {
                onRun(
                    routine.copy(
                        segments = routine.segments.mapIndexed { i, s ->
                            s.copy(minutes = minutes[i] ?: s.minutes)
                        }
                    )
                )
            }
        }
    }
}

@Composable
private fun RoutineBuilder(onSaveRoutine: (SavedRoutine) -> Unit) {
    var name by remember { mutableStateOf("") }
    var pickedTech by remember { mutableStateOf("eight_stroke") }
    var pickedMinutes by remember { mutableStateOf(5) }
    val segments = remember { mutableStateMapOf<Int, RoutineSegment>() }
    var nextKey by remember { mutableStateOf(0) }

    Text(
        "Compose your own", fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
        color = KriyaColors.HeadingBrown,
        modifier = Modifier.padding(top = 24.dp, bottom = 6.dp)
    )
    Text(
        "Build a chain from the existing sittings and silence — nothing else enters a routine.",
        fontSize = 13.sp, color = KriyaColors.BodyBrown
    )
    OutlinedTextField(
        value = name, onValueChange = { name = it },
        label = { Text("Routine name") },
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        singleLine = true
    )
    Text(
        "Add a sitting", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        color = KriyaColors.Ochre, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
    )
    val choices = Techniques.guided.map { it.id to it.name } +
        ("silence" to "Sit in Silence")
    KriyaChipFlow {
        choices.forEach { (id, label) ->
            KriyaFilterChip(label, selected = pickedTech == id, onClick = { pickedTech = id }, colors = panelChipColors())
        }
    }
    KriyaChipFlow(Modifier.padding(top = 8.dp)) {
        listOf(3, 5, 10, 15, 20).forEach { m ->
            KriyaFilterChip("$m min", selected = pickedMinutes == m, onClick = { pickedMinutes = m }, colors = panelChipColors())
        }
    }
    OutlinedButton(
        onClick = {
            segments[nextKey] = RoutineSegment(pickedTech, pickedMinutes)
            nextKey += 1
        },
        modifier = Modifier.padding(top = 10.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Text("Add to routine", color = KriyaColors.Ochre)
    }
    if (segments.isNotEmpty()) {
        Column(Modifier.padding(top = 10.dp)) {
            segments.entries.sortedBy { it.key }.forEach { (key, seg) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 3.dp)
                ) {
                    Text(
                        runCatching {
                            Techniques.byIdOrSilence(seg.techniqueId).name
                        }.getOrDefault(seg.techniqueId) + " · ${seg.minutes} min",
                        fontSize = 14.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { segments.remove(key) }) {
                        Text("Remove", color = KriyaColors.Ochre, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GoldButton("Save routine") {
            val finalName = name.ifBlank { "My Sadhana" }
            onSaveRoutine(
                SavedRoutine(
                    finalName,
                    segments.entries.sortedBy { it.key }.map { it.value }
                )
            )
            name = ""
            segments.clear()
        }
    }
}

// ------------------------------------------------------------------ Diary
@Composable
fun DiaryScreen(
    entries: List<DiaryEntry>,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    weekDays: List<DayStat> = emptyList(),
    completedLessons: Set<String> = emptySet(),
    onDeleteAll: () -> Unit = {}
) {
    val context = LocalContext.current
    var confirmDeleteAll by remember { mutableStateOf(false) }
    val reflectionEntries = remember(entries) {
        entries.map { entry ->
            ReflectionEntry(
                date = Instant.ofEpochMilli(entry.atMillis).atZone(ZoneId.systemDefault()).toLocalDate(),
                note = entry.note,
                practiceName = entry.practiceName,
                minutes = entry.seconds / 60
            )
        }
    }
    val weekly = remember(reflectionEntries, weekDays, completedLessons) {
        ReflectionCompanion.weeklyIntrospection(reflectionEntries, weekDays, completedLessons)
    }
    val latestLesson = remember(entries) {
        entries.firstOrNull()?.practiceName?.removePrefix("Learn · ")?.let { title ->
            LearnContent.allLessons().firstOrNull { it.title == title }
        }
    }
    val mirror = remember(entries, latestLesson) {
        ReflectionCompanion.mirrorQuestion(latestLesson, entries.firstOrNull()?.note ?: "")
    }
    val suggestedLesson = remember(weekly.suggestedLessonId) {
        weekly.suggestedLessonId?.let { LearnContent.allLessons().firstOrNull { lesson -> lesson.id == it } }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        BackTopBar("Your diary", onBack)
        // v0.8.0 diary scene header.
        SceneHeaderImage(
            artRes = R.drawable.art_scene_diary,
            heightDp = 140,
            focalX = 0.73f, focalY = 0.27f,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "Private reflections from your sittings — kept only on this phone, for your eyes alone.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
        )
        if (entries.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { shareDiaryText(context, entries) },
                    modifier = Modifier.weight(1f)
                        .semantics { contentDescription = "Export diary as text" }
                ) {
                    androidx.compose.material3.Icon(
                        KriyaIcons.Download, contentDescription = null,
                        tint = KriyaColors.Ochre, modifier = Modifier.size(16.dp)
                    )
                    Text("  Export", color = KriyaColors.Ochre, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { shareDiaryJson(context, entries) },
                    modifier = Modifier.weight(1f)
                        .semantics { contentDescription = "Export diary as JSON" }
                ) {
                    Text("Export JSON", color = KriyaColors.Ochre, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { confirmDeleteAll = true },
                    modifier = Modifier.weight(1f)
                        .semantics { contentDescription = "Delete all diary entries" }
                ) {
                    androidx.compose.material3.Icon(
                        KriyaIcons.Trash, contentDescription = null,
                        tint = KriyaColors.ErrorRed, modifier = Modifier.size(16.dp)
                    )
                    Text("  Delete all", color = KriyaColors.ErrorRed, fontSize = 13.sp)
                }
            }
        }
        if (confirmDeleteAll) {
            AlertDialog(
                onDismissRequest = { confirmDeleteAll = false },
                title = { Text("Delete your whole diary?") },
                text = {
                    Text(
                        "Every reflection will be erased from this phone. " +
                            "This cannot be undone. Consider exporting first."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDeleteAll = false
                        onDeleteAll()
                    }) { Text("Delete all", color = KriyaColors.ErrorRed) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteAll = false }) {
                        Text("Keep my diary", color = KriyaColors.Ochre)
                    }
                }
            )
        }
        if (entries.isEmpty()) {
            EmptyState(
                "Your first reflection will live here",
                "Sit, then write one line. The diary is private, on this phone only — a word is enough."
            )
        } else {
            // Reflection companion: one mirror question drawn from your own words.
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(KriyaIcons.Lotus, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(18.dp))
                        Text(
                            "  A mirror for today", fontFamily = KriyaFonts.Display,
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown
                        )
                    }
                    Text(
                        mirror,
                        fontSize = 14.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        weekly.summary,
                        fontSize = 13.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    if (suggestedLesson != null) {
                        Text(
                            "Next on the path: ${suggestedLesson.title}",
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.Ochre, modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    Text(
                        "Sit with the question. Answer it in your next reflection, if it wishes to be answered.",
                        fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        val fmt = remember {
            DateTimeFormatter.ofPattern("EEE d MMM · h:mm a")
                .withZone(ZoneId.systemDefault())
        }
        entries.forEachIndexed { entryIndex, entry ->
            Card(
                modifier = Modifier.staggeredAppear(entryIndex).fillMaxWidth().padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            entry.practiceName, fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${entry.seconds / 60} min", fontSize = 12.sp,
                            color = KriyaColors.SecondaryBrown
                        )
                    }
                    Text(
                        fmt.format(Instant.ofEpochMilli(entry.atMillis)),
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (entry.note.isNotBlank()) {
                        Text(
                            entry.note, fontSize = 14.sp,
                            color = KriyaColors.BodyBrown,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    TextButton(
                        onClick = { onDelete(entry.atMillis) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Remove", color = KriyaColors.Ochre, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// --------------------------------------------------------------- Presence
@Composable
fun PresenceScreen(
    initialOn: Boolean,
    initialTimes: List<String>,
    onSave: (Boolean, List<String>) -> Unit,
    onBack: () -> Unit
) {
    var on by remember { mutableStateOf(initialOn) }
    var t1 by remember { mutableStateOf(initialTimes.getOrElse(0) { "07:00" }) }
    var t2 by remember { mutableStateOf(initialTimes.getOrElse(1) { "13:00" }) }
    var t3 by remember { mutableStateOf(initialTimes.getOrElse(2) { "19:00" }) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        BackTopBar("Presence reminders", onBack)
        Box(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.art_front),
                contentDescription = null,
                modifier = Modifier.size(130.dp).clip(CircleShape),
                contentScale = ContentScale.Crop,
                alignment = androidx.compose.ui.BiasAlignment(0f, -0.35f)
            )
        }
        Text(
            "A soft chime, at times you choose — thirty seconds to pause, rest attention between the eyebrows, and remember Babaji. Nothing more is asked of you.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 14.dp)
        )
        Row(
            Modifier.padding(top = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Remind me gently", fontSize = 15.sp,
                color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
            )
            Switch(
                checked = on, onCheckedChange = { on = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KriyaColors.White,
                    checkedTrackColor = KriyaColors.GoldIcon
                )
            )
        }
        if (on) {
            Text(
                "Your moments (24-hour time)", fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
            listOf(
                "Morning" to t1, "Midday" to t2, "Evening" to t3
            ).forEachIndexed { index, (label, value) ->
                OutlinedTextField(
                    value = value,
                    onValueChange = { v ->
                        when (index) {
                            0 -> t1 = v
                            1 -> t2 = v
                            else -> t3 = v
                        }
                    },
                    label = { Text("$label · HH:mm") },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    singleLine = true
                )
            }
            Text(
                "Leave a field empty to skip that moment. At most three a day — presence, never pressure.",
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (error != null) {
            Text(
                error!!, fontSize = 13.sp, color = KriyaColors.Ochre,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        GoldButton("Save") {
            val times = listOf(t1, t2, t3).map { it.trim() }.filter { it.isNotEmpty() }
            val valid = times.all { Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(it) }
            if (on && (times.isEmpty() || !valid)) {
                error = "Please use 24-hour times like 07:00, 13:30, 19:00."
            } else {
                error = null
                onSave(on, times)
            }
        }
        Text(
            "Reminders arrive as a quiet notification with a soft bowl chime. Turn them off here any time.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)
        )
    }
}

// ------------------------------------------------------------------ Learn
// v0.7.0: the Learn home is now the Duolingo-style path roadmap in
// LearnPathScreen.kt (LearnPathScreen). The old list presentation
// (LearnHomeScreen + PathNode) was removed; LessonScreen and
// TalkScreen below remain the node destinations.

@Composable
fun LessonScreen(
    lesson: Lesson,
    completed: Boolean,
    // v0.7.4 defect fix: Listen speaks the script in the chosen
    // language (28 Hindi listen scripts existed but were never
    // wired — the button spoke English text in a Hindi voice).
    language: com.kriyabreathing.app.data.ContentLanguage =
        com.kriyabreathing.app.data.ContentLanguage.EN,
    onListen: (String) -> Unit,
    onStopListening: () -> Unit,
    onPractise: (String) -> Unit,
    onTalk: (Talk) -> Unit,
    onReflect: (String) -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPosture: ((com.kriyabreathing.app.data.Technique) -> Unit)? = null,
    onAskKb: (() -> Unit)? = null
) {
    var note by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("Read", "Listen", "Practise", "Reflect")
    val practiseTechnique = lesson.practiseTechniqueId?.let {
        runCatching { Techniques.byIdOrSilence(it) }.getOrNull()
    }
    // v0.7.0 path completion: reading the Read tab to its end
    // completes the lesson node (the manual switch below remains).
    val lessonScroll = rememberScrollState()
    var readToEnd by remember(lesson.id) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(
        lessonScroll.value, lessonScroll.maxValue, tab, completed
    ) {
        if (tab == 0 && !completed && !readToEnd &&
            lessonScroll.maxValue > 0 &&
            lessonScroll.value >= lessonScroll.maxValue - 48
        ) {
            readToEnd = true
            onToggleComplete(true)
        }
    }

    Column(
        Modifier.fillMaxSize().background(KriyaColors.PaleCream)
            .verticalScroll(lessonScroll).padding(horizontal = 22.dp)
    ) {
        BackTopBar("Learn", onBack)
        Text(
            lesson.title, fontFamily = KriyaFonts.Display, fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "About ${lesson.minutes} minutes · Read · Listen · Practise · Reflect",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 2.dp)
        )

        androidx.compose.material3.TabRow(
            selectedTabIndex = tab,
            containerColor = KriyaColors.PaleCream,
            contentColor = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 12.dp)
        ) {
            tabs.forEachIndexed { i, label ->
                androidx.compose.material3.Tab(
                    selected = tab == i,
                    onClick = { tab = i },
                    text = { Text(label, fontSize = 13.sp, fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal) }
                )
            }
        }

        when (tab) {
            0 -> {
                if (lesson.read.isBlank()) {
                    ErrorState(
                        "This lesson's text is missing",
                        "The reading for this lesson did not arrive with the app. Listen to the talk instead, or return to the path — the next lesson is ready."
                    )
                } else {
                    lesson.read.split("\n\n").forEach { para ->
                        Text(
                            para.trim(), fontSize = 15.sp, color = KriyaColors.BodyBrown,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                GoldButton("Continue to Listen") { tab = 1 }
            }
            1 -> {
                Text(
                    "Hear the lesson read aloud. Follow with your eyes, or close them and simply listen.",
                    fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 12.dp)
                )
                if (language == com.kriyabreathing.app.data.ContentLanguage.HI) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            com.kriyabreathing.app.R.string.lesson_listen_hindi
                        ),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.Ochre, modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onListen(lesson.listenFor(language)) },
                        colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        androidx.compose.material3.Icon(KriyaIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Listen to this lesson")
                    }
                    OutlinedButton(onClick = onStopListening, shape = RoundedCornerShape(20.dp)) {
                        Text("Stop", color = KriyaColors.Ochre)
                    }
                }
                val talk = lesson.talkId?.let { Talks.byId(it) }
                if (talk != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp).clickable { onTalk(talk) },
                        colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(KriyaIcons.Voice, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(22.dp))
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text("Hear the talk", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
                                Text(talk.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                            }
                            androidx.compose.material3.Icon(KriyaIcons.Forward, contentDescription = "Open talk", tint = KriyaColors.Ochre)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                GoldButton("Continue to Practise") { tab = 2 }
            }
            2 -> {
                Text(lesson.practiseNote, fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 12.dp))
                if (practiseTechnique != null && onPosture != null) {
                    OutlinedButton(
                        onClick = { onPosture(practiseTechnique) },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp),
                        shape = RoundedCornerShape(Tokens.RadiusPill)
                    ) {
                        androidx.compose.material3.Icon(KriyaIcons.Lotus, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(17.dp))
                        Text("  Posture & preparation first", color = KriyaColors.Ochre)
                    }
                }
                if (lesson.practiseTechniqueId != null) {
                    Spacer(Modifier.height(12.dp))
                    GoldButton(
                        "Practise: " + (practiseTechnique?.name ?: "Begin")
                    ) { onPractise(lesson.practiseTechniqueId) }
                } else {
                    EmptyState(
                        "No guided practise for this lesson",
                        "This lesson is for study and reflection. Sit in silence with what you have read."
                    )
                }
                Spacer(Modifier.height(14.dp))
                GoldButton("Continue to Reflect") { tab = 3 }
            }
            else -> {
                Text(lesson.reflectPrompt, fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 12.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it; saved = false },
                    label = { Text("Your reflection (private)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(110.dp)
                )
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { if (note.isNotBlank()) { onReflect(note.trim()); saved = true } },
                        colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold),
                        shape = RoundedCornerShape(20.dp)
                    ) { Text("Save to diary") }
                    if (saved) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(KriyaIcons.Check, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(15.dp))
                            Text(" Saved", fontSize = 13.sp, color = KriyaColors.Ochre)
                        }
                    }
                }
                if (onAskKb != null) {
                    TextButton(onClick = onAskKb, modifier = Modifier.padding(top = 8.dp)) {
                        androidx.compose.material3.Icon(KriyaIcons.Question, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(16.dp))
                        Text("  Ask the library about this lesson", color = KriyaColors.Ochre)
                    }
                }
                Spacer(Modifier.height(14.dp))
                GoldButton(if (completed) "Lesson complete — return to the path" else "Mark complete & return") {
                    if (!completed) onToggleComplete(true)
                    onBack()
                }
            }
        }

        Row(
            Modifier.padding(top = 20.dp, bottom = 26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mark this lesson complete", fontSize = 14.sp,
                color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
            )
            Switch(
                checked = completed,
                onCheckedChange = { onToggleComplete(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KriyaColors.White,
                    checkedTrackColor = KriyaColors.GoldIcon
                )
            )
        }
    }
}

@Composable
private fun LessonSectionTitle(text: String) {
    Text(
        text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        color = KriyaColors.Ochre, modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)
    )
}

@Composable
fun TalkScreen(
    talk: Talk,
    onListen: (String) -> Unit,
    onStopListening: () -> Unit,
    onBack: () -> Unit,
    completed: Boolean = false,
    onToggleComplete: (Boolean) -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        BackTopBar("Talks", onBack)
        Text(
            talk.title, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "${talk.series} · about ${talk.minutes} minutes", fontSize = 13.sp,
            color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 2.dp)
        )
        Row(
            Modifier.padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onListen(talk.paragraphs.joinToString("\n\n")) },
                colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Listen", color = KriyaColors.OnGold)
            }
            OutlinedButton(
                onClick = onStopListening, shape = RoundedCornerShape(20.dp)
            ) {
                Text("Stop", color = KriyaColors.Ochre)
            }
        }
        LessonSectionTitle("Transcript")
        talk.paragraphs.forEach { para ->
            Text(
                para, fontSize = 15.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        // v0.7.0 path completion: listening to the end completes
        // the talk node automatically; this switch is the manual
        // "marked complete" path.
        Row(
            Modifier.padding(top = 20.dp, bottom = 26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                androidx.compose.ui.res.stringResource(R.string.talk_mark_complete),
                fontSize = 14.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.weight(1f)
            )
            if (completed) {
                androidx.compose.material3.Icon(
                    KriyaIcons.Check, contentDescription = null,
                    tint = KriyaColors.Success, modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Switch(
                checked = completed,
                onCheckedChange = { onToggleComplete(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KriyaColors.White,
                    checkedTrackColor = KriyaColors.GoldIcon
                )
            )
        }
    }
}

/** Shares the diary as plain text through the Android share sheet. */
private fun shareDiaryText(context: android.content.Context, entries: List<DiaryEntry>) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Kriya Breathing — my diary")
        putExtra(Intent.EXTRA_TEXT, DiaryExport.toText(entries))
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Export diary"))
    }
}

/** Shares the diary as a JSON file (cache/shared via FileProvider). */
private fun shareDiaryJson(context: android.content.Context, entries: List<DiaryEntry>) {
    runCatching {
        val dir = java.io.File(context.cacheDir, "share-cards").apply { mkdirs() }
        // Anti-slop gate 2026-12-20: never leave a predictable plaintext
        // diary file sitting in cache — clear prior exports, use a
        // one-off name for this share.
        dir.listFiles()?.filter { it.name.startsWith("kriya-diary-export") }?.forEach { it.delete() }
        val file = java.io.File(dir, "kriya-diary-export-${System.currentTimeMillis()}.json")
        file.writeText(DiaryExport.toJson(entries))
        val uri = FileProvider.getUriForFile(
            context, "com.kriyabreathing.app.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export diary (JSON)"))
    }
}
