package ke.co.scxlabs.synchela.core.security

/**
 * The App PIN as this phone keeps it: a salted, slow hash in the app's private storage, so
 * the lock opens without signal. The server keeps its own copy (POST /auth/pin/set) and is
 * asked when this one disagrees, which covers a PIN changed on another device.
 */
interface PinVault {
    /** False where the platform has no vault yet (iOS for now): the lock options are hidden. */
    val supported: Boolean
    fun isSet(): Boolean
    fun length(): Int
    fun set(pin: String)
    fun matches(pin: String): Boolean
    fun clear()
}
