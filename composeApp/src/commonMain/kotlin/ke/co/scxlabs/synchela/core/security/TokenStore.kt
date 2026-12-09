package ke.co.scxlabs.synchela.core.security

/**
 * Where the long-lived mobile token lives. It is a password equivalent, so each platform uses
 * its own hardware-backed store: the Android Keystore and the iOS Keychain. Reads are
 * synchronous and cached, because every request needs one.
 */
interface TokenStore {
    fun current(): String?
    fun save(token: String)
    fun clear()
}
