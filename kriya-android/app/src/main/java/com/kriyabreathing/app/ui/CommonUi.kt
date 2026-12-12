package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R

/** The medallion presented as a medallion (J1 kill-list fix): circular,
 *  ring intact, radial gold bloom behind — never a cropped banner. */
@Composable
fun Medallion(
    sizeDp: Int = 190,
    bloomAlpha: Float = 0.35f,
    onDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size((sizeDp * 1.55f).dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KriyaColors.GoldStart.copy(alpha = bloomAlpha),
                        KriyaColors.GoldStart.copy(alpha = bloomAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = center, radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f, center = center
            )
        }
        Image(
            painter = painterResource(R.drawable.art_front),
            contentDescription = "Kriyaba, the golden teacher",
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .border(2.dp, if (onDark) DarkTemple.Gold else KriyaColors.GoldEnd, CircleShape),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit, onDark: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                KriyaIcons.Back, contentDescription = "Back",
                tint = if (onDark) DarkTemple.Text else KriyaColors.BodyBrown
            )
        }
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (onDark) DarkTemple.Text else KriyaColors.HeadingBrown
        )
    }
}

@Composable
fun GoldPrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = KriyaColors.GoldEnd,
            contentColor = KriyaColors.OnGold,
            disabledContainerColor = KriyaColors.Taupe,
            disabledContentColor = KriyaColors.BodyBrown
        ),
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(Tokens.RadiusPill)
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, fontFamily = KriyaFonts.Display, fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
        modifier = modifier.padding(top = 24.dp, bottom = 4.dp)
    )
}

/** Designed empty state (Master Prompt §3): message + one next step. */
@Composable
fun EmptyState(title: String, body: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(KriyaIcons.Lotus, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(34.dp))
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            body, fontSize = 14.sp, color = KriyaColors.BodyBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            GoldPrimaryButton(actionLabel, Modifier.fillMaxWidth(0.8f), onClick = onAction)
        }
    }
}

@Composable
fun LoadingState(label: String = "Preparing your sitting…") {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = KriyaColors.GoldEnd)
        Text(label, fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 12.dp))
    }
}

/** Designed error state: what happened + what to do next. */
@Composable
fun ErrorState(title: String, body: String, retryLabel: String = "Try again", onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(KriyaIcons.Question, contentDescription = null, tint = KriyaColors.ErrorRed, modifier = Modifier.size(32.dp))
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
        )
        Text(body, fontSize = 14.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        if (onRetry != null) {
            TextButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) {
                Text(retryLabel, color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun PremiumBadge(onDark: Boolean = false) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (onDark) DarkTemple.BgCard else KriyaColors.GoldTint)
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .semantics { contentDescription = "Premium" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(KriyaIcons.Lock, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(13.dp))
        Text(" Premium", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
    }
}
