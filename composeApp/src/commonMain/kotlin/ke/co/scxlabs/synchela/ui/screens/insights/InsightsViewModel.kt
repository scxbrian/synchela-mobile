package ke.co.scxlabs.synchela.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.repository.InsightsRepository
import ke.co.scxlabs.synchela.data.repository.InsightsSnapshot
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InsightsUiState(
    val data: InsightsSnapshot? = null,
    val refreshing: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    /** Free plan and a period other than this month: the server's message, shown with a lock. */
    val lockedMessage: String? = null,
)

class InsightsViewModel(
    private val repository: InsightsRepository,
    private val periods: PeriodStore,
) : ViewModel() {
    private val _state = MutableStateFlow(InsightsUiState())
    val state: StateFlow<InsightsUiState> = _state.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cached = periods.period.flatMapLatest { repository.observe(it.granularity, it.anchorIso) }

    init {
        viewModelScope.launch { cached.collectLatest { snap -> _state.update { it.copy(data = snap) } } }
        viewModelScope.launch {
            periods.period.drop(1).collectLatest {
                _state.update { it.copy(lockedMessage = null, error = null) }
                refresh()
            }
        }
        refresh()
    }

    fun refresh() {
        val p = periods.period.value
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            val error = repository.refresh(p.granularity, p.anchorIso)
            val locked = (error as? ApiError.Http)?.status == 402
            _state.update {
                it.copy(
                    refreshing = false,
                    offline = error?.isOffline == true,
                    lockedMessage = if (locked) error?.message else null,
                    error = when {
                        error == null || locked -> null
                        error.isOffline -> "Showing saved insights. Not connected."
                        else -> error.message
                    },
                )
            }
        }
    }

    /** Free always has the current month. */
    fun showThisMonth() {
        periods.setGranularity("month")
        periods.resetToToday()
    }
}
