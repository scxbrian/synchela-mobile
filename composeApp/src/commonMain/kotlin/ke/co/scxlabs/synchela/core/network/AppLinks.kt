package ke.co.scxlabs.synchela.core.network

/**
 * Web pages the app sends people to. Paying happens on the web only (no app store fees), so
 * "See plans" opens the web app's Account page, where Plan & Billing lives.
 *
 * The web app is served from the same origin as the API (its default `apiBase` is
 * "same-origin"), so its address is the API base without `/api`.
 */
class AppLinks(private val apiBase: String) {
    val plans: String get() = "${apiBase.trimEnd('/')}/#account"
}
