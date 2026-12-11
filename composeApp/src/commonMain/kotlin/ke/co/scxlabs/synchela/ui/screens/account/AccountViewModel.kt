package ke.co.scxlabs.synchela.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.prefs.BalancePrivacy
import ke.co.scxlabs.synchela.core.prefs.ThemeMode
import ke.co.scxlabs.synchela.core.prefs.ThemePreference
import ke.co.scxlabs.synchela.data.remote.PlanDto
import ke.co.scxlabs.synchela.data.repository.AccountRepository
import ke.co.scxlabs.synchela.data.repository.AuthRepository
import ke.co.scxlabs.synchela.domain.model.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which sheet is open on the Account page. */
enum class AccountSheet { NAME, PASSWORD, RESET, DELETE, SIGN_OUT }

data class AccountUiState(
    val sheet: AccountSheet? = null,
    val busy: Boolean = false,
    val sheetError: String? = null,
    /** A one-off line for the toast. */
    val message: String? = null,
    /** The ledger was just wiped: the screen moves on to Import. */
    val resetDone: Boolean = false,
)

class AccountViewModel(
    private val auth: AuthRepository,
    private val account: AccountRepository,
    private val theme: ThemePreference,
    private val privacy: BalancePrivacy,
) : ViewModel() {
    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    val session: StateFlow<Session?> = auth.session
    val plan: StateFlow<PlanDto?> = account.plan.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val themeMode: StateFlow<ThemeMode> = theme.mode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)
    val hideBalances: StateFlow<Boolean> = privacy.hidden.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch { account.refreshPlan() }
    }

    fun open(sheet: AccountSheet?) = _state.update { it.copy(sheet = sheet, sheetError = null) }

    fun setDark(dark: Boolean) {
        theme.set(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
        say(if (dark) "Dark mode enabled." else "Light mode enabled.")
    }

    fun followPhone() {
        theme.set(ThemeMode.SYSTEM)
        say("Following your phone's appearance.")
    }

    fun setHideBalances(hidden: Boolean) {
        privacy.set(hidden)
        say(if (hidden) "Balances hidden on Home." else "Balances shown on Home.")
    }

    fun saveName(name: String) {
        if (name.isBlank()) return fail("Enter a display name.")
        write("Name updated.") { auth.updateName(name) }
    }

    fun setPhoto(jpeg: ByteArray?) {
        if (jpeg == null) return // backed out of the picker
        write("Profile picture updated.", closeSheet = false) { auth.setPhoto(jpeg) }
    }

    fun removePhoto() = write("Profile picture removed.", closeSheet = false) { auth.removePhoto() }

    fun changePassword(current: String, new: String) {
        if (new.length < 12) return fail("Use at least 12 characters for the new password.")
        write("Password updated.") { auth.changePassword(current, new) }
    }

    /** Password accounts confirm with their password; Google-only accounts with their email. */
    fun deleteAccount(confirmText: String, email: String, password: String) {
        val me = session.value ?: return
        if (confirmText.trim() != "DELETE") return fail("Type DELETE to confirm.")
        if (!email.trim().equals(me.email, ignoreCase = true)) return fail("That email doesn't match this account.")
        if (me.hasPassword && password.isBlank()) return fail("Enter your current password.")
        write(null) {
            auth.deleteAccount(password.takeIf { me.hasPassword }, email.trim().takeIf { !me.hasPassword })
        }
    }

    fun signOut() {
        _state.update { it.copy(busy = true) }
        viewModelScope.launch { auth.signOut() }
    }

    /** Pull-to-refresh: the plan, and the profile in case it changed on the web. */
    fun refresh() {
        viewModelScope.launch { account.refreshPlan() }
        viewModelScope.launch { auth.confirm() }
    }

    /** "Reset financial data": wipes the ledger, keeps the login (and, if asked, the wallets). */
    fun reset(keepStructure: Boolean) {
        _state.update { it.copy(busy = true, sheetError = null) }
        viewModelScope.launch {
            val result = account.resetLedger(keepStructure)
            val error = result.exceptionOrNull() as? ApiError
            _state.update {
                if (result.isSuccess) it.copy(busy = false, sheet = null, resetDone = true, message = "Financial data cleared. Ready for fresh uploads.")
                else it.copy(
                    busy = false,
                    sheetError = if (error?.isOffline == true) "You're offline. Resetting needs a connection." else error?.message ?: "Could not reset your data.",
                )
            }
        }
    }

    fun resetHandled() = _state.update { it.copy(resetDone = false) }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun say(text: String) = _state.update { it.copy(message = text) }

    private fun fail(text: String) = _state.update { it.copy(sheetError = text) }

    private fun write(done: String?, closeSheet: Boolean = true, block: suspend () -> Result<Unit>) {
        _state.update { it.copy(busy = true, sheetError = null) }
        viewModelScope.launch {
            val result = block()
            val error = result.exceptionOrNull() as? ApiError
            _state.update {
                if (result.isSuccess) it.copy(busy = false, sheet = if (closeSheet) null else it.sheet, message = done ?: it.message)
                else it.copy(
                    busy = false,
                    sheetError = if (error?.isOffline == true) "You're offline. This needs a connection."
                    else error?.message ?: "Something didn't go through. Please try again.",
                    message = if (it.sheet == null) (error?.message ?: "Something didn't go through.") else it.message,
                )
            }
        }
    }
}
