package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.data.remote.TransactionDto
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** How a save went: sent now, kept on the phone to send later, or refused. */
sealed interface Saved {
    data object Sent : Saved
    data object Queued : Saved
    data class Failed(val message: String) : Saved
}

/**
 * Phase 3's writes. New entries and category changes are tried straight away and, if the
 * phone is offline, kept in the outbox under the same idempotency key, so a request that did
 * reach the server is never posted twice. The other edits need the server's answer to mean
 * anything, so they are online only and say so.
 */
class EditRepository(
    private val api: SynchelaApi,
    private val sync: SyncEngine,
    private val ledger: LedgerRepository,
) {
    suspend fun createEntry(payload: JsonObject): Saved {
        val key = sync.newIdempotencyKey()
        val body = buildJsonObject {
            payload.forEach { (k, v) -> put(k, v) }
            put("external_ref", key)
        }
        return try {
            api.createTransaction(body)
            Saved.Sent
        } catch (e: ApiError) {
            when {
                e is ApiError.Http && e.status == 409 -> Saved.Sent
                e.isOffline || (e is ApiError.Http && e.status >= 500) -> {
                    sync.enqueue(SyncEngine.Op.CREATE_TRANSACTION, body, key)
                    Saved.Queued
                }
                else -> Saved.Failed(e.message ?: "Could not save entry.")
            }
        }
    }

    suspend fun setCategory(transactionId: String, categoryId: String): Saved {
        val body = buildJsonObject {
            put("transaction_id", transactionId)
            put("category_id", categoryId)
        }
        return try {
            api.setCategory(transactionId, body)
            ledger.refreshDetail(transactionId)
            Saved.Sent
        } catch (e: ApiError) {
            if (e.isOffline) {
                sync.enqueue(SyncEngine.Op.SET_CATEGORY, body)
                Saved.Queued
            } else {
                Saved.Failed(e.message ?: "Could not change the category.")
            }
        }
    }

    /** Remember this payee: future and past entries from them go to [categoryId]. Returns how many past ones moved. */
    suspend fun addRule(matchType: String, matchValue: String, categoryId: String): Result<Int> =
        online { api.addRule(matchType, matchValue, categoryId).updatedExistingEntries }

    suspend fun rename(transactionId: String, title: String): Result<Unit> =
        online { api.patchTransaction(transactionId, buildJsonObject { put("title", title) }) }.also { refreshed(it, transactionId) }

    suspend fun setNote(transactionId: String, note: String?): Result<Unit> =
        online { api.patchTransaction(transactionId, buildJsonObject { put("note", note) }) }.also { refreshed(it, transactionId) }

    suspend fun setCounted(transactionId: String, counted: Boolean): Result<Unit> =
        online { api.patchTransaction(transactionId, buildJsonObject { put("exclude_from_totals", !counted) }) }.also { refreshed(it, transactionId) }

    /** (added, look-alikes that followed). */
    suspend fun addToCategory(categoryId: String, ids: List<String>): Result<Pair<Int, Int>> =
        online { api.addToCategory(categoryId, ids).let { it.updated to it.similarMoved } }

    /** The category picker's list: entries of [kind] across all time, matching [query]. */
    suspend fun candidates(kind: String, query: String): Result<List<TransactionDto>> = online {
        api.transactions(
            granularity = "all",
            anchorDate = ke.co.scxlabs.synchela.core.time.Nairobi.today().toString(),
            kind = kind,
            query = query.trim().ifEmpty { null },
            allTime = true,
            limit = 100,
        ).transactions
    }

    private suspend fun refreshed(result: Result<Unit>, id: String) {
        if (result.isSuccess) ledger.refreshDetail(id)
    }

    private inline fun <T> online(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: ApiError) {
        Result.failure(Exception(if (e.isOffline) "You're offline. This change needs a connection." else e.message ?: "Could not save."))
    }
}
