package ke.co.scxlabs.synchela.core.network

/**
 * Web pages the app sends people to. Paying happens on the web only (no app store fees), so
 * "See plans" opens the web app's Account page, where Plan & Billing lives.
 */
class AppLinks(private val webBase: String = WEB_BASE) {
    val plans: String get() = "${webBase.trimEnd('/')}/#account"

    companion object {
        const val WEB_BASE = "https://synchela.scxlabs.co.ke/app"
    }
}
