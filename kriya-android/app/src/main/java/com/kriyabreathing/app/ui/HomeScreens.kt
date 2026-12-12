package com.kriyabreathing.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.DayStat
import com.kriyabreathing.app.data.InfoEntry
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.SavedRoutine
import com.kriyabreathing.app.data.SacredCalendar
import com.kriyabreathing.app.data.Section
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.session.SessionOptions
import kotlinx.coroutines.delay

/** What Today's Sitting offers, and why (J1#2: one contextual primary action). */
data class TodaysSitting(
    val title: String,
    val subtitle: String,
    val cta: String,
    val techniqueId: String,
    val minutes: Int,
    val isRoutine: Boolean = false,
    val isLesson: Boolean = false
)

fun todaysSitting(
    totalSessions: Int,
    weekDays: List<DayStat>,
    userRoutines: List<SavedRoutine>,
    completedLessons: Set<String>,
    onboardingDone: Boolean
): TodaysSitting {
    if (!onboardingDone || totalSessions == 0) {
        return TodaysSitting(
            "Begin your first sit", "A 3-minute Hong-Sau taster — the breath learns you first.",
            "Begin my first sit", "hong_sau", 3
        )
    }
    val last3 = weekDays.takeLast(3).sumOf { it.sittings }
    val sacred = SacredCalendar.todayHint()
    if (Lunar.isFullMoon()) {
        return TodaysSitting(
            "Full moon tonight", "Antar Naad — the practice we never skip.",
            "Sit with the moon", "antar_naad", 11
        )
    }
    if (last3 == 0) {
        return TodaysSitting(
            "Begin again, gently", "Three minutes of Hong-Sau. One sitting is a full return.",
            "Sit for 3 minutes", "hong_sau", 3
        )
    }
    val sacredTechId = sacred?.techniqueId
    if (sacred != null && sacredTechId != null && sacredTechId != "silence") {
        val tech = runCatching { Techniques.byIdOrSilence(sacredTechId) }.getOrNull()
        if (tech != null) {
            return TodaysSitting(
                sacred.name, sacred.note,
                "Sit with this day", tech.id, tech.defaultMinutes
            )
        }
    }
    if (userRoutines.isNotEmpty()) {
        val routine = userRoutines.first()
        return TodaysSitting(
            routine.name, "Your saved sadhana, ready in one tap.",
            "Begin ${routine.name}", "", 0, isRoutine = true
        )
    }
    val nextLesson = LearnContent.stages.filter { !it.premium }
        .flatMap { it.lessons }.firstOrNull { it.id !in completedLessons }
    if (nextLesson != null && weekDays.takeLast(1).sumOf { it.sittings } == 0) {
        return TodaysSitting(
            "Continue the path", "Next lesson: ${nextLesson.title}",
            "Open today's lesson", "", 0, isLesson = true
        )
    }
    return TodaysSitting(
        "Today's sitting", "Hong-Sau — let the breath learn you again.",
        "Begin today's sit", "hong_sau", 5
    )
}

@Composable
fun HomeScreen(
    totalSessions: Int,
    totalMinutes: Int,
    onTechnique: (Technique) -> Unit,
    onInfo: (InfoEntry) -> Unit,
    onPaywall: () -> Unit,
    quote: com.kriyabreathing.app.data.Quote = com.kriyabreathing.app.data.Quotes.forToday(),
    weekDays: List<DayStat> = emptyList(),
    onSilence: () -> Unit = {},
    onRoutines: () -> Unit = {},
    onLearn: () -> Unit = {},
    onDiary: () -> Unit = {},
    onPresence: () -> Unit = {},
    onLibrary: () -> Unit = {},
    onSitTogether: () -> Unit = {},
    // v0.2.0 additions (all defaulted; MainActivity wires them)
    userRoutines: List<SavedRoutine> = emptyList(),
    completedLessons: Set<String> = emptySet(),
    onboardingDone: Boolean = true,
    onBeginSitting: (Technique, SessionOptions) -> Unit = { t, _ -> onTechnique(t) },
    onBeginRoutine: (SavedRoutine) -> Unit = { onRoutines() },
    onCalendar: () -> Unit = {},
    onSankalpa: () -> Unit = {},
    onStats: () -> Unit = {},
    onPlan: () -> Unit = {},
    onAskKb: () -> Unit = {},
    goalOverride: String? = null
) {
    val context = LocalContext.current
    val today = remember(totalSessions, weekDays, userRoutines, completedLessons, onboardingDone) {
        todaysSitting(totalSessions, weekDays, userRoutines, completedLessons, onboardingDone)
    }
    val goal = goalOverride ?: remember { UiPrefs.goal(context) }

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))

        // ---- The medallion, presented as a medallion ----
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Medallion(sizeDp = 186)
        }
        Text(
            "Kriya Breathing", fontFamily = KriyaFonts.Display, fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        Text(
            "Learn the ways of Kriyaba — guided by voice, filled with gold.",
            fontSize = 14.sp, color = KriyaColors.SecondaryBrown, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (totalSessions > 0) {
            Text(
                "$totalSessions sittings offered · $totalMinutes minutes of practice",
                fontSize = 12.sp, color = KriyaColors.Ochre, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    .clickable { onStats() }
                    .semantics { contentDescription = "Open your journey" }
            )
        }

        // ---- Today's Sitting: the one primary action ----
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            colors = CardDefaults.cardColors(containerColor = KriyaColors.HeadingBrown),
            shape = RoundedCornerShape(Tokens.RadiusLarge)
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(KriyaIcons.Sunrise, contentDescription = null, tint = KriyaColors.GoldStart, modifier = Modifier.size(20.dp))
                    Text(
                        "  TODAY'S SITTING", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.GoldStart
                    )
                }
                Text(
                    today.title, fontFamily = KriyaFonts.Display, fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.GoldTint,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(today.subtitle, fontSize = 14.sp, color = Color(0xFFD8CBBB), modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        when {
                            today.isRoutine -> userRoutines.firstOrNull()?.let(onBeginRoutine) ?: onRoutines()
                            today.isLesson -> onLearn()
                            else -> {
                                val tech = runCatching { Techniques.byIdOrSilence(today.techniqueId) }.getOrNull()
                                if (tech == null) onTechnique(Techniques.guidedById("hong_sau"))
                                else if (PremiumGate.isLocked(tech) && !(tech.id == "sat_kriya" && !UiPrefs.satKriyaTasteUsed(context))) onPaywall()
                                else onBeginSitting(tech, SessionOptions(minutes = today.minutes))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(Tokens.RadiusPill)
                ) {
                    Icon(KriyaIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  ${today.cta}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        QuoteCard(quote)
        CalendarStrip(onCalendar)
        if (totalSessions > 0) WeeklyView(weekDays)
        AdaptivePlanCard(goal, weekDays, onPlan, completedLessons)

        // ---- Sit now shelf: artwork tiles, horizontally browsable ----
        SectionTitle("Sit now")
        Text(
            "Free kriyas are marked with light. Premium kriyas open with one tap.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown
        )
        LazyRow(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(Techniques.guided) { t ->
                val locked = PremiumGate.isLocked(t) && !(t.id == "sat_kriya" && !UiPrefs.satKriyaTasteUsed(context))
                Card(
                    modifier = Modifier.width(148.dp).clickable { if (locked) onPaywall() else onTechnique(t) },
                    colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                    shape = RoundedCornerShape(Tokens.RadiusCard)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Image(
                            painter = painterResource(t.artwork.artRes),
                            contentDescription = t.name,
                            modifier = Modifier.size(64.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            t.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 8.dp)
                        )
                        Text("${t.defaultMinutes} min · ${t.difficulty}", fontSize = 11.sp, color = KriyaColors.SecondaryBrown)
                        if (locked) {
                            Spacer(Modifier.height(6.dp))
                            PremiumBadge()
                        } else if (t.id == "sat_kriya") {
                            Text("First sit free", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }

        // ---- Deepen: varied tiles, not an identical card stack ----
        SectionTitle("Deepen")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeepenTile(
                KriyaIcons.Moon, "Sit in Silence", "5–60 min with Babaji",
                Modifier.weight(1f)
            ) { onSilence() }
            DeepenTile(
                KriyaIcons.People, "Sit Together", "Sun dawn · Wed evening",
                Modifier.weight(1f)
            ) { onSitTogether() }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeepenTile(
                KriyaIcons.Library, "Satsang Library", "Every sitting & talk",
                Modifier.weight(1f)
            ) { onLibrary() }
            DeepenTile(
                KriyaIcons.Path, "Sadhana routines", "Morning & evening arcs",
                Modifier.weight(1f)
            ) { onRoutines() }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeepenTile(
                KriyaIcons.Flame, "Sankalpa", "40 offerings",
                Modifier.weight(1f)
            ) { onSankalpa() }
            DeepenTile(
                KriyaIcons.Question, "Ask the library", "Cited answers",
                Modifier.weight(1f)
            ) { onAskKb() }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeepenTile(
                KriyaIcons.Bell, "Presence", "Gentle reminders",
                Modifier.weight(1f)
            ) { onPresence() }
            DeepenTile(
                KriyaIcons.Chart, "Your journey", "Offerings & weeks",
                Modifier.weight(1f)
            ) { onStats() }
        }

        // ---- Premium temple-door strip ----
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).clickable { onPaywall() },
            colors = CardDefaults.cardColors(containerColor = KriyaColors.HeadingBrown),
            shape = RoundedCornerShape(Tokens.RadiusCard)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(KriyaIcons.Lotus, contentDescription = null, tint = KriyaColors.GoldStart, modifier = Modifier.size(26.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Kriya Breathing Premium", fontFamily = KriyaFonts.Display, fontWeight = FontWeight.SemiBold, color = KriyaColors.GoldTint, fontSize = 16.sp)
                    Text("Depth, never dignity — the daily sit stays free.", fontSize = 13.sp, color = Color(0xFFD8CBBB))
                }
                Icon(KriyaIcons.Forward, contentDescription = "Open Premium", tint = KriyaColors.GoldStart)
            }
        }

        // ---- All kriyas by tradition ----
        for (section in Section.entries) {
            SectionTitle(section.title)
            Text(
                when (section) {
                    Section.KUNDALINI -> "Guided kriyas from the Kundalini tradition, easiest first."
                    Section.YOGANANDA -> "One guided technique — the rest are taught by a teacher, and honoured here."
                    Section.SATYANANDA -> "Preparations and awareness kriyas from the Satyananda tradition."
                    Section.CLASSICAL -> "Classical breath and gaze practices, kept gentle and safe."
                    Section.LAHIRI -> "Practices from Lahiri Mahasaya's householder tradition."
                },
                fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Techniques.guided.filter { it.section == section }.forEach { t ->
                TechniqueRow(t, onTechnique, onPaywall)
            }
            if (section == Section.YOGANANDA) {
                Techniques.infoEntries.forEach { e -> InfoRow(e, onInfo) }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Tradition claims are labelled as claims — nothing here promises treatment or cure. Stop any practice if you feel dizzy or unwell.",
            fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)
        )
    }
}

@Composable
private fun DeepenTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(22.dp))
            Text(title, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
            Text(subtitle, fontSize = 12.sp, color = KriyaColors.BodyBrown)
        }
    }
}

@Composable
private fun TechniqueRow(t: Technique, onTechnique: (Technique) -> Unit, onPaywall: () -> Unit) {
    val context = LocalContext.current
    val locked = PremiumGate.isLocked(t) && !(t.id == "sat_kriya" && !UiPrefs.satKriyaTasteUsed(context))
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clickable { if (locked) onPaywall() else onTechnique(t) },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(t.artwork.artRes),
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.name, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, fontSize = 16.sp)
                Text(
                    if (t.id == "sat_kriya" && !UiPrefs.satKriyaTasteUsed(context)) "${t.difficulty} · ${t.defaultMinutes} min · first sit free"
                    else "${t.difficulty} · ${t.defaultMinutes} min",
                    fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                )
            }
            if (locked) PremiumBadge() else Icon(KriyaIcons.Forward, contentDescription = "Open ${t.name}", tint = KriyaColors.Ochre)
        }
    }
}

@Composable
private fun InfoRow(e: InfoEntry, onInfo: (InfoEntry) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onInfo(e) },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(e.name, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, fontSize = 16.sp)
                Text("Learn — taught by a teacher", fontSize = 12.sp, color = KriyaColors.Ochre)
            }
            Icon(KriyaIcons.Forward, contentDescription = "Open ${e.name}", tint = KriyaColors.Ochre)
        }
    }
}

// --------------------------------------------------------------- Detail
@Composable
fun DetailScreen(
    technique: Technique,
    onStart: (SessionOptions) -> Unit,
    onBack: () -> Unit
) {
    var minutes by remember { mutableStateOf(technique.defaultMinutes) }
    var ratioIn by remember { mutableStateOf(4) }
    var ratioOut by remember { mutableStateOf(4) }
    var level by remember { mutableStateOf(2) }
    var pace by remember { mutableStateOf(1f) }
    var breathCount by remember { mutableStateOf(26) }
    var sitkari by remember { mutableStateOf(false) }
    var chantAloud by remember { mutableStateOf(true) }
    var noHold by remember { mutableStateOf(false) }
    var scale by remember { mutableStateOf(com.kriyabreathing.app.session.SessionScale.STANDARD) }

    Column(
        Modifier.fillMaxSize()
            .background(if (technique.paleBackground) KriyaColors.PaleCream else KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
    ) {
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            if (technique.artwork == com.kriyabreathing.app.data.Artwork.FRONT) {
                Medallion(sizeDp = 200)
            } else {
                Image(
                    painter = painterResource(technique.artwork.artRes),
                    contentDescription = technique.name,
                    modifier = Modifier.fillMaxWidth(0.55f).height(300.dp).clip(RoundedCornerShape(Tokens.RadiusCard)),
                    contentScale = ContentScale.Crop
                )
            }
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                Icon(KriyaIcons.Back, contentDescription = "Back", tint = KriyaColors.BodyBrown)
            }
        }
        Column(Modifier.padding(horizontal = 22.dp)) {
            Text(
                technique.name, fontFamily = KriyaFonts.Display, fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )
            Text(
                technique.tagline, fontSize = 15.sp, color = KriyaColors.Ochre,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
            )
            Text(technique.pattern, fontSize = 15.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 12.dp))

            if (technique.minuteOptions.size > 1) {
                OptionLabel("Duration")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    technique.minuteOptions.forEach { m ->
                        FilterChip(
                            selected = minutes == m, onClick = { minutes = m },
                            label = { Text("$m min") }, colors = chipColors()
                        )
                    }
                }
            }

            OptionLabel("Length")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    com.kriyabreathing.app.session.SessionScale.SHORT to "Short",
                    com.kriyabreathing.app.session.SessionScale.STANDARD to "Standard",
                    com.kriyabreathing.app.session.SessionScale.LONG to "Long"
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = scale == value, onClick = { scale = value },
                        label = { Text(label) }, colors = chipColors()
                    )
                }
            }
            Text(
                "Short is about half the rounds; Long deepens toward 45 minutes. Grow gently — the traditional lengths are the Standard.",
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("Posture & preparation", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
                    Techniques.postureFor(technique).forEach { line ->
                        Row(Modifier.padding(top = 7.dp)) {
                            Icon(KriyaIcons.Spark, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(12.dp).padding(top = 2.dp))
                            Text(line, fontSize = 13.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            when (technique.id) {
                "segmented" -> {
                    OptionLabel("Ratio")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Triple(4, 4, "4:4 · Clarity"), Triple(8, 8, "8:8 · Calm"), Triple(4, 8, "4:8 · Let go")).forEach { (i, o, label) ->
                            FilterChip(
                                selected = ratioIn == i && ratioOut == o,
                                onClick = { ratioIn = i; ratioOut = o },
                                label = { Text(label) }, colors = chipColors()
                            )
                        }
                    }
                    Text(
                        "Related traditional practice: Vatskar — taught in person by KRI teachers; not guided in this app.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "one_minute" -> {
                    OptionLabel("Level")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..4).forEach { l ->
                            FilterChip(
                                selected = level == l, onClick = { level = l },
                                label = { Text("L$l · ${l * 5}-${l * 5}-${l * 5}") }, colors = chipColors()
                            )
                        }
                    }
                    Text(
                        "Move up only after a week of comfortable practice at a level. The hold must feel soft — release it any time.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "come_back" -> {
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Skip the breath hold — no-hold version (5 in · 5 out)",
                            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = noHold, onCheckedChange = { noHold = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldEnd)
                        )
                    }
                    Text(
                        "The source's own modification: if you are pregnant, or have a heart or blood-pressure condition, skip the hold or check with your doctor first. If you feel dizzy, return to your normal breath.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "breath_of_fire" -> {
                    OptionLabel("Pace")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1f to "Gentle · 1/s", 2f to "Classic · 2/s", 3f to "Strong · 3/s").forEach { (p, label) ->
                            FilterChip(
                                selected = pace == p, onClick = { pace = p },
                                label = { Text(label) }, colors = chipColors()
                            )
                        }
                    }
                }
                "sitali" -> {
                    OptionLabel("Breaths")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(26, 52).forEach { c ->
                            FilterChip(
                                selected = breathCount == c, onClick = { breathCount = c },
                                label = { Text("$c breaths") }, colors = chipColors()
                            )
                        }
                        FilterChip(
                            selected = false, onClick = {}, enabled = false,
                            label = { Text("108 · deep practice — build up first") }, colors = chipColors()
                        )
                    }
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Can't curl your tongue? Sitkari version",
                            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = sitkari, onCheckedChange = { sitkari = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldEnd)
                        )
                    }
                }
                "antar_naad" -> {
                    OptionLabel("Mantra")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = chantAloud, onClick = { chantAloud = true }, label = { Text("Chant aloud") }, colors = chipColors())
                        FilterChip(selected = !chantAloud, onClick = { chantAloud = false }, label = { Text("Silent guidance") }, colors = chipColors())
                    }
                }
                "sat_kriya" -> Text(
                    "Rest afterwards equals your practice time — it is part of the practice.",
                    fontSize = 13.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 14.dp)
                )
                "hong_sau" -> Text(
                    "Includes an optional even-count preparation (8-8-8 × 6), then the app learns your natural rhythm from three taps. Ends with five minutes of stillness.",
                    fontSize = 13.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 14.dp)
                )
            }

            Spacer(Modifier.height(22.dp))
            GoldPrimaryButton("Begin practice") {
                onStart(
                    SessionOptions(
                        minutes = minutes, scale = scale,
                        ratioIn = ratioIn, ratioOut = ratioOut,
                        ombLevel = level, bofPace = pace,
                        breathCount = breathCount, sitkari = sitkari,
                        chantAloud = chantAloud, noHold = noHold
                    )
                )
            }
            Text(
                "Stop any time if you feel dizzy or unwell.",
                fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = KriyaColors.GoldTint,
    selectedLabelColor = KriyaColors.HeadingBrown,
    containerColor = KriyaColors.PaleCream,
    labelColor = KriyaColors.BodyBrown
)

// ------------------------------------------------------------------ Info
@Composable
fun InfoScreen(entry: InfoEntry, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Icon(KriyaIcons.Back, contentDescription = "Back", tint = KriyaColors.BodyBrown)
        }
        Image(
            painter = painterResource(R.drawable.art_calm),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(Tokens.RadiusCard)),
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter
        )
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                entry.name, fontFamily = KriyaFonts.Display, fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                modifier = Modifier.weight(1f)
            )
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(KriyaColors.GoldTint)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(KriyaIcons.Lock, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(13.dp))
                Text(" Taught by a teacher", fontSize = 11.sp, color = KriyaColors.Ochre)
            }
        }
        InfoBlock("What it is", entry.whatItIs)
        InfoBlock("Why this isn't guided in the app", entry.whyNotGuided)
        InfoBlock("How to learn it properly", entry.howToLearn)
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun InfoBlock(title: String, body: String) {
    Text(
        title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp)
    )
    Text(body, fontSize = 15.sp, color = KriyaColors.BodyBrown)
}

// --------------------------------------------------------------- Paywall (temple door)
/**
 * Temple-door paywall presentation (J1#8). Billing/entitlement wiring is
 * owned by the monetization slice — this keeps the existing route and
 * signature, and the purchase action stays honestly disabled until
 * Play Billing lands.
 */
@Composable
fun PaywallScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start).padding(top = 8.dp)) {
            Icon(KriyaIcons.Back, contentDescription = "Back", tint = KriyaColors.BodyBrown)
        }
        Medallion(sizeDp = 170)
        Text(
            "Kriya Breathing Premium", fontFamily = KriyaFonts.Display, fontSize = 27.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            "Every kriya, guided by Kriyaba's voice.",
            fontSize = 15.sp, color = KriyaColors.Ochre, textAlign = TextAlign.Center
        )
        listOf(
            "All guided kriyas — including Sat Kriya, Breath of Fire and the One-Minute Breath levels",
            "Full Antar Naad journeys, up to the traditional 31 minutes",
            "Learn Stages 2–4 and every deep silent sit",
            "New kriyas as they are added"
        ).forEach { line ->
            Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Icon(KriyaIcons.Spark, contentDescription = null, tint = KriyaColors.GoldEnd, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                Text(line, fontSize = 15.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { /* Play Billing arrives with the monetization slice. */ },
            enabled = false,
            colors = ButtonDefaults.buttonColors(
                containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold,
                disabledContainerColor = KriyaColors.Taupe, disabledContentColor = KriyaColors.BodyBrown
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(Tokens.RadiusPill)
        ) {
            Text("Unlock all — coming soon", fontSize = 16.sp)
        }
        Text(
            "Premium launches shortly. Eight Stroke Breath, Sitali, Hong-Sau, Sit in Silence, Learn Foundations and your diary are free — forever. Premium charges for depth, never for dignity.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp)
        )
    }
}

// ------------------------------------------------------------ Completion chain
/**
 * Completion ceremony + chain (J1#5, J2#4): dedication revealed line by
 * line, then rest in silence → arm tomorrow → share the blessing.
 * One step is primary at a time; skipping is always allowed.
 */
@Composable
fun CompletionScreen(
    techniqueName: String,
    seconds: Int,
    onDone: () -> Unit,
    onSaveNote: (String) -> Unit = {},
    onRestSilence: (minutes: Int) -> Unit = {},
    onArmTomorrow: () -> Unit = {},
    onShareBlessing: () -> Unit = {},
    initialChainStep: Int = 0,
    quote: com.kriyabreathing.app.data.Quote = com.kriyabreathing.app.data.Quotes.forToday()
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    var note by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var chainStep by remember { mutableIntStateOf(initialChainStep) } // 0 reflect, 1 rest, 2 tomorrow, 3 share
    var revealed by remember { mutableIntStateOf(if (reducedMotion) 3 else 0) }
    var armed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            BreathHaptics.completionPulse(context)
            repeat(3) { delay(320); revealed = it + 1 }
        }
    }

    Column(
        Modifier.fillMaxSize().background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Box(contentAlignment = Alignment.Center) {
            Medallion(sizeDp = 150)
            if (!reducedMotion && revealed >= 1) {
                Canvas(Modifier.size(230.dp)) {
                    val cx = size.width / 2; val cy = size.height / 2
                    for (i in 0 until 14) {
                        val angle = i * (360f / 14) * Math.PI.toFloat() / 180f
                        val r = size.minDimension * 0.46f
                        drawCircle(
                            color = KriyaColors.GoldStart.copy(alpha = 0.55f),
                            radius = 4f,
                            center = Offset(cx + r * kotlin.math.cos(angle), cy + r * kotlin.math.sin(angle))
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        AnimatedVisibility(visible = revealed >= 1, enter = fadeIn(), exit = fadeOut()) {
            Text("Namaste", fontFamily = KriyaFonts.Display, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
        }
        AnimatedVisibility(visible = revealed >= 2, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "May the fruits of this practice bless all beings.",
                fontFamily = KriyaFonts.Display, fontStyle = FontStyle.Italic,
                fontSize = 16.sp, color = KriyaColors.Ochre,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp)
            )
        }
        AnimatedVisibility(visible = revealed >= 3, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "$techniqueName · ${seconds / 60} min ${seconds % 60} sec",
                fontSize = 14.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        when (chainStep) {
            0 -> {
                Text(
                    "Reflect", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                )
                Text(
                    "What did this sitting leave with you? A word is enough.",
                    fontSize = 13.sp, color = KriyaColors.BodyBrown,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it; saved = false },
                    label = { Text("Your reflection (private)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(100.dp)
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { if (note.isNotBlank()) { onSaveNote(note.trim()); saved = true } },
                        colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold),
                        shape = RoundedCornerShape(20.dp)
                    ) { Text("Save to diary") }
                    if (saved) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(KriyaIcons.Check, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(16.dp))
                            Text(" Saved", fontSize = 13.sp, color = KriyaColors.Ochre)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                GoldPrimaryButton("Continue") { chainStep = 1 }
            }
            1 -> {
                Text(
                    "Rest in the silence", fontFamily = KriyaFonts.Display, fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Text(
                    "Let the sitting settle before the world returns. One to three minutes of shared stillness.",
                    fontSize = 13.sp, color = KriyaColors.BodyBrown,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { m ->
                        Button(
                            onClick = { onRestSilence(m) },
                            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold),
                            shape = RoundedCornerShape(Tokens.RadiusPill)
                        ) { Text("$m min") }
                    }
                }
                TextButton(onClick = { chainStep = 2 }, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Not now", color = KriyaColors.Ochre)
                }
            }
            2 -> {
                Text(
                    "Tomorrow, same cushion", fontFamily = KriyaFonts.Display, fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Text(
                    "Arm a gentle reminder for your sit time (${UiPrefs.sitTime(context)}). One soft bell — never a nag.",
                    fontSize = 13.sp, color = KriyaColors.BodyBrown,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(Modifier.height(14.dp))
                if (armed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(KriyaIcons.Check, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(18.dp))
                        Text(" Tomorrow is armed. See you at ${UiPrefs.sitTime(context)}.", fontSize = 14.sp, color = KriyaColors.BodyBrown)
                    }
                    Spacer(Modifier.height(14.dp))
                    GoldPrimaryButton("Continue") { chainStep = 3 }
                } else {
                    GoldPrimaryButton("Remind me tomorrow") { onArmTomorrow(); armed = true }
                    TextButton(onClick = { chainStep = 3 }, modifier = Modifier.padding(top = 6.dp)) {
                        Text("Not now", color = KriyaColors.Ochre)
                    }
                }
            }
            else -> {
                Text(
                    "Share the blessing", fontFamily = KriyaFonts.Display, fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkTemple.Bg),
                    shape = RoundedCornerShape(Tokens.RadiusCard)
                ) {
                    Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Medallion(sizeDp = 96, onDark = true)
                        Text(
                            quote.text, fontFamily = KriyaFonts.Display, fontStyle = FontStyle.Italic,
                            fontSize = 15.sp, color = DarkTemple.Text,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
                        )
                        Text(
                            "KRIYA BREATHING", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            color = DarkTemple.Gold, modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                GoldPrimaryButton("Share this blessing") {
                    onShareBlessing()
                    ShareCards.shareBlessing(context, quote.text, techniqueName)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(Tokens.RadiusPill)
                ) { Text("Done", color = KriyaColors.Ochre) }
            }
        }
        if (chainStep < 3) {
            TextButton(onClick = onDone, modifier = Modifier.padding(top = 10.dp)) {
                Text("Finish here", color = KriyaColors.SecondaryBrown)
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}
