package ke.co.scxlabs.synchela.core.security

/** What the phone's own Google or Apple sign-in hands back. */
sealed interface SocialResult {
    /** An ID token for the API to check, and the name when the provider gives it separately. */
    data class Token(val idToken: String, val displayName: String? = null) : SocialResult
    data object Cancelled : SocialResult
    data class Failed(val message: String) : SocialResult
}

/**
 * "Continue with Google" / "Continue with Apple" through the system's own sheet, which gives
 * an ID token the API verifies before signing anyone in. No password ever reaches the app.
 */
interface SocialSignIn {
    val googleAvailable: Boolean
    val appleAvailable: Boolean
    suspend fun google(): SocialResult
    suspend fun apple(): SocialResult
}
