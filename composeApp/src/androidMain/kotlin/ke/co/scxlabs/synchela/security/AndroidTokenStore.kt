package ke.co.scxlabs.synchela.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import ke.co.scxlabs.synchela.core.security.TokenStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The mobile token, encrypted with a key that never leaves the Android Keystore. The
 * ciphertext sits in ordinary preferences, which is fine: without the hardware-held key it is
 * nothing. This is deliberately not EncryptedSharedPreferences, which AndroidX has deprecated.
 */
class AndroidTokenStore(context: Context) : TokenStore {

    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Decryption is cheap but not free, and every request needs the token. */
    @Volatile
    private var cached: String? = null

    override fun current(): String? {
        cached?.let { return it }
        val stored = prefs.getString(KEY_TOKEN, null) ?: return null
        val decrypted = runCatching { decrypt(stored) }.getOrNull()
        if (decrypted == null) {
            // The key was invalidated (restored device, screen lock removed). The token is
            // unrecoverable, so clear it and make the person sign in again.
            clear()
            return null
        }
        cached = decrypted
        return decrypted
    }

    override fun save(token: String) {
        prefs.edit().putString(KEY_TOKEN, encrypt(token)).apply()
        cached = token
    }

    override fun clear() {
        prefs.edit().remove(KEY_TOKEN).apply()
        cached = null
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return "${base64(cipher.iv)}:${base64(body)}"
    }

    private fun decrypt(stored: String): String {
        val (ivPart, bodyPart) = stored.split(":", limit = 2).let { it[0] to it[1] }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, unBase64(ivPart)))
        return cipher.doFinal(unBase64(bodyPart)).toString(Charsets.UTF_8)
    }

    private fun secretKey(): SecretKey {
        val keystore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keystore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun base64(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun unBase64(text: String) = Base64.decode(text, Base64.NO_WRAP)

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "synchela.session"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val FILE = "synchela.secure"
        const val KEY_TOKEN = "mobile_token"
    }
}
