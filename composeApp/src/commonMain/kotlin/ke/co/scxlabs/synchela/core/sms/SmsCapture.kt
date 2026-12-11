package ke.co.scxlabs.synchela.core.sms

import androidx.compose.runtime.Composable
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** One text message as the phone holds it. */
data class Sms(val sender: String, val body: String, val receivedAtMillis: Long)

/** The phone's own SMS store. Android reads it; iPhones never let apps do that. */
interface SmsInbox {
    val supported: Boolean
    fun hasPermission(): Boolean

    /** Messages from [SmsSenders] that arrived after [sinceMillis] and before [untilMillis], oldest first. */
    fun read(sinceMillis: Long, untilMillis: Long = Long.MAX_VALUE): List<Sms>
}

/** Keeps sending queued SMS after the app is closed (WorkManager on Android). */
interface BackgroundSend {
    fun schedule()
}

/** The senders the server knows how to read. Anything else (people, shops, OTP services) never leaves the phone. */
object SmsSenders {
    private val known = setOf("mpesa", "ziidi", "eticaltd", "coopbank", "equity", "equitybank", "equitel")
    val names = listOf("M-PESA", "Ziidi", "Etica", "Co-op Bank", "Equity")

    fun isKnown(sender: String): Boolean = sender.lowercase().filter { it.isLetterOrDigit() } in known

    // One-time codes are secrets. The server throws them away too, but they need not travel.
    private val otp = Regex("""\b(otp|one[- ]time|verification code|pin is|do not share)\b""", RegexOption.IGNORE_CASE)
    fun isOtp(body: String): Boolean = otp.containsMatchIn(body)
}

/** How far back to read the messages already on the phone. */
enum class SmsHistory(val label: String, val days: Int?) {
    LAST_30_DAYS("Last 30 days", 30),

    /** Everything still on the phone: for people who can't get statements for the past. */
    ALL_TIME("All time", null),
}

/** The send in progress: how many messages went up in this run and how many are still queued. */
data class SmsProgress(val sent: Long, val left: Long) {
    val total: Long get() = sent + left
    val fraction: Float get() = if (total == 0L) 1f else sent.toFloat() / total
}

/**
 * Sends money messages from known senders to the server through the offline queue, so a message
 * that arrives with no signal is delivered later. The server keeps only the transaction, and
 * drops a message it has already seen, so sending one twice is harmless.
 *
 * Once anything is queued, [startSending] keeps sending until the queue is empty: in the app
 * while it is open, and through [BackgroundSend] after it is closed.
 */
class SmsCapture(
    private val inbox: SmsInbox,
    private val sync: SyncEngine,
    private val db: SynchelaDatabase,
    private val background: BackgroundSend,
    private val alerts: ke.co.scxlabs.synchela.core.notify.Alerts? = null,
    /** The server's SMS reader version, or null when it can't be asked (offline). */
    private val serverReader: suspend () -> String? = { null },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var sender: Job? = null

    val supported: Boolean get() = inbox.supported
    fun hasPermission(): Boolean = inbox.hasPermission()

    var enabled: Boolean
        get() = state(KEY_ON) == "1" && inbox.hasPermission()
        set(value) {
            put(KEY_ON, if (value) "1" else "0")
            if (value && state(KEY_SINCE) == null) put(KEY_SINCE, Clock.System.now().toEpochMilliseconds().toString())
        }

    val lastCapturedAt: Long? get() = state(KEY_LAST)?.toLongOrNull()
    val capturedCount: Int get() = state(KEY_COUNT)?.toIntOrNull() ?: 0

    /** The oldest moment the history on the phone has been read back to, if it has been. */
    val historyFrom: Long? get() = state(KEY_COVERED)?.toLongOrNull()

    /** Everything queued in the current run, sent or not. Zero between runs. */
    private val runTotal = MutableStateFlow(state(KEY_RUN)?.toLongOrNull() ?: 0L)

    /** Null when nothing is waiting; otherwise what the progress bar shows. */
    val progress: Flow<SmsProgress?> = combine(sync.pendingSms, runTotal) { left, total ->
        if (left == 0L) null else SmsProgress(sent = (maxOf(total, left) - left), left = left)
    }

    /** Queues one message if capture is on and it is a money message. True when queued. */
    fun capture(sms: Sms): Boolean {
        if (!queue(sms)) return false
        addToRun(1)
        return true
    }

    private fun queue(sms: Sms): Boolean {
        if (!enabled || !SmsSenders.isKnown(sms.sender) || SmsSenders.isOtp(sms.body)) return false
        sync.enqueue(
            SyncEngine.Op.INGEST_SMS,
            buildJsonObject {
                put("sender", sms.sender)
                put("body", sms.body)
                put("received_at", Instant.fromEpochMilliseconds(sms.receivedAtMillis).toString())
            },
        )
        if (sms.receivedAtMillis > (lastCapturedAt ?: 0L)) put(KEY_LAST, sms.receivedAtMillis.toString())
        put(KEY_COUNT, (capturedCount + 1).toString())
        return true
    }

    /**
     * Queues the money messages already on the phone, back to [history], and starts sending.
     * Only the stretch not read before is read now, so going from 30 days to all time doesn't
     * send the last 30 days twice. Returns how many were queued. Call off the main thread.
     */
    fun backfill(history: SmsHistory): Int {
        if (!enabled) return 0
        val now = Clock.System.now().toEpochMilliseconds()
        val since = history.days?.let { now - it * 86_400_000L } ?: 0L
        val until = historyFrom ?: now
        if (since >= until) return 0
        val messages = inbox.read(since, until)
        var queued = 0
        db.transaction { messages.forEach { if (queue(it)) queued += 1 } }
        put(KEY_COVERED, since.toString())
        addToRun(queued.toLong())
        startSending()
        return queued
    }

    /** Whether [history] would read anything not read already. */
    fun covers(history: SmsHistory): Boolean {
        val from = historyFrom ?: return false
        val since = history.days?.let { Clock.System.now().toEpochMilliseconds() - it * 86_400_000L } ?: 0L
        return from <= since
    }

    /**
     * Sends everything queued, in the app for as long as it is open, and hands over to the
     * background job too, so closing the app (or the phone killing it) doesn't stop the send.
     */
    fun startSending() {
        if (sender?.isActive == true) return
        sender = scope.launch {
            runCatching { resendForNewReaders() }
            if (sync.pendingSmsNow() == 0L) { finishRun(); return@launch }
            background.schedule()
            sendAll()
        }
    }

    /**
     * Sends until nothing SMS is left; true when done. Waits and tries again while offline or
     * rate-limited, and gives up after about half an hour without progress (the background
     * job keeps trying after that, when the phone is back online).
     */
    suspend fun sendAll(): Boolean {
        var stalled = 0
        var sentAny = false
        while (true) {
            val sent = runCatching { sync.drain() }.getOrDefault(0)
            if (sent > 0) sentAny = true
            if (sync.pendingSmsNow() == 0L) {
                val total = runTotal.value
                finishRun()
                if (sentAny) {
                    alerts?.messagesIn(total)
                    runCatching { alerts?.checkBudgets() } // new spending may have crossed a budget
                }
                return true
            }
            if (sent > 0) {
                stalled = 0
            } else {
                stalled += 1
                if (stalled > 40) return false
                delay(minOf(60_000L, 5_000L * stalled))
            }
        }
    }

    /**
     * Once per server reader upgrade: sends again the messages already read that the server now
     * understands better. The server has dropped their text, so this is the only way to read
     * them again; it recognises each as a duplicate and only adds what it missed.
     * v2: M-Shwari transfers state M-Shwari's balance too, which anchors that wallet.
     */
    private suspend fun resendForNewReaders() {
        if (!enabled || state(KEY_RESENT) == RESEND_VERSION) return
        // Only once the server can use them: an older one would just drop them as duplicates.
        val server = serverReader()?.toIntOrNull() ?: return
        if (server < RESEND_VERSION.toInt()) return
        val from = historyFrom ?: state(KEY_SINCE)?.toLongOrNull()
        if (from != null) {
            val again = inbox.read(from).filter { it.body.contains("M-Shwari", ignoreCase = true) }
            var queued = 0L
            db.transaction { again.forEach { if (queue(it)) queued += 1 } }
            addToRun(queued)
        }
        put(KEY_RESENT, RESEND_VERSION)
    }

    /** Kept for callers that just want one pass. */
    suspend fun send(): Int = runCatching { sync.drain() }.getOrDefault(0)

    /** After a ledger reset: the history on the phone can be read again from scratch. */
    fun forgetHistory() {
        db.syncQueries.putState(KEY_COVERED, null, Clock.System.now().toEpochMilliseconds())
    }

    private fun addToRun(count: Long) {
        if (count <= 0) return
        val next = runTotal.value + count
        runTotal.value = next
        put(KEY_RUN, next.toString())
    }

    private fun finishRun() {
        runTotal.value = 0
        put(KEY_RUN, "0")
    }

    private fun state(key: String): String? = db.syncQueries.getState(key).executeAsOneOrNull()?.state_value
    private fun put(key: String, value: String) = db.syncQueries.putState(key, value, Clock.System.now().toEpochMilliseconds())

    private companion object {
        const val KEY_ON = "sms.capture"
        const val KEY_SINCE = "sms.since"
        const val KEY_LAST = "sms.last"
        const val KEY_COUNT = "sms.count"
        const val KEY_COVERED = "sms.history_from"
        const val KEY_RUN = "sms.run_total"
        const val KEY_RESENT = "sms.resent_for"
        const val RESEND_VERSION = "2"
    }
}

/** Asks for the SMS permission. Returns (granted, ask). */
@Composable
expect fun rememberSmsPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit>
