package com.kriyabreathing.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.data.DayLogMath
import com.kriyabreathing.app.data.DayStat
import com.kriyabreathing.app.data.Quote
import com.kriyabreathing.app.data.SitTogether
import com.kriyabreathing.app.data.UserProfile

/**
 * Connect (v0.5.0 IA): sit with others, keep the diary, see the
 * journey. Everything communal and reflective lives here — Sit
 * Together, the Satsang Library, the spiritual diary, Your Journey,
 * presence reminders, and sharing today's blessing.
 */
@Composable
fun ConnectScreen(
    profile: UserProfile? = null,
    onProfile: () -> Unit = {},
    totalSessions: Int,
    totalMinutes: Int,
    weekDays: List<DayStat>,
    diaryCount: Int,
    quote: Quote,
    language: com.kriyabreathing.app.data.ContentLanguage =
        com.kriyabreathing.app.data.ContentLanguage.EN,
    onSitTogether: () -> Unit,
    onLibrary: () -> Unit,
    onDiary: () -> Unit,
    onJourney: () -> Unit,
    onPresence: () -> Unit,
    onShareBlessing: () -> Unit
) {
    val nextSit = remember { SitTogether.nextSit() }
    val countdown = remember { SitTogether.countdownText(nextSit) }
    val sevenDayAverage = remember(weekDays) {
        if (weekDays.isEmpty()) 0.0
        else DayLogMath.sevenDayAverageMinutes(weekDays)
    }

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream).templeGlow()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        SectionHeader(
            title = "Connect",
            subtitle = "One silence, many hearts",
            profileName = profile?.displayName.orEmpty(),
            onProfile = onProfile
        )

        // ---- Sit Together: the primary action of Connect ----
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            colors = CardDefaults.cardColors(containerColor = KriyaColors.HeadingBrown),
            shape = RoundedCornerShape(Tokens.RadiusLarge)
        ) {
            Column(Modifier.padding(20.dp)) {
                // v0.8.0 Sit Together scene.
                SceneHeaderImage(
                    artRes = com.kriyabreathing.app.R.drawable.art_scene_sittogether,
                    heightDp = 130,
                    focalX = 0.5f, focalY = 0.34f,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(KriyaIcons.People, contentDescription = null, tint = KriyaColors.GoldStart, modifier = Modifier.size(20.dp))
                    Text(
                        "  SIT TOGETHER", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.GoldStart
                    )
                }
                Text(
                    if (nextSit.inProgress) "We are sitting now" else nextSit.sit.label,
                    fontFamily = KriyaFonts.Display, fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.GoldTint,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    // Honest state (v0.7.4): no live room exists —
                    // the togetherness is the shared hour itself.
                    if (nextSit.inProgress)
                        androidx.compose.ui.res.stringResource(
                            com.kriyabreathing.app.R.string.sit_together_joining
                        )
                    else countdown,
                    fontSize = 14.sp, color = Color(0xFFD8CBBB), modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(14.dp))
                val sitPress = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Button(
                    interactionSource = sitPress,
                    onClick = onSitTogether,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KriyaColors.GoldEnd, contentColor = KriyaColors.OnGold
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).kriyaPressScale(sitPress),
                    shape = RoundedCornerShape(Tokens.RadiusPill)
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(
                            if (nextSit.inProgress)
                                com.kriyabreathing.app.R.string.sit_together_join_action
                            else com.kriyabreathing.app.R.string.sit_together_next_action
                        ),
                        fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ---- Journey summary ----
        if (totalSessions > 0) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).kriyaClickable { onJourney() },
                colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream.copy(alpha = 0.82f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, KriyaColors.GoldIcon.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Your journey", fontFamily = KriyaFonts.Display, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
                    )
                    Text(
                        "$totalSessions sittings offered · $totalMinutes minutes · " +
                            "7-day average ${"%.0f".format(sevenDayAverage)} min a day",
                        fontSize = 13.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    WeeklyView(weekDays)
                }
            }
        }

        // ---- Connect destinations ----
        Spacer(Modifier.height(6.dp))
        ConnectRow(
            index = 0,
            icon = KriyaIcons.Library, "Satsang Library",
            "Every sitting, talk and routine — searchable"
        ) { onLibrary() }
        ConnectRow(
            index = 1,
            icon = KriyaIcons.Diary, "Spiritual diary",
            if (diaryCount == 0) "Reflect after each sitting — private, on this phone"
            else "$diaryCount ${if (diaryCount == 1) "reflection" else "reflections"} kept · private, on this phone"
        ) { onDiary() }
        ConnectRow(
            index = 2,
            icon = KriyaIcons.Chart, "Your journey in full",
            "Weeks, offerings and the gentle trend"
        ) { onJourney() }
        ConnectRow(
            index = 3,
            icon = KriyaIcons.Bell, "Presence reminders",
            "A soft bell at your sitting times"
        ) { onPresence() }
        ConnectRow(
            index = 4,
            icon = KriyaIcons.Share, "Share today's blessing",
            "Send Kriyaba's words to someone who needs them"
        ) { onShareBlessing() }

        Spacer(Modifier.height(16.dp))
        QuoteCard(quote, language)
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun ConnectRow(index: Int = 0, icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.staggeredAppear(index).fillMaxWidth().padding(top = 10.dp).kriyaClickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                Text(subtitle, fontSize = 12.sp, color = KriyaColors.BodyBrown)
            }
            Icon(KriyaIcons.Forward, contentDescription = "Open $title", tint = KriyaColors.Ochre)
        }
    }
}
