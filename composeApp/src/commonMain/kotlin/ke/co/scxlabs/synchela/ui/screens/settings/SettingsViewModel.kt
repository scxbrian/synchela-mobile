package ke.co.scxlabs.synchela.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.prefs.ThemeMode
import ke.co.scxlabs.synchela.core.prefs.ThemePreference
import ke.co.scxlabs.synchela.data.remote.ReconcileProviderDto
import ke.co.scxlabs.synchela.data.repository.AccountRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** Providers whose SMS balance disagrees with the ledger (Pro only; empty otherwise). */
    val flagged: List<ReconcileProviderDto> = emptyList(),
    /** Account ids being synced right now. */
    val syncing: Set<String> = emptySet(),
    val legal: LegalDoc? = null,
    val resetting: Boolean = false,
    val busy: Boolean = false,
    val resetError: String? = null,
    val message: String? = null,
    /** Set after a reset so the screen can move on to Import, as the web does. */
    val resetDone: Boolean = false,
)

class SettingsViewModel(
    private val account: AccountRepository,
    private val theme: ThemePreference,
    private val privacy: ke.co.scxlabs.synchela.core.prefs.BalancePrivacy,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()
    val themeMode: StateFlow<ThemeMode> = theme.mode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)
    val hideBalances: StateFlow<Boolean> = privacy.hidden.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setTheme(mode: ThemeMode) = theme.set(mode)

    fun setHideBalances(hidden: Boolean) {
        privacy.set(hidden)
        _state.update { it.copy(message = if (hidden) "Balances hidden on Home." else "Balances shown on Home.") }
    }

    init {
        loadReconcile()
    }

    private fun loadReconcile() {
        viewModelScope.launch {
            val report = account.reconcile()
            _state.update { s -> s.copy(flagged = report?.providers.orEmpty().filter { it.mismatches.isNotEmpty() }) }
        }
    }

    fun refresh() = loadReconcile()

    fun toggleTheme(currentlyDark: Boolean) {
        val next = !currentlyDark
        theme.set(if (next) ThemeMode.DARK else ThemeMode.LIGHT)
        say(if (next) "Dark mode enabled." else "Light mode enabled.")
    }

    /** Anchors the ledger to the balance the provider last reported. */
    fun syncBalance(providers: List<ReconcileProviderDto>) {
        if (providers.isEmpty()) return
        _state.update { it.copy(syncing = it.syncing + providers.map { p -> p.accountId }) }
        viewModelScope.launch {
            var failed: String? = null
            providers.forEach { p ->
                val reported = p.mismatches.lastOrNull()?.reportedMinor ?: return@forEach
                account.syncBalance(p.accountId, reported).onFailure { e -> failed = (e as? ApiError)?.message ?: "Could not sync ${p.provider.uppercase()}." }
            }
            _state.update {
                it.copy(
                    syncing = emptySet(),
                    message = failed ?: if (providers.size == 1) "${providers[0].provider.uppercase()} balance synced." else "Balances synced.",
                )
            }
            loadReconcile()
        }
    }

    fun openLegal(doc: LegalDoc?) = _state.update { it.copy(legal = doc) }

    fun openReset(open: Boolean) = _state.update { it.copy(resetting = open, resetError = null) }

    fun reset(keepStructure: Boolean) {
        _state.update { it.copy(busy = true, resetError = null) }
        viewModelScope.launch {
            val result = account.resetLedger(keepStructure)
            val error = result.exceptionOrNull() as? ApiError
            _state.update {
                if (result.isSuccess) it.copy(busy = false, resetting = false, resetDone = true, message = "Financial data cleared. Ready for fresh uploads.")
                else it.copy(
                    busy = false,
                    resetError = if (error?.isOffline == true) "You're offline. Resetting needs a connection." else error?.message ?: "Could not reset your data.",
                )
            }
        }
    }

    fun resetHandled() = _state.update { it.copy(resetDone = false) }

    fun say(text: String) = _state.update { it.copy(message = text) }

    fun messageShown() = _state.update { it.copy(message = null) }
}
