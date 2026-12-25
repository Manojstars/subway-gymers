package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.data.AdaptivePlan
import com.kriyabreathing.app.data.AskKb
import com.kriyabreathing.app.data.CalendarEvent
import com.kriyabreathing.app.data.DayStat
import com.kriyabreathing.app.data.ExperienceLevel
import com.kriyabreathing.app.data.KbAnswer
import com.kriyabreathing.app.data.SacredCalendar
import com.kriyabreathing.app.data.SadhanaGoal
import com.kriyabreathing.app.data.LearnContent
import com.kriyabreathing.app.data.Quotes
import com.kriyabreathing.app.data.Techniques
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ---------------------------------------------------------- Sankalpa Offering
/**
 * 40-Day Sankalpa Offering (J2#8, panel-safe form): offerings are
 * counted, never chains broken. A missed day pauses nothing and shames
 * no one — the offering simply waits.
 */
@Composable
fun SankalpaScreen(
    onBeginSit: () -> Unit,
    onBack: () -> Unit,
    prefsOfferings: Int? = null,
    prefsStartAtMillis: Long = 0L,
    onStartSankalpa: (() -> Unit)? = null,
    onReleaseSankalpa: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val start = remember(refresh, prefsStartAtMillis) {
        if (UiPrefs.sankalpaReleased(context)) null
        else if (prefsStartAtMillis > 0L) java.time.Instant.ofEpochMilli(prefsStartAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        else UiPrefs.sankalpaStart(context)
    }
    val uiOfferings = remember(refresh) { UiPrefs.sankalpaOfferings(context) }
    val offerings = if (start == null) 0 else (prefsOfferings ?: uiOfferings)
    val complete = offerings >= 40

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenTopBar("Sankalpa Offering", onBack)
        Medallion(sizeDp = 130, modifier = Modifier.padding(top = 10.dp))
        Text(
            "Forty offerings", fontFamily = KriyaFonts.Display, fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 14.dp)
        )
        Text(
            "A sankalpa is a vow offered, not a chain kept. Sit forty times — in forty days or in ninety — and each sitting is an offering laid at Kriyaba's feet. A quiet day breaks nothing.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )

        if (start == null) {
            Spacer(Modifier.height(22.dp))
            GoldPrimaryButton("Begin my sankalpa") {
                UiPrefs.setSankalpaReleased(context, false)
                if (onStartSankalpa != null) onStartSankalpa() else UiPrefs.startSankalpa(context)
                refresh++
            }
            Text(
                "Your next sitting becomes offering one.",
                fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 10.dp)
            )
        } else {
            // 40 offering dots in a golden ring-field.
            Canvas(
                Modifier.size(240.dp).padding(top = 18.dp)
                    .semantics { contentDescription = "$offerings of 40 offerings made" }
            ) {
                val cx = size.width / 2; val cy = size.height / 2
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(KriyaColors.GoldStart.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(cx, cy), radius = size.minDimension / 2
                    ),
                    radius = size.minDimension / 2, center = Offset(cx, cy)
                )
                val rings = listOf(8, 12, 20)
                var index = 0
                rings.forEachIndexed { ring, count ->
                    val radius = size.minDimension * (0.18f + ring * 0.13f)
                    for (i in 0 until count) {
                        val angle = (i.toFloat() / count) * 2f * Math.PI.toFloat() - Math.PI.toFloat() / 2f
                        val x = cx + radius * kotlin.math.cos(angle)
                        val y = cy + radius * kotlin.math.sin(angle)
                        val offered = index < offerings
                        drawCircle(
                            color = if (offered) KriyaColors.GoldIcon else KriyaColors.Taupe,
                            radius = if (offered) 9f else 6.5f,
                            center = Offset(x, y)
                        )
                        if (offered) {
                            drawCircle(
                                color = Color(0xFFFFF6D8), radius = 3.5f, center = Offset(x, y)
                            )
                        }
                        index++
                    }
                }
                drawCircle(
                    color = KriyaColors.GoldEnd.copy(alpha = 0.25f),
                    radius = size.minDimension * 0.10f, center = Offset(cx, cy),
                    style = Stroke(width = 2f)
                )
            }
            Text(
                if (complete) "Forty offerings made. The vow is complete — offer the fruits, and begin again whenever you wish."
                else "$offerings of 40 offerings · began ${start.format(DateTimeFormatter.ofPattern("d MMM"))}",
                fontSize = 14.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp)
            )
            Spacer(Modifier.height(18.dp))
            if (complete) {
                GoldPrimaryButton("Share this offering") {
                    ShareCards.shareBlessing(context, "Forty offerings, one sitting at a time. May the fruits of this practice bless all beings.", "Sankalpa Offering")
                }
                OutlinedButton(
                    onClick = { UiPrefs.setSankalpaReleased(context, false); if (onStartSankalpa != null) onStartSankalpa() else UiPrefs.startSankalpa(context); refresh++ },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp),
                    shape = RoundedCornerShape(Tokens.RadiusPill)
                ) { Text("Begin a new sankalpa", color = KriyaColors.Ochre) }
            } else {
                GoldPrimaryButton("Offer today's sitting") { onBeginSit() }
            }
            TextButton(onClick = { if (onReleaseSankalpa != null) onReleaseSankalpa() else UiPrefs.clearSankalpa(context); refresh++ }, modifier = Modifier.padding(top = 8.dp)) {
                Text("Release this sankalpa", color = KriyaColors.SecondaryBrown)
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

// ---------------------------------------------------------- Stats: Your journey
@Composable
fun StatsScreen(
    totalSessions: Int,
    totalMinutes: Int,
    weekDays: List<DayStat>,
    diaryCount: Int,
    lessonsCompleted: Int,
    onSitNow: () -> Unit,
    onBack: () -> Unit,
    funnel: com.kriyabreathing.app.data.FunnelStats? = null,
    sankalpaOfferings: Int? = null,
    language: com.kriyabreathing.app.data.ContentLanguage =
        com.kriyabreathing.app.data.ContentLanguage.EN
) {
    val context = LocalContext.current
    val last7 = weekDays.takeLast(7)
    val weekMinutes = last7.sumOf { it.minutes }
    val weekSittings = last7.sumOf { it.sittings }
    val sankalpa = sankalpaOfferings ?: UiPrefs.sankalpaOfferings(context)
    val shares = UiPrefs.counter(context, "shares")

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        ScreenTopBar("Your journey", onBack)
        if (totalSessions == 0) {
            EmptyState(
                "Your journey begins with one sitting",
                "Sit once, and this page starts remembering with you — sittings, minutes, and the gentle shape of your weeks.",
                "Begin a 3-minute sit", onSitNow
            )
            return@Column
        }
        Text(
            "Offerings, not scores", fontFamily = KriyaFonts.Display, fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "What you have given to the practice, and what it has quietly given back.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 4.dp)
        )
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("$totalSessions", "sittings offered", Modifier.weight(1f))
            StatTile("$totalMinutes", "minutes of practice", Modifier.weight(1f))
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("$weekSittings", "sittings this week", Modifier.weight(1f))
            StatTile("${"%.1f".format(weekMinutes / 7f)}", "avg minutes a day", Modifier.weight(1f))
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("$lessonsCompleted", "lessons completed", Modifier.weight(1f))
            StatTile("$diaryCount", "diary reflections", Modifier.weight(1f))
        }
        if (sankalpa > 0) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("$sankalpa / 40", "sankalpa offerings", Modifier.weight(1f))
                StatTile("$shares", "blessings shared", Modifier.weight(1f))
            }
        }
        if (funnel != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("The shape of returning", fontFamily = KriyaFonts.Display, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                    Text(
                        buildString {
                            append(if (funnel.d1Returned) "You returned the day after your first sit. " else "Your second sitting is still ahead — it is the one that begins the path. ")
                            append(if (funnel.d7Returned) "And you were still returning a week later. " else "")
                            funnel.daysSinceLastSit?.let { d ->
                                append(if (d == 0L) "You sat today." else if (d == 1L) "Your last sitting was yesterday." else "Your last sitting was $d days ago — the cushion remembers you.")
                            }
                        },
                        fontSize = 13.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        "Completion-chain moments: ${funnel.chainTaps} · Blessings shared: $shares",
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        WeeklyView(weekDays)
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
            shape = RoundedCornerShape(Tokens.RadiusCard)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Kriyaba's word for today", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
                Text(
                    Quotes.forToday(language), fontFamily = KriyaFonts.Display, fontSize = 16.sp,
                    color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        GoldPrimaryButton("Sit now") { onSitNow() }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        // Fixed height (v0.6.1): stat pairs stay level when a label wraps.
        modifier = modifier.height(104.dp),
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(value, fontFamily = KriyaFonts.Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, maxLines = 1, softWrap = false)
            Text(label, fontSize = 12.sp, color = KriyaColors.SecondaryBrown, minLines = 2, maxLines = 2)
        }
    }
}

// ---------------------------------------------------------- Sacred Calendar screen
@Composable
fun CalendarScreen(onSitWithDay: (CalendarEvent) -> Unit, onBack: () -> Unit) {
    val upcoming = remember { SacredCalendar.upcoming(45) }
    val fmt = remember { DateTimeFormatter.ofPattern("EEEE d MMM") }
    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        ScreenTopBar("Sacred calendar", onBack)
        Text(
            "The moon keeps the rhythm; the guru days keep the heart. Each sacred day suggests a sitting.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 4.dp)
        )
        val today = SacredCalendar.todayHint()
        if (today != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.MoonPale),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(KriyaIcons.Moon, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(20.dp))
                        Text("  Today · ${today.name}", fontFamily = KriyaFonts.Display, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                    }
                    Text(today.note, fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton("Sit with this day") { onSitWithDay(today) }
                }
            }
        }
        SectionTitle("Coming days")
        if (upcoming.isEmpty()) {
            EmptyState("A quiet stretch of sky", "No marked days in the next 45 days. Every day is still a good day to sit.")
        }
        upcoming.forEachIndexed { dayIndex, day ->
            Card(
                modifier = Modifier.staggeredAppear(dayIndex).fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(day.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                        Text(fmt.format(day.date) + if (day.approximate) " · approximate" else "", fontSize = 12.sp, color = KriyaColors.SecondaryBrown)
                        Text(day.note, fontSize = 13.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 3.dp))
                    }
                    TextButton(onClick = { onSitWithDay(day) }) { Text("Sit", color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        Text(
            "Lunar dates are approximate — please check your local panchanga. Guru days are fixed remembrance dates; follow your tradition's calendar where it differs.",
            fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 16.dp, bottom = 26.dp)
        )
    }
}

/** Home strip: this week's sacred days, one tap to the full calendar. */
@Composable
fun CalendarStrip(onOpen: () -> Unit) {
    val week = remember { SacredCalendar.thisWeek() }
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KriyaIcons.Calendar, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(19.dp))
                Text("  This week in the sacred calendar", fontFamily = KriyaFonts.Display, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, modifier = Modifier.weight(1f))
                Icon(KriyaIcons.Forward, contentDescription = "Open sacred calendar", tint = KriyaColors.Ochre)
            }
            if (week.isEmpty()) {
                Text(
                    "A quiet week — no marked days. The daily sit still keeps the rhythm.",
                    fontSize = 13.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 6.dp)
                )
            } else {
                week.take(3).forEach { day ->
                    Text(
                        "${day.date.format(DateTimeFormatter.ofPattern("EEE d MMM"))} · ${day.name}",
                        fontSize = 13.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
            TextButton(onClick = onOpen, modifier = Modifier.padding(top = 4.dp)) {
                Text("Open the calendar", color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------------------------------------------------------- Adaptive Sadhana Plan
data class PlanStep(
    val dayLabel: String,
    val title: String,
    val minutes: Int,
    val techniqueId: String,
    val note: String,
    val fadeLevel: com.kriyabreathing.app.session.Programs.FadeLevel = com.kriyabreathing.app.session.Programs.FadeLevel.FULL_GUIDED,
    val fadeLabel: String = "Fully guided",
    val lessonId: String? = null,
    val observance: String? = null
)

private fun sadhanaGoal(goal: String): SadhanaGoal = when {
    goal.contains("energy", true) || goal.contains("vital", true) -> SadhanaGoal.ENERGY
    goal.contains("sleep", true) || goal.contains("rest", true) -> SadhanaGoal.SLEEP
    goal.contains("deepen", true) || goal.contains("devot", true) || goal.contains("babaji", true) || goal.contains("guru", true) -> SadhanaGoal.DEVOTION
    goal.contains("focus", true) || goal.contains("clarity", true) || goal.contains("concentrat", true) -> SadhanaGoal.FOCUS
    else -> SadhanaGoal.CALM
}

private fun fadeLabel(level: com.kriyabreathing.app.session.Programs.FadeLevel): String = when (level) {
    com.kriyabreathing.app.session.Programs.FadeLevel.FULL_GUIDED -> "Fully guided"
    com.kriyabreathing.app.session.Programs.FadeLevel.GUIDED_START_END -> "Guided start & end"
    com.kriyabreathing.app.session.Programs.FadeLevel.MINIMAL_CUES -> "Minimal cues"
    com.kriyabreathing.app.session.Programs.FadeLevel.SILENT_WITH_BELLS -> "Silent with bells"
}

/**
 * Adaptive Sadhana Plan UI adapter (J5#3): delegates the rules to
 * [AdaptivePlan.weeklyPlan] — gradual lengthening, guided-to-silent
 * fade, Sacred Calendar overrides, and softening after missed days.
 */
fun buildPlan(
    goal: String,
    weekDays: List<DayStat>,
    completedLessonIds: Set<String> = emptySet()
): List<PlanStep> {
    val last7 = weekDays.takeLast(7)
    val sittings = last7.sumOf { it.sittings }
    val totalMinutes = last7.sumOf { it.minutes }
    val minutesAvailable = if (sittings > 0) (totalMinutes / sittings).coerceIn(5, 21) else 5
    val experience = when {
        weekDays.sumOf { it.sittings } >= 20 -> ExperienceLevel.ADVANCED
        weekDays.sumOf { it.sittings } >= 7 -> ExperienceLevel.ESTABLISHED
        else -> ExperienceLevel.BEGINNER
    }
    val weekly = AdaptivePlan.weeklyPlan(
        goal = sadhanaGoal(goal),
        minutesAvailable = minutesAvailable,
        experience = experience,
        recentDays = weekDays,
        completedLessonIds = completedLessonIds,
        weekStart = LocalDate.now()
    )
    val fmt = DateTimeFormatter.ofPattern("EEE d MMM")
    return weekly.days.mapIndexed { i, day ->
        val tech = runCatching { Techniques.byIdOrSilence(day.techniqueId) }.getOrNull()
        PlanStep(
            dayLabel = when (i) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> fmt.format(day.date)
            },
            title = tech?.name ?: "Sit in Silence",
            minutes = day.minutes,
            techniqueId = day.techniqueId,
            note = day.note,
            fadeLevel = day.fadeLevel,
            fadeLabel = fadeLabel(day.fadeLevel),
            lessonId = day.lessonId,
            observance = day.observance
        )
    }
}

@Composable
fun AdaptivePlanCard(goal: String, weekDays: List<DayStat>, onOpen: () -> Unit, completedLessonIds: Set<String> = emptySet()) {
    val plan = remember(goal, weekDays, completedLessonIds) { buildPlan(goal, weekDays, completedLessonIds) }
    val today = plan.firstOrNull() ?: return
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KriyaIcons.Path, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(19.dp))
                Text("  Your sadhana plan", fontFamily = KriyaFonts.Display, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, modifier = Modifier.weight(1f))
                Icon(KriyaIcons.Forward, contentDescription = "Open your plan", tint = KriyaColors.Ochre)
            }
            Text(
                "Today: ${today.title} · ${today.minutes} min",
                fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 6.dp)
            )
            Text("${today.note} · ${today.fadeLabel}", fontSize = 12.sp, color = KriyaColors.SecondaryBrown)
            TextButton(onClick = onOpen, modifier = Modifier.padding(top = 4.dp)) {
                Text("See the week", color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AdaptivePlanScreen(
    goal: String,
    weekDays: List<DayStat>,
    onBegin: (PlanStep) -> Unit,
    onBack: () -> Unit,
    completedLessonIds: Set<String> = emptySet()
) {
    val plan = remember(goal, weekDays, completedLessonIds) { buildPlan(goal, weekDays, completedLessonIds) }
    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        ScreenTopBar("Your sadhana plan", onBack)
        Text(
            "A week shaped around your goal${if (goal.isNotBlank()) " — ${goal.lowercase()}" else ""}. Sits lengthen gently; a missed day softens the plan, never punishes it.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 4.dp)
        )
        plan.forEachIndexed { i, step ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (i == 0) KriyaColors.GoldTint else KriyaColors.PaleCream
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(
                            if (i == 0) KriyaColors.GoldEnd else KriyaColors.GoldTint
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (i == 0) KriyaColors.OnGold else KriyaColors.Ochre)
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("${step.dayLabel} · ${step.title}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                        Text("${step.minutes} min · ${step.fadeLabel} · ${step.note}", fontSize = 12.sp, color = KriyaColors.BodyBrown)
                    }
                    if (i == 0) {
                        Button(
                            onClick = { onBegin(step) },
                            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold),
                            shape = RoundedCornerShape(Tokens.RadiusPill)
                        ) { Text("Begin") }
                    }
                }
            }
        }
        Text(
            "Guided sits fade toward silence as the week deepens. Follow your body's softness over any number here.",
            fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 14.dp, bottom = 26.dp)
        )
    }
}

// ---------------------------------------------------------- Ask the Knowledge Base
/**
 * Ask the KB (J5#8): local retrieval over the bundled Knowledge Base
 * excerpts via [AskKb]. Answers are quoted excerpts with citations,
 * honest no-coverage, and closed-door handling for initiation-only
 * procedure — never generated, never in Babaji's voice.
 */
@Composable
fun AskKbScreen(initialQuestion: String = "", onBack: () -> Unit) {
    var question by remember { mutableStateOf(initialQuestion) }
    var searched by remember { mutableStateOf(initialQuestion.isNotBlank()) }
    var loading by remember { mutableStateOf(false) }
    val answer = remember(searched, question) { if (searched) AskKb.answer(question) else null }

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        ScreenTopBar("Ask the library", onBack)
        Text(
            "Answers come only from the bundled Knowledge Base excerpts — quoted and cited, never invented.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 4.dp)
        )
        androidx.compose.material3.OutlinedTextField(
            value = question,
            onValueChange = { question = it; searched = false },
            label = { Text("Your question") },
            placeholder = { Text("What is Kriya?") },
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            singleLine = false
        )
        Spacer(Modifier.height(12.dp))
        GoldPrimaryButton("Search the library") {
            loading = true; searched = true; loading = false
        }
        when {
            loading -> LoadingState("Searching the library…")
            answer is KbAnswer.ClosedDoor -> ErrorState(
                "Learned from a teacher",
                AskKb.CLOSED_DOOR_TEXT,
                "Clear the question"
            ) { question = ""; searched = false }
            answer is KbAnswer.NoCoverage -> ErrorState(
                "The library is silent on this",
                AskKb.NO_COVERAGE_TEXT,
                "Clear the question"
            ) { question = ""; searched = false }
            answer is KbAnswer.FromSources -> {
                SectionTitle("From the Knowledge Base")
                answer.hits.forEach { hit ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Knowledge Base · ${hit.excerpt.accessTag}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
                            Text(hit.excerpt.title, fontFamily = KriyaFonts.Display, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 3.dp))
                            Text(hit.excerpt.excerpt, fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 6.dp))
                            Text(hit.citation, fontSize = 11.sp, color = KriyaColors.SecondaryBrown, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
                Text(
                    "These are excerpts from our own library, in our own words. Initiation-only practice is taught by a teacher, never by an app.",
                    fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            else -> EmptyState(
                "Ask, and the library answers",
                "Try “spine”, “Hong-Sau”, “stillness”, or “what is Kriya”. Every answer names its source."
            )
        }
        Spacer(Modifier.height(26.dp))
    }
}
