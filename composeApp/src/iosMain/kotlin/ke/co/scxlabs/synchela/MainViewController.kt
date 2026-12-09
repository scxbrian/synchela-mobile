package ke.co.scxlabs.synchela

import androidx.compose.ui.window.ComposeUIViewController
import ke.co.scxlabs.synchela.di.initKoin
import platform.Foundation.NSBundle

/**
 * The entry point Swift calls. Koin is started in `configure`, which runs once per controller,
 * before the first composition.
 */
fun MainViewController() = ComposeUIViewController(
    configure = { initKoin(apiBase = apiBaseFromBundle()) },
) {
    App()
}

/**
 * The server address comes from Info.plist (key `ApiBase`), so the Debug and Release Xcode
 * configurations can point at different servers without a code change — the same split the
 * Android build gets from buildConfigField.
 */
private fun apiBaseFromBundle(): String =
    (NSBundle.mainBundle.objectForInfoDictionaryKey("ApiBase") as? String)?.takeIf { it.isNotBlank() }
        ?: "https://CHANGE-ME.ts.net"
