package com.kriyabreathing.app.ui

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.billing.EntitlementConfig
import com.kriyabreathing.app.data.KbAnswer
import com.kriyabreathing.app.data.KriyabaClient
import com.kriyabreathing.app.data.KriyabaFreeCap
import com.kriyabreathing.app.data.KriyabaOfflineReason
import com.kriyabreathing.app.data.KriyabaResult
import com.kriyabreathing.app.data.KriyaTalk
import com.kriyabreathing.app.data.KriyaTalks
import com.kriyabreathing.app.data.TalkLogic
import com.kriyabreathing.app.voice.KriyaVoice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// =====================================================================
// Kriya Talk (v0.6.0) — the darshan shelf.
//
// Design brief (Master Prompt §1): Kriya Talk is where Baba speaks
// to the devotee. One golden stage, Dark Temple mood, one primary
// action per screen (Shelf → listen/ask; Player → play; Conversation
// → ask). Tokens: existing KriyaColors + DarkTemple family; the
// stage art is Manu's golden Babaji (1080×1350), animated natively
// with the sample's math — 6 s breathing light cycle, aura that
// deepens while speaking, rising motes, blessing bloom at the
// raised hand. Honesty line visible wherever Kriyaba speaks.
// States designed: consent, library mode, empty, asking, cap,
// offline fallback, report, player ready/playing/paused/finished.
// =====================================================================

// ------------------------------------------------------------- Golden stage

private class StageMote(var x: Float, var y: Float, var vy: Float, var life: Float, var maxLife: Float, var size: Float)

/**
 * The golden Babaji stage. [speaking] deepens the aura and quickens
 * the motes; [bloom] (0..1) lights the raised hand with a warm glow
 * and the Om glyph. Reduced-motion: still image, gentle static glow.
 */
@Composable
fun GoldenStage(
    speaking: Boolean,
    bloom: Float,
    modifier: Modifier = Modifier,
    stageDescription: String,
    listening: Boolean = false,
    // v0.8.0: Talk with Kriyaba stages the Babaji close-up; the
    // talk player keeps the golden stage art.
    artRes: Int = R.drawable.art_kriyaba_golden,
    artAspect: Float = 1080f / 1350f,
    // Measured face/heart fractions for the staged art
    // (golden defaults; close-up caller passes its own).
    headY: Float = 0.22f,
    heartY: Float = 0.38f
) {
    val reducedMotion = rememberReducedMotion()
    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val tSec = frameMs / 1000f
    // 12-second breathing light cycle (v0.8.2; was 6 s ≈
    // 10/min): 6 s in, 6 s out — 5 breaths/min like the home hero.
    val breath = if (reducedMotion) 0.5f else 0.5f - 0.5f * cos(2f * PI.toFloat() * tSec / 12f)
    val auraBase = 0.30f + 0.25f * breath
    val aura = (auraBase + if (speaking) 0.30f else 0f +
        if (listening) 0.22f + 0.10f * breath else 0f).coerceIn(0f, 1f)
    val imgScale = if (reducedMotion) 1f else 1f + 0.010f * breath
    val motes = remember { mutableListOf<StageMote>() }
    var lastMs by remember { mutableStateOf(0L) }
    var spawnAcc by remember { mutableStateOf(0f) }

    Box(
        modifier
            .aspectRatio(artAspect)
            .clip(RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
            .background(DarkTemple.Bg)
            .border(
                if (listening) 2.5.dp else 1.5.dp,
                if (listening) DarkTemple.Gold else DarkTemple.Outline,
                RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
            )
            .semantics { contentDescription = stageDescription }
    ) {
        // Aura behind the head + heart glow, under the artwork's own light.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val head = Offset(w * 0.5f, h * headY)
            val auraR = w * (0.62f + 0.10f * breath)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DarkTemple.Gold.copy(alpha = 0.38f * aura),
                        DarkTemple.Gold.copy(alpha = 0.12f * aura),
                        Color.Transparent
                    ),
                    center = head, radius = auraR
                ),
                radius = auraR, center = head
            )
        }
        Image(
            painter = painterResource(artRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = imgScale; scaleY = imgScale
                transformOrigin = TransformOrigin(0.5f, 0.82f)
            },
            contentScale = ContentScale.Fit
        )
        // Light over the figure: heart glow, blessing bloom, motes.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val heart = Offset(w * 0.5f, h * heartY)
            val heartR = w * (0.20f + 0.06f * breath)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF3C4).copy(alpha = 0.16f + 0.20f * aura),
                        Color.Transparent
                    ),
                    center = heart, radius = heartR
                ),
                radius = heartR, center = heart
            )
            if (bloom > 0.01f) {
                val hand = Offset(w * 0.5f, h * 0.385f)
                val bloomR = w * (0.16f + 0.10f * bloom)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFE9A8).copy(alpha = 0.55f * bloom),
                            DarkTemple.Gold.copy(alpha = 0.20f * bloom),
                            Color.Transparent
                        ),
                        center = hand, radius = bloomR
                    ),
                    radius = bloomR, center = hand
                )
            }
            if (!reducedMotion) {
                val dt = if (lastMs == 0L) 0.016f else ((frameMs - lastMs) / 1000f).coerceIn(0.001f, 0.05f)
                lastMs = frameMs
                spawnAcc += (if (speaking) 9f else 4f) * dt
                while (spawnAcc >= 1f) {
                    spawnAcc -= 1f
                    if (motes.size < 42) {
                        motes += StageMote(
                            x = w * (0.15f + Random.nextFloat() * 0.7f),
                            y = h * (0.55f + Random.nextFloat() * 0.4f),
                            vy = -h * (0.012f + Random.nextFloat() * 0.02f) * (if (speaking) 1.5f else 1f),
                            life = 0f,
                            maxLife = 4f + Random.nextFloat() * 3f,
                            size = w * (0.003f + Random.nextFloat() * 0.0035f)
                        )
                    }
                }
                val it = motes.iterator()
                while (it.hasNext()) {
                    val m = it.next()
                    m.life += dt
                    m.y += m.vy * dt
                    m.x += sin((m.life + m.size * 1000f) * 1.7f) * w * 0.0006f
                    if (m.life >= m.maxLife || m.y < h * 0.05f) { it.remove(); continue }
                    val fade = sin(PI.toFloat() * (m.life / m.maxLife).coerceIn(0f, 1f))
                    val alpha = 0.5f * fade * (0.5f + 0.5f * aura)
                    if (alpha <= 0.01f) continue
                    drawCircle(
                        color = Color(0xFFFFE9A8).copy(alpha = alpha),
                        radius = m.size, center = Offset(m.x, m.y)
                    )
                }
            }
        }
        if (bloom > 0.05f) {
            Text(
                "ॐ",
                fontFamily = KriyaFonts.Display,
                fontSize = 44.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFFE9A8).copy(alpha = (0.85f * bloom).coerceIn(0f, 1f)),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 54.dp, end = 34.dp)
                    .semantics { contentDescription = "" }
            )
        }
    }
}

// ------------------------------------------------------------------- Shelf

@Composable
fun KriyaTalkShelfScreen(
    heardIds: Set<String>,
    isPremium: Boolean,
    onPlayTalk: (KriyaTalk) -> Unit,
    onTalkWithKriyaba: () -> Unit,
    onPaywall: () -> Unit,
    onBack: () -> Unit
) {
    val today = KriyaTalks.todaysTalk()
    val todayIndex = KriyaTalks.all.indexOf(today)
    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        ScreenTopBar(stringResource(R.string.kriya_talk_title), onBack)
        Text(
            stringResource(R.string.kriya_talk_subtitle),
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 2.dp)
        )
        // v0.8.0 talks header scene.
        SceneHeaderImage(
            artRes = R.drawable.art_scene_learn,
            heightDp = 120,
            focalX = 0.25f, focalY = 0.21f,
            modifier = Modifier.padding(top = 12.dp)
        )

        // Today's Kriya Talk — the daily darshan card.
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                .clickable { if (KriyaTalks.canPlay(todayIndex, isPremium)) onPlayTalk(today) else onPaywall() },
            colors = CardDefaults.cardColors(containerColor = DarkTemple.Bg),
            shape = RoundedCornerShape(Tokens.RadiusLarge)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.art_babaji_closeup),
                    contentDescription = stringResource(R.string.kriya_talk_stage_breathing),
                    modifier = Modifier.size(76.dp).clip(CircleShape)
                        .border(2.dp, DarkTemple.Gold, CircleShape),
                    contentScale = ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.3f)
                )
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        stringResource(R.string.kriya_talk_today).uppercase(),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = DarkTemple.Gold
                    )
                    Text(
                        today.title,
                        fontFamily = KriyaFonts.Display, fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Text,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        "${today.theme} · ${stringResource(R.string.kriya_talk_seconds, today.seconds)}",
                        fontSize = 12.sp, color = DarkTemple.Muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (KriyaTalks.isFree(todayIndex)) FreeBadge(onDark = true) else PremiumBadge(onDark = true)
                        if (today.id in heardIds) HeardBadge()
                    }
                }
                Icon(
                    KriyaIcons.Play, contentDescription = stringResource(R.string.kriya_talk_play),
                    tint = DarkTemple.Gold, modifier = Modifier.size(30.dp)
                )
            }
        }

        // Talk with Kriyaba — the live conversation.
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clickable { onTalkWithKriyaba() },
            colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
            shape = RoundedCornerShape(Tokens.RadiusLarge)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(KriyaColors.GoldTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(KriyaIcons.Voice, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(26.dp))
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.kriya_talk_with_kriyaba),
                            fontFamily = KriyaFonts.Display, fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
                                .background(KriyaColors.GoldTint).padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                stringResource(R.string.kriya_talk_ai_chip),
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.kriya_talk_with_kriyaba_sub),
                        fontSize = 13.sp, color = KriyaColors.BodyBrown,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                Icon(
                    KriyaIcons.Forward, contentDescription = stringResource(R.string.kriya_talk_with_kriyaba),
                    tint = KriyaColors.Ochre
                )
            }
        }

        Text(
            stringResource(R.string.kriyaba_honesty),
            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 12.dp)
        )

        SectionTitle(stringResource(R.string.kriya_talk_all))
        KriyaTalks.all.forEachIndexed { index, talk ->
            val playable = KriyaTalks.canPlay(index, isPremium)
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clickable { if (playable) onPlayTalk(talk) else onPaywall() },
                colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.art_babaji_closeup),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        alignment = androidx.compose.ui.BiasAlignment(0f, -0.3f)
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            talk.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            color = KriyaColors.HeadingBrown
                        )
                        Text(
                            "${talk.titleHindi} · ${talk.theme} · ${stringResource(R.string.kriya_talk_seconds, talk.seconds)}",
                            fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (KriyaTalks.isFree(index)) FreeBadge() else PremiumBadge()
                            if (talk.id in heardIds) HeardBadge(onDark = false)
                        }
                    }
                    Icon(
                        if (playable) KriyaIcons.Play else KriyaIcons.Lock,
                        contentDescription = stringResource(
                            if (playable) R.string.kriya_talk_play else R.string.kriya_talk_title
                        ),
                        tint = KriyaColors.Ochre, modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Text(
            stringResource(R.string.kriya_talk_safety_note),
            fontSize = 11.sp, color = KriyaColors.SecondaryBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 26.dp)
        )
    }
}

@Composable
private fun FreeBadge(onDark: Boolean = false) {
    // v0.7.1: with Premium hidden there is no free/premium split
    // to label — every talk simply plays.
    if (!com.kriyabreathing.app.data.PremiumConfig.ENABLED) return
    Box(
        Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
            .background(if (onDark) DarkTemple.BgCard else KriyaColors.AquaPale)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            stringResource(R.string.kriya_talk_free),
            fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            color = if (onDark) DarkTemple.Gold else KriyaColors.Success
        )
    }
}

@Composable
private fun HeardBadge(onDark: Boolean = true) {
    Row(
        Modifier.clip(RoundedCornerShape(Tokens.RadiusPill))
            .background(if (onDark) DarkTemple.BgCard else KriyaColors.GoldTint)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            KriyaIcons.Check, contentDescription = null,
            tint = if (onDark) DarkTemple.Gold else KriyaColors.Ochre,
            modifier = Modifier.size(11.dp)
        )
        Text(
            " " + stringResource(R.string.kriya_talk_heard),
            fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            color = if (onDark) DarkTemple.Gold else KriyaColors.Ochre
        )
    }
}

// ------------------------------------------------------------ Consent card

@Composable
private fun KriyabaConsentCard(
    under18Restricted: Boolean,
    onBegin: () -> Unit,
    onNotNow: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
        shape = RoundedCornerShape(Tokens.RadiusLarge)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(
                    if (under18Restricted) R.string.kriyaba_under18_title
                    else R.string.kriyaba_consent_title
                ),
                fontFamily = KriyaFonts.Display, fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold, color = DarkTemple.Text
            )
            Text(
                stringResource(
                    if (under18Restricted) R.string.kriyaba_under18_body
                    else R.string.kriyaba_consent_body
                ),
                fontSize = 14.sp, color = DarkTemple.Text,
                modifier = Modifier.padding(top = 8.dp)
            )
            if (!under18Restricted) {
                GoldPrimaryButton(
                    stringResource(R.string.kriyaba_consent_begin),
                    Modifier.padding(top = 16.dp)
                ) { onBegin() }
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onNotNow) {
                        Text(stringResource(R.string.kriyaba_consent_not_now), color = DarkTemple.Muted)
                    }
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(EntitlementConfig.PRIVACY_URL))
                            )
                        }
                    }) {
                        Text(stringResource(R.string.kriyaba_consent_privacy), color = DarkTemple.Gold)
                    }
                }
            } else {
                GoldPrimaryButton(
                    stringResource(R.string.kriyaba_under18_library),
                    Modifier.padding(top = 16.dp)
                ) { onNotNow() }
            }
        }
    }
}

// ------------------------------------------------------------ Conversation

private sealed interface ChatItem {
    data class UserQ(val text: String) : ChatItem
    data class AiReply(
        val text: String,
        val serverFallback: Boolean,
        /** v0.8.1: stream ended early — offer Continue. */
        val partial: Boolean = false
    ) : ChatItem
    data class LibraryAnswer(
        val answer: KbAnswer,
        val noteRes: Int,
        /** v0.8.1: true when this excerpt stands in for a live
         *  reply that could not arrive (offline/rate/server) —
         *  labelled an offline excerpt, never live Kriyaba. */
        val offline: Boolean = false
    ) : ChatItem
    data class Notice(val textRes: Int) : ChatItem
    data object CapCard : ChatItem
}

@Composable
fun TalkWithKriyabaScreen(
    client: KriyabaClient,
    voice: KriyaVoice,
    consent: Boolean,
    onConsentChange: (Boolean) -> Unit,
    usage: Pair<String, Int>,
    onCountedQuestion: () -> Unit,
    isPremium: Boolean,
    under18Restricted: Boolean,
    micDisclosureAccepted: Boolean,
    onMicDisclosureAccepted: () -> Unit,
    recognitionHindi: Boolean,
    onPaywall: () -> Unit,
    onBack: () -> Unit,
    // v0.8.1 Talk upgrade: greeting + grounded chips context.
    profileName: String = "",
    todayTechniqueName: String = "",
    learnStageTitle: String = "",
    learnLessonTitle: String = ""
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now().toString() }
    var items by remember { mutableStateOf<List<ChatItem>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var asking by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var speakingIndex by remember { mutableStateOf(-1) }
    var caption by remember { mutableStateOf("") }
    var bloom by remember { mutableFloatStateOf(0f) }
    var libraryMode by remember { mutableStateOf(false) }
    var reportFor by remember { mutableStateOf<ChatItem.AiReply?>(null) }
    var showFullTranscript by remember { mutableStateOf(false) }
    var showTextInput by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<Int?>(null) }
    var showMicDisclosure by remember { mutableStateOf(false) }
    var streamGeneration by remember { mutableStateOf(0) }
    // v0.8.1: conversation language follows the user (EN/HI),
    // switchable mid-talk; drives recognition, greeting, chips
    // and the localized UI strings via a locale override below.
    var talkHindi by remember { mutableStateOf(recognitionHindi) }
    var greetedHindi by remember { mutableStateOf<Boolean?>(null) }
    var slowAsking by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val remaining = KriyabaFreeCap.remaining(usage.first, usage.second, today, isPremium)
    val showConsent = (!consent || under18Restricted) && !libraryMode
    val speechInput = remember { com.kriyabreathing.app.voice.SpeechInput(context) }
    val micAvailable = remember { speechInput.isAvailable() }
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    // Leaving the screen silences voice + mic (v0.4.1 stop rule also
    // covers task removal via the guide-voice registry stopper).
    DisposableEffect(Unit) {
        onDispose {
            voice.stopSpeaking()
            speechInput.stop()
        }
    }

    val visibleItems = if (showFullTranscript) items else items.takeLast(2)
    LaunchedEffect(visibleItems.size, asking) {
        val last = visibleItems.size - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }

    fun speakReply(index: Int, text: String) {
        speaking = true
        speakingIndex = index
        caption = ""
        voice.speakSentences(
            text,
            onSentence = { _, sentence -> caption = sentence },
            onDone = {
                speaking = false
                speakingIndex = -1
                caption = ""
            }
        )
    }

    fun stopSpeaking() {
        streamGeneration += 1
        voice.stopSpeaking()
        speaking = false
        speakingIndex = -1
        caption = ""
        asking = false
        slowAsking = false
    }

    fun addLibraryAnswer(question: String, noteRes: Int) {
        items = items + ChatItem.LibraryAnswer(client.askLibrary(question), noteRes)
    }

    fun ask(raw: String) {
        val question = raw.trim()
        if (question.isEmpty()) return
        // Language follows the user, mid-talk included.
        talkHindi = TalkLogic.detectHindi(question, talkHindi)
        draft = ""
        partialText = ""
        stopSpeaking()
        items = items + ChatItem.UserQ(question)
        if (libraryMode || !consent || under18Restricted) {
            addLibraryAnswer(question, R.string.kriyaba_library_mode_banner)
            return
        }
        asking = true
        val generation = streamGeneration
        val replyIndex = items.size // the streaming reply lands here
        var firstSentence = true
        voice.beginStream(
            onStreamSentence = { _, sentence -> caption = sentence },
            onDrained = {
                speaking = false
                speakingIndex = -1
                caption = ""
            }
        )
        scope.launch {
            val result = client.askStreaming(
                question = question,
                consent = consent,
                storedDate = usage.first,
                storedCount = usage.second,
                today = today,
                isPremium = isPremium,
                onSentence = { sentence ->
                    // Arrives on the IO dispatcher; hop to main.
                    mainHandler.post {
                        if (generation != streamGeneration) return@post
                        if (firstSentence) {
                            firstSentence = false
                            asking = false
                            speaking = true
                            speakingIndex = replyIndex
                            items = items + ChatItem.AiReply(sentence, false)
                            bloom = 0.7f
                        } else {
                            items = items.mapIndexed { i, item ->
                                if (i == replyIndex && item is ChatItem.AiReply)
                                    item.copy(text = item.text + " " + sentence)
                                else item
                            }
                        }
                        voice.enqueueStreamSentence(sentence)
                    }
                }
            )
            mainHandler.post {
                if (generation != streamGeneration) return@post
                asking = false
                when (result) {
                    is com.kriyabreathing.app.data.KriyabaStreamResult.Online -> {
                        onCountedQuestion()
                        if (firstSentence) {
                            // Stream completed without a spoken sentence
                            // (voice off): show the full reply.
                            items = items + ChatItem.AiReply(
                                result.reply, result.serverFallback, result.partial
                            )
                        } else {
                            items = items.mapIndexed { i, item ->
                                if (i == replyIndex && item is ChatItem.AiReply)
                                    item.copy(
                                        text = result.reply,
                                        serverFallback = result.serverFallback,
                                        partial = result.partial
                                    )
                                else item
                            }
                        }
                        voice.endStream()
                    }
                    is com.kriyabreathing.app.data.KriyabaStreamResult.Offline -> {
                        voice.stopSpeaking()
                        speaking = false
                        speakingIndex = -1
                        caption = ""
                        val note = when (result.reason) {
                            KriyabaOfflineReason.RATE_LIMITED -> R.string.kriyaba_ratelimit_note
                            KriyabaOfflineReason.SERVER -> R.string.kriyaba_server_note
                            else -> R.string.kriyaba_offline_note
                        }
                        items = items + ChatItem.LibraryAnswer(result.answer, note, offline = true)
                    }
                    com.kriyabreathing.app.data.KriyabaStreamResult.CapReached -> {
                        voice.stopSpeaking()
                        items = items + ChatItem.CapCard
                    }
                    com.kriyabreathing.app.data.KriyabaStreamResult.ConsentRequired -> {
                        voice.stopSpeaking()
                        libraryMode = true
                        addLibraryAnswer(question, R.string.kriyaba_library_mode_banner)
                    }
                }
            }
        }
    }

    fun startListening() {
        if (!micAvailable) {
            micNotice = R.string.kriyaba_mic_unavailable
            showTextInput = true
            return
        }
        stopSpeaking() // barge-in: reply yields to the devotee
        micNotice = null
        partialText = ""
        listening = true
        speechInput.start(
            languageTag = com.kriyabreathing.app.voice.SpeechInput.languageTagFor(talkHindi),
            onPartial = { partialText = it },
            onFinal = { text ->
                listening = false
                partialText = ""
                ask(text)
            },
            onError = { error ->
                listening = false
                partialText = ""
                micNotice = when (error) {
                    android.speech.SpeechRecognizer.ERROR_NO_MATCH,
                    android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        R.string.kriyaba_mic_no_match
                    android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        R.string.kriyaba_mic_denied
                    else -> R.string.kriyaba_mic_error
                }
            }
        )
    }

    val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else {
            micNotice = R.string.kriyaba_mic_denied
            showTextInput = true
        }
    }

    fun onMicTap() {
        if (listening) {
            speechInput.stop()
            listening = false
            partialText = ""
            return
        }
        if (!micDisclosureAccepted) {
            showMicDisclosure = true
            return
        }
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) startListening()
        else micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
    }

    // Slow-reply honesty: after 12 s without a first sentence the
    // status line says so and names the exits (Stop / interrupt).
    LaunchedEffect(asking) {
        slowAsking = false
        if (asking) {
            delay(12_000)
            if (asking) slowAsking = true
        }
    }

    // Talk-first greeting (v0.8.1): once the conversation is open
    // (consent given or library mode), Kriyaba greets by name with
    // one gentle question, spoken and shown. A language switch
    // before the first question re-greets in the new language.
    // Local TTS only — no network, nothing counted.
    val greeting = TalkLogic.greeting(profileName, talkHindi, LocalTime.now().hour)
    LaunchedEffect(consent, libraryMode, talkHindi) {
        if (!showConsent && items.isEmpty() && greetedHindi != talkHindi) {
            greetedHindi = talkHindi
            speaking = true
            voice.speakSentences(
                greeting,
                onSentence = { _, sentence -> caption = sentence },
                onDone = {
                    speaking = false
                    caption = ""
                }
            )
        }
    }
    val chips = TalkLogic.suggestionChips(
        todayTechniqueName, learnStageTitle, learnLessonTitle, talkHindi
    )

    // Blessing bloom decays gently after a reply arrives.
    LaunchedEffect(bloom) {
        if (bloom > 0f) {
            delay(2600)
            bloom = 0f
        }
    }

    // Mid-talk language switch: localized strings follow talkHindi
    // without recreating the activity or losing the conversation.
    val talkConfig = remember(talkHindi) {
        android.content.res.Configuration(context.resources.configuration).apply {
            setLocale(if (talkHindi) Locale("hi", "IN") else Locale("en", "IN"))
        }
    }
    val talkContext = remember(talkHindi) { context.createConfigurationContext(talkConfig) }
    CompositionLocalProvider(
        LocalConfiguration provides talkConfig,
        LocalContext provides talkContext
    ) {
    Column(Modifier.fillMaxSize().background(DarkTemple.Bg).padding(horizontal = 20.dp)) {
        ScreenTopBar(stringResource(R.string.kriya_talk_with_kriyaba), onBack, onDark = true)
        Text(
            stringResource(R.string.kriyaba_honesty),
            fontSize = 11.sp, color = DarkTemple.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
        // EN / हिन्दी — the conversation language, switchable any
        // time; recognition, greeting, chips and strings follow.
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            listOf(false to "English", true to "हिन्दी").forEach { (hindi, label) ->
                KriyaFilterChip(
                    label,
                    selected = talkHindi == hindi,
                    onClick = {
                        if (talkHindi != hindi) {
                            stopSpeaking()
                            talkHindi = hindi
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DarkTemple.Gold,
                        selectedLabelColor = DarkTemple.OnGold,
                        labelColor = DarkTemple.Text
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
            GoldenStage(
                speaking = speaking,
                bloom = bloom,
                listening = listening,
                artRes = R.drawable.art_babaji_closeup,
                artAspect = 1f,
                headY = 0.30f, heartY = 0.80f,
                modifier = Modifier.heightIn(max = 280.dp).fillMaxWidth(0.66f),
                stageDescription = stringResource(
                    when {
                        listening -> R.string.kriyaba_stage_listening
                        speaking -> R.string.kriya_talk_stage_speaking
                        else -> R.string.kriya_talk_stage_breathing
                    }
                )
            )
        }

        // Caption / status line: spoken sentence, partial transcript,
        // or the listening state — one quiet line, live for TalkBack.
        Box(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(top = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center
        ) {
            // v0.9.1: caption/status crossfade (150 ms; reduced =
            // 120 ms fade). Live-region semantics stay on the Box.
            val statusText = when {
                listening && partialText.isNotBlank() -> partialText
                listening -> stringResource(R.string.kriyaba_mic_listening)
                speaking && caption.isNotBlank() -> caption
                asking && slowAsking -> TalkLogic.slowReplyNote(talkHindi)
                asking -> stringResource(R.string.kriyaba_listening)
                else -> ""
            }
            val talkReducedMotion = rememberReducedMotion()
            androidx.compose.animation.AnimatedContent(
                targetState = statusText,
                transitionSpec = {
                    KriyaMotion.plan(
                        fromTab = 0, toTab = 0, fromDepth = 0, toDepth = 0,
                        reducedMotion = talkReducedMotion
                    ).toContentTransform()
                },
                label = "talkCaption"
            ) { captionText ->
                Text(
                    captionText,
                    fontSize = 14.sp, color = DarkTemple.Text,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (showConsent) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                KriyabaConsentCard(
                    under18Restricted = under18Restricted,
                    onBegin = { onConsentChange(true) },
                    onNotNow = { libraryMode = true }
                )
                Spacer(Modifier.height(20.dp))
            }
        } else {
            if (libraryMode) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
                    shape = RoundedCornerShape(Tokens.RadiusCard)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            stringResource(R.string.kriyaba_library_mode_banner),
                            fontSize = 13.sp, color = DarkTemple.Text
                        )
                        if (!under18Restricted) {
                            TextButton(onClick = { libraryMode = false }) {
                                Text(
                                    stringResource(R.string.kriyaba_turn_on),
                                    color = DarkTemple.Gold, fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (items.isEmpty() && !asking && !listening) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    // Kriyaba speaks first: name-aware greeting with
                    // one gentle question (also spoken, see above).
                    Text(
                        greeting,
                        fontFamily = KriyaFonts.Display, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Text,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        stringResource(R.string.kriyaba_empty_body),
                        fontSize = 13.sp, color = DarkTemple.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp)
                    )
                    // Chips grounded in today's practice + Learn stage.
                    chips.forEach { suggestion ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                .kriyaClickable { ask(suggestion) },
                            colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
                            shape = RoundedCornerShape(Tokens.RadiusPill)
                        ) {
                            Text(
                                suggestion, fontSize = 14.sp, color = DarkTemple.Text,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }

            if (items.size > 2) {
                TextButton(
                    onClick = { showFullTranscript = !showFullTranscript },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        stringResource(
                            if (showFullTranscript) R.string.kriyaba_hide_conversation
                            else R.string.kriyaba_show_conversation
                        ),
                        color = DarkTemple.Muted, fontSize = 12.sp
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(visibleItems) { visibleIndex, item ->
                    val index = items.size - visibleItems.size + visibleIndex
                    when (item) {
                        is ChatItem.UserQ -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(
                                Modifier.fillMaxWidth(0.82f)
                                    .clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                                    .background(DarkTemple.BgCard)
                                    .border(1.dp, DarkTemple.Outline, RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                                    .padding(12.dp)
                            ) {
                                StreamingText(item.text, color = DarkTemple.Text)
                            }
                        }
                        is ChatItem.AiReply -> Column(Modifier.fillMaxWidth(0.92f)) {
                            Box(
                                Modifier.clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp))
                                    .background(DarkTemple.BgRaised)
                                    .padding(12.dp)
                            ) {
                                StreamingText(item.text, color = DarkTemple.Text)
                            }
                            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (speaking && speakingIndex == index) {
                                    TextButton(onClick = { stopSpeaking() }) {
                                        Icon(KriyaIcons.Pause, contentDescription = null, tint = DarkTemple.Gold, modifier = Modifier.size(15.dp))
                                        Text(" " + stringResource(R.string.kriyaba_stop), color = DarkTemple.Gold, fontSize = 12.sp)
                                    }
                                } else {
                                    TextButton(onClick = { speakReply(index, item.text) }) {
                                        Icon(KriyaIcons.Voice, contentDescription = null, tint = DarkTemple.Gold, modifier = Modifier.size(15.dp))
                                        Text(" " + stringResource(R.string.kriyaba_listen), color = DarkTemple.Gold, fontSize = 12.sp)
                                    }
                                }
                                TextButton(onClick = { reportFor = item }) {
                                    Text(
                                        stringResource(R.string.kriyaba_report),
                                        color = DarkTemple.Muted, fontSize = 12.sp
                                    )
                                }
                            }
                            if (item.partial && !asking) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        TalkLogic.partialReplyNote(talkHindi),
                                        fontSize = 12.sp, color = DarkTemple.Muted
                                    )
                                    TextButton(onClick = {
                                        ask(TalkLogic.continuePrompt(talkHindi))
                                    }) {
                                        Text(
                                            TalkLogic.continueLabel(talkHindi),
                                            color = DarkTemple.Gold,
                                            fontWeight = FontWeight.SemiBold, fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                        is ChatItem.LibraryAnswer -> LibraryAnswerCard(item, talkHindi)
                        is ChatItem.Notice -> Text(
                            stringResource(item.textRes),
                            fontSize = 13.sp, color = DarkTemple.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )
                        ChatItem.CapCard -> Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
                            shape = RoundedCornerShape(Tokens.RadiusCard)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    stringResource(R.string.kriyaba_cap_title),
                                    fontFamily = KriyaFonts.Display, fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold, color = DarkTemple.Text
                                )
                                Text(
                                    TalkLogic.capBody(
                                        com.kriyabreathing.app.data.PremiumConfig.ENABLED,
                                        com.kriyabreathing.app.data.KriyabaConfig.FREE_DAILY_QUESTIONS,
                                        talkHindi
                                    ),
                                    fontSize = 13.sp, color = DarkTemple.Text,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // v0.7.1: cap card is unreachable while Premium
                                    // is hidden (cap never applies); guard anyway.
                                    if (com.kriyabreathing.app.data.PremiumConfig.ENABLED) Button(
                                        onClick = onPaywall,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DarkTemple.Gold, contentColor = DarkTemple.OnGold
                                        ),
                                        shape = RoundedCornerShape(Tokens.RadiusPill)
                                    ) { Text(stringResource(R.string.kriyaba_cap_premium), fontWeight = FontWeight.SemiBold) }
                                    OutlinedButton(
                                        onClick = { libraryMode = true },
                                        shape = RoundedCornerShape(Tokens.RadiusPill)
                                    ) { Text(stringResource(R.string.kriyaba_cap_library), color = DarkTemple.Gold) }
                                }
                            }
                        }
                    }
                }
                if (asking) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(color = DarkTemple.Gold, modifier = Modifier.size(18.dp))
                            Text(
                                "  " + stringResource(R.string.kriyaba_listening),
                                fontSize = 13.sp, color = DarkTemple.Muted
                            )
                            // v0.9.1: thinking shimmer (loading only).
                            ShimmerBar(
                                width = 90.dp, height = 10.dp, dark = true,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            }

            if (items.isNotEmpty() && !asking && !listening && !speaking) {
                KriyaChipFlow(Modifier.padding(top = 8.dp)) {
                    chips.forEach { suggestion ->
                        KriyaFilterChip(
                            suggestion,
                            selected = false,
                            onClick = { ask(suggestion) },
                            colors = FilterChipDefaults.filterChipColors(
                                labelColor = DarkTemple.Text
                            )
                        )
                    }
                }
            }

            micNotice?.let { noticeRes ->
                Text(
                    stringResource(noticeRes),
                    fontSize = 12.sp, color = DarkTemple.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }

            Text(
                TalkLogic.footerLine(
                    premiumEnabled = com.kriyabreathing.app.data.PremiumConfig.ENABLED,
                    isPremium = isPremium,
                    consent = consent,
                    libraryMode = libraryMode,
                    remaining = remaining,
                    freeDailyQuestions =
                        com.kriyabreathing.app.data.KriyabaConfig.FREE_DAILY_QUESTIONS,
                    hindi = talkHindi
                ) ?: "",
                fontSize = 11.sp, color = DarkTemple.Muted,
                modifier = Modifier.padding(top = 6.dp)
            )

            // Voice-first controls: the microphone is the primary
            // action; typing is one quiet tap away.
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showTextInput = !showTextInput },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        KriyaIcons.Keyboard,
                        contentDescription = stringResource(R.string.kriyaba_type_instead),
                        tint = DarkTemple.Muted, modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(18.dp))
                // Barge-in: the mic stays live while Kriyaba thinks
                // or speaks — tapping it interrupts (startListening
                // stops the reply/stream first).
                Button(
                    onClick = { onMicTap() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (listening) DarkTemple.GoldDeep else DarkTemple.Gold,
                        contentColor = DarkTemple.OnGold,
                        disabledContainerColor = DarkTemple.BgCard,
                        disabledContentColor = DarkTemple.Muted
                    ),
                    shape = CircleShape,
                    modifier = Modifier.size(76.dp)
                        .semantics {
                            contentDescription =
                                TalkLogic.micHint(listening, speaking, asking, talkHindi)
                        }
                ) {
                    Icon(
                        KriyaIcons.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.width(18.dp))
                // Stop is always visible; it silences speech and
                // cancels an in-flight question.
                OutlinedButton(
                    onClick = {
                        stopSpeaking()
                        if (listening) {
                            speechInput.stop()
                            listening = false
                            partialText = ""
                        }
                    },
                    enabled = speaking || asking || listening,
                    shape = CircleShape,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        KriyaIcons.Pause,
                        contentDescription = stringResource(R.string.kriyaba_stop),
                        tint = if (speaking || asking || listening) DarkTemple.Gold
                            else DarkTemple.Muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                TalkLogic.micHint(listening, speaking, asking, talkHindi),
                fontSize = 12.sp, color = DarkTemple.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = if (showTextInput) 6.dp else 16.dp)
            )

            if (showTextInput) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(stringResource(R.string.kriyaba_ask_hint), color = DarkTemple.Muted) },
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        shape = RoundedCornerShape(Tokens.RadiusPill),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = DarkTemple.Text,
                            unfocusedTextColor = DarkTemple.Text,
                            focusedBorderColor = DarkTemple.Gold,
                            unfocusedBorderColor = DarkTemple.Outline,
                            cursorColor = DarkTemple.Gold
                        )
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { ask(draft) },
                        enabled = draft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkTemple.Gold, contentColor = DarkTemple.OnGold,
                            disabledContainerColor = DarkTemple.BgCard, disabledContentColor = DarkTemple.Muted
                        ),
                        shape = RoundedCornerShape(Tokens.RadiusPill),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.kriyaba_ask), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showMicDisclosure) {
        AlertDialog(
            onDismissRequest = { showMicDisclosure = false },
            containerColor = DarkTemple.BgRaised,
            title = {
                Text(
                    stringResource(R.string.kriyaba_mic_disclosure_title),
                    fontFamily = KriyaFonts.Display, color = DarkTemple.Text
                )
            },
            text = {
                Text(
                    stringResource(R.string.kriyaba_mic_disclosure_body),
                    fontSize = 14.sp, color = DarkTemple.Text
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showMicDisclosure = false
                    onMicDisclosureAccepted()
                    val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.RECORD_AUDIO
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (granted) startListening()
                    else micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                }) {
                    Text(
                        stringResource(R.string.kriyaba_mic_disclosure_continue),
                        color = DarkTemple.Gold, fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicDisclosure = false }) {
                    Text(stringResource(R.string.kriyaba_mic_disclosure_cancel), color = DarkTemple.Muted)
                }
            }
        )
    }

    reportFor?.let { reply ->
        ReportReplyDialog(
            replyText = reply.text,
            onDismiss = { reportFor = null },
            onSend = { reason, note ->
                scope.launch {
                    val ok = client.report(reply.text, reason, note)
                    reportFor = null
                    items = items + ChatItem.Notice(
                        if (ok) R.string.kriyaba_report_sent else R.string.kriyaba_report_failed
                    )
                }
            }
        )
    }
    } // CompositionLocalProvider (talk locale)
}

@Composable
private fun LibraryAnswerCard(item: ChatItem.LibraryAnswer, hindi: Boolean = false) {
    Card(
        modifier = Modifier.fillMaxWidth(0.92f),
        colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
        shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                if (item.offline) TalkLogic.offlineExcerptLabel(hindi)
                else stringResource(R.string.kriyaba_from_library),
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = DarkTemple.Gold
            )
            Text(
                stringResource(item.noteRes),
                fontSize = 12.sp, color = DarkTemple.Muted,
                modifier = Modifier.padding(top = 3.dp)
            )
            when (val answer = item.answer) {
                is KbAnswer.FromSources -> answer.hits.forEach { hit ->
                    Text(
                        hit.excerpt.title,
                        fontFamily = KriyaFonts.Display, fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Text,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        hit.excerpt.excerpt, fontSize = 13.sp, color = DarkTemple.Text,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    Text(
                        hit.citation, fontSize = 11.sp, color = DarkTemple.Muted,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                KbAnswer.NoCoverage -> Text(
                    com.kriyabreathing.app.data.AskKb.NO_COVERAGE_TEXT,
                    fontSize = 13.sp, color = DarkTemple.Text,
                    modifier = Modifier.padding(top = 8.dp)
                )
                KbAnswer.ClosedDoor -> Text(
                    com.kriyabreathing.app.data.AskKb.CLOSED_DOOR_TEXT,
                    fontSize = 13.sp, color = DarkTemple.Text,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

// ------------------------------------------------------------- Report sheet

@Composable
private fun ReportReplyDialog(
    replyText: String,
    onDismiss: () -> Unit,
    onSend: (reason: String, note: String) -> Unit
) {
    val context = LocalContext.current
    val reasons = listOf(
        R.string.kriyaba_report_r1, R.string.kriyaba_report_r2,
        R.string.kriyaba_report_r3, R.string.kriyaba_report_r4,
        R.string.kriyaba_report_r5
    ).map { stringResource(it) }
    var selected by remember { mutableStateOf(reasons.first()) }
    var note by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkTemple.BgRaised,
        title = {
            Text(
                stringResource(R.string.kriyaba_report_title),
                fontFamily = KriyaFonts.Display, color = DarkTemple.Text
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.kriyaba_report_body),
                    fontSize = 13.sp, color = DarkTemple.Text
                )
                Spacer(Modifier.height(10.dp))
                reasons.forEach { reason ->
                    KriyaFilterChip(
                        reason,
                        selected = selected == reason,
                        onClick = { selected = reason },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DarkTemple.Gold,
                            selectedLabelColor = DarkTemple.OnGold,
                            labelColor = DarkTemple.Text
                        ),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text(stringResource(R.string.kriyaba_report_note_hint), color = DarkTemple.Muted) },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = DarkTemple.Text,
                        unfocusedTextColor = DarkTemple.Text,
                        focusedBorderColor = DarkTemple.Gold,
                        unfocusedBorderColor = DarkTemple.Outline,
                        cursorColor = DarkTemple.Gold
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    sending = true
                    onSend(selected, note)
                },
                enabled = !sending
            ) {
                Text(stringResource(R.string.kriyaba_report_send), color = DarkTemple.Gold, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:krishnaformanu@gmail.com")
                        putExtra(Intent.EXTRA_SUBJECT, "Kriyaba reply report: $selected")
                        putExtra(Intent.EXTRA_TEXT, "Reported reply:\n$replyText\n\nReason: $selected\n$note")
                    }
                    runCatching { context.startActivity(intent) }
                    onDismiss()
                }) {
                    Text(stringResource(R.string.kriyaba_report_email), color = DarkTemple.Muted)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.kriyaba_consent_not_now), color = DarkTemple.Muted)
                }
            }
        }
    )
}

// ------------------------------------------------------------------ Player

/**
 * Kriya Talk player (v0.7.0 dual voice). The language toggle
 * switches voice track and captions together; a mid-talk switch
 * jumps to the same line index in the new track. Off hides
 * captions and keeps the last voice (Hindi by default). Listening
 * to ≥90% marks the talk heard. Swipe-away stops playback
 * instantly (v0.4.1 rule, via ActiveSessionRegistry).
 */
@Composable
fun KriyaTalkPlayerScreen(
    talk: KriyaTalk,
    language: com.kriyabreathing.app.data.TalkLanguage,
    onLanguageChange: (com.kriyabreathing.app.data.TalkLanguage) -> Unit,
    onSaveReflection: (String) -> Unit,
    onSitWithThis: (String) -> Unit,
    onHeard: (String) -> Unit,
    onAllTalks: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var lastVoice by remember {
        mutableStateOf(
            if (language == com.kriyabreathing.app.data.TalkLanguage.ENGLISH)
                com.kriyabreathing.app.data.TalkLanguage.ENGLISH
            else com.kriyabreathing.app.data.TalkLanguage.HINDI
        )
    }
    val voiceLanguage = if (language == com.kriyabreathing.app.data.TalkLanguage.OFF) lastVoice else language
    val captions = talk.captionsFor(voiceLanguage)
    val durationSec = talk.secondsFor(voiceLanguage).toFloat()

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var heardMarked by remember { mutableStateOf(false) }
    var positionSec by remember { mutableFloatStateOf(0f) }
    var reflection by remember { mutableStateOf("") }
    var reflectionSaved by remember { mutableStateOf(false) }
    var pendingSeekSec by remember { mutableStateOf<Float?>(null) }
    var pendingResume by remember { mutableStateOf(false) }
    // v0.8.1 player polish: seek, speed, transcript.
    var speed by remember { mutableFloatStateOf(1.0f) }
    var scrubbing by remember { mutableStateOf(false) }
    var showTranscript by remember { mutableStateOf(false) }

    fun createPlayer(res: Int): MediaPlayer? =
        MediaPlayer.create(context, res)?.apply {
            setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setOnCompletionListener {
                playing = false
                finished = true
                positionSec = durationSec
                if (!heardMarked) {
                    heardMarked = true
                    onHeard(talk.id)
                }
            }
        }

    // (Re)create the player for the current voice track.
    DisposableEffect(talk.id, voiceLanguage) {
        val mp = createPlayer(talk.audioResFor(language, lastVoice))
        player = mp
        com.kriyabreathing.app.platform.ActiveSessionRegistry.register("kriya-talk-player") {
            runCatching { mp?.pause() }
        }
        onDispose {
            com.kriyabreathing.app.platform.ActiveSessionRegistry.unregister("kriya-talk-player")
            runCatching { mp?.release() }
            if (player === mp) player = null
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            if (!scrubbing) positionSec = (player?.currentPosition ?: 0) / 1000f
            if (!heardMarked &&
                com.kriyabreathing.app.data.KriyaTalks.isHeardAt(positionSec, durationSec)
            ) {
                heardMarked = true
                onHeard(talk.id)
            }
            delay(100)
        }
    }

    fun switchLanguage(next: com.kriyabreathing.app.data.TalkLanguage) {
        if (next == language) return
        val fromCaptions = captions
        val wasPlaying = playing
        val currentPos = (player?.currentPosition ?: 0) / 1000f
        if (next != com.kriyabreathing.app.data.TalkLanguage.OFF) lastVoice = next
        onLanguageChange(next)
        // The DisposableEffect above recreates the player for the
        // new track; seek to the same line index once it exists.
        val toCaptions = talk.captionsFor(
            if (next == com.kriyabreathing.app.data.TalkLanguage.OFF) lastVoice else next
        )
        val target = com.kriyabreathing.app.data.KriyaTalks.switchTargetSec(
            fromCaptions, toCaptions, currentPos
        )
        positionSec = target
        finished = false
        // Seek after recomposition swaps the player.
        player?.let { old ->
            runCatching { old.pause() }
            playing = false
        }
        pendingSeekSec = target
        pendingResume = wasPlaying
    }

    // Apply a pending language-switch seek once the new player lands.
    LaunchedEffect(player) {
        val target = pendingSeekSec
        if (target != null && player != null) {
            player?.seekTo((target * 1000).toInt())
            positionSec = target
            pendingSeekSec = null
            if (pendingResume) {
                player?.start()
                playing = true
                started = true
            }
            pendingResume = false
        }
    }

    LaunchedEffect(speed, player) {
        val mp = player ?: return@LaunchedEffect
        runCatching {
            mp.playbackParams = android.media.PlaybackParams().setSpeed(speed)
        }
    }

    fun seekBy(deltaSec: Float) {
        val target = TalkLogic.clampSeek(positionSec, deltaSec, durationSec)
        player?.seekTo((target * 1000).toInt())
        positionSec = target
        if (target < durationSec) finished = false
    }

    val caption = com.kriyabreathing.app.data.KriyaTalks.captionAt(captions, positionSec)
    val bloom = remember(positionSec, voiceLanguage) {
        val blessing = captions.getOrNull(talk.blessingLineIndex)
        if (blessing == null) 0f else when {
            positionSec < blessing.startSec -> 0f
            positionSec < blessing.startSec + 2.2f ->
                (positionSec - blessing.startSec) / 2.2f
            positionSec < blessing.endSec -> 1f
            positionSec < blessing.endSec + 4f ->
                1f - (positionSec - blessing.endSec) / 4f
            else -> 0f
        }.coerceIn(0f, 1f)
    }
    val showTitleCard = !started || positionSec < 2.5f

    Column(
        Modifier.fillMaxSize().background(DarkTemple.Bg)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        ScreenTopBar(stringResource(R.string.kriya_talk_title), onBack, onDark = true)
        // Series honesty: roster is one talk, and it says so.
        Text(
            stringResource(R.string.kriya_talk_all),
            fontSize = 12.sp, color = DarkTemple.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )

        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            GoldenStage(
                speaking = playing,
                bloom = bloom,
                modifier = Modifier.fillMaxWidth(0.86f),
                stageDescription = stringResource(
                    if (playing) R.string.kriya_talk_stage_speaking
                    else R.string.kriya_talk_stage_breathing
                )
            )
            if (showTitleCard && !finished) {
                Column(
                    Modifier.fillMaxWidth(0.86f).padding(top = 120.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.kriya_talk_title).uppercase(),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DarkTemple.Gold,
                        letterSpacing = 3.sp
                    )
                    Text(
                        talk.title,
                        fontFamily = KriyaFonts.Display, fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        com.kriyabreathing.app.data.KriyaTalks.FRAMING_LINE,
                        fontSize = 12.sp, color = DarkTemple.Muted, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // Caption band (wraps for large fonts; live region for TalkBack).
        Box(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(top = 12.dp)
                .clip(RoundedCornerShape(Tokens.RadiusCard)).background(DarkTemple.BgRaised)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center
        ) {
            Text(
                when {
                    finished -> "ॐ"
                    language == com.kriyabreathing.app.data.TalkLanguage.OFF -> ""
                    caption == null -> ""
                    language == com.kriyabreathing.app.data.TalkLanguage.HINDI -> caption.hindi
                    else -> caption.english
                },
                fontSize = 16.sp, color = DarkTemple.Text, textAlign = TextAlign.Center
            )
        }

        KriyaChipFlow(Modifier.padding(top = 12.dp)) {
            listOf(
                com.kriyabreathing.app.data.TalkLanguage.ENGLISH to R.string.kriya_talk_captions_en,
                com.kriyabreathing.app.data.TalkLanguage.HINDI to R.string.kriya_talk_captions_hi,
                com.kriyabreathing.app.data.TalkLanguage.OFF to R.string.kriya_talk_captions_off
            ).forEach { (mode, res) ->
                KriyaFilterChip(
                    stringResource(res),
                    selected = language == mode,
                    onClick = { switchLanguage(mode) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DarkTemple.Gold,
                        selectedLabelColor = DarkTemple.OnGold,
                        labelColor = DarkTemple.Text
                    )
                )
            }
            Text(
                formatTalkTime(positionSec) + " / " + formatTalkTime(durationSec),
                fontSize = 12.sp, color = DarkTemple.Muted,
                maxLines = 1, softWrap = false,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp)
            )
        }

        Slider(
            value = positionSec.coerceIn(0f, durationSec),
            onValueChange = {
                scrubbing = true
                positionSec = it
            },
            onValueChangeFinished = {
                player?.seekTo((positionSec * 1000).toInt())
                if (positionSec < durationSec) finished = false
                scrubbing = false
            },
            valueRange = 0f..durationSec.coerceAtLeast(1f),
            colors = SliderDefaults.colors(
                thumbColor = DarkTemple.Gold,
                activeTrackColor = DarkTemple.Gold,
                inactiveTrackColor = DarkTemple.BgCard
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                .semantics {
                    contentDescription = "Seek within the talk"
                }
        )

        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    player?.seekTo(0)
                    positionSec = 0f
                    finished = false
                    started = true
                    player?.start()
                    playing = true
                },
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    KriyaIcons.Clock, contentDescription = stringResource(R.string.kriya_talk_replay),
                    tint = DarkTemple.Muted, modifier = Modifier.size(26.dp)
                )
            }
            TextButton(onClick = { seekBy(-10f) }) {
                Text(
                    "−10s", color = DarkTemple.Gold, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = {
                    if (playing) {
                        player?.pause()
                        playing = false
                    } else {
                        if (finished) {
                            player?.seekTo(0)
                            finished = false
                        }
                        started = true
                        player?.start()
                        playing = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkTemple.Gold, contentColor = DarkTemple.OnGold
                ),
                shape = CircleShape,
                modifier = Modifier.size(68.dp)
            ) {
                Icon(
                    if (playing) KriyaIcons.Pause else KriyaIcons.Play,
                    contentDescription = stringResource(
                        if (playing) R.string.kriya_talk_pause else R.string.kriya_talk_play
                    ),
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            TextButton(onClick = { seekBy(10f) }) {
                Text(
                    "+10s", color = DarkTemple.Gold, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(52.dp))
        }

        // Speed + transcript controls.
        KriyaChipFlow(Modifier.padding(top = 10.dp)) {
            Text(
                stringResource(R.string.kriya_talk_speed),
                fontSize = 12.sp, color = DarkTemple.Muted,
                modifier = Modifier.padding(top = 12.dp, end = 2.dp)
            )
            TalkLogic.SPEEDS.forEach { option ->
                KriyaFilterChip(
                    TalkLogic.speedLabel(option),
                    selected = speed == option,
                    onClick = { speed = option },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DarkTemple.Gold,
                        selectedLabelColor = DarkTemple.OnGold,
                        labelColor = DarkTemple.Text
                    )
                )
            }
            KriyaFilterChip(
                stringResource(
                    if (showTranscript) R.string.kriya_talk_hide_transcript
                    else R.string.kriya_talk_transcript
                ),
                selected = showTranscript,
                onClick = { showTranscript = !showTranscript },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = DarkTemple.Gold,
                    selectedLabelColor = DarkTemple.OnGold,
                    labelColor = DarkTemple.Text
                )
            )
        }

        if (showTranscript) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
                shape = RoundedCornerShape(Tokens.RadiusCard)
            ) {
                Column(Modifier.padding(16.dp)) {
                    captions.forEachIndexed { lineIndex, line ->
                        val isCurrent = caption === line
                        Text(
                            if (voiceLanguage ==
                                com.kriyabreathing.app.data.TalkLanguage.HINDI
                            ) line.hindi else line.english,
                            fontSize = 14.sp,
                            fontWeight = if (isCurrent) FontWeight.SemiBold
                                else FontWeight.Normal,
                            color = if (isCurrent) DarkTemple.Gold else DarkTemple.Text,
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    player?.seekTo((line.startSec * 1000).toInt())
                                    positionSec = line.startSec
                                    finished = false
                                    started = true
                                }
                                .padding(vertical = 6.dp)
                                .semantics {
                                    contentDescription =
                                        "Line ${lineIndex + 1}, tap to listen from here"
                                }
                        )
                    }
                }
            }
        }

        if (finished) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkTemple.BgRaised),
                shape = RoundedCornerShape(Tokens.RadiusLarge)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        com.kriyabreathing.app.data.KriyaTalks.FRAMING_LINE,
                        fontSize = 12.sp, color = DarkTemple.Muted
                    )
                    Text(
                        stringResource(R.string.kriya_talk_reflection_title),
                        fontFamily = KriyaFonts.Display, fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold, color = DarkTemple.Text,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        talk.reflectionPrompt,
                        fontSize = 14.sp, color = DarkTemple.Text,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    if (!reflectionSaved) {
                        OutlinedTextField(
                            value = reflection,
                            onValueChange = { reflection = it },
                            placeholder = {
                                Text(stringResource(R.string.kriya_talk_reflection_hint), color = DarkTemple.Muted)
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = DarkTemple.Text,
                                unfocusedTextColor = DarkTemple.Text,
                                focusedBorderColor = DarkTemple.Gold,
                                unfocusedBorderColor = DarkTemple.Outline,
                                cursorColor = DarkTemple.Gold
                            )
                        )
                        GoldPrimaryButton(
                            stringResource(R.string.kriya_talk_reflection_save),
                            Modifier.padding(top = 12.dp),
                            enabled = reflection.isNotBlank()
                        ) {
                            onSaveReflection(reflection.trim())
                            reflectionSaved = true
                        }
                    } else {
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(KriyaIcons.Check, contentDescription = null, tint = DarkTemple.Gold, modifier = Modifier.size(18.dp))
                            Text(
                                " " + stringResource(R.string.kriya_talk_reflection_saved),
                                fontSize = 14.sp, color = DarkTemple.Text
                            )
                        }
                    }
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        talk.practiseTechniqueId?.let { techId ->
                            OutlinedButton(
                                onClick = { onSitWithThis(techId) },
                                shape = RoundedCornerShape(Tokens.RadiusPill)
                            ) { Text(stringResource(R.string.kriya_talk_sit_with_this), color = DarkTemple.Gold) }
                        }
                        TextButton(onClick = onAllTalks) {
                            Text(stringResource(R.string.kriya_talk_all_talks), color = DarkTemple.Muted)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

private fun formatTalkTime(sec: Float): String {
    val total = sec.toInt().coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
