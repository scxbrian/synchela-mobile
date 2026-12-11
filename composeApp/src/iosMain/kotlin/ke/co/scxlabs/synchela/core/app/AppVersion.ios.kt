package ke.co.scxlabs.synchela.core.app

import platform.Foundation.NSBundle

actual val appVersion: String = run {
    val info = NSBundle.mainBundle.infoDictionary
    val name = info?.get("CFBundleShortVersionString") as? String ?: "?"
    val build = info?.get("CFBundleVersion") as? String ?: "?"
    "$name (build $build)"
}
