package ke.co.scxlabs.synchela.core.sms

import androidx.compose.runtime.Composable
import ke.co.scxlabs.synchela.core.sync.SyncEngine
import ke.co.scxlabs.synchela.db.SynchelaDatabase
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

    /** Messages from [SmsSenders] that arrived after [sinceMillis], oldest first. */
    fun read(sinceMillis: Long): List<Sms>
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

/**
 * Sends money messages from known senders to the server through the offline queue, so a message
 * that arrives with no signal is delivered later. The server keeps only the transaction, and
 * drops a message it has already seen, so sending one twice is harmless.
 */
class SmsCapture(private val inbox: SmsInbox, private val sync: SyncEngine, private val db: SynchelaDatabase) {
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

    /** Queues one message if capture is on and it is a money message. True when queued. */
    fun capture(sms: Sms): Boolean {
        if (!enabled || !SmsSenders.isKnown(sms.sender) || SmsSenders.isOtp(sms.body)) return false
        sync.enqueue(
            SyncEngine.Op.INGEST_SMS,
            buildJsonObject {
                put("sender", sms.sender)
                put("body", sms.body)
                put("received_at", Instant.fromEpochMilliseconds(sms.receivedAtMillis).toString())
            },
        )
        put(KEY_LAST, sms.receivedAtMillis.toString())
        put(KEY_COUNT, (capturedCount + 1).toString())
        return true
    }

    /** Queues the money messages already on the phone from the last [days] days. Returns how many. */
    fun backfill(days: Int): Int {
        if (!enabled) return 0
        val since = Clock.System.now().toEpochMilliseconds() - days * 86_400_000L
        return inbox.read(since).count(::capture)
    }

    suspend fun send(): Int = runCatching { sync.drain() }.getOrDefault(0)

    private fun state(key: String): String? = db.syncQueries.getState(key).executeAsOneOrNull()?.state_value
    private fun put(key: String, value: String) = db.syncQueries.putState(key, value, Clock.System.now().toEpochMilliseconds())

    private companion object {
        const val KEY_ON = "sms.capture"
        const val KEY_SINCE = "sms.since"
        const val KEY_LAST = "sms.last"
        const val KEY_COUNT = "sms.count"
    }
}

/** Asks for the SMS permission. Returns (granted, ask). */
@Composable
expect fun rememberSmsPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit>
