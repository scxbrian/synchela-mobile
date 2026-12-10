package ke.co.scxlabs.synchela.security

import android.content.Context
import android.content.pm.PackageManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import ke.co.scxlabs.synchela.core.security.BiometricKind
import ke.co.scxlabs.synchela.core.security.BiometricResult
import ke.co.scxlabs.synchela.core.security.Biometrics
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/** The activity on screen, for the prompt to attach to. Set by MainActivity. */
object CurrentActivity {
    private var ref: WeakReference<FragmentActivity>? = null
    fun set(activity: FragmentActivity?) {
        ref = activity?.let { WeakReference(it) }
    }
    fun get(): FragmentActivity? = ref?.get()
}

/**
 * BiometricPrompt with "weak" biometrics, which is what lets most phones' face unlock in (the
 * lock guards the screen, it does not decrypt anything). No confirmation tap, so a face match
 * opens the app straight away; a fingerprint phone shows its usual "touch the sensor" sheet.
 */
class AndroidBiometrics(private val context: Context) : Biometrics {

    override fun kind(): BiometricKind {
        if (BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) != BiometricManager.BIOMETRIC_SUCCESS) return BiometricKind.NONE
        val pm = context.packageManager
        val finger = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val face = pm.hasSystemFeature(PackageManager.FEATURE_FACE)
        return when {
            finger && face -> BiometricKind.BOTH
            face -> BiometricKind.FACE
            finger -> BiometricKind.FINGERPRINT
            else -> BiometricKind.BOTH
        }
    }

    override fun needsEnrolment(): Boolean =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED

    override suspend fun authenticate(title: String, subtitle: String): BiometricResult {
        val activity = CurrentActivity.get() ?: return BiometricResult.Failed("The app isn't on screen.")
        return suspendCancellableCoroutine { cont ->
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (cont.isActive) cont.resume(BiometricResult.Success)
                    }

                    override fun onAuthenticationError(code: Int, message: CharSequence) {
                        if (!cont.isActive) return
                        val cancelled = code == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                            code == BiometricPrompt.ERROR_USER_CANCELED ||
                            code == BiometricPrompt.ERROR_CANCELED
                        cont.resume(if (cancelled) BiometricResult.Cancelled else BiometricResult.Failed(message.toString()))
                    }
                    // A single failed read keeps the prompt open for another try; nothing to do.
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(BIOMETRIC_WEAK)
                .setConfirmationRequired(false)
                .setNegativeButtonText("Use PIN")
                .build()
            prompt.authenticate(info)
            cont.invokeOnCancellation { runCatching { prompt.cancelAuthentication() } }
        }
    }
}
