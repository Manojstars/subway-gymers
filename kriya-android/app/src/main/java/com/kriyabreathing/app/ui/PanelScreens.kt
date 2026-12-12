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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.DayStat
import com.kriyabreathing.app.data.DiaryEntry
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.Lesson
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
            Text("‹", fontSize = 30.sp, color = KriyaColors.BodyBrown)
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
        Text(text, color = KriyaColors.White, fontSize = 16.sp)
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
                quote.text, fontSize = 15.sp, color = KriyaColors.BodyBrown,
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
                                    if (day.minutes > 0) KriyaColors.GoldEnd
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
            Image(
                painter = painterResource(R.drawable.art_front),
                contentDescription = "Kriyaba, the golden teacher",
                modifier = Modifier.size(190.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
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
                        Text("✦  ", color = KriyaColors.Ochre, fontSize = 13.sp)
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
                                Text("Begin", color = KriyaColors.White)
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
    onBack: () -> Unit
) {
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
        if (entries.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    "Nothing here yet. After a sitting, take a moment to note what it left with you — a word is enough.",
                    fontSize = 14.sp, color = KriyaColors.BodyBrown,
                    modifier = Modifier.padding(16.dp)
                )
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
                    checkedTrackColor = KriyaColors.GoldEnd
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
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        BackTopBar("Learn", onBack)
        Text(
            "Study the path in order — read, listen, practise, reflect. Foundations are free, always.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 4.dp)
        )

        LearnContent.stages.forEach { stage ->
            Text(
                stage.title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                modifier = Modifier.padding(top = 22.dp)
            )
            Text(
                stage.subtitle, fontSize = 13.sp,
                color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            if (stage.premium) {
                stage.lockedTitles.forEach { title ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .clickable { onPaywall() },
                        colors = CardDefaults.cardColors(
                            containerColor = KriyaColors.PaleCream
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                title, fontSize = 15.sp,
                                color = KriyaColors.BodyBrown,
                                modifier = Modifier.weight(1f)
                            )
                            Text("🔒 Premium", fontSize = 12.sp, color = KriyaColors.Ochre)
                        }
                    }
                }
            } else {
                stage.lessons.forEach { lesson ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            .clickable { onLesson(lesson) },
                        colors = CardDefaults.cardColors(
                            containerColor = KriyaColors.PaleCream
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    lesson.title, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KriyaColors.HeadingBrown
                                )
                                Text(
                                    "${lesson.minutes} min read · Read · Listen · Practise · Reflect",
                                    fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                                )
                            }
                            Text(
                                if (lesson.id in completed) "✓" else "›",
                                fontSize = 20.sp, color = KriyaColors.GoldEnd
                            )
                        }
                    }
                }
            }
        }

        Text(
            "Talks", fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text(
            "Deep talks on Kriya — listen, or read the transcript.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Talks.all.forEach { talk ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clickable { onTalk(talk) },
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        talk.title, fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.HeadingBrown
                    )
                    Text(
                        "${talk.series} · about ${talk.minutes} minutes",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                    )
                }
            }
        }
        Spacer(Modifier.height(26.dp))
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
    onBack: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        BackTopBar("Learn", onBack)
        Text(
            lesson.title, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "About ${lesson.minutes} minutes", fontSize = 13.sp,
            color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 2.dp)
        )

        LessonSectionTitle("Read")
        lesson.read.split("\n\n").forEach { para ->
            Text(
                para.trim(), fontSize = 15.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        LessonSectionTitle("Listen")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onListen(lesson.read) },
                colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Listen to this lesson", color = KriyaColors.White)
            }
            OutlinedButton(
                onClick = onStopListening, shape = RoundedCornerShape(20.dp)
            ) {
                Text("Stop", color = KriyaColors.Ochre)
            }
        }
        val talk = lesson.talkId?.let { Talks.byId(it) }
        if (talk != null) {
            TextButton(
                onClick = { onTalk(talk) },
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    "Hear the talk: ${talk.title} →", color = KriyaColors.Ochre,
                    fontSize = 14.sp
                )
            }
        }

        LessonSectionTitle("Practise")
        Text(
            lesson.practiseNote, fontSize = 14.sp, color = KriyaColors.BodyBrown
        )
        if (lesson.practiseTechniqueId != null) {
            Spacer(Modifier.height(10.dp))
            GoldButton(
                "Practise: " + runCatching {
                    Techniques.byIdOrSilence(lesson.practiseTechniqueId).name
                }.getOrDefault("Begin")
            ) {
                onPractise(lesson.practiseTechniqueId)
            }
        }

        LessonSectionTitle("Reflect")
        Text(
            lesson.reflectPrompt, fontSize = 14.sp, color = KriyaColors.BodyBrown
        )
        OutlinedTextField(
            value = note, onValueChange = { note = it; saved = false },
            label = { Text("Your reflection (private)") },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                .height(110.dp)
        )
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (note.isNotBlank()) {
                        onReflect(note.trim())
                        saved = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Save to diary", color = KriyaColors.White)
            }
            if (saved) {
                Text(
                    "Saved ✓", fontSize = 13.sp, color = KriyaColors.Ochre
                )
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
                    checkedTrackColor = KriyaColors.GoldEnd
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
                Text("Listen", color = KriyaColors.White)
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
