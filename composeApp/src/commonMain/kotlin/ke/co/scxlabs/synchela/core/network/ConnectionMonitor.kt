package ke.co.scxlabs.synchela.core.network

import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** The web's state.connection: unknown → "Checking…", online → "Connected", offline → "Offline". */
enum class Connection { CHECKING, ONLINE, OFFLINE }

/**
 * Whether the server answers, as the web's js/api/health.js decides it: GET /api/health with a
 * 5 s limit. That endpoint touches nothing but the process, so a reply means the API is up.
 */
class ConnectionMonitor(private val api: SynchelaApi) {
    private val _state = MutableStateFlow(Connection.CHECKING)
    val state: StateFlow<Connection> = _state.asStateFlow()
    private val lock = Mutex()

    suspend fun check(): Connection = lock.withLock {
        val ok = withTimeoutOrNull(5_000) { runCatching { api.health() }.isSuccess } ?: false
        (if (ok) Connection.ONLINE else Connection.OFFLINE).also { _state.value = it }
    }
}
