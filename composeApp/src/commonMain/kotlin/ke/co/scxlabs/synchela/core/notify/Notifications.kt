package ke.co.scxlabs.synchela.core.notify

import androidx.compose.runtime.Composable
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import ke.co.scxlabs.synchela.domain.format.Money

/** What a notification is about. Each is its own channel, so people can mute one and keep the other. */
enum class NotifyChannel { BUDGETS, SMS }

/** The phone's notification shade. Android posts them; on iPhone this is not wired yet. */
interface Notifier {
    val supported: Boolean

    /** Allowed by the person (and, on Android 13+, by the system permission). */
    fun allowed(): Boolean

    fun show(id: Int, channel: NotifyChannel, title: String, text: String)

    /** The phone's own notification settings for SyncHela (after a "Don't allow"). */
    fun openSystemSettings()
}

/** Asks for permission to post notifications. Returns (granted, ask). Granted at once below Android 13. */
@Composable
expect fun rememberNotificationPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit>

/**
 * The notifications SyncHela sends, all from the phone itself (no push server):
 * a budget reaching 80% or going over, and the messages already on the phone all being in.
 * Each budget alert is sent once per category, level and period.
 */
class Alerts(private val api: SynchelaApi, private val db: SynchelaDatabase, private val notifier: Notifier) {

    /** Checks this month's budgets and notifies any category that newly reached 80% or 100%. */
    suspend fun checkBudgets() {
        if (!notifier.allowed()) return
        val budgets = runCatching { api.budgets("month", Nairobi.today().toString()) }.getOrNull() ?: return
        for (alert in budgets.alerts) {
            val key = "notify.budget.${budgets.periodStart}.${alert.categoryId}.${alert.status}"
            if (db.syncQueries.getState(key).executeAsOneOrNull() != null) continue
            val over = alert.status == "exceeded"
            notifier.show(
                id = key.hashCode(),
                channel = NotifyChannel.BUDGETS,
                title = if (over) "${alert.categoryName} is over budget" else "${alert.categoryName} is at ${alert.pctUsed}%",
                text = "${Money.format(alert.spentMinor)} of ${Money.format(alert.limitMinor)} this month." +
                    if (over) "" else " Slow down to stay inside it.",
            )
            db.syncQueries.putState(key, "1", Nairobi.nowEpochMillis())
        }
    }

    /** After a big batch of old messages (a backfill) has gone up. */
    fun messagesIn(count: Long) {
        if (!notifier.allowed() || count < MIN_FOR_NOTICE) return
        notifier.show(
            id = SMS_DONE_ID,
            channel = NotifyChannel.SMS,
            title = "Your messages are in",
            text = "$count money messages were read into your ledger.",
        )
    }

    private companion object {
        const val SMS_DONE_ID = 7_001
        const val MIN_FOR_NOTICE = 20L // a handful of new SMS needs no announcement
    }
}
