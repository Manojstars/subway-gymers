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
import androidx.compose.material3.FilterChip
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
fun QuoteCard(quote: Quote) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "KRIYABA'S WORD FOR TODAY · ${quote.category.uppercase()}",
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.Ochre
            )
            Text(
                quote.text, fontFamily = KriyaFonts.Display, fontSize = 16.sp, color = KriyaColors.BodyBrown,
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
                            day.date.dayOfWeek.name.take(1), fontSize = 10.sp,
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Techniques.silence.minuteOptions.forEach { m ->
                FilterChip(
                    selected = minutes == m,
                    onClick = { minutes = m },
                    label = { Text("$m") },
                    colors = panelChipColors()
                )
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
        Ambience.entries.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowItems.forEach { a ->
                    FilterChip(
                        selected = ambience == a,
                        onClick = { ambience = a; UiPrefs.setAmbience(silenceContext, a.key) },
                        label = { Text(a.label, fontSize = 12.sp) },
                        colors = panelChipColors()
                    )
                }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 5, 10, 15, 20).forEach { m ->
                        FilterChip(
                            selected = minutes[index] == m,
                            onClick = { minutes[index] = m },
                            label = { Text("$m min") },
                            colors = panelChipColors()
                        )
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
    Column {
        choices.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { (id, label) ->
                    FilterChip(
                        selected = pickedTech == id,
                        onClick = { pickedTech = id },
                        label = { Text(label) },
                        colors = panelChipColors()
                    )
                }
            }
        }
    }
    Row(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(3, 5, 10, 15, 20).forEach { m ->
            FilterChip(
                selected = pickedMinutes == m,
                onClick = { pickedMinutes = m },
                label = { Text("$m min") },
                colors = panelChipColors()
            )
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
        Text(
            "Private reflections from your sittings — kept only on this phone, for your eyes alone.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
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
        entries.forEach { entry ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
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
                contentScale = ContentScale.Crop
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
@Composable
fun LearnHomeScreen(
    completed: Set<String>,
    onLesson: (Lesson) -> Unit,
    onTalk: (Talk) -> Unit,
    onPaywall: () -> Unit,
    onBack: () -> Unit,
    onAskKb: () -> Unit = {},
    profile: com.kriyabreathing.app.data.UserProfile? = null,
    onProfile: () -> Unit = {},
    onCalendar: () -> Unit = {},
    onPosture: (com.kriyabreathing.app.data.Technique) -> Unit = {},
    onKriyaTalk: () -> Unit = {}
) {
    val reducedMotion = rememberReducedMotion()
    var pulse by remember { mutableStateOf(1f) }
    androidx.compose.runtime.LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            while (true) {
                pulse = 0.55f
                kotlinx.coroutines.delay(900)
                pulse = 1f
                kotlinx.coroutines.delay(900)
            }
        }
    }
    val nextLessonId = LearnContent.allLessons()
        .firstOrNull { it.id !in completed && !LearnContent.isLocked(it) }?.id

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        SectionHeader(
            title = "Learn",
            subtitle = "Walk the path in order",
            profileName = profile?.displayName.orEmpty(),
            onProfile = onProfile
        )
        Text(
            "Read, listen, practise, reflect. Foundations are free, always.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 4.dp)
        )
        TextButton(onClick = onAskKb, modifier = Modifier.padding(top = 6.dp)) {
            androidx.compose.material3.Icon(KriyaIcons.Question, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(17.dp))
            Text("  Ask the library", color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold)
        }

        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).clickable { onCalendar() },
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
            shape = RoundedCornerShape(Tokens.RadiusCard)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(KriyaIcons.Calendar, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(24.dp))
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text("Sacred Calendar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                    Text("Festivals, moon days and the year's sacred rhythm", fontSize = 12.sp, color = KriyaColors.BodyBrown)
                }
                androidx.compose.material3.Icon(KriyaIcons.Forward, contentDescription = "Open Sacred Calendar", tint = KriyaColors.Ochre)
            }
        }

        Text(
            "Posture & preparation", fontFamily = KriyaFonts.Display, fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 22.dp)
        )
        Text(
            "Sit well before you breathe well — a short class for each practice.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        com.kriyabreathing.app.data.Techniques.guided.take(6).forEach { tech ->
            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onPosture(tech) },
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tech.name, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, fontSize = 15.sp)
                        Text("Posture & preparation class", fontSize = 12.sp, color = KriyaColors.SecondaryBrown)
                    }
                    androidx.compose.material3.Icon(KriyaIcons.Forward, contentDescription = "Open posture class for ${tech.name}", tint = KriyaColors.Ochre)
                }
            }
        }

        LearnContent.stages.forEach { stage ->
            Text(
                stage.title, fontFamily = KriyaFonts.Display, fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                modifier = Modifier.padding(top = 22.dp)
            )
            Text(
                stage.subtitle, fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (stage.premium && !PremiumGate.premiumUnlocked) {
                if (stage.lessons.isEmpty() && stage.lockedTitles.isEmpty()) {
                    EmptyState(
                        "This stage is being prepared",
                        "Lessons for ${stage.title} are being written from the Knowledge Base. Foundations carry you well meanwhile."
                    )
                }
                stage.lessons.forEach { lesson ->
                    val done = lesson.id in completed
                    PathNode(
                        title = lesson.title,
                        subtitle = if (lesson.closedDoor) "Closed door · learned from a teacher" else "${lesson.minutes} min read · Premium",
                        state = when {
                            done -> NodeState.DONE
                            lesson.closedDoor -> NodeState.OPEN
                            else -> NodeState.LOCKED
                        },
                        pulse = pulse
                    ) { if (lesson.closedDoor || done) onLesson(lesson) else onPaywall() }
                }
                if (stage.lessons.isEmpty()) {
                    stage.lockedTitles.forEach { title ->
                        PathNode(
                            title = title, subtitle = "Premium stage",
                            state = NodeState.LOCKED, pulse = pulse
                        ) { onPaywall() }
                    }
                }
            } else {
                stage.lessons.forEach { lesson ->
                    val done = lesson.id in completed
                    PathNode(
                        title = lesson.title,
                        subtitle = "${lesson.minutes} min · Read · Listen · Practise · Reflect",
                        state = when {
                            done -> NodeState.DONE
                            lesson.id == nextLessonId -> NodeState.NEXT
                            else -> NodeState.OPEN
                        },
                        pulse = pulse
                    ) { onLesson(lesson) }
                }
            }
        }

        // Kriya Talk (v0.6.0): Baba addresses the devotee directly,
        // and Talk with Kriyaba answers from the library.
        Text(
            "Kriya Talk", fontFamily = KriyaFonts.Display, fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text(
            "A minute of darshan each day — and a companion who answers from our Kriya library.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onKriyaTalk() },
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = DarkTemple.Bg),
            shape = RoundedCornerShape(Tokens.RadiusCard)
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.kriyabreathing.app.R.drawable.art_kriyaba_golden),
                    contentDescription = "Kriyaba, the golden teacher",
                    modifier = Modifier.size(52.dp).clip(CircleShape)
                        .border(2.dp, DarkTemple.Gold, CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        "Today's Kriya Talk · Talk with Kriyaba",
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DarkTemple.Text
                    )
                    Text(
                        "Yaad — Do You Remember Me? · 74 seconds",
                        fontSize = 12.sp, color = DarkTemple.Muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                androidx.compose.material3.Icon(
                    KriyaIcons.Forward, contentDescription = "Open Kriya Talk",
                    tint = DarkTemple.Gold
                )
            }
        }

        Text(
            "Talks", fontFamily = KriyaFonts.Display, fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text(
            "Deep talks on Kriya — listen, or read the transcript.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (Talks.all.isEmpty()) {
            EmptyState("Talks are on their way", "New talks with transcripts join the path as they are prepared.")
        }
        Talks.all.forEach { talk ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clickable { onTalk(talk) },
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(KriyaIcons.Voice, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(
                            talk.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown
                        )
                        Text(
                            "${talk.series} · about ${talk.minutes} minutes",
                            fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                        )
                    }
                    androidx.compose.material3.Icon(KriyaIcons.Forward, contentDescription = "Open talk", tint = KriyaColors.Ochre)
                }
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

private enum class NodeState { DONE, NEXT, OPEN, LOCKED }

/** One node on the golden thread of the Learn path (J1#7). */
@Composable
private fun PathNode(
    title: String,
    subtitle: String,
    state: NodeState,
    pulse: Float,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(
                    when (state) {
                        NodeState.DONE -> KriyaColors.GoldIcon
                        NodeState.NEXT -> KriyaColors.GoldTint
                        NodeState.LOCKED -> KriyaColors.Taupe
                        NodeState.OPEN -> KriyaColors.PaleCream
                    }
                ),
                contentAlignment = Alignment.Center
            ) {
                when (state) {
                    NodeState.DONE -> androidx.compose.material3.Icon(
                        KriyaIcons.Check, contentDescription = "Completed",
                        tint = KriyaColors.White, modifier = Modifier.size(18.dp)
                    )
                    NodeState.LOCKED -> androidx.compose.material3.Icon(
                        KriyaIcons.Lock, contentDescription = "Premium",
                        tint = KriyaColors.BodyBrown, modifier = Modifier.size(16.dp)
                    )
                    NodeState.NEXT -> Box(
                        Modifier.size(14.dp).clip(CircleShape)
                            .background(KriyaColors.GoldIcon.copy(alpha = pulse))
                    )
                    NodeState.OPEN -> Box(
                        Modifier.size(10.dp).clip(CircleShape).background(KriyaColors.Taupe)
                    )
                }
            }
            Box(
                Modifier.width(2.dp).height(34.dp)
                    .background(if (state == NodeState.DONE) KriyaColors.GoldIcon else KriyaColors.Taupe)
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, top = 6.dp)) {
            Text(
                title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = if (state == NodeState.LOCKED) KriyaColors.BodyBrown else KriyaColors.HeadingBrown
            )
            Text(subtitle, fontSize = 12.sp, color = KriyaColors.SecondaryBrown)
            if (state == NodeState.NEXT) {
                Text("Your next step", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
            }
        }
        if (state == NodeState.LOCKED) PremiumBadge()
    }
}

@Composable
fun LessonScreen(
    lesson: Lesson,
    completed: Boolean,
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

    Column(
        Modifier.fillMaxSize().background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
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
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onListen(lesson.read) },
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
    onBack: () -> Unit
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
        Spacer(Modifier.height(26.dp))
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
        val file = java.io.File(dir, "kriya-diary-export.json")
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
