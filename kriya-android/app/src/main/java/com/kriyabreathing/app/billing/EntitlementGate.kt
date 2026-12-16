package com.kriyabreathing.app.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.ui.KriyaColors
import kotlinx.coroutines.flow.StateFlow

/**
 * Compose gating helper for Premium depth.
 *
 * Usage from any screen slice:
 * ```
 * EntitlementGate(
 *     isPremium = PremiumAccess.isPremium(context), // or collected state
 *     featureName = "Learn Stage 2",
 *     onPaywall = { screen = Screen.Paywall }
 * ) { /* premium content */ }
 * ```
 *
 * Panel rules baked in: the locked state is an invitation, never a
 * wall mid-sit; the free daily sitting is named in the copy; dismiss
 * is the caller's one-tap back. Never wrap Sit in Silence, the timer,
 * the diary, the daily quote, Learn Stage 1, or Sit Together in this
 * gate — they are [PremiumAccess.AlwaysFree].
 */
@Composable
fun EntitlementGate(
    isPremium: Boolean,
    featureName: String,
    onPaywall: () -> Unit,
    modifier: Modifier = Modifier,
    lockedContent: @Composable () -> Unit = {
        PremiumLockCard(featureName = featureName, onPaywall = onPaywall)
    },
    content: @Composable () -> Unit
) {
    if (isPremium || !com.kriyabreathing.app.data.PremiumConfig.ENABLED) {
        // v0.7.1: while Premium is hidden the gate never locks.
        content()
    } else {
        Column(modifier) { lockedContent() }
    }
}

/** Collects live entitlement as Compose state (falls back to cache). */
@Composable
fun rememberIsPremium(entitlement: StateFlow<Entitlement>): Boolean {
    val current by entitlement.collectAsState()
    return current.isPremium
}

/** Default locked-state card: gold, calm, one primary action. */
@Composable
fun PremiumLockCard(
    featureName: String,
    onPaywall: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(KriyaColors.GoldTint, RoundedCornerShape(18.dp))
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(18.dp))
            .padding(20.dp)
            .semantics {
                contentDescription =
                    "$featureName is part of Kriya Breathing Premium. " +
                        "Your daily sitting stays free."
            }
    ) {
        Text(
            "Part of Premium",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.Ochre
        )
        Text(
            featureName,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            "Premium adds depth to the path — Learn Stages 2–4, the full " +
                "kriya library and talks. Your daily sitting stays free, forever.",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onPaywall,
            colors = ButtonDefaults.buttonColors(
                containerColor = KriyaColors.GoldEnd,
                contentColor = KriyaColors.White
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("See Premium", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Small "Premium" chip for list rows (text only, no emoji icon). */
@Composable
fun PremiumChip(modifier: Modifier = Modifier) {
    // v0.7.1: no Premium labels anywhere while Premium is hidden.
    if (!com.kriyabreathing.app.data.PremiumConfig.ENABLED) return
    Text(
        "PREMIUM",
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF6B5410),
        modifier = modifier
            .background(KriyaColors.GoldTint, RoundedCornerShape(8.dp))
            .border(1.dp, KriyaColors.GoldIcon, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .semantics { contentDescription = "Premium feature" }
    )
}
