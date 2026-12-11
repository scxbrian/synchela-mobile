package ke.co.scxlabs.synchela.ui.screens.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import kotlinx.coroutines.flow.drop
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
    private val periods: PeriodStore,
    private val sms: ke.co.scxlabs.synchela.core.sms.SmsCapture,
    private val alerts: ke.co.scxlabs.synchela.core.notify.Alerts,
) : ViewModel() {

    /** The app-wide period (the navigator above the screen), as the API's two parameters. */
    private val period = periods.period

    private val _state = MutableStateFlow(Loaded<Overview>())
    val state: StateFlow<Loaded<Overview>> = _state.asStateFlow()

    /** The person's own unsent entries. Queued SMS have their own progress bar. */
    val pendingWrites = sync.pendingOwn

    @OptIn(ExperimentalCoroutinesApi::class)
    private val cached = period.flatMapLatest { repository.observe(it.granularity, it.anchorIso) }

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
        // A new period from the navigator: show its cache at once, then refresh it.
        viewModelScope.launch { period.drop(1).collectLatest { refresh() } }
        refresh()
    }

    fun refresh() {
        val current = period.value
        _state.update { it.copy(refreshing = true) }
        viewModelScope.launch {
            // Send anything the person entered while offline before reading the roll-up back,
            // or the totals would arrive without their newest entry in them.
            runCatching { sync.drain() }
            sms.startSending() // picks up SMS left from before, e.g. queued while signed out

            val error = repository.refresh(current.granularity, current.anchorIso)
            if (error == null) runCatching { alerts.checkBudgets() }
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
