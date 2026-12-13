package com.kriyabreathing.app.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * First 30 seconds (J1#2 / J2#1): goal → sit time → 3-minute Hong-Sau
 * taster. No account, no permission walls, skip always allowed. The sit
 * time arms the existing presence reminder via [onArmReminder].
 */
@Composable
fun OnboardingScreen(
    onArmReminder: (time: String) -> Unit,
    onBeginTaster: () -> Unit,
    onSkip: () -> Unit,
    onPersist: (goal: String, sitTime: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var goal by remember { mutableStateOf("") }
    var sitTime by remember { mutableStateOf("07:00") }
    var error by remember { mutableStateOf<String?>(null) }

    val goals = listOf(
        "Calm the mind" to "Settle a busy mind, one breath at a time.",
        "Energy & clarity" to "Wake the body and clear the head.",
        "Deepen my Kriya" to "Walk the path in order, with the lineage.",
        "Sit with Babaji" to "Devotion first — presence before technique."
    )
    val times = listOf("06:00" to "Dawn", "07:00" to "Morning", "13:00" to "Midday pause", "19:30" to "Evening", "21:30" to "Before sleep")

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Medallion(sizeDp = 184, breathing = true)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier.size(if (i == step) 22.dp else 8.dp, 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (i <= step) KriyaColors.GoldEnd else KriyaColors.Taupe)
                )
            }
        }

        when (step) {
            0 -> {
                Text(
                    "Welcome to Kriya Breathing", fontFamily = KriyaFonts.Display,
                    fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 18.dp)
                )
                Text(
                    "Babaji breathes with you, breath by breath. What brings you to the cushion?",
                    fontSize = 15.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    "No account needed · Your diary stays on this phone · Free daily sitting, forever",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                goals.forEach { (label, hint) ->
                    val selected = goal == label
                    androidx.compose.material3.Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                            .clickable { goal = label; error = null },
                        colors = androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = if (selected) KriyaColors.GoldTint else KriyaColors.PaleCream
                        ),
                        shape = RoundedCornerShape(Tokens.RadiusCard)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                                Text(hint, fontSize = 12.sp, color = KriyaColors.BodyBrown)
                            }
                            if (selected) Icon(KriyaIcons.Check, contentDescription = "Selected", tint = KriyaColors.Ochre)
                        }
                    }
                }
                if (error != null) {
                    Text(error!!, fontSize = 13.sp, color = KriyaColors.ErrorRed, modifier = Modifier.padding(top = 10.dp))
                }
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Continue") {
                    if (goal.isBlank()) error = "Choose the one closest to your heart — you can change it later."
                    else { UiPrefs.setGoal(context, goal); step = 1 }
                }
            }
            1 -> {
                Text(
                    "When will you sit?", fontFamily = KriyaFonts.Display,
                    fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 18.dp)
                )
                Text(
                    "One gentle reminder a day. Never nagging — a soft bell, then silence.",
                    fontSize = 15.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    times.take(3).forEach { (time, label) ->
                        FilterChip(
                            selected = sitTime == time, onClick = { sitTime = time },
                            label = { Text("$label · $time", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KriyaColors.GoldTint,
                                selectedLabelColor = KriyaColors.HeadingBrown,
                                containerColor = KriyaColors.PaleCream,
                                labelColor = KriyaColors.BodyBrown
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    times.drop(3).forEach { (time, label) ->
                        FilterChip(
                            selected = sitTime == time, onClick = { sitTime = time },
                            label = { Text("$label · $time", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KriyaColors.GoldTint,
                                selectedLabelColor = KriyaColors.HeadingBrown,
                                containerColor = KriyaColors.PaleCream,
                                labelColor = KriyaColors.BodyBrown
                            )
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Set my daily sit") {
                    UiPrefs.setSitTime(context, sitTime)
                    onArmReminder(sitTime)
                    step = 2
                }
                TextButton(onClick = { step = 2 }, modifier = Modifier.padding(top = 6.dp)) {
                    Text("Decide later", color = KriyaColors.Ochre)
                }
            }
            else -> {
                Text(
                    "Your first sit", fontFamily = KriyaFonts.Display,
                    fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 18.dp)
                )
                Text(
                    "Three minutes of Hong-Sau — the breath learns you first. Sit tall, and let Kriyaba guide you.",
                    fontSize = 15.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(KriyaIcons.Clock, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(18.dp))
                    Text(" 3 minutes · voice-guided · ends in stillness", fontSize = 13.sp, color = KriyaColors.BodyBrown)
                }
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Begin my first sit") {
                    onPersist(goal, sitTime)
                    UiPrefs.setOnboardingDone(context, true)
                    UiPrefs.bumpCounter(context, "onboarding_completed")
                    onBeginTaster()
                }
            }
        }

        TextButton(
            onClick = {
                onPersist(goal, sitTime)
                UiPrefs.setOnboardingDone(context, true)
                onSkip()
            },
            modifier = Modifier.padding(top = 14.dp, bottom = 24.dp)
        ) {
            Text("Skip for now", color = KriyaColors.SecondaryBrown)
        }
    }
}
