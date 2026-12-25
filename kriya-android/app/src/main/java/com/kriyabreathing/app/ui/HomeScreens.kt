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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    onboardingDone: Boolean,
    profile: com.kriyabreathing.app.data.UserProfile? = null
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
    // v0.7.1: while Premium is hidden every stage is open, so the
    // next-lesson pick considers all stages, not only free ones.
    val nextLesson = LearnContent.stages
        .filter { !it.premium || PremiumGate.premiumUnlocked }
        .flatMap { it.lessons }.firstOrNull { it.id !in completedLessons }
    if (nextLesson != null && weekDays.takeLast(1).sumOf { it.sittings } == 0) {
        return TodaysSitting(
            "Continue the path", "Next lesson: ${nextLesson.title}",
            "Open today's lesson", "", 0, isLesson = true
        )
    }
    val (pickId, pickMinutes) = com.kriyabreathing.app.data.ProfileLogic.intentionPick(profile)
    val pick = runCatching { Techniques.byIdOrSilence(pickId) }.getOrNull()
    return TodaysSitting(
        "Today's sitting",
        when (profile?.intention) {
            com.kriyabreathing.app.data.Intention.CALM_MIND -> "Sitali — cool the mind, soften the breath."
            com.kriyabreathing.app.data.Intention.DEEPER_MEDITATION -> "Hong-Sau, longer — let the breath learn you deeply."
            com.kriyabreathing.app.data.Intention.LEARN_PATH -> "Hong-Sau — the foundation of the path."
            com.kriyabreathing.app.data.Intention.DAILY_DISCIPLINE -> "Eight Stroke — today's steady offering."
            null -> "Hong-Sau — let the breath learn you again."
        },
        "Begin today's sit", pick?.id ?: "hong_sau", pickMinutes
    )
}

@Composable
fun BreatheScreen(
    profile: com.kriyabreathing.app.data.UserProfile? = null,
    onProfile: () -> Unit = {},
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
    onSettings: () -> Unit = {},
    onKriyaTalk: () -> Unit = {},
    onPlayKriyaTalk: () -> Unit = {},
    goalOverride: String? = null,
    // v0.7.4: daily quote in the chosen language (Hindi bank exists).
    language: com.kriyabreathing.app.data.ContentLanguage =
        com.kriyabreathing.app.data.ContentLanguage.EN
) {
    val context = LocalContext.current
    val today = remember(totalSessions, weekDays, userRoutines, completedLessons, onboardingDone, profile) {
        todaysSitting(totalSessions, weekDays, userRoutines, completedLessons, onboardingDone, profile)
    }
    val greeting = remember(profile) {
        com.kriyabreathing.app.data.ProfileLogic.greeting(java.time.LocalTime.now().hour, profile)
    }
    // v0.7.4: "Sit now" is a small curated row (today's pick + shelf
    // heads), not a repeat of every technique listed below.
    val sitNowPicks = remember(profile, today) {
        com.kriyabreathing.app.data.ProfileLogic.sitNowPicks(
            Techniques.guided, profile,
            todayTechniqueId = today.techniqueId.ifBlank { null }
        )
    }
    val goal = goalOverride ?: remember { UiPrefs.goal(context) }

    val homeScroll = rememberScrollState()
    val homeReducedMotion = rememberReducedMotion()
    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream).templeGlow()
            .verticalScroll(homeScroll).padding(horizontal = 20.dp)
    ) {
        SectionHeader(
            title = "Breathe",
            subtitle = greeting,
            profileName = profile?.displayName.orEmpty(),
            onProfile = onProfile
        )

        // v0.7.4 gentle completion prompt for "Breathe first"
        // practitioners: one quiet card, never a gate or a nag.
        if (profile?.profileDeferred == true) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    .kriyaClickable { onSettings() },
                colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            com.kriyabreathing.app.R.string.profile_deferred_title
                        ),
                        fontFamily = KriyaFonts.Display, fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(
                            com.kriyabreathing.app.R.string.profile_deferred_body
                        ),
                        fontSize = 13.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(
                            com.kriyabreathing.app.R.string.profile_deferred_action
                        ),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.Ochre, modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        // ---- v0.8.0 hero: Babaji crossfading inhale↔exhale at
        // idle pace (still hero under reduced motion) ----
        Box(
            Modifier.fillMaxWidth().graphicsLayer {
                // v0.9.1 hero parallax: drifts slower than the page,
                // fades a touch; reduced motion keeps him still.
                if (!homeReducedMotion) {
                    translationY = (homeScroll.value * 0.18f).coerceAtMost(72f)
                    alpha = 1f - (homeScroll.value / 900f).coerceAtMost(0.25f)
                }
            },
            contentAlignment = Alignment.Center
        ) {
            IdleCrossfadeHero(sizeDp = 220)
        }
        Text(
            "Babaji breathes with you.",
            fontFamily = KriyaFonts.Display, fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        Text(
            "Publicly taught breath and meditation practices from several lineages — " +
                "each technique names its lineage and source. This is not a Kriya Yoga " +
                "curriculum; initiation techniques are described, never guided.",
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 12.dp, end = 12.dp)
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
            shape = RoundedCornerShape(Tokens.RadiusLarge),
            border = androidx.compose.foundation.BorderStroke(1.dp, KriyaColors.GoldEnd.copy(alpha = 0.55f))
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
                val todayPress = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Button(
                    interactionSource = todayPress,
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).kriyaPressScale(todayPress),
                    shape = RoundedCornerShape(Tokens.RadiusPill)
                ) {
                    Icon(KriyaIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  ${today.cta}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        QuoteCard(quote, language)
        AdaptivePlanCard(goal, weekDays, onPlan, completedLessons)

        // ---- Today's Kriya Talk: a minute of darshan (v0.6.0) ----
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).kriyaClickable { onPlayKriyaTalk() },
            colors = CardDefaults.cardColors(containerColor = DarkTemple.Bg),
            shape = RoundedCornerShape(Tokens.RadiusLarge)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(com.kriyabreathing.app.R.drawable.art_babaji_closeup),
                    contentDescription = "Kriyaba, the golden teacher",
                    modifier = Modifier.size(64.dp).clip(CircleShape)
                        .border(2.dp, DarkTemple.Gold, CircleShape),
                    contentScale = ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.3f)
                )
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        "TODAY'S KRIYA TALK", fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Gold
                    )
                    Text(
                        com.kriyabreathing.app.data.KriyaTalks.todaysTalk().title,
                        fontFamily = KriyaFonts.Display, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Text,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        "Baba speaks to you — ${com.kriyabreathing.app.data.KriyaTalks.todaysTalk().seconds} seconds",
                        fontSize = 12.sp, color = DarkTemple.Muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        // Roster is one talk ("Yaad") — first-talk
                        // framing, never a series that doesn't exist.
                        "The first talk · Talk with Kriyaba",
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DarkTemple.Gold,
                        modifier = Modifier.padding(top = 8.dp).clickable { onKriyaTalk() }
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = "Open the first Kriya Talk" }
                    )
                }
                Icon(
                    KriyaIcons.Play, contentDescription = "Play today's Kriya Talk",
                    tint = DarkTemple.Gold, modifier = Modifier.size(28.dp)
                )
            }
        }

        // ---- Sit now: a small curated row (v0.7.4 de-duplicated —
        // the category shelves below hold every technique once) ----
        SectionTitle("Sit now")
        Text(
            if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                "Free kriyas are marked with light. Premium kriyas open with one tap."
            else androidx.compose.ui.res.stringResource(
                com.kriyabreathing.app.R.string.breathe_sit_now_sub
            ),
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown
        )
        LazyRow(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(sitNowPicks) { pickIndex, t ->
                val locked = PremiumGate.isLocked(t) && !(t.id == "sat_kriya" && !UiPrefs.satKriyaTasteUsed(context))
                val (cardTitle, ratio) = splitTitleRatio(t.name)
                Card(
                    // Fixed height (v0.6.1): shelf cards align — artwork,
                    // title, meta and badge rows line up across the row.
                    modifier = Modifier.staggeredAppear(pickIndex).width(148.dp).height(212.dp).kriyaClickable { if (locked) onPaywall() else onTechnique(t) },
                    colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                    shape = RoundedCornerShape(Tokens.RadiusCard)
                ) {
                    Column(Modifier.fillMaxSize().padding(12.dp)) {
                        TechniqueArtwork(t, 64)
                        Text(
                            cardTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown, minLines = 2, maxLines = 2,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Row(
                            Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "${t.defaultMinutes} min · ${t.difficulty}", fontSize = 11.sp,
                                color = KriyaColors.SecondaryBrown, maxLines = 1, softWrap = false
                            )
                            if (ratio != null) RatioPill(ratio, techniqueAccent(t))
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.height(24.dp), contentAlignment = Alignment.CenterStart) {
                            when {
                                locked -> PremiumBadge()
                                t.id == "sat_kriya" && com.kriyabreathing.app.data.PremiumConfig.ENABLED -> Text(
                                    "First sit free", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                    color = KriyaColors.Ochre, maxLines = 1, softWrap = false
                                )
                            }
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
                KriyaIcons.Sunrise, "Your plan", "A path that adapts to you",
                Modifier.weight(1f)
            ) { onPlan() }
        }

        // ---- Premium temple-door strip (v0.7.1: hidden with Premium) ----
        if (com.kriyabreathing.app.data.PremiumConfig.ENABLED) Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).kriyaClickable { onPaywall() },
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

        // ---- All kriyas by Breathe shelf (v0.5.0 IA) ----
        for (category in com.kriyabreathing.app.data.ProfileLogic.categoryOrder(profile)) {
            SectionTitle(category.title)
            Text(
                category.subtitle,
                fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            com.kriyabreathing.app.data.ProfileLogic
                .orderedTechniques(Techniques.guided, category, profile)
                .forEach { t -> TechniqueRow(t, onTechnique, onPaywall) }
            if (category == com.kriyabreathing.app.data.BreatheCategory.STILLNESS) {
                TechniqueRow(Techniques.silence, { onSilence() }, onPaywall)
            }
        }

        // ---- Initiation-only practices: honoured, taught by a teacher ----
        SectionTitle("Learned from a teacher")
        Text(
            "These practices are transmitted by a teacher, never assembled from an app. Read what they are, and how to learn them properly.",
            fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Techniques.infoEntries.forEach { e -> InfoRow(e, onInfo) }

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
        // Fixed height (v0.6.1): paired tiles stay level even when a
        // subtitle wraps at narrow widths or large font scales.
        modifier = modifier.height(116.dp).kriyaClickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(22.dp))
            Text(
                title, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                fontSize = 15.sp, maxLines = 1, softWrap = false,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(subtitle, fontSize = 12.sp, color = KriyaColors.BodyBrown, minLines = 2, maxLines = 2)
        }
    }
}

@Composable
private fun TechniqueRow(t: Technique, onTechnique: (Technique) -> Unit, onPaywall: () -> Unit) {
    val context = LocalContext.current
    val locked = PremiumGate.isLocked(t) && !(t.id == "sat_kriya" && !UiPrefs.satKriyaTasteUsed(context))
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .kriyaClickable { if (locked) onPaywall() else onTechnique(t) },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            TechniqueArtwork(t, 52)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val (rowTitle, rowRatio) = splitTitleRatio(t.name)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        rowTitle, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                        fontSize = 16.sp, maxLines = 2, modifier = Modifier.weight(1f, fill = false)
                    )
                    if (rowRatio != null) RatioPill(rowRatio, techniqueAccent(t))
                }
                Text(
                    if (t.id == "sat_kriya" && com.kriyabreathing.app.data.PremiumConfig.ENABLED && !UiPrefs.satKriyaTasteUsed(context)) "${t.difficulty} · ${t.defaultMinutes} min · first sit free"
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).kriyaClickable { onInfo(e) },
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
        Box(Modifier.fillMaxWidth().padding(top = 8.dp, start = 20.dp, end = 20.dp), contentAlignment = Alignment.Center) {
            // v0.8.0: every detail screen shows the technique's own
            // pose render (or the Babaji hero for crossfade breaths).
            // v0.8.2: full pose contain-fit over its own dimmed
            // backdrop — the wide card no longer crops the head
            // or raised arms off the square render.
            val detailArt = com.kriyabreathing.app.data.TechniqueVisuals.forTechnique(technique).artwork
            PoseFitImage(
                artRes = detailArt.artRes,
                contentDescription = technique.name,
                heightDp = 300,
                focalX = detailArt.focalX,
                focalY = detailArt.focalY
            )
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    .clip(CircleShape).background(KriyaColors.PaleCream.copy(alpha = 0.85f))
            ) {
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
            Text(
                "Lineage: ${technique.lineageLabel} · Evidence tier ${technique.evidenceTierLabel}",
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
                modifier = Modifier.padding(top = 10.dp)
            )
            if (technique.citationsLabel.isNotEmpty()) {
                Text(
                    "Source: " + technique.citationsLabel.joinToString("; "),
                    fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (technique.minuteOptions.size > 1) {
                OptionLabel("Duration")
                KriyaChipFlow {
                    technique.minuteOptions.forEach { m ->
                        KriyaFilterChip("$m min", selected = minutes == m, onClick = { minutes = m }, colors = chipColors())
                    }
                }
            }

            OptionLabel("Length")
            KriyaChipFlow {
                listOf(
                    com.kriyabreathing.app.session.SessionScale.SHORT to "Short",
                    com.kriyabreathing.app.session.SessionScale.STANDARD to "Standard",
                    com.kriyabreathing.app.session.SessionScale.LONG to "Long"
                ).forEach { (value, label) ->
                    KriyaFilterChip(label, selected = scale == value, onClick = { scale = value }, colors = chipColors())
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
                    KriyaChipFlow {
                        listOf(Triple(4, 4, "4:4 · Clarity"), Triple(8, 8, "8:8 · Calm"), Triple(4, 8, "4:8 · Let go")).forEach { (i, o, label) ->
                            KriyaFilterChip(
                                label,
                                selected = ratioIn == i && ratioOut == o,
                                onClick = { ratioIn = i; ratioOut = o },
                                colors = chipColors()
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
                    KriyaChipFlow {
                        (1..4).forEach { l ->
                            KriyaFilterChip("L$l · ${l * 5}-${l * 5}-${l * 5}", selected = level == l, onClick = { level = l }, colors = chipColors())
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
                            colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldIcon)
                        )
                    }
                    Text(
                        "The source's own modification: if you are pregnant, or have a heart or blood-pressure condition, skip the hold or check with your doctor first. If you feel dizzy, return to your normal breath.",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 10.dp)
                    )
                }
                "breath_of_fire" -> {
                    OptionLabel("Pace")
                    KriyaChipFlow {
                        listOf(1f to "Gentle · 1/s", 2f to "Classic · 2/s", 3f to "Strong · 3/s").forEach { (p, label) ->
                            KriyaFilterChip(label, selected = pace == p, onClick = { pace = p }, colors = chipColors())
                        }
                    }
                }
                "sitali" -> {
                    OptionLabel("Breaths")
                    KriyaChipFlow {
                        listOf(26, 52, 108).forEach { c ->
                            KriyaFilterChip("$c breaths", selected = breathCount == c, onClick = { breathCount = c }, colors = chipColors())
                        }
                    }
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Can't curl your tongue? Sitkari version",
                            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = sitkari, onCheckedChange = { sitkari = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = KriyaColors.White, checkedTrackColor = KriyaColors.GoldIcon)
                        )
                    }
                }
                "antar_naad" -> {
                    OptionLabel("Mantra")
                    KriyaChipFlow {
                        KriyaFilterChip("Chant aloud", selected = chantAloud, onClick = { chantAloud = true }, colors = chipColors())
                        KriyaFilterChip("Silent guidance", selected = !chantAloud, onClick = { chantAloud = false }, colors = chipColors())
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
        // Restricted info-only entry: one still emblem, never an
        // animated or technique-depicting image (v0.8.0).
        val emblemArt = com.kriyabreathing.app.data.TechniqueVisuals.infoVisual(entry).artwork
        PoseFitImage(
            artRes = emblemArt.artRes,
            contentDescription = null,
            heightDp = 210,
            focalX = emblemArt.focalX,
            focalY = emblemArt.focalY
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
    quote: com.kriyabreathing.app.data.Quote = com.kriyabreathing.app.data.Quotes.forToday(),
    language: com.kriyabreathing.app.data.ContentLanguage =
        com.kriyabreathing.app.data.ContentLanguage.EN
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
            Medallion(sizeDp = 150, breathing = true)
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
                            quote.textFor(language), fontFamily = KriyaFonts.Display, fontStyle = FontStyle.Italic,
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
                    ShareCards.shareBlessing(context, quote.textFor(language), techniqueName)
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
