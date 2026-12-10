package ke.co.scxlabs.synchela.core.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.random.Random

/**
 * The outbox.
 *
 * Every write the person makes goes into `pending_op` first and is replayed from there, in the
 * order it was made. That is what lets the app accept an entry with no signal: the ledger is
 * append-only and the server is the only thing allowed to post to it, so the device cannot
 * "apply" a write itself — it can only promise to deliver it.
 *
 * A failed op is kept, never dropped. Dropping one would lose something the person typed; what
 * the UI does instead is show it as unsent with the reason.
 */
class SyncEngine(
    private val db: SynchelaDatabase,
    private val api: SynchelaApi,
    private val json: Json = Json,
) {
    enum class Op(val wire: String) {
        CREATE_TRANSACTION("transaction.create"),
        SET_CATEGORY("transaction.category"),
        INGEST_SMS("sms.ingest"),
        ;

        companion object {
            fun of(wire: String): Op? = entries.firstOrNull { it.wire == wire }
        }
    }

    private val draining = Mutex()

    val pendingCount: Flow<Int> = db.syncQueries.observePending()
        .asFlow()
        .mapToList(Dispatchers.Default)
        .map { it.size }

    /**
     * [payload] is the request body as the API expects it. The idempotency key is added for
     * `transaction.create` as `external_ref`, which the server keeps unique per user, so a
     * replay after a lost answer is rejected as a duplicate instead of posting twice.
     */
    fun enqueue(op: Op, payload: JsonObject, key: String = newIdempotencyKey()): String {
        val body = if (op == Op.CREATE_TRANSACTION) {
            buildJsonObject {
                payload.forEach { (name, value) -> put(name, value) }
                put("external_ref", key)
            }
        } else {
            payload
        }
        db.syncQueries.enqueue(
            kind = op.wire,
            payload_json = json.encodeToString(JsonObject.serializer(), body),
            idempotency_key = key,
            created_at = Nairobi.nowEpochMillis(),
        )
        return key
    }

    /**
     * Sends what it can, oldest first, and stops at the first op that could not be delivered
     * because the network is down — ordering matters, so a later op must not jump the queue.
     *
     * Returns how many ops were accepted by the server.
     */
    suspend fun drain(batch: Long = 50): Int = draining.withLock {
        var sent = 0
        for (row in db.syncQueries.nextBatch(batch).executeAsList()) {
            val op = Op.of(row.kind)
            if (op == null) {
                // An op written by a newer version of the app. Keep it; do not guess.
                db.syncQueries.markFailed("Unknown op kind '${row.kind}'.", row.id)
                continue
            }
            val payload = runCatching {
                json.decodeFromString(JsonObject.serializer(), row.payload_json)
            }.getOrNull()
            if (payload == null) {
                db.syncQueries.markFailed("Unreadable payload.", row.id)
                continue
            }

            when (val outcome = send(op, payload)) {
                Outcome.Applied -> {
                    db.syncQueries.delete(row.id)
                    sent += 1
                }
                is Outcome.Rejected -> db.syncQueries.markFailed(outcome.reason, row.id)
                is Outcome.Undelivered -> {
                    db.syncQueries.markFailed(outcome.reason, row.id)
                    return@withLock sent // offline: stop, keep the order
                }
            }
        }
        sent
    }

    private suspend fun send(op: Op, payload: JsonObject): Outcome =
        try {
            when (op) {
                Op.CREATE_TRANSACTION -> api.createTransaction(payload)
                Op.SET_CATEGORY -> {
                    val id = payload["transaction_id"]?.toString()?.trim('"')
                        ?: return Outcome.Rejected("No transaction id in the saved change.")
                    api.setCategory(id, payload)
                }
                Op.INGEST_SMS -> api.ingestSms(payload)
            }
            Outcome.Applied
        } catch (error: ApiError) {
            when {
                // Already posted: a replay after the first answer was lost.
                error is ApiError.Http && error.status == 409 -> Outcome.Applied
                error.isOffline -> Outcome.Undelivered(error.message ?: "Not sent yet.")
                error is ApiError.Http && error.status == 429 -> Outcome.Undelivered("Sending too fast; trying again shortly.")
                error is ApiError.Http && error.status in 500..599 ->
                    Outcome.Undelivered(error.message ?: "The server is having trouble.")
                else -> Outcome.Rejected(error.message ?: "The server refused this change.")
            }
        }

    private sealed interface Outcome {
        data object Applied : Outcome
        /** The server answered and said no. Retrying will not help. */
        data class Rejected(val reason: String) : Outcome
        /** We never got an answer. Keep it and try again later. */
        data class Undelivered(val reason: String) : Outcome
    }

    fun newIdempotencyKey(): String =
        "mob-${Nairobi.nowEpochMillis()}-${Random.nextInt(0x10000, 0xFFFFF).toString(16)}"
}
