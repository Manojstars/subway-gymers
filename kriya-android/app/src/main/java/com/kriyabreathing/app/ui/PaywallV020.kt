package com.kriyabreathing.app.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.billing.BillingManager
import com.kriyabreathing.app.billing.BillingProducts
import com.kriyabreathing.app.billing.BillingState
import com.kriyabreathing.app.billing.Entitlement
import com.kriyabreathing.app.billing.EntitlementConfig
import com.kriyabreathing.app.billing.EntitlementStatus
import com.kriyabreathing.app.billing.PaywallProduct
import com.kriyabreathing.app.billing.PlanKind
import com.kriyabreathing.app.billing.PremiumAccess

/**
 * Kriya Breathing Premium paywall (v0.2.0) — annual-first, dignity-first.
 *
 * Parent integration: swap the Screen.Paywall route from the v0.1.0
 * [PaywallScreen] to this screen, passing the process-wide
 * [BillingManager]. With `billingManager = null` (or before Play
 * products exist) the screen renders its honest pre-launch state:
 * "Premium activates at Play launch" — no fake purchase path.
 *
 * Pricing (Judge 3): annual ₹1,999/yr hero with 7-day trial,
 * ₹299/mo anchor, Founding Lifetime ₹4,999 (first 500). Prices come
 * from Play when available; fallbacks are labelled as reference prices.
 * Soft-paywall rule: this screen is only ever reached by an explicit
 * tap — never mid-sit, never blocking a sitting.
 */
@Composable
fun PaywallV020Screen(
    onBack: () -> Unit,
    billingManager: BillingManager? = null,
    onPremiumUnlocked: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val billingState: BillingState = rememberBillingState(billingManager)
    val entitlement: Entitlement = rememberEntitlement(billingManager)

    var selectedProductId by remember { mutableStateOf(BillingProducts.PREMIUM_ANNUAL) }
    var successNotified by remember { mutableStateOf(false) }

    LaunchedEffect(entitlement.isPremium) {
        if (entitlement.isPremium && !successNotified) {
            successNotified = true
            onPremiumUnlocked()
        }
    }

    // Keep the last Play-fetched products on screen through transient
    // states (Purchasing/Pending) so prices never flicker to fallbacks.
    var lastProducts by remember { mutableStateOf(PaywallProduct.FALLBACKS) }
    LaunchedEffect(billingState) {
        if (billingState is BillingState.Ready) lastProducts = billingState.products
    }
    val products: List<PaywallProduct> = when (billingState) {
        is BillingState.Ready -> billingState.products
        else -> lastProducts
    }
    val selected = products.firstOrNull { it.productId == selectedProductId }
        ?: products.first()
    val pricesFromPlay = products.any { it.isFromPlay }

    Column(
        Modifier
            .fillMaxSize()
            .background(KriyaColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { contentDescription = "Back" }
        ) {
            androidx.compose.material3.Icon(KriyaIcons.Back, contentDescription = null, tint = KriyaColors.BodyBrown)
        }

        // Kriyaba darshan header (medallion, presented as a medallion).
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.art_front),
                contentDescription = "Kriyaba, seated in meditation",
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
                    .border(2.dp, KriyaColors.GoldEnd, CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            "Kriya Breathing Premium",
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        )
        Text(
            "Depth for the path you already walk.",
            fontSize = 15.sp,
            color = KriyaColors.Ochre,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        // Reassurance: the panel's red line, in user words.
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .background(KriyaColors.GoldTint, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                "Your daily sitting stays free — forever. Premium adds depth, never dignity.",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (entitlement.isPremium) {
            PremiumActiveSection(
                entitlement = entitlement,
                onManage = {
                    openUrl(
                        context,
                        entitlement.productId?.let { pid ->
                            EntitlementConfig.manageSubscriptionUrl(pid, context.packageName)
                        } ?: EntitlementConfig.MANAGE_SUBSCRIPTIONS_URL
                    )
                },
                onDone = onBack
            )
        } else {
            FeatureList()

            Spacer(Modifier.height(20.dp))

            when (val state = billingState) {
                is BillingState.Loading -> LoadingSection()
                is BillingState.Unavailable -> UnavailableSection(state.reason)
                is BillingState.Error -> ErrorSection(
                    message = state.message,
                    retryable = state.retryable,
                    onRetry = { billingManager?.retry() }
                )
                is BillingState.Pending -> PendingSection()
                is BillingState.Success -> SuccessSection(onDone = onBack)
                is BillingState.Ready, is BillingState.Purchasing -> {
                    PlanPicker(
                        products = products,
                        selectedProductId = selected.productId,
                        enabled = state is BillingState.Ready,
                        onSelect = { selectedProductId = it }
                    )
                    if (state is BillingState.Ready && state.notice != null) {
                        Text(
                            state.notice,
                            fontSize = 13.sp,
                            color = KriyaColors.Ochre,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    PurchaseButton(
                        selected = selected,
                        purchasing = state is BillingState.Purchasing,
                        onPurchase = {
                            if (activity != null) {
                                billingManager?.launchPurchase(activity, selected.productId)
                            }
                        }
                    )
                    if (!pricesFromPlay) {
                        PriceReferenceNote()
                    }
                }
            }

            // Restore is always reachable (Judge 3 technical must-have).
            TextButton(
                onClick = { billingManager?.restorePurchases() },
                enabled = billingManager != null &&
                    billingState !is BillingState.Loading &&
                    billingState !is BillingState.Purchasing,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Text(
                    "Restore Purchases",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre
                )
            }
            Text(
                "Bought Premium on another phone? Restore brings it back " +
                    "with your Google Play account — no app account needed.",
                fontSize = 12.sp,
                color = KriyaColors.SecondaryBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        PauseInsteadOfCancelSection(
            onManage = { openUrl(context, EntitlementConfig.MANAGE_SUBSCRIPTIONS_URL) }
        )

        FinePrint(
            onPrivacy = { openUrl(context, EntitlementConfig.PRIVACY_URL) },
            onTerms = { openUrl(context, EntitlementConfig.TERMS_URL) }
        )
        Spacer(Modifier.height(28.dp))
    }
}

// ---------------------------------------------------------------- sections

@Composable
private fun FeatureList() {
    val features = listOf(
        "Learn Stages 2–4 — the full curriculum beyond Foundations",
        "Every guided kriya — Sat Kriya, Breath of Fire, One-Minute Breath levels",
        "Full Antar Naad journeys, up to the traditional 31 minutes",
        "The complete Talks library, with transcripts",
        "Unlimited saved routines, plus the Evening routine",
        "Themed silent-sit packs — Peace, Light, Expansion",
        "Hindi voice pack, included as it rolls out",
        "New kriyas each month, as they are added"
    )
    Column(Modifier.padding(top = 18.dp)) {
        features.forEach { line ->
            Row(Modifier.padding(top = 10.dp)) {
                androidx.compose.material3.Icon(KriyaIcons.Spark, contentDescription = null, tint = KriyaColors.GoldEnd, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                Text(line, fontSize = 15.sp, color = KriyaColors.BodyBrown)
            }
        }
        Text(
            "Free forever: Sit in Silence, Hong-Sau, 8 Stroke, Sitali, " +
                "the daily quote, your diary, Learn Stage 1 and Sit Together.",
            fontSize = 13.sp,
            color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 14.dp)
        )
    }
}

@Composable
private fun PlanPicker(
    products: List<PaywallProduct>,
    selectedProductId: String,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        products.forEach { product ->
            PlanCard(
                product = product,
                selected = product.productId == selectedProductId,
                enabled = enabled,
                onSelect = { onSelect(product.productId) }
            )
        }
    }
}

@Composable
private fun PlanCard(
    product: PaywallProduct,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    val isLifetime = product.kind == PlanKind.LIFETIME
    val container = when {
        selected -> KriyaColors.GoldTint
        isLifetime -> KriyaColors.PaleCream
        else -> KriyaColors.White
    }
    val borderColor = if (selected) KriyaColors.GoldEnd else KriyaColors.Taupe
    val description = buildString {
        append(product.title)
        append(", ")
        append(product.displayPrice)
        append(" ")
        append(product.displayPeriod)
        product.trialNote?.let { append(". $it") }
        if (isLifetime) append(". Founding Lifetime, first ${BillingProducts.FOUNDING_CAP} members.")
        if (selected) append(". Selected.")
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(container, RoundedCornerShape(16.dp))
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) { onSelect() }
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = description
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                product.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown
            )
            when (product.kind) {
                PlanKind.ANNUAL -> Chip("BEST VALUE")
                PlanKind.LIFETIME -> Chip("FIRST ${BillingProducts.FOUNDING_CAP}")
                PlanKind.MONTHLY -> {}
            }
        }
        Row(
            Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                product.displayPrice,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = KriyaColors.HeadingBrown
            )
            Text(
                " ${product.displayPeriod}",
                fontSize = 14.sp,
                color = KriyaColors.SecondaryBrown
            )
        }
        product.trialNote?.let { note ->
            Text(
                note,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.Ochre,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        product.perDayNote?.let { note ->
            Text(
                note,
                fontSize = 13.sp,
                color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (isLifetime) {
            Text(
                "A founding offering: one payment, Premium for life. " +
                    "When the first ${BillingProducts.FOUNDING_CAP} seats are taken, this plan retires.",
                fontSize = 13.sp,
                color = KriyaColors.BodyBrown,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun Chip(label: String) {
    Text(
        label,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = KriyaColors.White,
        modifier = Modifier
            .background(KriyaColors.GoldEnd, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun PurchaseButton(
    selected: PaywallProduct,
    purchasing: Boolean,
    onPurchase: () -> Unit
) {
    val label = when {
        purchasing -> "Opening Google Play…"
        selected.kind == PlanKind.ANNUAL && selected.trialNote != null ->
            "Start 7-day free trial"
        selected.kind == PlanKind.ANNUAL -> "Subscribe — Annual"
        selected.kind == PlanKind.MONTHLY -> "Subscribe — Monthly"
        else -> "Become a Founding Member"
    }
    Button(
        onClick = onPurchase,
        enabled = !purchasing,
        colors = ButtonDefaults.buttonColors(
            containerColor = KriyaColors.GoldEnd,
            contentColor = KriyaColors.White,
            disabledContainerColor = KriyaColors.Taupe
        ),
        shape = RoundedCornerShape(27.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (purchasing) {
            CircularProgressIndicator(
                color = KriyaColors.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(10.dp))
        }
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
    Text(
        "Payment is handled by Google Play. Cancel anytime in Play — " +
            "your free daily sitting is never affected.",
        fontSize = 12.sp,
        color = KriyaColors.SecondaryBrown,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    )
}

@Composable
private fun PriceReferenceNote() {
    Text(
        "Prices shown in INR for reference — Google Play shows your final local price before you confirm.",
        fontSize = 12.sp,
        color = KriyaColors.SecondaryBrown,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    )
}

@Composable
private fun LoadingSection() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = KriyaColors.GoldEnd)
        Text(
            "Connecting to Google Play…",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
private fun UnavailableSection(reason: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            EntitlementConfig.UNAVAILABLE_COPY,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            "Subscriptions open when Kriya Breathing launches on Google Play. " +
                "Until then, everything free stays free — your daily sitting included.",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "At launch: Annual ₹1,999/year with a 7-day free trial · " +
                "Monthly ₹299/month · Founding Lifetime ₹4,999 for the first " +
                "${BillingProducts.FOUNDING_CAP} members.",
            fontSize = 13.sp,
            color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (reason.isNotBlank() && !reason.contains(EntitlementConfig.UNAVAILABLE_COPY)) {
            Text(
                reason,
                fontSize = 12.sp,
                color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ErrorSection(message: String, retryable: Boolean, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            "Something needs another try",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            message,
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (retryable) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KriyaColors.GoldEnd,
                    contentColor = KriyaColors.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(top = 12.dp)
            ) {
                Text("Try again", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PendingSection() {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            "Payment pending",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            "Google Play is still completing your payment. Premium unlocks " +
                "automatically the moment it clears — no need to buy again. " +
                "Your free sitting continues meanwhile.",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun SuccessSection(onDone: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.GoldTint, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.GoldEnd, RoundedCornerShape(16.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Premium is active",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            "Thank you. The full path is open — Learn Stages 2–4, every kriya, every talk.",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(
                containerColor = KriyaColors.GoldEnd,
                contentColor = KriyaColors.White
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(top = 14.dp)
        ) {
            Text("Continue my sadhana", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PremiumActiveSection(
    entitlement: Entitlement,
    onManage: () -> Unit,
    onDone: () -> Unit
) {
    Column(Modifier.padding(top = 18.dp)) {
        SuccessSection(onDone = onDone)
        val statusLine = when (entitlement.status) {
            EntitlementStatus.CANCELLED_ACTIVE ->
                "Your subscription is cancelled and stays active until the paid period ends. " +
                    "You can resume it anytime in Google Play."
            EntitlementStatus.GRACE_PERIOD ->
                "Play could not renew your payment yet. Premium stays on during the grace " +
                    "period — please update your payment method in Google Play."
            else -> when (entitlement.productId) {
                BillingProducts.FOUNDING_LIFETIME ->
                    "Founding Lifetime — Premium is yours for life. Thank you for founding this."
                BillingProducts.PREMIUM_ANNUAL -> "Annual plan — renews yearly via Google Play."
                BillingProducts.PREMIUM_MONTHLY -> "Monthly plan — renews monthly via Google Play."
                else -> "Premium is active on this Google Play account."
            }
        }
        Text(
            statusLine,
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 12.dp)
        )
        if (entitlement.productId != BillingProducts.FOUNDING_LIFETIME) {
            TextButton(
                onClick = onManage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Manage subscription in Google Play",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre
                )
            }
        }
    }
}

@Composable
private fun PauseInsteadOfCancelSection(onManage: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 22.dp)
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Text(
            "Need a break? Pause, don't cancel",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            "Life has seasons. In Google Play you can pause your subscription " +
                "for 1–3 months instead of cancelling — billing stops, and your " +
                "practice history stays safely on this phone either way. " +
                "When you return, your sadhana is exactly where you left it.",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "Play Store → your profile → Payments & subscriptions → Kriya Breathing → Pause.",
            fontSize = 13.sp,
            color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 8.dp)
        )
        TextButton(onClick = onManage, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Open Play subscriptions",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.Ochre
            )
        }
    }
}

@Composable
private fun FinePrint(onPrivacy: () -> Unit, onTerms: () -> Unit) {
    Column(Modifier.padding(top = 18.dp)) {
        Text(
            "Subscriptions renew automatically through Google Play until cancelled. " +
                "The 7-day trial (annual plan) converts to a paid subscription unless " +
                "cancelled before it ends; cancelling returns you to the full free tier, " +
                "untouched. Prices are set by Google Play for your country and shown " +
                "before you confirm. Founding Lifetime is a one-time purchase for the " +
                "first ${BillingProducts.FOUNDING_CAP} members; it is not a subscription " +
                "and never renews. Kriya Breathing has no accounts and no ads — your " +
                "diary and practice data stay on this device.",
            fontSize = 12.sp,
            color = KriyaColors.SecondaryBrown
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(onClick = onTerms) {
                Text("Terms of Use", fontSize = 13.sp, color = KriyaColors.Ochre)
            }
            Text(
                "·",
                fontSize = 13.sp,
                color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 12.dp)
            )
            TextButton(onClick = onPrivacy) {
                Text("Privacy Policy", fontSize = 13.sp, color = KriyaColors.Ochre)
            }
        }
    }
}

@Composable
private fun rememberBillingState(billingManager: BillingManager?): BillingState {
    if (billingManager == null) {
        return BillingState.Unavailable(EntitlementConfig.UNAVAILABLE_COPY)
    }
    val state by billingManager.state.collectAsState()
    return state
}

@Composable
private fun rememberEntitlement(billingManager: BillingManager?): Entitlement {
    val context = LocalContext.current
    if (billingManager == null) {
        val premium = PremiumAccess.isPremium(context)
        return Entitlement.FREE.copy(
            isPremium = premium,
            status = if (premium) EntitlementStatus.ACTIVE else EntitlementStatus.FREE
        )
    }
    val entitlement by billingManager.entitlement.collectAsState()
    return entitlement
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
