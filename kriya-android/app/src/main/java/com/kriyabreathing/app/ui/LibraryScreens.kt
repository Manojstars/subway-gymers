package com.kriyabreathing.app.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.Library
import com.kriyabreathing.app.data.LibraryAction
import com.kriyabreathing.app.data.LibraryCategory
import com.kriyabreathing.app.data.LibraryEntry
import com.kriyabreathing.app.data.SitTogether
import com.kriyabreathing.app.data.Technique
import com.kriyabreathing.app.data.Techniques
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
private fun libraryChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = KriyaColors.GoldTint,
    selectedLabelColor = KriyaColors.HeadingBrown,
    containerColor = KriyaColors.PaleCream,
    labelColor = KriyaColors.BodyBrown
)

@Composable
private fun LibraryTopBar(title: String, onBack: () -> Unit) {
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

// --------------------------------------------------------- Satsang Library
/** Artwork for a library tile: technique art, moon for silent sits, calm for talks. */
private fun entryArtRes(entry: LibraryEntry): Int = when (val a = entry.action) {
    is LibraryAction.Session -> runCatching { Techniques.byIdOrSilence(a.techniqueId).artwork.artRes }.getOrDefault(R.drawable.art_front)
    is LibraryAction.PostureClass -> runCatching { Techniques.guidedById(a.techniqueId).artwork.artRes }.getOrDefault(R.drawable.art_front)
    is LibraryAction.TalkAction -> R.drawable.art_calm
    is LibraryAction.SilenceSit -> R.drawable.art_front
    is LibraryAction.RoutineAction -> R.drawable.art_front
}

@Composable
fun LibraryScreen(
    onEntry: (LibraryEntry) -> Unit,
    onBack: () -> Unit
) {
    var category by remember { mutableStateOf<LibraryCategory?>(null) }
    var duration by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    val results = Library.filter(
        category = category,
        maxMinutes = when (duration) { "short" -> 5; "mid" -> 20; else -> null },
        minMinutes = when (duration) { "mid" -> 10; "long" -> 30; else -> null },
        query = query
    )
    val searching = query.isNotBlank() || category != null || duration != null

    Column(
        Modifier.fillMaxSize().background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        LibraryTopBar("Satsang Library", onBack)
        Text(
            "Browse the shelves — every sitting, talk and class, led by its artwork.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 4.dp)
        )
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search the library") },
            leadingIcon = { androidx.compose.material3.Icon(KriyaIcons.Search, contentDescription = null, tint = KriyaColors.Ochre) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        androidx.compose.material3.Icon(KriyaIcons.Close, contentDescription = "Clear search", tint = KriyaColors.Ochre)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            singleLine = true
        )
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = category == null, onClick = { category = null },
                label = { Text("All") }, colors = libraryChipColors()
            )
            LibraryCategory.entries.take(2).forEach { cat ->
                FilterChip(
                    selected = category == cat, onClick = { category = cat },
                    label = { Text(cat.title) }, colors = libraryChipColors()
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LibraryCategory.entries.drop(2).forEach { cat ->
                FilterChip(
                    selected = category == cat, onClick = { category = cat },
                    label = { Text(cat.title) }, colors = libraryChipColors()
                )
            }
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                null to "Any length", "short" to "≤ 5 min",
                "mid" to "10–20 min", "long" to "30+ min"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = duration == value, onClick = { duration = value },
                    label = { Text(label) }, colors = libraryChipColors()
                )
            }
        }

        if (!searching) {
            // Artwork shelves, one per category (J1#7).
            LibraryCategory.entries.forEach { cat ->
                val shelf = Library.entries.filter { it.category == cat }
                if (shelf.isEmpty()) return@forEach
                Text(
                    cat.title, fontFamily = KriyaFonts.Display, fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shelf) { entry ->
                        Card(
                            modifier = Modifier.width(168.dp).clickable { onEntry(entry) },
                            colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                            shape = RoundedCornerShape(Tokens.RadiusCard)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Image(
                                    painter = painterResource(entryArtRes(entry)),
                                    contentDescription = entry.title,
                                    modifier = Modifier.size(72.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    entry.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                    color = KriyaColors.HeadingBrown,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                                Text(entry.description, fontSize = 11.sp, color = KriyaColors.BodyBrown, maxLines = 2)
                                Text("${entry.minutes} min", fontSize = 11.sp, color = KriyaColors.Ochre, modifier = Modifier.padding(top = 4.dp))
                                if (entry.premium) {
                                    Spacer(Modifier.height(6.dp))
                                    PremiumBadge()
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (results.isEmpty()) {
                EmptyState(
                    "Nothing on this shelf yet",
                    "No sitting matches that search. Try a shorter word, or clear the filters to browse every shelf.",
                    "Clear search & filters"
                ) { query = ""; category = null; duration = null }
            }
            results.forEach { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .clickable { onEntry(entry) },
                    colors = CardDefaults.cardColors(containerColor = KriyaColors.PaleCream),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(entryArtRes(entry)),
                            contentDescription = null,
                            modifier = Modifier.size(52.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(
                                entry.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                color = KriyaColors.HeadingBrown
                            )
                            Text(
                                entry.description, fontSize = 12.sp, color = KriyaColors.BodyBrown,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                "${entry.category.title} · ${entry.minutes} min",
                                fontSize = 11.sp, color = KriyaColors.Ochre,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (entry.premium) PremiumBadge() else androidx.compose.material3.Icon(KriyaIcons.Forward, contentDescription = "Open", tint = KriyaColors.Ochre)
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

// ------------------------------------------------------ Posture class card
@Composable
fun PostureClassScreen(
    technique: Technique,
    onPractise: (Technique) -> Unit,
    onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        LibraryTopBar("Posture & preparation", onBack)
        Text(
            technique.name, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown, modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "Sit well first — the posture is half the practice.",
            fontSize = 14.sp, color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 2.dp)
        )
        Techniques.postureFor(technique).forEachIndexed { index, line ->
            Row(Modifier.padding(top = 14.dp)) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .background(KriyaColors.GoldTint),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
                    )
                }
                Text(
                    line, fontSize = 15.sp, color = KriyaColors.BodyBrown,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { onPractise(technique) },
            colors = ButtonDefaults.buttonColors(containerColor = KriyaColors.GoldEnd),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text("Practise ${technique.name}", color = KriyaColors.OnGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(26.dp))
    }
}

// ------------------------------------------------------------ Sit Together
@Composable
fun SitTogetherScreen(
    reminderOn: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onBeginSharedSit: (minutes: Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(ZonedDateTime.now(SitTogether.ZONE)) }
    var gathering by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now(SitTogether.ZONE)
            delay(1000)
        }
    }
    val next = SitTogether.nextSit(now)
    val gatherOpens = next.start.minusMinutes(SitTogether.GATHER_MINUTES.toLong())
    val canGather = next.inProgress || !now.isBefore(gatherOpens)

    // When the gathering countdown reaches the scheduled minute, begin.
    LaunchedEffect(gathering, now) {
        if (gathering && !now.isBefore(next.start)) {
            gathering = false
            onBeginSharedSit(SitTogether.remainingMinutes(next, now))
        }
    }

    val istFmt = remember {
        DateTimeFormatter.ofPattern("EEEE d MMM · h:mm a 'IST'")
    }
    val localFmt = remember {
        DateTimeFormatter.ofPattern("h:mm a")
    }
    val localStart = next.start.withZoneSameInstant(ZoneId.systemDefault())

    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.PaleCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        LibraryTopBar("Sit Together", onBack)
        Box(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.art_front),
                contentDescription = "Kriyaba, the golden teacher",
                modifier = Modifier.size(170.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            "One silence, many hearts",
            fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            textAlign = TextAlign.Center
        )
        Text(
            "Twice a week we sit at the same hour — Sunday 6:30 AM and Wednesday 7:30 PM IST — in shared silence, wherever we are.",
            fontSize = 14.sp, color = KriyaColors.BodyBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            colors = CardDefaults.cardColors(containerColor = KriyaColors.GoldTint),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (next.inProgress) "We are sitting now" else "Next shared sit",
                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre
                )
                Text(
                    istFmt.format(next.start), fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.HeadingBrown,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    "your time: ${localFmt.format(localStart)} · ${SitTogether.SIT_MINUTES} minutes",
                    fontSize = 13.sp, color = KriyaColors.BodyBrown
                )
                Text(
                    SitTogether.countdownText(next, now),
                    fontSize = 15.sp, color = KriyaColors.Ochre,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        if (gathering) {
            Text(
                "Gathering… the bowl will sound at ${localFmt.format(localStart)} and we begin together.",
                fontSize = 14.sp, color = KriyaColors.BodyBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { gathering = false },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Step away", color = KriyaColors.Ochre)
            }
        } else {
            Button(
                onClick = {
                    if (next.inProgress) {
                        onBeginSharedSit(SitTogether.remainingMinutes(next, now))
                    } else {
                        gathering = true
                    }
                },
                enabled = canGather,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd,
                    disabledContainerColor = KriyaColors.Taupe
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text(
                    when {
                        next.inProgress -> "Join the silence now"
                        canGather -> "Sit together now"
                        else -> "Gathering opens 5 minutes before"
                    },
                    color = KriyaColors.OnGold, fontSize = 16.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        if (SitTogether.ROOM_URL != null) {
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(SitTogether.ROOM_URL))
                        )
                    }
                },
                enabled = canGather,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("Join the live room", color = KriyaColors.Ochre)
            }
        } else {
            Text(
                "Our live room opens with our first hosted sit. Until then, we sit together in shared silence at the same hour — the bowl sounds for everyone at the same moment.",
                fontSize = 13.sp, color = KriyaColors.SecondaryBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            Modifier.padding(top = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Remind me 10 minutes before", fontSize = 14.sp,
                color = KriyaColors.BodyBrown, modifier = Modifier.weight(1f)
            )
            Switch(
                checked = reminderOn,
                onCheckedChange = { onToggleReminder(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = KriyaColors.White,
                    checkedTrackColor = KriyaColors.GoldEnd
                )
            )
        }
        Spacer(Modifier.height(26.dp))
    }
}
