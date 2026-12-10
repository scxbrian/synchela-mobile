package ke.co.scxlabs.synchela.security

import ke.co.scxlabs.synchela.core.security.BiometricKind
import ke.co.scxlabs.synchela.core.security.BiometricResult
import ke.co.scxlabs.synchela.core.security.Biometrics
import ke.co.scxlabs.synchela.core.security.PinVault

/** Face ID and a Keychain-backed vault arrive with the iOS phase; until then the lock is hidden there. */
class IosBiometrics : Biometrics {
    override fun kind() = BiometricKind.NONE
    override suspend fun authenticate(title: String, subtitle: String): BiometricResult = BiometricResult.Failed("Not available yet.")
}

class IosPinVault : PinVault {
    override val supported = false
    override fun isSet() = false
    override fun length() = 4
    override fun set(pin: String) = Unit
    override fun matches(pin: String) = false
    override fun clear() = Unit
}

/** Google and Apple sign-in on iPhone arrive with the iOS build (AuthenticationServices). */
class IosSocialSignIn : ke.co.scxlabs.synchela.core.security.SocialSignIn {
    override val googleAvailable: Boolean = false
    override val appleAvailable: Boolean = false
    override suspend fun google() = ke.co.scxlabs.synchela.core.security.SocialResult.Failed("Coming to iPhone soon.")
    override suspend fun apple() = ke.co.scxlabs.synchela.core.security.SocialResult.Failed("Coming to iPhone soon.")
}
