package com.kriyabreathing.app.billing

/**
 * Entitlement + storefront configuration.
 *
 * Everything here is a deliberate, reviewed constant — no secrets.
 * The cotax mirror and signed-token verification stay OFF until the
 * server slice lands; empty values below are the off switches, and the
 * app runs in local-trust mode (Play purchases on-device decide).
 */
object EntitlementConfig {

    /**
     * cotax entitlement mirror endpoint (server slice). Empty = mirror
     * disabled; entitlement comes from on-device Play purchases only.
     *
     * When enabled this MUST be an HTTPS URL terminated at Caddy so
     * TLS 1.3 negotiates the X25519MLKEM768 post-quantum hybrid
     * (standing PQC rule). Expected contract:
     *   POST { "purchaseToken": "...", "productId": "..." }
     *   200  { "token": "<signed entitlement token>" }
     * The server validates the token against the Play Developer API
     * (subscriptionsv2 / products:get), receives RTDN webhooks for
     * renewals/cancels/refunds/grace/hold, and returns a signed token.
     */
    const val COTAX_ENTITLEMENT_URL: String = ""

    /**
     * Base64 X.509 EC public key (P-256) for verifying server tokens
     * (ES256). Empty = local-trust mode: token structure and expiry are
     * checked, the signature is not. Fill this in the same release that
     * enables [COTAX_ENTITLEMENT_URL]; never ship one without the other.
     */
    const val ENTITLEMENT_PUBLIC_KEY_BASE64: String = ""

    /** Offline validity window for a server token (Focus Time pattern). */
    const val TOKEN_MAX_AGE_HOURS: Long = 72L

    /**
     * Storefront legal URLs — live pages published from
     * launch/privacy/index.html and launch/terms/index.html in the
     * subway-gymers repo (same Pages site as the Kriya Breathing web
     * app). Play requires a live privacy-policy URL; these return 200.
     */
    const val PRIVACY_URL: String =
        "https://manojstars.github.io/subway-gymers/kriya-breathing/privacy/"
    const val TERMS_URL: String =
        "https://manojstars.github.io/subway-gymers/kriya-breathing/terms/"

    /** Support + grievance contact (also published in the policies). */
    const val SUPPORT_EMAIL: String = "krishnaformanu@gmail.com"
    const val SUPPORT_URL: String = "mailto:$SUPPORT_EMAIL"

    /** Live support page (R17: real support page + email, in app + listing). */
    const val SUPPORT_PAGE_URL: String =
        "https://manojstars.github.io/subway-gymers/kriya-breathing/support/"

    /** Play subscription management (pause/cancel live here, in Play). */
    const val MANAGE_SUBSCRIPTIONS_URL: String =
        "https://play.google.com/store/account/subscriptions"

    /** Deep link to manage one specific subscription of this app. */
    fun manageSubscriptionUrl(productId: String, packageName: String): String =
        "$MANAGE_SUBSCRIPTIONS_URL?sku=$productId&package=$packageName"

    /**
     * User-facing copy when Play cannot supply the product catalogue
     * (offline, Play unavailable, or products not yet active). This is
     * a transient store state with a retry — never a launch promise.
     */
    const val UNAVAILABLE_COPY: String = "Premium plans could not be loaded"
}
