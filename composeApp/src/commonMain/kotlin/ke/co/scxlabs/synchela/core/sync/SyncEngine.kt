package ke.co.scxlabs.synchela.core.sync

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.Pending_op
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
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

    /** The server has no batch route (an older API): go one by one without asking each time. */
    private var noBatchRoute = false

    // Counts only: with thousands of SMS queued, reading every row on each change (as a list)
    // churned memory and made the screen stutter while a backfill sent.
    val pendingCount: Flow<Int> = db.syncQueries.countPending()
        .asFlow()
        .mapToOne(Dispatchers.Default)
        .map { it.toInt() }

    /** The person's own unsent writes, without queued SMS (those have their own progress bar). */
    val pendingOwn: Flow<Int> = db.syncQueries.countExceptKind(Op.INGEST_SMS.wire)
        .asFlow()
        .mapToOne(Dispatchers.Default)
        .map { it.toInt() }
        .distinctUntilChanged()

    /** SMS still waiting to go up: what the progress bar counts down. */
    val pendingSms: Flow<Long> = db.syncQueries.countOfKind(Op.INGEST_SMS.wire)
        .asFlow()
        .mapToOne(Dispatchers.Default)

    fun pendingSmsNow(): Long = db.syncQueries.countOfKind(Op.INGEST_SMS.wire).executeAsOne()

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
     * Sends what it can. First the person's own writes, oldest first, stopping at the first one
     * that could not be delivered because the network is down: ordering matters there, so a
     * later op must not jump the queue. Then up to [SMS_BATCH] captured SMS in one request:
     * their order does not matter (each carries its own time), so they never hold up an entry
     * typed today, however many years of old messages are queued.
     *
     * Returns how many ops were accepted by the server.
     */
    suspend fun drain(batch: Long = 50): Int = draining.withLock {
        var sent = 0
        for (row in db.syncQueries.nextBatchExceptKind(Op.INGEST_SMS.wire, batch).executeAsList()) {
            val op = Op.of(row.kind)
            if (op == null) {
                // An op written by a newer version of the app. Keep it; do not guess.
                db.syncQueries.markFailed("Unknown op kind '${row.kind}'.", row.id)
                continue
            }
            val payload = decode(row)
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
        sent + sendSms(db.syncQueries.nextBatchOfKind(Op.INGEST_SMS.wire, SMS_BATCH).executeAsList())
    }

    /**
     * One batch of captured SMS. A message the server cannot use is dropped from the queue
     * rather than retried forever: it is still on the phone, and the same text would get the
     * same answer. Returns how many the server took (a duplicate counts: it is already there).
     */
    private suspend fun sendSms(rows: List<Pending_op>): Int {
        val ready = rows.mapNotNull { row ->
            decode(row)?.let { row to it } ?: run { db.syncQueries.delete(row.id); null }
        }
        if (ready.isEmpty()) return 0
        if (noBatchRoute) return sendSmsOneByOne(ready)
        val answer = try {
            api.ingestSmsBatch(ready.map { it.second })
        } catch (error: ApiError) {
            if (error is ApiError.Http && (error.status == 404 || error.status == 405)) noBatchRoute = true
            return when {
                error.isOffline || (error is ApiError.Http && (error.status == 429 || error.status == 401 || error.status in 500..599)) -> 0
                // An older server without the batch route, or one message the batch refused:
                // one at a time finds and drops just the bad one.
                else -> sendSmsOneByOne(ready)
            }
        }
        var sent = 0
        // One transaction, so the counts on screen move once per batch, not once per message.
        db.transaction { ready.forEachIndexed { index, (row, _) ->
            val result = answer.results.getOrNull(index)
            if (result == null || result.status == "error") {
                if (row.attempts >= 2) db.syncQueries.delete(row.id)
                else db.syncQueries.markFailed("The server could not read this message.", row.id)
            } else {
                db.syncQueries.delete(row.id)
                sent += 1
            }
        } }
        return sent
    }

    private suspend fun sendSmsOneByOne(ready: List<Pair<Pending_op, JsonObject>>): Int {
        var sent = 0
        for ((row, payload) in ready) {
            when (val outcome = send(Op.INGEST_SMS, payload)) {
                Outcome.Applied -> { db.syncQueries.delete(row.id); sent += 1 }
                is Outcome.Rejected -> db.syncQueries.delete(row.id)
                is Outcome.Undelivered -> {
                    db.syncQueries.markFailed(outcome.reason, row.id)
                    return sent
                }
            }
        }
        return sent
    }

    private fun decode(row: Pending_op): JsonObject? =
        runCatching { json.decodeFromString(JsonObject.serializer(), row.payload_json) }.getOrNull()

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

    private companion object {
        const val SMS_BATCH = 100L
    }

    fun newIdempotencyKey(): String =
        "mob-${Nairobi.nowEpochMillis()}-${Random.nextInt(0x10000, 0xFFFFF).toString(16)}"
}
