package ke.co.scxlabs.synchela.ui.screens.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.repository.OverviewRepository
import ke.co.scxlabs.synchela.domain.model.Loaded
import ke.co.scxlabs.synchela.domain.model.Overview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Offline-first in practice: the screen renders from the database the moment it opens, a
 * refresh is kicked off beside it, and a failed refresh changes the banner rather than the
 * content. Nothing here ever shows a blank screen because the network is slow.
 */
class OverviewViewModel(
    private val repository: OverviewRepository,
    private val sync: SyncEngine,
) : ViewModel() {

    data class Period(val granularity: String, val anchorDate: String)

    private val period = MutableStateFlow(
        Period(granularity = "month", anchorDate = Nairobi.today().toString()),
    )

    private val _state = MutableStateFlow(Loaded<Overview>())
    val state: StateFlow<Loaded<Overview>> = _state.asStateFlow()

    val pendingWrites = sync.pendingCount

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cached = period.flatMapLatest { repository.observe(it.granularity, it.anchorDate) }

    init {
        viewModelScope.launch {
            cached.collectLatest { overview ->
                _state.update { it.copy(data = overview) }
            }
        }
        viewModelScope.launch {
            repository.lastSyncedAt().collectLatest { at ->
                _state.update { it.copy(syncedAtMillis = at) }
            }
        }
        refresh()
    }

    fun show(granularity: String, anchorDate: String) {
        period.value = Period(granularity, anchorDate)
        refresh()
    }

    fun refresh() {
        val current = period.value
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            // Send anything the person entered while offline before reading the roll-up back,
            // or the totals would arrive without their newest entry in them.
            runCatching { sync.drain() }

            val error = repository.refresh(current.granularity, current.anchorDate)
            _state.update {
                it.copy(
                    refreshing = false,
                    offline = error?.isOffline == true,
                    error = error?.let { failure -> describe(failure) },
                )
            }
        }
    }

    private fun describe(error: ApiError): String = when {
        error.isOffline -> "Showing saved figures. Not connected."
        else -> error.message ?: "Could not refresh."
    }
}
