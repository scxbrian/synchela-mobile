package ke.co.scxlabs.synchela.security

import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import ke.co.scxlabs.synchela.core.security.SocialResult
import ke.co.scxlabs.synchela.core.security.SocialSignIn

/**
 * Google through Credential Manager: the account picker sheet, then an ID token addressed to
 * the web client id, which the API checks against Google's keys.
 */
class AndroidSocialSignIn(private val webClientId: String) : SocialSignIn {
    override val googleAvailable: Boolean get() = webClientId.isNotBlank()

    /** Apple has no native sheet on Android; the iPhone app offers it. */
    override val appleAvailable: Boolean = false

    override suspend fun google(): SocialResult {
        val activity = CurrentActivity.get() ?: return SocialResult.Failed("Open SyncHela and try again.")
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                SocialResult.Token(google.idToken, google.displayName)
            } else {
                SocialResult.Failed("Google didn't return an account.")
            }
        } catch (e: GetCredentialCancellationException) {
            SocialResult.Cancelled
        } catch (e: NoCredentialException) {
            SocialResult.Failed("No Google account on this phone. Add one in Settings, or use email.")
        } catch (e: GoogleIdTokenParsingException) {
            SocialResult.Failed("Google sign-in returned something unexpected. Try again.")
        } catch (e: GetCredentialException) {
            SocialResult.Failed("Google sign-in isn't available right now. Use email, or try again.")
        }
    }

    override suspend fun apple(): SocialResult = SocialResult.Failed("Sign in with Apple is on the iPhone app.")
}
