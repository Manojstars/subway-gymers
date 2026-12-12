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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.data.InfoEntry
import com.kriyabreathing.app.data.PremiumGate
import com.kriyabreathing.app.data.Section
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.session.SessionOptions

@Composable
fun HomeScreen(
    totalSessions: Int,
    totalMinutes: Int,
    onTechnique: (Technique) -> Unit,
    onInfo: (InfoEntry) -> Unit,
    onPaywall: () -> Unit,
    quote: com.kriyabreathing.app.data.Quote =
        com.kriyabreathing.app.data.Quotes.forToday(),
    weekDays: List<com.kriyabreathing.app.data.DayStat> = emptyList(),
    onSilence: () -> Unit = {},
    onRoutines: () -> Unit = {},
    onLearn: () -> Unit = {},
    onDiary: () -> Unit = {},
    onPresence: () -> Unit = {},
    onLibrary: () -> Unit = {},
    onSitTogether: () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(22.dp))

        // ---- Hero: the golden teacher ----
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.art_front),
                contentDescription = "Kriyaba, the golden teacher",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                // Square medallion in a wide banner: anchor to the top
                // so the face and ring are never cropped through.
                alignment = Alignment.TopCenter
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x99000000))
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    "Kriya Breathing", fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold, color = Color.White
                )
                Text(
                    "Learn the ways of Kriyaba — guided by voice, filled with gold.",
                    fontSize = 14.sp, color = Color(0xFFF7E6C8)
                )
            }
        }

        if (totalSessions > 0) {
            Text(
                "Your journey: $totalSessions sessions · $totalMinutes minutes of practice",
                fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        // ---- Daily Kriyaba quote (panel selection) ----
        QuoteCard(quote)

        // ---- Gentle 7-day view (panel selection) ----
        if (totalSessions > 0) {
            WeeklyView(weekDays)
        }

        // ---- Sit in Silence (panel selection) ----
        HomeActionCard(
            title = "Sit in Silence",
            subtitle = "Silent Dhyana with Babaji — 5 to 60 minutes",
            onClick = onSilence
        )

        // ---- Sit Together (Manu's override) ----
        HomeActionCard(
            title = "Sit Together",
            subtitle = "Weekly shared sits — Sunday dawn, Wednesday evening",
            onClick = onSitTogether
        )

        // ---- Satsang Library (Manu's override) ----
        HomeActionCard(
            title = "Satsang Library",
            subtitle = "Browse every sitting, talk and class",
            onClick = onLibrary
        )

        // ---- Routines + Learn + Diary + Presence (panel selections) ----
        HomeActionCard(
            title = "Sadhana routines",
            subtitle = "Morning & evening arcs, one tap",
            onClick = onRoutines
        )
        HomeActionCard(
            title = "Learn",
            subtitle = "Foundations free — read, listen, practise, reflect",
            onClick = onLearn
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.weight(1f)) {
                HomeActionCard(
                    title = "Your diary",
                    subtitle = "Private reflections",
                    onClick = onDiary,
                    topPadding = 0
                )
            }
            Box(Modifier.weight(1f)) {
                HomeActionCard(
                    title = "Presence",
                    subtitle = "Gentle reminders",
                    onClick = onPresence,
                    topPadding = 0
                )
            }
        }

        // ---- Full Moon special ----
        if (Lunar.isFullMoon()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clickable { onTechnique(Techniques.guidedById("antar_naad")) },
                colors = CardDefaults.cardColors(containerColor = KriyaColors.MoonPale),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🌕", fontSize = 26.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Full Moon tonight", fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown, fontSize = 16.sp
                        )
                        Text(
                            "Antar Naad — the practice we never skip.",
                            fontSize = 13.sp, color = KriyaColors.BodyBrown
                        )
                    }
                }
            }
        }

        // ---- Premium card ----
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .clickable { onPaywall() },
            colors = CardDefaults.cardColors(containerColor = KriyaColors.HeadingBrown),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Kriya Breathing Premium", fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.GoldTint, fontSize = 16.sp
                    )
                    Text(
                        "Unlock every kriya, every level, every moon.",
                        fontSize = 13.sp, color = Color(0xFFD8CBBB)
                    )
                }
                Text("✦", color = KriyaColors.GoldEnd, fontSize = 22.sp)
            }
        }

        // ---- Sections ----
        for (section in Section.entries) {
            Text(
                section.title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                modifier = Modifier.padding(top = 24.dp, bottom = 4.dp)
            )
            Text(
                when (section) {
                    Section.KUNDALINI -> "Guided kriyas from the Kundalini tradition, easiest first."
                    Section.YOGANANDA -> "One guided technique — the rest are taught by a teacher, and honoured here."
                },
                fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Techniques.guided.filter { it.section == section }.forEach { t ->
                TechniqueRow(t, onTechnique, onPaywall)
            }
            if (section == Section.YOGANANDA) {
                Techniques.infoEntries.forEach { e ->
                    InfoRow(e, onInfo)
                }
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
private fun HomeActionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    topPadding: Int = 10
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown, fontSize = 16.sp
                )
                Text(
                    subtitle, fontSize = 13.sp, color = KriyaColors.BodyBrown
                )
            }
            Text("›", fontSize = 24.sp, color = KriyaColors.Ochre)
        }
    }
}

@Composable
private fun TechniqueRow(
    t: Technique,
    onTechnique: (Technique) -> Unit,
    onPaywall: () -> Unit
) {
    val locked = PremiumGate.isLocked(t)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable { if (locked) onPaywall() else onTechnique(t) },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(t.artwork.artRes),
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.name, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown, fontSize = 16.sp
                )
                Text(
                    "${t.difficulty} · ${t.defaultMinutes} min",
                    fontSize = 12.sp, color = KriyaColors.SecondaryBrown
                )
            }
            if (locked) {
                Text("🔒", fontSize = 16.sp)
            } else {
                Text("›", fontSize = 24.sp, color = KriyaColors.Ochre)
            }
        }
    }
}

@Composable
private fun InfoRow(e: InfoEntry, onInfo: (InfoEntry) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable { onInfo(e) },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    e.name, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown, fontSize = 16.sp
                )
                Text(
                    "Learn — taught by a teacher",
                    fontSize = 12.sp, color = KriyaColors.Ochre
                )
            }
            Text("›", fontSize = 24.sp, color = KriyaColors.Ochre)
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
    var scale by remember {
        mutableStateOf(com.kriyabreathing.app.session.SessionScale.STANDARD)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(if (technique.paleBackground) KriyaColors.PaleCream else KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
    ) {
        Box {
            Image(
                painter = painterResource(technique.artwork.artRes),
                contentDescription = technique.name,
                modifier = Modifier.fillMaxWidth().height(280.dp),
                contentScale = ContentScale.Crop,
                alignment = if (technique.artwork == Artwork.FRONT)
                    Alignment.TopCenter else Alignment.Center
            )
            IconButton(onClick = onBack, modifier = Modifier.padding(10.dp)) {
                Text(
                    "‹", fontSize = 32.sp, color = KriyaColors.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column(Modifier.padding(horizontal = 22.dp)) {
            Text(
                technique.name, fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                technique.tagline, fontSize = 15.sp, color = KriyaColors.Ochre,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                technique.pattern, fontSize = 15.sp, color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 12.dp)
            )

            // Duration
            if (technique.minuteOptions.size > 1) {
                OptionLabel("Duration")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    technique.minuteOptions.forEach { m ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = { minutes = m },
                            label = { Text("$m min") },
                            colors = chipColors()
                        )
                    }
                }
            }

            // Flexible scaling (panel selection): same technique, scaled.
            OptionLabel("Length")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    com.kriyabreathing.app.session.SessionScale.SHORT to "Short",
                    com.kriyabreathing.app.session.SessionScale.STANDARD to "Standard",
                    com.kriyabreathing.app.session.SessionScale.LONG to "Long"
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = scale == value,
                        onClick = { scale = value },
                        label = { Text(label) },
                        colors = chipColors()
                    )
                }
            }
            Text(
                "Short is about half the rounds; Long deepens toward 45 minutes. Grow gently — the traditional lengths are the Standard.",
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Posture & preparation (panel selection) — before every sitting.
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Posture & preparation", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                    )
                    Techniques.postureFor(technique).forEach { line ->
                        Row(Modifier.padding(top = 7.dp)) {
                            Text("✦  ", color = KriyaColors.Ochre, fontSize = 12.sp)
                            Text(line, fontSize = 13.sp, color = KriyaColors.BodyBrown)
                        }
                    }
                }
            }

            when (technique.id) {
                "segmented" -> {
                    OptionLabel("Ratio")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(4, 4, "4:4 · Clarity"),
                            Triple(8, 8, "8:8 · Calm"),
                            Triple(4, 8, "4:8 · Let go")
                        ).forEach { (i, o, label) ->
                            FilterChip(
                                selected = ratioIn == i && ratioOut == o,
                                onClick = { ratioIn = i; ratioOut = o },
                                label = { Text(label) },
                                colors = chipColors()
                            )
                        }
                    }
                    Text(
                        "Related traditional practice: Vatskar — taught in person by KRI teachers; not guided in this app.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "one_minute" -> {
                    OptionLabel("Level")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..4).forEach { l ->
                            FilterChip(
                                selected = level == l,
                                onClick = { level = l },
                                label = { Text("L$l · ${l * 5}-${l * 5}-${l * 5}") },
                                colors = chipColors()
                            )
                        }
                    }
                    Text(
                        "Move up only after a week of comfortable practice at a level. The hold must feel soft — release it any time.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "come_back" -> {
                    Row(
                        Modifier.padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Skip the breath hold — no-hold version (5 in · 5 out)",
                            fontSize = 14.sp, color = KriyaColors.BodyBrown,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = noHold, onCheckedChange = { noHold = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = KriyaColors.White,
                                checkedTrackColor = KriyaColors.GoldEnd
                            )
                        )
                    }
                    Text(
                        "The source's own modification: if you are pregnant, or have a heart or blood-pressure condition, skip the hold or check with your doctor first. If you feel dizzy, return to your normal breath.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "breath_of_fire" -> {
                    OptionLabel("Pace")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1f to "Gentle · 1/s", 2f to "Classic · 2/s", 3f to "Strong · 3/s")
                            .forEach { (p, label) ->
                                FilterChip(
                                    selected = pace == p,
                                    onClick = { pace = p },
                                    label = { Text(label) },
                                    colors = chipColors()
                                )
                            }
                    }
                }
                "sitali" -> {
                    OptionLabel("Breaths")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(26, 52).forEach { c ->
                            FilterChip(
                                selected = breathCount == c,
                                onClick = { breathCount = c },
                                label = { Text("$c breaths") },
                                colors = chipColors()
                            )
                        }
                        FilterChip(
                            selected = false, onClick = {}, enabled = false,
                            label = { Text("108 · deep practice — build up first") },
                            colors = chipColors()
                        )
                    }
                    Row(
                        Modifier.padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Can't curl your tongue? Sitkari version",
                            fontSize = 14.sp, color = KriyaColors.BodyBrown,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = sitkari, onCheckedChange = { sitkari = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = KriyaColors.White,
                                checkedTrackColor = KriyaColors.GoldEnd
                            )
                        )
                    }
                }
                "antar_naad" -> {
                    OptionLabel("Mantra")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = chantAloud, onClick = { chantAloud = true },
                            label = { Text("Chant aloud") }, colors = chipColors()
                        )
                        FilterChip(
                            selected = !chantAloud, onClick = { chantAloud = false },
                            label = { Text("Silent guidance") }, colors = chipColors()
                        )
                    }
                }
                "sat_kriya" -> {
                    Text(
                        "Rest afterwards equals your practice time — it is part of the practice.",
                        fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
                "hong_sau" -> {
                    Text(
                        "Includes an optional even-count preparation (8-8-8 × 6), then the app learns your natural rhythm from three taps. Ends with five minutes of stillness.",
                        fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    onStart(
                        SessionOptions(
                            minutes = minutes,
                            scale = scale,
                            ratioIn = ratioIn, ratioOut = ratioOut,
                            ombLevel = level, bofPace = pace,
                            breathCount = breathCount, sitkari = sitkari,
                            chantAloud = chantAloud, noHold = noHold
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp)
            ) {
                Text("Begin practice", color = KriyaColors.White, fontSize = 16.sp)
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
        text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        color = KriyaColors.Ochre,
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
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Text("‹", fontSize = 30.sp, color = KriyaColors.BodyBrown)
        }
        Image(
            painter = painterResource(R.drawable.art_calm),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter
        )
        Row(
            Modifier.padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                entry.name, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown, modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(KriyaColors.GoldTint)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    "🔒 Taught by a teacher", fontSize = 11.sp,
                    color = KriyaColors.Ochre
                )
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
        title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        color = KriyaColors.Ochre, modifier = Modifier.padding(top = 18.dp, bottom = 4.dp)
    )
    Text(body, fontSize = 15.sp, color = KriyaColors.BodyBrown)
}

// --------------------------------------------------------------- Paywall
@Composable
fun PaywallScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
            Text("‹", fontSize = 30.sp, color = KriyaColors.BodyBrown)
        }
        Image(
            painter = painterResource(R.drawable.art_front),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter
        )
        Text(
            "Kriya Breathing Premium",
            fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 18.dp)
        )
        Text(
            "Every kriya, guided by Kriyaba's voice.",
            fontSize = 15.sp, color = KriyaColors.Ochre
        )
        listOf(
            "All 9 guided kriyas — including Sat Kriya, Breath of Fire and the One-Minute Breath levels",
            "Full Antar Naad journeys, up to the traditional 31 minutes",
            "Every Segmented Breath ratio and One-Minute Breath level",
            "New kriyas as they are added — Cannon Breath and Breathwalk are coming"
        ).forEach { line ->
            Row(Modifier.padding(top = 12.dp)) {
                Text("✦  ", color = KriyaColors.GoldEnd, fontSize = 15.sp)
                Text(line, fontSize = 15.sp, color = KriyaColors.BodyBrown)
            }
        }
        Spacer(Modifier.height(26.dp))
        Button(
            onClick = { /* Billing arrives with RevenueCat / Play Billing. */ },
            enabled = false,
            colors = ButtonDefaults.buttonColors(
                containerColor = KriyaColors.GoldEnd,
                disabledContainerColor = KriyaColors.Taupe
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(27.dp)
        ) {
            Text("Unlock all — coming soon", color = KriyaColors.White, fontSize = 16.sp)
        }
        Text(
            "Premium launches shortly. Eight Stroke Breath, Sitali and Hong-Sau are free — forever.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp)
        )
    }
}

// ------------------------------------------------------------ Completion
@Composable
fun CompletionScreen(
    techniqueName: String,
    seconds: Int,
    onDone: () -> Unit,
    onSaveNote: (String) -> Unit = {}
) {
    var note by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(36.dp))
        Image(
            painter = painterResource(R.drawable.art_front),
            contentDescription = null,
            modifier = Modifier.size(150.dp).clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(22.dp))
        Text(
            "Namaste", fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            "May the fruits of this practice bless all beings.",
            fontSize = 15.sp, color = KriyaColors.Ochre,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "$techniqueName · ${seconds / 60} min ${seconds % 60} sec",
            fontSize = 14.sp, color = KriyaColors.SecondaryBrown
        )

        // Reflect (panel selection): a private diary note, always optional.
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
        androidx.compose.material3.OutlinedTextField(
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
                onClick = {
                    if (note.isNotBlank()) {
                        onSaveNote(note.trim())
                        saved = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Save to diary", color = KriyaColors.White)
            }
            if (saved) {
                Text("Saved ✓", fontSize = 13.sp, color = KriyaColors.Ochre)
            }
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Done", color = KriyaColors.White, fontSize = 16.sp)
        }
        Spacer(Modifier.height(18.dp))
    }
}
