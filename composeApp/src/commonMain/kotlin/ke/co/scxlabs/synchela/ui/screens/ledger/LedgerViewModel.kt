package ke.co.scxlabs.synchela.ui.screens.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.repository.LedgerRepository
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class LedgerUiState(
    val anchorDate: LocalDate = Nairobi.today(),
    val kindFilter: String? = null,
    val query: String = "",
    val transactions: List<LedgerTransaction> = emptyList(),
    val refreshing: Boolean = false,
    val searching: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val sync: SyncEngine,
) : ViewModel() {

    private val anchorFlow = MutableStateFlow(Nairobi.today())
    private val _state = MutableStateFlow(LedgerUiState())
    val state: StateFlow<LedgerUiState> = _state.asStateFlow()

    private var cachedMonthRows: List<LedgerTransaction> = emptyList()
    private var searchJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthFlow = anchorFlow.flatMapLatest { date ->
        repository.observe("month", date.toString())
    }

    init {
        viewModelScope.launch {
            monthFlow.collectLatest { rows ->
                cachedMonthRows = rows
                if (_state.value.query.isBlank()) {
                    _state.update { it.copy(transactions = applyKind(rows, it.kindFilter)) }
                }
            }
        }
        refresh()
    }

    fun stepMonth(delta: Int) {
        val next = if (delta >= 0) {
            anchorFlow.value.plus(delta, DateTimeUnit.MONTH)
        } else {
            anchorFlow.value.minus(-delta, DateTimeUnit.MONTH)
        }
        anchorFlow.value = next
        _state.update { it.copy(anchorDate = next, error = null) }
        if (_state.value.query.isBlank()) refresh()
    }

    fun setKindFilter(kind: String?) {
        _state.update { current ->
            val base = if (current.query.isBlank()) cachedMonthRows else current.transactions
            current.copy(kindFilter = kind, transactions = applyKind(base, kind))
        }
        if (_state.value.query.isNotBlank()) {
            onQueryChange(_state.value.query)
        }
    }

    fun onQueryChange(raw: String) {
        _state.update { it.copy(query = raw, error = null) }
        searchJob?.cancel()
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            _state.update {
                it.copy(
                    searching = false,
                    transactions = applyKind(cachedMonthRows, it.kindFilter),
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            _state.update { it.copy(searching = true) }
            repository.search(trimmed)
                .onSuccess { hits ->
                    _state.update {
                        it.copy(
                            searching = false,
                            offline = false,
                            error = null,
                            transactions = applyKind(hits, it.kindFilter),
                        )
                    }
                }
                .onFailure { err ->
                    val apiErr = err as? ApiError
                    _state.update {
                        it.copy(
                            searching = false,
                            offline = apiErr?.isOffline == true,
                            error = if (apiErr?.isOffline == true) {
                                "Search requires an internet connection."
                            } else {
                                apiErr?.message ?: "Search failed."
                            },
                        )
                    }
                }
        }
    }

    fun refresh() {
        val anchor = anchorFlow.value.toString()
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            runCatching { sync.drain() }
            repository.refresh("month", anchor)
                .onSuccess {
                    _state.update { it.copy(refreshing = false, error = null, offline = false) }
                }
                .onFailure { err ->
                    val apiErr = err as? ApiError
                    _state.update {
                        it.copy(
                            refreshing = false,
                            offline = apiErr?.isOffline == true,
                            error = if (apiErr?.isOffline == true) {
                                "Showing cached entries. Not connected."
                            } else {
                                apiErr?.message ?: "Could not refresh ledger."
                            },
                        )
                    }
                }
        }
    }

    private fun applyKind(rows: List<LedgerTransaction>, kind: String?): List<LedgerTransaction> =
        if (kind == null) rows else rows.filter { it.kind == kind }
}
