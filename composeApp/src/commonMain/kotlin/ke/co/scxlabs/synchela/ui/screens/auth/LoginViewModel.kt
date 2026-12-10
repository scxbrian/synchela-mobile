package ke.co.scxlabs.synchela.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {

    enum class Mode { SIGN_IN, SIGN_UP }

    data class State(
        val mode: Mode = Mode.SIGN_IN,
        val email: String = "",
        val displayName: String = "",
        val password: String = "",
        val submitting: Boolean = false,
        val error: String? = null,
    ) {
        /** The server requires at least 12 characters when registering (RegisterIn). */
        val canSubmit: Boolean
            get() = !submitting &&
                email.contains("@") &&
                when (mode) {
                    Mode.SIGN_IN -> password.isNotEmpty()
                    Mode.SIGN_UP -> password.length >= 12 && displayName.isNotBlank()
                }
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun email(value: String) = _state.update { it.copy(email = value, error = null) }
    fun displayName(value: String) = _state.update { it.copy(displayName = value, error = null) }
    fun password(value: String) = _state.update { it.copy(password = value, error = null) }

    fun setMode(mode: Mode) = _state.update { it.copy(mode = mode, error = null) }

    fun switchMode() = _state.update {
        it.copy(mode = if (it.mode == Mode.SIGN_IN) Mode.SIGN_UP else Mode.SIGN_IN, error = null)
    }

    fun submit(onSignedIn: () -> Unit) {
        val snapshot = _state.value
        if (!snapshot.canSubmit) return
        _state.update { it.copy(submitting = true, error = null) }

        viewModelScope.launch {
            val outcome = when (snapshot.mode) {
                Mode.SIGN_IN -> auth.signIn(snapshot.email, snapshot.password)
                Mode.SIGN_UP -> auth.signUp(snapshot.email, snapshot.displayName, snapshot.password)
            }
            outcome.fold(
                onSuccess = {
                    _state.update { it.copy(submitting = false, password = "") }
                    onSignedIn()
                },
                onFailure = { failure ->
                    _state.update { it.copy(submitting = false, error = explain(failure)) }
                },
            )
        }
    }

    /**
     * The server's own message is written for the person to read, so it is shown as-is. The
     * one message worth replacing is the Origin rejection: it means the API has not been
     * changed to accept native sign-in yet, and "this request did not come from the web app"
     * would send the person looking for a fault on their phone.
     */
    private fun explain(failure: Throwable): String = when {
        failure is ApiError.Http && failure.code == "origin_not_allowed" ->
            "This server does not accept sign-in from the app yet."
        failure is ApiError -> failure.message ?: "Sign-in failed."
        else -> "Sign-in failed."
    }
}
