package ke.co.scxlabs.synchela.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import ke.co.scxlabs.synchela.core.network.ApiClient
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer

/**
 * Server roll-ups kept whole, as JSON in sync_state, for screens that show what the server
 * computed (insights, categories) rather than rows the app edits. A screen reads the cache;
 * a refresh replaces it. An unreadable entry (an older app version's shape) reads as empty.
 */
class JsonCache(private val db: SynchelaDatabase) {
    private val json = ApiClient.DefaultJson

    fun <T> observe(key: String, serializer: KSerializer<T>): Flow<T?> =
        db.syncQueries.getState(key)
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            // Any write to sync_state wakes every observer; only a real change should reach a screen.
            .map { it?.state_value }
            .distinctUntilChanged()
            .map { value -> value?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() } }

    fun <T> put(key: String, serializer: KSerializer<T>, value: T) {
        db.syncQueries.putState(key, json.encodeToString(serializer, value), Nairobi.nowEpochMillis())
    }
}
