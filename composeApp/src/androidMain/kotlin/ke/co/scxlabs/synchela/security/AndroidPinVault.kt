package ke.co.scxlabs.synchela.security

import android.content.Context
import android.util.Base64
import ke.co.scxlabs.synchela.core.security.PinVault
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PBKDF2 with a random salt, in the app's private preferences. A 4-digit PIN can't resist a
 * determined attacker who already has the phone's files; what protects it is the app sandbox
 * plus the attempt limits in AppLock and on the server.
 */
class AndroidPinVault(context: Context) : PinVault {
    private val prefs = context.getSharedPreferences("synchela.lock", Context.MODE_PRIVATE)

    override val supported = true

    override fun isSet() = prefs.contains(KEY_HASH)

    override fun length() = prefs.getInt(KEY_LENGTH, 4)

    override fun set(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
            .putInt(KEY_LENGTH, pin.length)
            .apply()
    }

    override fun matches(pin: String): Boolean {
        val salt = prefs.getString(KEY_SALT, null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val stored = prefs.getString(KEY_HASH, null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        return MessageDigest.isEqual(stored, hash(pin, salt))
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, 60_000, 256))
            .encoded

    private companion object {
        const val KEY_SALT = "pin.salt"
        const val KEY_HASH = "pin.hash"
        const val KEY_LENGTH = "pin.length"
    }
}
