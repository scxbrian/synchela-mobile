package ke.co.scxlabs.synchela.core.security

/** What the phone can unlock with. Decides the toggle's label: "Face unlock", "Fingerprint" or "Biometrics". */
enum class BiometricKind { NONE, FACE, FINGERPRINT, BOTH }

sealed interface BiometricResult {
    data object Success : BiometricResult
    /** The person chose "Use PIN" or closed the prompt. */
    data object Cancelled : BiometricResult
    data class Failed(val message: String) : BiometricResult
}

/**
 * The system biometric check. Android always shows its own small sheet for this and apps may
 * not replace it; with face unlock the sheet closes by itself the moment the face matches.
 */
interface Biometrics {
    fun kind(): BiometricKind
    /** The sensor is there but nothing is enrolled: "add a fingerprint in Settings first". */
    fun needsEnrolment(): Boolean = false
    suspend fun authenticate(title: String, subtitle: String): BiometricResult
}
