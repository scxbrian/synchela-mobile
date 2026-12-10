package ke.co.scxlabs.synchela.ui.screens.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.remote.LedgerAccountDto
import ke.co.scxlabs.synchela.data.repository.CategoriesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val expense: List<LedgerAccountDto> = emptyList(),
    val income: List<LedgerAccountDto> = emptyList(),
    val loaded: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    /** "expense" or "income" while the add dialog is open. */
    val adding: String? = null,
    val busy: Boolean = false,
    val dialogError: String? = null,
    /** A one-off message (e.g. "Categorised 12 past entries."), cleared once shown. */
    val message: String? = null,
)

class CategoriesViewModel(private val repository: CategoriesRepository) : ViewModel() {
    private val _state = MutableStateFlow(CategoriesUiState())
    val state: StateFlow<CategoriesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAccounts().collectLatest { dto ->
                if (dto == null) return@collectLatest
                val live = dto.accounts.filterNot { it.archived }
                _state.update {
                    it.copy(
                        loaded = true,
                        expense = live.filter { a -> a.kind == "expense" },
                        income = live.filter { a -> a.kind == "income" },
                    )
                }
            }
        }
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val error = repository.refreshAccounts()
            _state.update {
                it.copy(
                    refreshing = false,
                    loaded = true,
                    offline = error?.isOffline == true,
                    error = error?.let { e -> if (e.isOffline) "Showing saved categories. Not connected." else e.message },
                )
            }
        }
    }

    fun startAdding(kind: String?) = _state.update { it.copy(adding = kind, dialogError = null) }

    fun add(name: String) {
        val kind = _state.value.adding ?: return
        val clean = name.trim()
        if (clean.isEmpty()) return
        _state.update { it.copy(busy = true, dialogError = null) }
        viewModelScope.launch {
            val result = repository.create(clean, kind)
            if (result.isSuccess) {
                _state.update { it.copy(busy = false, adding = null, message = "Added $clean.") }
                refresh()
            } else {
                _state.update { it.copy(busy = false, dialogError = describe(result.exceptionOrNull())) }
            }
        }
    }

    fun autoCategorisePast() {
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = repository.autoCategorisePast()
            val n = result.getOrNull()
            _state.update {
                it.copy(
                    busy = false,
                    message = when {
                        n == null -> describe(result.exceptionOrNull())
                        n == 0 -> "No uncategorised entries matched your rules yet."
                        else -> "Categorised $n past ${if (n == 1) "entry" else "entries"}."
                    },
                )
            }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun describe(error: Throwable?): String {
        val api = error as? ApiError
        return when {
            api?.isOffline == true -> "You're offline. This needs a connection."
            else -> api?.message ?: "Something went wrong."
        }
    }
}
