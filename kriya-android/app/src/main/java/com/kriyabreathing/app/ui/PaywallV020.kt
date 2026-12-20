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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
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
 * Prices, periods and trial terms always come from Google Play
 * ProductDetails — this screen never hardcodes a chargeable price.
 * When Play cannot supply the catalogue the screen shows an honest
 * transient state with a retry; the free app remains fully usable.
 * Soft-paywall rule: this screen is only ever reached by an explicit
 * tap — never mid-sit, never blocking a sitting.
 */
@Composable
fun PaywallV020Screen(
    onBack: () -> Unit,
    billingManager: BillingManager? = null,
    onPremiumUnlocked: () -> Unit = {},
    under18Restricted: Boolean = false
) {
    if (under18Restricted) {
        // DPDP: Premium purchase needs a parent or guardian's
        // consent for under-18 practitioners. Free practice is
        // complete; no purchase surface is shown.
        Column(
            Modifier.fillMaxSize().background(KriyaColors.Cream)
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(40.dp))
            Medallion(sizeDp = 160, breathing = true)
            Text(
                "Premium needs a guardian", fontFamily = KriyaFonts.Display,
                fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 18.dp)
            )
            Text(
                "For practitioners under 18, Premium and accounts need a parent or " +
                    "guardian's consent under India's DPDP Act. Your free practice is " +
                    "complete — every daily sitting, the Foundations path, and your diary " +
                    "are yours. When a guardian is with you, they can help you open Premium.",
                fontSize = 15.sp, color = KriyaColors.BodyBrown,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
            )
            Spacer(Modifier.height(24.dp))
            GoldPrimaryButton("Back to practice") { onBack() }
            Spacer(Modifier.height(24.dp))
        }
        return
    }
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
    // states (Purchasing/Pending) so Play prices never flicker away.
    var lastProducts by remember { mutableStateOf<List<PaywallProduct>>(emptyList()) }
    LaunchedEffect(billingState) {
        if (billingState is BillingState.Ready) lastProducts = billingState.products
    }
    val products: List<PaywallProduct> = when (billingState) {
        is BillingState.Ready -> billingState.products
        else -> lastProducts
    }
    val selected = products.firstOrNull { it.productId == selectedProductId }
        ?: products.firstOrNull()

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

        // Temple-door hero: Kriyaba at the peak of the breath, framed as
        // an archway — the door Premium opens, never a gate on the free path.
        val archShape = RoundedCornerShape(
            topStart = 110.dp, topEnd = 110.dp, bottomStart = 18.dp, bottomEnd = 18.dp
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.art_babaji_hero),
                contentDescription = "Kriyaba, seated in meditation at the peak of the breath",
                modifier = Modifier
                    .size(width = 190.dp, height = 190.dp)
                    .clip(archShape)
                    .border(2.dp, KriyaColors.GoldIcon, archShape),
                contentScale = ContentScale.Crop
            )
        }
        Text(
            "Walk the full path",
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        )
        Text(
            "Kriya Breathing Premium — depth for the path you already walk.",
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
            BenefitArtStrip()
            FeatureList()

            Spacer(Modifier.height(20.dp))

            // Time-boxed connecting state (v0.6.1): Play connection can
            // stall (e.g. products not yet live) — never an endless
            // spinner. After 10 s the screen shows the honest
            // store-unavailable state with retry; Restore stays usable.
            var loadingTimedOut by remember { mutableStateOf(false) }
            LaunchedEffect(billingState) {
                if (billingState is BillingState.Loading) {
                    loadingTimedOut = false
                    kotlinx.coroutines.delay(10_000)
                    loadingTimedOut = true
                } else {
                    loadingTimedOut = false
                }
            }
            when (val state = billingState) {
                is BillingState.Loading -> if (loadingTimedOut) {
                    UnavailableSection(
                        reason = "Google Play is taking longer than usual to respond. " +
                            "Premium plans can't be shown right now — your free practice is unaffected.",
                        onRetry = { billingManager?.retry() }
                    )
                } else {
                    LoadingSection()
                }
                is BillingState.Unavailable -> UnavailableSection(
                    reason = state.reason,
                    onRetry = { billingManager?.retry() }
                )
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
                        selectedProductId = selected?.productId ?: selectedProductId,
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
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    if (selected != null) {
                        PurchaseButton(
                            selected = selected,
                            purchasing = state is BillingState.Purchasing,
                            onPurchase = {
                                if (activity != null) {
                                    billingManager?.launchPurchase(activity, selected.productId)
                                }
                            }
                        )
                    }
                }
            }

            // Restore is always reachable (A11) — including while the
            // store connection is stalled.
            androidx.compose.material3.OutlinedButton(
                onClick = { billingManager?.restorePurchases() },
                enabled = billingManager != null &&
                    billingState !is BillingState.Purchasing &&
                    (billingState !is BillingState.Loading || loadingTimedOut),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(top = 10.dp)
            ) {
                Text(
                    "Restore Purchases",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.Ochre
                )
            }
            Text(
                "Bought Premium on another phone? Restore with your Play account.",
                fontSize = 12.sp,
                color = KriyaColors.SecondaryBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }

        PauseInsteadOfCancelSection(
            onManage = { openUrl(context, EntitlementConfig.MANAGE_SUBSCRIPTIONS_URL) }
        )

        FinePrint(
            onPrivacy = { openUrl(context, EntitlementConfig.PRIVACY_URL) },
            onTerms = { openUrl(context, EntitlementConfig.TERMS_URL) },
            onSupport = { openUrl(context, EntitlementConfig.SUPPORT_URL) }
        )
        Spacer(Modifier.height(28.dp))
    }
}

// ---------------------------------------------------------------- sections

/** The three artwork worlds Premium deepens — shown, not just listed. */
@Composable
private fun BenefitArtStrip() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        listOf(
            R.drawable.art_babaji_hero to "Every kriya, guided",
            R.drawable.art_pose_satkriya to "Sat Kriya & levels",
            R.drawable.art_pose_antarnaad to "Antar Naad journeys"
        ).forEach { (res, label) ->
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(res),
                    contentDescription = label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, KriyaColors.GoldIcon, RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KriyaColors.BodyBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureList() {
    // v0.6.1 density fix: five short, scannable lines — icon + a few
    // words. The full feature truth stays in the app itself; the
    // paywall only needs the shape of the offer.
    val features = listOf(
        "Learn Stages 2–4 — the full curriculum",
        "Every guided kriya — Sat Kriya, Breath of Fire & more",
        "Full Antar Naad journeys (to 31 min)",
        "All 8 Talks, with transcripts",
        "Hindi voice · Sacred Calendar · unlimited routines"
    )
    Column(Modifier.padding(top = 16.dp)) {
        features.forEach { line ->
            Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(KriyaIcons.Spark, contentDescription = null, tint = KriyaColors.GoldIcon, modifier = Modifier.size(15.dp))
                Text(line, fontSize = 15.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(start = 8.dp))
            }
        }
        // Free forever as a compact pill row, not a paragraph (A12:
        // free vs paid stays explicit).
        Text(
            "FREE FOREVER",
            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KriyaColors.Ochre,
            modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
        )
        KriyaChipFlow {
            listOf(
                "Sit in Silence", "Hong-Sau", "8 Stroke", "Sitali",
                "Daily quote", "Diary", "Learn Stage 1", "Sit Together"
            ).forEach { label ->
                Text(
                    label, fontSize = 12.sp, color = KriyaColors.BodyBrown,
                    maxLines = 1, softWrap = false,
                    modifier = Modifier
                        .background(KriyaColors.PaleCream, RoundedCornerShape(14.dp))
                        .border(1.dp, KriyaColors.Taupe, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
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
    val borderColor = if (selected) KriyaColors.GoldIcon else KriyaColors.OutlineStrong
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
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = KriyaColors.OnGold,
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
            contentColor = KriyaColors.OnGold,
            disabledContainerColor = KriyaColors.Taupe,
            disabledContentColor = KriyaColors.BodyBrown
        ),
        shape = RoundedCornerShape(27.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
    ) {
        if (purchasing) {
            CircularProgressIndicator(
                color = KriyaColors.OnGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(10.dp))
        }
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
    if (selected.kind == PlanKind.ANNUAL && selected.trialNote != null) {
        Text(
            "7 days free — cancel before day 8 and you pay nothing.",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.Ochre,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )
    }
}

@Composable
private fun LoadingSection() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = KriyaColors.GoldIcon)
        Text(
            "Connecting to Google Play…",
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
private fun UnavailableSection(reason: String, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(16.dp))
            .padding(18.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Text(
            "Premium plans could not be loaded",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = KriyaColors.HeadingBrown
        )
        Text(
            reason.ifBlank {
                "Google Play did not return the Premium plans just now."
            },
            fontSize = 14.sp,
            color = KriyaColors.BodyBrown,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "Your free practice works as always meanwhile.",
            fontSize = 13.sp,
            color = KriyaColors.SecondaryBrown,
            modifier = Modifier.padding(top = 8.dp)
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = KriyaColors.GoldEnd,
                contentColor = KriyaColors.OnGold
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(top = 12.dp)
        ) {
            Text("Try again", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ErrorSection(message: String, retryable: Boolean, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(16.dp))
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
                    contentColor = KriyaColors.OnGold
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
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
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(16.dp))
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
            .border(1.dp, KriyaColors.GoldIcon, RoundedCornerShape(16.dp))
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
                contentColor = KriyaColors.OnGold
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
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
    // v0.6.1 density fix: one line + action; the explanation lives
    // behind the tap, not on the screen by default.
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .background(KriyaColors.PaleCream, RoundedCornerShape(16.dp))
            .border(1.dp, KriyaColors.OutlineStrong, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }
                .semantics { contentDescription = "Pause instead of cancelling — show how" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Need a break? Pause for 1–3 months in Play instead of cancelling.",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = KriyaColors.HeadingBrown,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (expanded) "Hide" else "How",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column {
                Text(
                    "Billing stops while paused, and your practice history stays on this phone. " +
                        "Play Store → your profile → Payments & subscriptions → Kriya Breathing → Pause.",
                    fontSize = 13.sp,
                    color = KriyaColors.BodyBrown,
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
    }
}

@Composable
private fun FinePrint(onPrivacy: () -> Unit, onTerms: () -> Unit, onSupport: () -> Unit) {
    // v0.6.1 density fix with the A12 compliance floor intact: the
    // required facts (auto-renew, trial + eligibility + conversion,
    // cancel path, one-time lifetime terms) stay on-screen as four
    // short lines; only the elaboration moves behind "Subscription
    // terms", with the full text preserved there and in Terms of Use.
    var termsOpen by remember { mutableStateOf(false) }
    Column(Modifier.padding(top = 16.dp)) {
        listOf(
            "Renews automatically until cancelled. Cancel anytime in Google Play.",
            "Annual plan: 7-day free trial for new subscribers, then the annual price.",
            "Cancelling returns you to the free tier — untouched.",
            "Founding Lifetime: one payment, first ${BillingProducts.FOUNDING_CAP} members. Never renews."
        ).forEach { line ->
            Row(Modifier.padding(top = 5.dp)) {
                Text("·", fontSize = 12.sp, color = KriyaColors.Ochre, fontWeight = FontWeight.Bold)
                Text(
                    line, fontSize = 12.sp, color = KriyaColors.SecondaryBrown,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        TextButton(onClick = { termsOpen = !termsOpen }, modifier = Modifier.padding(top = 4.dp)) {
            Text(
                if (termsOpen) "Hide subscription terms" else "Subscription terms",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = termsOpen) {
            Text(
                "Subscriptions renew automatically through Google Play until cancelled. " +
                    "The 7-day free trial on the annual plan is for new subscribers; " +
                    "Google Play confirms your eligibility and shows the price that " +
                    "applies to you before you confirm. If you are eligible, the trial " +
                    "converts to the annual price unless you cancel before it ends; " +
                    "if you are not, the annual price applies from day one. Cancelling " +
                    "returns you to the full free tier, untouched. Prices are set by " +
                    "Google Play for your country. Founding Lifetime is a one-time " +
                    "purchase offered to our first ${BillingProducts.FOUNDING_CAP} " +
                    "members — when the seats are taken, the plan retires. It is not " +
                    "a subscription and never renews. Kriya Breathing has no required " +
                    "accounts and no ads — sign-in is optional, and your diary and " +
                    "practice data stay on this device.",
                fontSize = 12.sp,
                color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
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
            Text(
                "·",
                fontSize = 13.sp,
                color = KriyaColors.SecondaryBrown,
                modifier = Modifier.padding(top = 12.dp)
            )
            TextButton(onClick = onSupport) {
                Text("Support", fontSize = 13.sp, color = KriyaColors.Ochre)
            }
        }
    }
}

@Composable
private fun rememberBillingState(billingManager: BillingManager?): BillingState {
    if (billingManager == null) {
        return BillingState.Unavailable(
            "Google Play billing is not connected in this build, so Premium " +
                "plans cannot be shown. Your free sitting is unaffected."
        )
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
