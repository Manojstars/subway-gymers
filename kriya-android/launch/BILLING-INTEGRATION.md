# Billing Integration — Kriya Breathing v0.3.0 (parent handoff)

Monetization slice deliverables. This slice did **not** edit
`app/build.gradle.kts`, `AndroidManifest.xml`, `MainActivity.kt`,
`data/Prefs.kt`, or `data/Techniques.kt` (PremiumGate). The parent adds
the two build lines below and swaps one route.

## 1. Exact build changes for the parent

### `app/build.gradle.kts` — add to `dependencies {}`

```kotlin
implementation("com.android.billingclient:billing-ktx:7.1.1")
```

The code uses only the core Billing 7 API (callbacks, no ktx
extensions), so `com.android.billingclient:billing:7.1.1` also
compiles; `-ktx` is recommended for future coroutine helpers.

### `app/src/main/AndroidManifest.xml` — add inside `<manifest>`

```xml
<uses-permission android:name="com.android.vending.BILLING" />
```

(The Billing AAR also merges this permission itself; declaring it
explicitly keeps the merged manifest auditable for the Data Safety /
release review.)

**INTERNET permission:** not required for Play Billing alone (it talks
to the Play Store service over IPC). Add
`android.permission.INTERNET` only in the release that enables the
cotax entitlement mirror (`EntitlementConfig.COTAX_ENTITLEMENT_URL`),
and update Data Safety in the same release (see DATA-SAFETY-DRAFT.md).

## 2. Parent wiring (MainActivity, ~6 lines)

```kotlin
// In onCreate, BEFORE setContent { }:
PremiumAccess.syncPremiumGate(this)   // cached entitlement -> PremiumGate

// Create once (field or remember at app root), then:
val billingManager = BillingManager(this)
PremiumAccess.bind(billingManager.entitlement, lifecycleScope)
billingManager.start()                // connects, fetches products, auto-restores

// Swap the paywall route:
is Screen.Paywall -> PaywallV020Screen(
    onBack = { screen = Screen.Home },
    billingManager = billingManager
)

// In onDestroy:
billingManager.endConnection()
```

`PremiumGate.premiumUnlocked` is then driven entirely by real
entitlement; every existing `PremiumGate.isLocked(...)` call site
keeps working unchanged.

Optional, when the UI slice lands the Sat Kriya taste:
`PremiumAccess.canStartTechnique(context, techniqueId)` gates session
starts (taste included); call
`PremiumAccess.markSatKriyaTasteUsed(context)` when the taste session
actually starts.

## 3. API surface

### `billing/BillingManager.kt`
| Member | Purpose |
|---|---|
| `BillingManager(context)` | Process-wide instance; owns `EntitlementManager` |
| `start()` | Connect, query products, auto-restore purchases. Idempotent |
| `retry()` | Reset reconnect counter and `start()` again |
| `endConnection()` | Release the client (call from onDestroy) |
| `launchPurchase(activity, productId)` | Opens the Play sheet; errors honestly if product unfetched |
| `restorePurchases()` | Re-query Play, re-acknowledge, re-derive entitlement, notice in state |
| `state: StateFlow<BillingState>` | Loading / Ready(products, entitlement, notice) / Unavailable / Error / Purchasing / Pending / Success |
| `entitlement: StateFlow<Entitlement>` | Live entitlement |
| `entitlementManager` | Direct access (server-token application) |

### `billing/EntitlementManager.kt`
- `EntitlementCache` — synchronous cache in SharedPreferences file
  **`entitlement_cache`** (separate from `kriya_prefs`): `read/write`,
  server-token storage, Sat Kriya taste flag.
- `EntitlementManager.refreshFromPurchases(List<Purchase>)` — derives
  ACTIVE / CANCELLED_ACTIVE / PENDING_PAYMENT / FREE.
- `EntitlementManager.applyServerToken(token)` — verifies + applies a
  cotax token; the **only** path that can set GRACE_PERIOD /
  ACCOUNT_HOLD / PAUSED (Play's on-device API cannot see them).
- `EntitlementTokenVerifier.verify(token)` — JWT-shaped ES256 token:
  structure + expiry + 72h max-age always; signature verified once
  `EntitlementConfig.ENTITLEMENT_PUBLIC_KEY_BASE64` is filled.

### `billing/PremiumAccess.kt` (adapter — PremiumGate untouched)
- `isPremium(context): Boolean` — sync cache read.
- `syncPremiumGate(context)` / `bind(flow, scope)` — drive PremiumGate.
- `FREE_TECHNIQUE_IDS`, `AlwaysFree`, `PremiumFeature`,
  `techniqueRequiresPremium`, `featureRequiresPremium`.
- Taste: `canUseSatKriyaTaste`, `markSatKriyaTasteUsed`,
  `canStartTechnique`.

### `billing/EntitlementGate.kt`
- `EntitlementGate(isPremium, featureName, onPaywall) { content }` —
  premium content or the default `PremiumLockCard` invitation.
- `rememberIsPremium(flow)`, `PremiumChip`.

### `ui/PaywallV020.kt`
- `PaywallV020Screen(onBack, billingManager = null, onPremiumUnlocked = {})`
  — with a null manager it renders the honest pre-launch state, so the
  route can be swapped before billing is wired.

### `billing/EntitlementConfig.kt`
- `COTAX_ENTITLEMENT_URL = ""` (mirror off), 
  `ENTITLEMENT_PUBLIC_KEY_BASE64 = ""` (local-trust mode),
  `TOKEN_MAX_AGE_HOURS = 72`, `PRIVACY_URL` / `TERMS_URL`
  (placeholders — confirm before submission),
  `MANAGE_SUBSCRIPTIONS_URL`, `UNAVAILABLE_COPY`.

## 4. Product setup table (Play Console — 🔑 MANU-ONLY, see RELEASE-CHECKLIST.md)

| Product ID | Type | Base plan / price | Offer |
|---|---|---|---|
| `premium_annual` | Subscription | `annual` — ₹1,999/year (US $49.99) | `trial-7d` free trial, 7 days, new subscribers only |
| `premium_monthly` | Subscription | `monthly` — ₹299/month (US $7.99) | none |
| `founding_lifetime` | One-time (in-app) | ₹4,999 (US $99), non-consumable | none; deactivate after 500 sales or 90 days |

Reserved for later: `patron_monthly` (₹499/mo), `gift_annual` (₹1,999).

## 5. AAB verification (parent runs)

Nothing in this slice assumes APK-only distribution; billing requires
Play distribution to function, so verify via bundle + internal track:

```bash
cd ~/workspace/kriya-breathing-android
./gradlew :app:bundleRelease
# 1. AAB exists and is signed with the upload key (Play App Signing re-signs for distribution)
ls -lh app/build/outputs/bundle/release/
# 2. Merged manifest carries the BILLING permission
./gradlew :app:processReleaseMainManifest
grep -i "vending.BILLING" app/build/intermediates/merged_manifests/release/AndroidManifest.xml
# 3. (Optional) generate installable APKs locally with bundletool and install on a device
bundletool build-apks --bundle=app/build/outputs/bundle/release/app-release.aab \
  --output=/tmp/kriya.apks --ks=<upload-keystore> --ks-key-alias=<alias>
bundletool install-apks --apks=/tmp/kriya.apks
# 4. Upload the AAB to the Internal testing track and install from Play —
#    the only environment where purchase flows complete end-to-end.
```

Billing test matrix (internal track + licence testers):
1. Fresh install → paywall shows Play prices, annual pre-selected.
2. Buy annual with test card → trial starts, Premium unlocks, kill +
   relaunch → still Premium (auto-restore).
3. Restore Purchases on a second device, same Play account → Premium.
4. Buy lifetime → acknowledged, not consumed; reinstall → Restore
   brings it back.
5. Cancel in Play → app shows CANCELLED_ACTIVE copy, Premium until
   period end.
6. Products deactivated in Console → paywall shows
   "Premium activates at Play launch" (pre-launch path).
7. Airplane mode at launch → Error with retry; cached Premium still
   honoured offline.

## 6. Compile notes & risks

- **Billing 7.0+ callback shape:** `queryProductDetailsAsync` delivers
  `(BillingResult, QueryProductDetailsResult)`; the code uses
  `result.productDetailsList`. If the parent pins Billing 6.x instead,
  that one lambda changes to `(BillingResult, List<ProductDetails>)`.
  Pin 7.1.1 as documented and no change is needed.
- **`enablePendingPurchases(PendingPurchasesParams)`** is the Billing
  7 form (the no-arg form was removed). One-time pending payments are
  enabled; prepaid plans are not (we sell none).
- **Offer selection:** for `premium_annual` the code picks the offer
  containing a zero-price phase (the trial) and passes its
  `offerToken`. If Play Console ends up with multiple annual offers,
  review `BillingManager.chooseOfferToken`.
- **Grace/hold/pause are server-only truths.** On-device, a
  grace-period subscription still reads as PURCHASED, so local mode
  keeps Premium on (correct) but cannot show the fix-payment prompt.
  The cotax mirror + RTDN (server slice) closes this; until then the
  paywall's pause/manage copy points users at Play, which does show
  the true state.
- **Founding cap is not enforceable in Play alone.** Play has no
  sales-count cap for one-time products. Enforcement = Manu deactivates
  `founding_lifetime` at 500 sales / 90 days (checklist item), or the
  cotax counter later. Paywall copy says "first 500 members" and
  "when the seats are taken, this plan retires" — honest under manual
  enforcement.
- **Acknowledgement:** purchases are acknowledged on receipt and
  re-acknowledged on every restore; Play auto-refunds after 3 days
  unacknowledged, so the retry-on-restore path covers transient
  failures. Lifetime is never consumed.
- **PremiumGate flash:** if `syncPremiumGate` is skipped, a paying
  user could see locked UI until `BillingManager.start()` finishes
  its first query. The pre-composition sync in §2 prevents this.
- **No fallback prices (changed 13 Dec 2026).** The paywall shows
  prices, periods and trial terms **only** from Play
  ProductDetails. Until Play responds (or if products are not yet
  active), the paywall shows an honest loading / "Premium plans
  could not be loaded" state with Retry, and the free app remains
  fully usable. The purchase button exists only in `Ready` state
  with Play-fetched products. Rationale: hardcoded reference prices
  risk a bait-price mismatch against Play's localised price
  (store-billing honesty rule).
- **Privacy/Data Safety:** v1 (local-only) declares no data
  collected. Enabling the cotax mirror sends purchase tokens to our
  server and changes the declaration — DATA-SAFETY-DRAFT.md has both
  variants; update Play Console in the same release.
- **PQC:** the mirror endpoint must terminate at Caddy (X25519MLKEM768
  hybrid TLS 1.3) per the standing rule; noted in EntitlementConfig.
