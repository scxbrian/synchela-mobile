package ke.co.scxlabs.synchela.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.security.SocialResult
import ke.co.scxlabs.synchela.core.security.SocialSignIn
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(private val auth: AuthRepository, private val social: SocialSignIn) : ViewModel() {

    enum class Mode { SIGN_IN, SIGN_UP }

    data class State(
        val mode: Mode = Mode.SIGN_IN,
        val email: String = "",
        val displayName: String = "",
        val password: String = "",
        val confirm: String = "",
        val agreed: Boolean = false,
        val submitting: Boolean = false,
        /** "google" or "apple" while that sheet is up. */
        val socialBusy: String? = null,
        val error: String? = null,
    ) {
        val emailOk: Boolean get() = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(email.trim())
        val passwordOk: Boolean get() = PasswordRules.ok(password, email, displayName)
        val confirmOk: Boolean get() = confirm.isNotEmpty() && confirm == password

        val canSubmit: Boolean
            get() = !submitting && socialBusy == null && emailOk &&
                when (mode) {
                    Mode.SIGN_IN -> password.isNotEmpty()
                    Mode.SIGN_UP -> displayName.isNotBlank() && passwordOk && confirmOk && agreed
                }
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    val googleAvailable: Boolean get() = social.googleAvailable
    val appleAvailable: Boolean get() = social.appleAvailable

    fun email(value: String) = _state.update { it.copy(email = value.take(254), error = null) }
    fun displayName(value: String) = _state.update { it.copy(displayName = value.take(120), error = null) }
    fun password(value: String) = _state.update { it.copy(password = value.take(PasswordRules.MAX), error = null) }
    fun confirm(value: String) = _state.update { it.copy(confirm = value.take(PasswordRules.MAX), error = null) }
    fun agree(on: Boolean) = _state.update { it.copy(agreed = on, error = null) }

    fun setMode(mode: Mode) = _state.update { it.copy(mode = mode, error = null, password = "", confirm = "") }

    fun switchMode() = setMode(if (_state.value.mode == Mode.SIGN_IN) Mode.SIGN_UP else Mode.SIGN_IN)

    fun submit(onSignedIn: () -> Unit) {
        val snapshot = _state.value
        if (!snapshot.canSubmit) return
        _state.update { it.copy(submitting = true, error = null) }

        viewModelScope.launch {
            val outcome = when (snapshot.mode) {
                Mode.SIGN_IN -> auth.signIn(snapshot.email, snapshot.password)
                Mode.SIGN_UP -> auth.signUp(snapshot.email, snapshot.displayName.trim(), snapshot.password)
            }
            finish(outcome, onSignedIn)
        }
    }

    /** "Continue with Google / Apple": the system sheet, then the API checks the token. */
    fun social(provider: String, onSignedIn: () -> Unit) {
        if (_state.value.socialBusy != null || _state.value.submitting) return
        _state.update { it.copy(socialBusy = provider, error = null) }
        viewModelScope.launch {
            when (val r = if (provider == "apple") social.apple() else social.google()) {
                is SocialResult.Token -> {
                    val keep = _state.value.mode == Mode.SIGN_UP
                    finish(auth.signInWith(provider, r.idToken, r.displayName, keepIntro = keep), onSignedIn)
                }
                SocialResult.Cancelled -> _state.update { it.copy(socialBusy = null) }
                is SocialResult.Failed -> _state.update { it.copy(socialBusy = null, error = r.message) }
            }
        }
    }

    private fun finish(outcome: Result<*>, onSignedIn: () -> Unit) {
        outcome.fold(
            onSuccess = {
                _state.update { it.copy(submitting = false, socialBusy = null, password = "", confirm = "") }
                onSignedIn()
            },
            onFailure = { failure -> _state.update { it.copy(submitting = false, socialBusy = null, error = explain(failure)) } },
        )
    }

    /**
     * The server's own message is written for the person to read, so it is shown as-is. The
     * one message worth replacing is the Origin rejection: it means the API has not been
     * changed to accept native sign-in yet.
     */
    private fun explain(failure: Throwable): String = when {
        failure is ApiError.Http && failure.code == "origin_not_allowed" ->
            "This server does not accept sign-in from the app yet."
        failure is ApiError.Http && failure.status == 404 && _state.value.socialBusy != null ->
            "The server doesn't support this sign-in yet. Use email for now."
        failure is ApiError -> failure.message ?: "Sign-in failed."
        else -> "Sign-in failed."
    }
}
