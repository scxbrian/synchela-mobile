package ke.co.scxlabs.synchela.ui.screens.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import kotlinx.coroutines.flow.drop
import ke.co.scxlabs.synchela.data.repository.LedgerRepository
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import ke.co.scxlabs.synchela.data.remote.SearchSummaryDto
import ke.co.scxlabs.synchela.domain.format.DayGroups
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

data class LedgerUiState(
    /** null (All), "expense", "income", "transfer" or "uncategorised", as the web's chips. */
    val kindFilter: String? = null,
    val query: String = "",
    val transactions: List<LedgerTransaction> = emptyList(),
    /** Entries the server holds for this period (or this search), for "55 entries". */
    val total: Int? = null,
    /** Set while a search is showing: the "All-time spotlight" figures. */
    val spotlight: SearchSummaryDto? = null,
    val refreshing: Boolean = false,
    val searching: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val sync: SyncEngine,
    private val periods: PeriodStore,
) : ViewModel() {

    /** The app-wide period from the navigator above the screen. */
    private val periodFlow = periods.period
    private val _state = MutableStateFlow(LedgerUiState())
    val state: StateFlow<LedgerUiState> = _state.asStateFlow()

    private var cachedMonthRows: List<LedgerTransaction> = emptyList()
    private var searchRows: List<LedgerTransaction> = emptyList()
    private var periodTotal: Int? = null
    private var searchJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthFlow = periodFlow.flatMapLatest { p ->
        repository.observe(p.granularity, p.anchorIso)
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
        viewModelScope.launch {
            periodFlow.drop(1).collectLatest {
                periodTotal = null
                _state.update { it.copy(error = null, total = if (it.query.isBlank()) null else it.total) }
                if (_state.value.query.isBlank()) refresh()
            }
        }
        refresh()
    }

    fun setKindFilter(kind: String?) {
        _state.update { current ->
            val base = if (current.query.isBlank()) cachedMonthRows else searchRows
            current.copy(kindFilter = kind, transactions = applyKind(base, kind))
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
                    spotlight = null,
                    total = periodTotal,
                    transactions = applyKind(cachedMonthRows, it.kindFilter),
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            _state.update { it.copy(searching = true) }
            repository.search(trimmed)
                .onSuccess { result ->
                    searchRows = result.rows
                    _state.update {
                        it.copy(
                            searching = false,
                            offline = false,
                            error = null,
                            total = result.total,
                            spotlight = result.summary?.takeIf { s -> s.txCount > 0 },
                            transactions = applyKind(result.rows, it.kindFilter),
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
        val p = periodFlow.value
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            runCatching { sync.drain() }
            repository.refresh(p.granularity, p.anchorIso)
                .onSuccess { total ->
                    periodTotal = total
                    _state.update {
                        it.copy(
                            refreshing = false,
                            error = null,
                            offline = false,
                            total = if (it.query.isBlank()) total else it.total,
                        )
                    }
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

    private fun applyKind(rows: List<LedgerTransaction>, kind: String?): List<LedgerTransaction> = when (kind) {
        null -> rows
        "uncategorised" -> rows.filter(DayGroups::isUncategorisedExpense)
        else -> rows.filter { it.kind == kind }
    }
}
