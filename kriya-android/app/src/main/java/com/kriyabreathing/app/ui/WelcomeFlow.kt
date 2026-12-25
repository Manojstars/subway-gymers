package com.kriyabreathing.app.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.kriyabreathing.app.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.data.AgeBand
import com.kriyabreathing.app.data.Intention
import com.kriyabreathing.app.data.ProfileLogic
import com.kriyabreathing.app.data.UserProfile
import com.kriyabreathing.app.data.WelcomeDecision

/**
 * v0.5.0 welcome flow (Manu's direction): before any choosing, the
 * app asks who you are — optional Google sign-in, then "What shall
 * Kriyaba call you?", your age band, and what brings you to Kriya.
 * One question per screen, one primary action, always skippable.
 * Finishing lands in Breathe with a personal welcome.
 *
 * Under-18 answers route to an honest DPDP notice: free practice
 * with no account and no data beyond local preferences; account and
 * Premium need a parent or guardian. No fake consent form.
 */
@Composable
fun WelcomeFlowScreen(
    decision: WelcomeDecision,
    signedInName: String?,
    googleSub: String?,
    signInConfigured: Boolean,
    signInInProgress: Boolean,
    signInError: String?,
    onSignIn: () -> Unit,
    onFinish: (UserProfile) -> Unit,
    // v0.7.4: language first (हिन्दी chip on step 0) and the
    // "Breathe first" escape straight into a first sit.
    languageCode: String = "en",
    onSetLanguage: (String) -> Unit = {},
    onBreatheFirst: () -> Unit = {}
) {
    // Migration skips the sign-in step when already signed in.
    val startStep = if (decision == WelcomeDecision.SHOW_MIGRATION && googleSub != null) 1 else 0
    var step by remember { mutableIntStateOf(startStep) }
    var name by remember { mutableStateOf(signedInName?.substringBefore(' ').orEmpty()) }
    var nameSkipped by remember { mutableStateOf(false) }
    var ageBand by remember { mutableStateOf<AgeBand?>(null) }
    var intention by remember { mutableStateOf<Intention?>(null) }

    fun buildProfile(): UserProfile = UserProfile(
        preferredName = if (nameSkipped) "" else name.trim(),
        ageBand = ageBand ?: AgeBand.UNSPECIFIED,
        intention = intention,
        googleSub = if (ageBand == AgeBand.UNDER_18) null else googleSub,
        welcomeComplete = true,
        createdAtMillis = System.currentTimeMillis()
    )

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream).templeGlow()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        // v0.8.0: Babaji in the Himalayan cave opens the welcome.
        SceneHeaderImage(
            artRes = R.drawable.art_babaji_cave,
            contentDescription = "Babaji meditating in a Himalayan cave",
            heightDp = 215,
            focalX = 0.36f, focalY = 0.38f
        )
        Spacer(Modifier.height(14.dp))
        // Progress: 4 questions + welcome
        val welcomeReducedMotion = rememberReducedMotion()
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(6) { i ->
                val dotColor by androidx.compose.animation.animateColorAsState(
                    targetValue = if (i <= step) KriyaColors.GoldEnd else KriyaColors.Taupe,
                    animationSpec = if (welcomeReducedMotion)
                        androidx.compose.animation.core.snap()
                    else androidx.compose.animation.core.tween(
                        KriyaMotion.StandardMs, easing = KriyaMotion.Standard
                    ),
                    label = "welcomeDot"
                )
                val dotScale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (i == step && !welcomeReducedMotion) 2.75f else 1f,
                    animationSpec = if (welcomeReducedMotion)
                        androidx.compose.animation.core.snap()
                    else KriyaMotion.indicatorSpring(),
                    label = "welcomeDotScale"
                )
                Box(
                    Modifier.size(8.dp, 8.dp)
                        .graphicsLayer { scaleX = dotScale }
                        .clip(RoundedCornerShape(4.dp))
                        .background(dotColor)
                        .semantics { contentDescription = "Step ${i + 1} of 6" }
                )
            }
        }

        // v0.9.1: step transitions — shared-axis by step order
        // (forward pushes, back pops), reduced = 120 ms fade.
        androidx.compose.animation.AnimatedContent(
            targetState = step,
            transitionSpec = {
                KriyaMotion.plan(
                    fromTab = null, toTab = null,
                    fromDepth = initialState, toDepth = targetState,
                    reducedMotion = welcomeReducedMotion
                ).toContentTransform()
            },
            label = "welcomeStep"
        ) { stepState ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
        when (stepState) {
            // -------------------------------------------------- 0 Welcome
            0 -> {
                // v0.7.4: language choice first, before any question —
                // a Hindi-speaking elder must not need English (or a
                // helper) to find the Hindi voice. 48dp targets.
                Text(
                    stringResource(R.string.welcome_language_label),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LanguageChip(
                        label = "हिन्दी",
                        selected = languageCode == "hi",
                        modifier = Modifier.weight(1f)
                    ) { onSetLanguage("hi") }
                    LanguageChip(
                        label = "English",
                        selected = languageCode != "hi",
                        modifier = Modifier.weight(1f)
                    ) { onSetLanguage("en") }
                }
                WelcomeTitle(
                    stringResource(
                        if (decision == WelcomeDecision.SHOW_MIGRATION)
                            R.string.welcome_title_back else R.string.welcome_title
                    )
                )
                WelcomeBody(
                    stringResource(
                        if (decision == WelcomeDecision.SHOW_MIGRATION)
                            R.string.welcome_body_back else R.string.welcome_body
                    )
                )
                Text(
                    stringResource(R.string.welcome_free_line),
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(Modifier.height(20.dp))
                if (googleSub != null) {
                    Text(
                        "Signed in${signedInName?.let { " as $it" } ?: ""}",
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        color = KriyaColors.HeadingBrown, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    GoldPrimaryButton(stringResource(R.string.welcome_continue)) { step = 1 }
                } else {
                    GoldPrimaryButton(
                        text = stringResource(
                            if (signInInProgress) R.string.welcome_signing_in
                            else R.string.welcome_sign_in_google
                        ),
                        enabled = signInConfigured && !signInInProgress
                    ) { onSignIn() }
                    if (signInInProgress) {
                        CircularProgressIndicator(
                            color = KriyaColors.Ochre,
                            modifier = Modifier.padding(top = 12.dp).size(22.dp)
                        )
                    }
                    if (signInError != null) {
                        Text(
                            signInError, fontSize = 13.sp, color = KriyaColors.ErrorRed,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    if (!signInConfigured) {
                        Text(
                            "Google sign-in is not available on this device right now. Your practice is complete without it.",
                            fontSize = 13.sp, color = KriyaColors.BodyBrown,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    TextButton(
                        onClick = { step = 1 },
                        modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(R.string.welcome_continue_without),
                            color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                            "An account is optional, always. It only helps Premium find you again on a new phone."
                        else stringResource(R.string.welcome_account_optional),
                        fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                        textAlign = TextAlign.Center
                    )
                }
                // v0.7.4 "Breathe first": the stressed beginner's
                // escape — straight to a gentle first sit, profile
                // deferred (gentle prompt later, never a nag).
                OutlinedButton(
                    onClick = onBreatheFirst,
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp).heightIn(min = 54.dp),
                    shape = RoundedCornerShape(Tokens.RadiusPill),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KriyaColors.Ochre),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, KriyaColors.GoldEnd)
                ) {
                    Text(
                        stringResource(R.string.welcome_breathe_first),
                        fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    stringResource(R.string.welcome_breathe_first_note),
                    fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
                )
            }

            // -------------------------------------------------- 1 Name
            1 -> {
                WelcomeTitle("What shall Kriyaba call you?")
                WelcomeBody("Your name stays on this phone. It is only for the greeting — nothing is sent anywhere.")
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameSkipped = false },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                        .semantics { contentDescription = "Your name" }
                )
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Continue", enabled = name.isNotBlank()) { step = 2 }
                if (name.isBlank()) DisabledHint(stringResource(R.string.welcome_name_hint))
                TextButton(
                    onClick = { nameSkipped = true; step = 2 },
                    modifier = Modifier.padding(top = 6.dp).heightIn(min = 48.dp)
                ) {
                    Text("Prefer not to say", color = KriyaColors.SecondaryBrown)
                }
                BreatheFirstLink(onBreatheFirst)
            }

            // -------------------------------------------------- 2 Age
            2 -> {
                WelcomeTitle("Your age")
                WelcomeBody(stringResource(R.string.welcome_age_why))
                Spacer(Modifier.height(8.dp))
                AgeBand.entries.forEach { band ->
                    SelectCard(
                        label = band.label,
                        hint = when (band) {
                            AgeBand.UNDER_18 -> "Free practice, with a guardian's care"
                            AgeBand.UNSPECIFIED -> "That is fine too"
                            else -> ""
                        },
                        selected = ageBand == band
                    ) { ageBand = band }
                }
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Continue", enabled = ageBand != null) {
                    step = if (ageBand == AgeBand.UNDER_18) 3 else 4
                }
                if (ageBand == null) DisabledHint(stringResource(R.string.welcome_age_hint))
                TextButton(
                    onClick = { ageBand = AgeBand.UNSPECIFIED; step = 4 },
                    modifier = Modifier.padding(top = 6.dp).heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(R.string.welcome_age_skip),
                        color = KriyaColors.SecondaryBrown
                    )
                }
                BreatheFirstLink(onBreatheFirst)
            }

            // --------------------------------------------- 3 Under-18 notice
            3 -> {
                WelcomeTitle("A note for young practitioners")
                WelcomeBody(
                    "You are welcome here. Your practice is free and complete, with no account " +
                        "and nothing stored beyond preferences on this phone.\n\n" +
                        (if (com.kriyabreathing.app.data.PremiumConfig.ENABLED)
                            "Creating an account and Premium need a parent or guardian's consent " +
                                "under India's DPDP Act, so those stay closed for now. When a guardian " +
                                "is with you, they can help you set them up.\n\n"
                        else
                            "Creating an account needs a parent or guardian's consent " +
                                "under India's DPDP Act, so that stays closed for now. When a guardian " +
                                "is with you, they can help you set it up.\n\n") +
                        "Practise gently, and sit with a grown-up nearby for longer sessions."
                )
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Begin my practice") { step = 5 }
            }

            // -------------------------------------------------- 4 Intention
            4 -> {
                WelcomeTitle("What brings you to Kriya?")
                WelcomeBody("One gentle question, so your sittings meet you where you are. You can change it any time.")
                Spacer(Modifier.height(8.dp))
                Intention.entries.forEach { option ->
                    SelectCard(
                        label = option.label, hint = option.hint,
                        selected = intention == option
                    ) { intention = option }
                }
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Continue", enabled = intention != null) { step = 5 }
                if (intention == null) {
                    DisabledHint(stringResource(R.string.welcome_intention_hint))
                }
                TextButton(
                    onClick = { step = 5 },
                    modifier = Modifier.padding(top = 6.dp).heightIn(min = 48.dp)
                ) {
                    Text("Skip for now", color = KriyaColors.SecondaryBrown)
                }
            }

            // -------------------------------------------------- 5 Welcome
            else -> {
                val profile = buildProfile()
                WelcomeTitle(ProfileLogic.welcomeLine(profile))
                WelcomeBody(
                    "Your practice is ready. Breathe to sit, Learn to walk the path, " +
                        "Connect to sit with others and keep your diary."
                )
                Spacer(Modifier.height(20.dp))
                GoldPrimaryButton("Enter Breathe") { onFinish(profile) }
            }
        }
        }
        }

        Spacer(Modifier.height(24.dp))
    }
}

/** 48dp language choice chip (welcome step 0, v0.7.4). */
@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) KriyaColors.GoldIcon else KriyaColors.OutlineStrong,
                RoundedCornerShape(Tokens.RadiusPill)
            )
            .background(
                if (selected) KriyaColors.GoldTint else KriyaColors.PaleCream,
                RoundedCornerShape(Tokens.RadiusPill)
            )
            .semantics {
                role = Role.RadioButton
                contentDescription = label
                stateDescription = if (selected) "Selected" else "Not selected"
            }
    ) {
        Text(
            label, fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = KriyaColors.HeadingBrown
        )
    }
}

/** Why Continue is disabled — it must explain itself (v0.7.4). */
@Composable
private fun DisabledHint(text: String) {
    Text(
        text, fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun BreatheFirstLink(onBreatheFirst: () -> Unit) {
    TextButton(onClick = onBreatheFirst, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(
            stringResource(R.string.welcome_breathe_first),
            color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WelcomeTitle(text: String) {
    Text(
        text, fontFamily = KriyaFonts.Display, fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp)
    )
}

@Composable
private fun WelcomeBody(text: String) {
    Text(
        text, fontSize = 15.sp, color = KriyaColors.BodyBrown,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
fun SelectCard(label: String, hint: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            .clickable { onClick() }
            .semantics { contentDescription = label },
        colors = CardDefaults.cardColors(
            containerColor = if (selected) KriyaColors.GoldTint else KriyaColors.PaleCream
        ),
        shape = RoundedCornerShape(Tokens.RadiusCard)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown)
                if (hint.isNotBlank()) {
                    Text(hint, fontSize = 12.sp, color = KriyaColors.BodyBrown)
                }
            }
            if (selected) Icon(KriyaIcons.Check, contentDescription = "Selected", tint = KriyaColors.Ochre)
        }
    }
}

/** Header profile chip: initial + name → Settings/Profile. */
@Composable
fun ProfileChip(name: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
            .background(KriyaColors.PaleCream)
            .border(1.dp, KriyaColors.GoldEnd, RoundedCornerShape(Tokens.RadiusPill))
            .clickable { onClick() }
            // v0.7.4: every header target is at least 48dp.
            .heightIn(min = 48.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { contentDescription = "Profile and settings" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(KriyaColors.GoldTint),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "K",
                fontFamily = KriyaFonts.Display, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
            )
        }
        if (name.isNotBlank()) {
            Text(
                "  $name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 2.dp)
            )
        }
    }
}

/** Section header shared by Breathe / Learn / Connect. */
@Composable
fun SectionHeader(title: String, subtitle: String, profileName: String, onProfile: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title, fontFamily = KriyaFonts.Display, fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
            )
            if (subtitle.isNotBlank()) {
                Text(subtitle, fontSize = 13.sp, color = KriyaColors.SecondaryBrown)
            }
        }
        SessionSceneToggle()
        ProfileChip(profileName, onProfile)
        // v0.7.4: a visible Settings gear on every section — the
        // name chip alone was never found by elders (usability
        // report). IconButton is a 48dp target.
        IconButton(onClick = onProfile) {
            Icon(
                KriyaIcons.Settings,
                contentDescription = stringResource(R.string.settings_open),
                tint = KriyaColors.Ochre
            )
        }
    }
}

/**
 * Session-scene (dark temple / cream) toggle, top-right on the
 * main sections and in the session top bar (v0.7.1, Manu:
 * "The light theme mode you can put it in the top"). Controls
 * the same [UiPrefs.sessionDark] preference the session reads.
 */
@Composable
fun SessionSceneToggle() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var dark by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(UiPrefs.sessionDark(context))
    }
    androidx.compose.material3.IconButton(onClick = {
        dark = !dark
        UiPrefs.setSessionDark(context, dark)
    }) {
        androidx.compose.material3.Icon(
            if (dark) KriyaIcons.Sun else KriyaIcons.Moon,
            contentDescription = if (dark)
                "Session scene: dark temple. Tap for the cream scene"
            else
                "Session scene: cream. Tap for the dark temple scene",
            tint = KriyaColors.Ochre
        )
    }
}
