package com.kriyabreathing.app.billing

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.android.billingclient.api.Purchase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/**
 * Synchronous on-device entitlement cache (own SharedPreferences file
 * "entitlement_cache" — deliberately separate from data/Prefs so the
 * billing slice never edits practice data).
 *
 * Synchronous reads matter: [PremiumAccess.isPremium] must answer
 * before first composition so PremiumGate never flashes locked content
 * at a paying user. Writes use apply() (async disk, immediate memory).
 *
 * Entitlement flags and the product id are not secrets. The signed
 * server token (a bearer credential for Premium, <=72h lived) is
 * stored only as AES-256-GCM ciphertext under an Android Keystore
 * key (see [TokenVault]) — never in plaintext preferences.
 */
object EntitlementCache {
    private const val FILE = "entitlement_cache"

    private const val K_RECORD_ENC = "entitlement_record_enc"
    // Legacy plaintext keys (pre-audit builds): never honoured again.
    private const val K_LEGACY_IS_PREMIUM = "is_premium"
    private const val K_SERVER_TOKEN = "server_token"
    private const val K_SAT_KRIYA_TASTE_USED = "sat_kriya_taste_used"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun read(context: Context): Entitlement {
        val p = prefs(context)
        // Fail closed: only a Keystore-encrypted record counts.
        val stored = p.getString(K_RECORD_ENC, null)
        if (stored == null) {
            if (p.contains(K_LEGACY_IS_PREMIUM)) clearLegacy(p)
            return Entitlement.FREE.copy(source = EntitlementSource.CACHE)
        }
        val plain = TokenVault.decrypt(stored)
            ?: return Entitlement.FREE.copy(source = EntitlementSource.CACHE)
        val json = runCatching { JSONObject(plain) }.getOrNull()
            ?: return Entitlement.FREE.copy(source = EntitlementSource.CACHE)
        val entitlement = Entitlement(
            isPremium = json.optBoolean("is_premium", false),
            status = runCatching {
                EntitlementStatus.valueOf(
                    json.optString("status", EntitlementStatus.FREE.name)
                )
            }.getOrDefault(EntitlementStatus.FREE),
            productId = json.optString("product_id").ifBlank { null },
            source = EntitlementSource.CACHE,
            expiresAtMillis = json.optLong("expires_at_millis", 0L).takeIf { it > 0L },
            autoRenewing = json.optBoolean("auto_renewing", false),
            updatedAtMillis = json.optLong("updated_at_millis", 0L)
        )
        // A cached server entitlement past its expiry no longer counts;
        // the next Play query will re-derive truth. Local Play-derived
        // entitlements carry no expiry and stay until Play says otherwise.
        val expiresAt = entitlement.expiresAtMillis
        val expired = expiresAt != null && expiresAt <= System.currentTimeMillis() &&
            json.optString("origin") == EntitlementSource.SERVER_TOKEN.name
        if (expired) return Entitlement.FREE.copy(source = EntitlementSource.CACHE)
        return entitlement
    }

    fun write(context: Context, entitlement: Entitlement) {
        val json = JSONObject()
            .put("is_premium", entitlement.isPremium)
            .put("status", entitlement.status.name)
            .put("product_id", entitlement.productId ?: "")
            .put("origin", entitlement.source.name)
            .put("expires_at_millis", entitlement.expiresAtMillis ?: 0L)
            .put("auto_renewing", entitlement.autoRenewing)
            .put("updated_at_millis", entitlement.updatedAtMillis)
        val stored = TokenVault.encrypt(json.toString())
        // If encryption is unavailable, store nothing — the cache
        // fails closed to FREE and Play re-derives on next start.
        prefs(context).edit().putString(K_RECORD_ENC, stored).apply()
    }

    private fun clearLegacy(p: SharedPreferences) {
        p.edit()
            .remove(K_LEGACY_IS_PREMIUM)
            .remove("status").remove("product_id").remove("source")
            .remove("expires_at_millis").remove("auto_renewing")
            .remove("updated_at_millis")
            .apply()
    }

    fun readServerToken(context: Context): String? {
        val stored = prefs(context).getString(K_SERVER_TOKEN, null) ?: return null
        // Only TokenVault ciphertext is honoured. Anything else (e.g. a
        // legacy plaintext value) is treated as absent and cleared.
        val plain = TokenVault.decrypt(stored)
        if (plain == null) writeServerToken(context, null)
        return plain
    }

    fun writeServerToken(context: Context, token: String?) {
        val stored = token?.let { TokenVault.encrypt(it) }
        prefs(context).edit().putString(K_SERVER_TOKEN, stored).apply()
    }

    // --- Debug-build reviewer preview (release-inert) ----------------
    // Storage only; PremiumAccess honours this solely when
    // BuildConfig.DEBUG is true, so release builds ignore it entirely.

    private const val K_DEBUG_PREVIEW = "debug_premium_preview"

    fun debugPreview(context: Context): Boolean =
        prefs(context).getBoolean(K_DEBUG_PREVIEW, false)

    fun setDebugPreview(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(K_DEBUG_PREVIEW, on).apply()
    }

    // --- First-Sat-Kriya taste (Judge 3 trial design) ----------------
    // One free taste session of Sat Kriya for non-premium users. The UI
    // slice owns the taste flag flow; these accessors are the storage.

    fun satKriyaTasteUsed(context: Context): Boolean =
        prefs(context).getBoolean(K_SAT_KRIYA_TASTE_USED, false)

    fun markSatKriyaTasteUsed(context: Context) {
        prefs(context).edit().putBoolean(K_SAT_KRIYA_TASTE_USED, true).apply()
    }
}

/** Claims carried by a cotax-signed entitlement token (JWT-shaped). */
data class EntitlementTokenClaims(
    val tier: String,            // "premium" | "free"
    val status: EntitlementStatus,
    val productId: String?,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long
)

/**
 * Verifies JWT-shaped entitlement tokens: base64url(header).base64url(payload).base64url(signature).
 *
 * Payload claims (server slice must mint exactly these):
 *   tier (string), status (EntitlementStatus name), productId (string?),
 *   iat (epoch seconds), exp (epoch seconds).
 *
 * Signature: ES256 (ECDSA P-256 + SHA-256, JOSE raw R||S encoding).
 * When [EntitlementConfig.ENTITLEMENT_PUBLIC_KEY_BASE64] is empty the
 * app is in local-trust mode: structure + expiry + max-age are checked
 * and the signature is skipped. That mode must never be combined with
 * a live [EntitlementConfig.COTAX_ENTITLEMENT_URL].
 */
object EntitlementTokenVerifier {

    fun verify(token: String, nowMillis: Long = System.currentTimeMillis()): EntitlementTokenClaims? {
        val parts = token.split(".")
        if (parts.size != 3) return null
        val payloadJson = runCatching {
            String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
        }.getOrNull() ?: return null
        val payload = runCatching { JSONObject(payloadJson) }.getOrNull() ?: return null

        val expSec = payload.optLong("exp", 0L)
        val iatSec = payload.optLong("iat", 0L)
        if (expSec <= 0L) return null
        val expiresAt = expSec * 1000L
        val issuedAt = iatSec * 1000L
        if (expiresAt <= nowMillis) return null
        val maxAgeMillis = EntitlementConfig.TOKEN_MAX_AGE_HOURS * 60L * 60L * 1000L
        if (issuedAt > 0L && nowMillis - issuedAt > maxAgeMillis) return null

        // Fail closed: a live mirror URL without a pinned public key
        // must never accept tokens on structure alone.
        if (!signatureAcceptable(
                EntitlementConfig.COTAX_ENTITLEMENT_URL,
                EntitlementConfig.ENTITLEMENT_PUBLIC_KEY_BASE64
            )
        ) return null
        if (EntitlementConfig.ENTITLEMENT_PUBLIC_KEY_BASE64.isNotEmpty()) {
            if (!verifySignature(parts[0], parts[1], parts[2])) return null
        }

        val status = runCatching {
            EntitlementStatus.valueOf(payload.optString("status", EntitlementStatus.FREE.name))
        }.getOrDefault(EntitlementStatus.FREE)
        return EntitlementTokenClaims(
            tier = payload.optString("tier", "free"),
            status = status,
            productId = payload.optString("productId").takeIf { it.isNotEmpty() },
            issuedAtMillis = issuedAt,
            expiresAtMillis = expiresAt
        )
    }

    /**
     * True when token verification may proceed: either the mirror is
     * off (no URL — tokens are never applied in that state), or a
     * public key is pinned so signatures are actually checked.
     */
    fun signatureAcceptable(mirrorUrl: String, publicKeyBase64: String): Boolean =
        mirrorUrl.isEmpty() || publicKeyBase64.isNotEmpty()

    private fun verifySignature(headerB64: String, payloadB64: String, signatureB64: String): Boolean =
        runCatching {
            val keyBytes = Base64.decode(
                EntitlementConfig.ENTITLEMENT_PUBLIC_KEY_BASE64, Base64.DEFAULT
            )
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(keyBytes))
            val rawSignature = Base64.decode(signatureB64, Base64.URL_SAFE or Base64.NO_WRAP)
            val derSignature = joseToDer(rawSignature) ?: return false
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update("$headerB64.$payloadB64".toByteArray(Charsets.US_ASCII))
            verifier.verify(derSignature)
        }.getOrDefault(false)

    /** Converts a JOSE raw R||S ECDSA signature to ASN.1 DER for java.security. */
    private fun joseToDer(raw: ByteArray): ByteArray? {
        if (raw.isEmpty() || raw.size % 2 != 0) return null
        val half = raw.size / 2
        fun derInteger(bytes: ByteArray): ByteArray {
            var start = 0
            while (start < bytes.size - 1 && bytes[start] == 0.toByte()) start++
            val trimmed = bytes.copyOfRange(start, bytes.size)
            val needsPad = trimmed.isNotEmpty() && (trimmed[0].toInt() and 0x80) != 0
            val body = if (needsPad) byteArrayOf(0) + trimmed else trimmed
            return byteArrayOf(0x02, body.size.toByte()) + body
        }
        val r = derInteger(raw.copyOfRange(0, half))
        val s = derInteger(raw.copyOfRange(half, raw.size))
        val seqBody = r + s
        if (seqBody.size > 127) return null // P-256 signatures are always short-form
        return byteArrayOf(0x30, seqBody.size.toByte()) + seqBody
    }
}

/**
 * Owns entitlement truth on-device: derives it from Play purchases,
 * applies server tokens when the cotax mirror is on, persists to
 * [EntitlementCache], and publishes a [StateFlow] the UI and
 * [PremiumAccess] bind to.
 *
 * Grace/pause honesty: Play Billing's on-device API cannot see grace
 * period, account hold, or pause — those states exist only in the
 * Play Developer API (subscriptionsv2) and RTDN. They therefore arrive
 * exclusively via server tokens ([applyServerToken]). In local mode a
 * cancelled-but-paid subscription still appears as a PURCHASED purchase
 * with isAutoRenewing=false, mapped to CANCELLED_ACTIVE (still
 * Premium); when the paid period ends Play stops returning the
 * purchase and entitlement falls back to FREE. That is correct, if
 * less precise than the server view.
 */
class EntitlementManager(private val context: Context) {

    private val _entitlement = MutableStateFlow(EntitlementCache.read(context))
    val entitlement: StateFlow<Entitlement> = _entitlement.asStateFlow()

    /** Re-derives entitlement from the full set of Play purchases. */
    fun refreshFromPurchases(purchases: List<Purchase>) {
        val now = System.currentTimeMillis()
        val premiumPurchases = purchases.filter { purchase ->
            purchase.products.any { it in BillingProducts.ALL_PREMIUM_IDS }
        }
        val purchased = premiumPurchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        val pending = premiumPurchases.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PENDING
        }
        val derived = when {
            purchased != null -> {
                val productId = purchased.products.firstOrNull {
                    it in BillingProducts.ALL_PREMIUM_IDS
                }
                val isLifetime = productId in BillingProducts.NON_CONSUMABLE_IDS
                Entitlement(
                    isPremium = true,
                    status = if (isLifetime || purchased.isAutoRenewing) {
                        EntitlementStatus.ACTIVE
                    } else {
                        EntitlementStatus.CANCELLED_ACTIVE
                    },
                    productId = productId,
                    source = EntitlementSource.PLAY_LOCAL,
                    autoRenewing = purchased.isAutoRenewing,
                    updatedAtMillis = now
                )
            }
            pending != null -> Entitlement(
                isPremium = false,
                status = EntitlementStatus.PENDING_PAYMENT,
                productId = pending.products.firstOrNull {
                    it in BillingProducts.ALL_PREMIUM_IDS
                },
                source = EntitlementSource.PLAY_LOCAL,
                updatedAtMillis = now
            )
            else -> Entitlement.FREE.copy(
                source = EntitlementSource.PLAY_LOCAL,
                updatedAtMillis = now
            )
        }
        publish(derived)
    }

    /**
     * Applies a cotax-signed token. Returns true when the token was
     * valid and applied. Server status wins over the local derivation
     * because only the server can see grace/hold/pause/expiry.
     */
    fun applyServerToken(token: String): Boolean {
        val claims = EntitlementTokenVerifier.verify(token) ?: return false
        val isPremium = claims.tier == "premium" && when (claims.status) {
            EntitlementStatus.ACTIVE,
            EntitlementStatus.CANCELLED_ACTIVE,
            EntitlementStatus.GRACE_PERIOD -> true
            else -> false
        }
        EntitlementCache.writeServerToken(context, token)
        publish(
            Entitlement(
                isPremium = isPremium,
                status = claims.status,
                productId = claims.productId,
                source = EntitlementSource.SERVER_TOKEN,
                expiresAtMillis = claims.expiresAtMillis,
                autoRenewing = claims.status == EntitlementStatus.ACTIVE,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return true
    }

    /** Re-applies the cached server token at launch, if still valid. */
    fun restoreCachedServerToken(): Boolean {
        if (EntitlementConfig.COTAX_ENTITLEMENT_URL.isEmpty()) return false
        val token = EntitlementCache.readServerToken(context) ?: return false
        return applyServerToken(token)
    }

    private fun publish(entitlement: Entitlement) {
        _entitlement.value = entitlement
        EntitlementCache.write(context, entitlement)
    }
}

/**
 * AES-256-GCM encryption for the server entitlement token, keyed by a
 * non-extractable Android Keystore key (same pattern as the diary).
 * Stored form: base64(iv || ciphertext). Any failure returns null —
 * callers treat an undecryptable token as absent, never as premium.
 */
object TokenVault {

    private const val KEY_ALIAS = "kriya_token_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    fun encrypt(plain: String): String? = runCatching {
        val cipher = javax.crypto.Cipher.getInstance(TRANSFORMATION)
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(iv + ct, Base64.NO_WRAP)
    }.getOrNull()

    fun decrypt(stored: String): String? = runCatching {
        val raw = Base64.decode(stored, Base64.NO_WRAP)
        if (raw.size <= IV_BYTES) return null
        val iv = raw.copyOfRange(0, IV_BYTES)
        val ct = raw.copyOfRange(IV_BYTES, raw.size)
        val cipher = javax.crypto.Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            javax.crypto.Cipher.DECRYPT_MODE, getOrCreateKey(),
            javax.crypto.spec.GCMParameterSpec(TAG_BITS, iv)
        )
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrNull()

    private fun getOrCreateKey(): javax.crypto.SecretKey {
        val keyStore = java.security.KeyStore.getInstance("AndroidKeyStore")
            .apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? java.security.KeyStore.SecretKeyEntry)
            ?.let { return it.secretKey }
        val generator = javax.crypto.KeyGenerator.getInstance(
            android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
        )
        val spec = android.security.keystore.KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                android.security.keystore.KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
