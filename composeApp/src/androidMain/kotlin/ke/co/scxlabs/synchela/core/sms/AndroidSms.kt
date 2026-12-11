package ke.co.scxlabs.synchela.core.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AndroidSmsInbox(private val context: Context) : SmsInbox {
    override val supported = true

    override fun hasPermission(): Boolean =
        listOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS).all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    override fun read(sinceMillis: Long, untilMillis: Long): List<Sms> {
        if (!hasPermission()) return emptyList()
        val out = mutableListOf<Sms>()
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} > ? AND ${Telephony.Sms.DATE} <= ?",
            arrayOf(sinceMillis.toString(), untilMillis.toString()),
            "${Telephony.Sms.DATE} ASC",
        )?.use { c ->
            while (c.moveToNext()) {
                val sender = c.getString(0) ?: continue
                if (!SmsSenders.isKnown(sender)) continue
                out += Sms(sender, c.getString(1) ?: continue, c.getLong(2))
            }
        }
        return out
    }
}

/**
 * Wakes for every incoming SMS (Android delivers them to the app even when it is closed).
 * Long messages arrive in parts; they are joined per sender before anything is checked.
 */
class SmsReceiver : BroadcastReceiver(), KoinComponent {
    private val capture: SmsCapture by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val messages = parts.filterNotNull().groupBy { it.originatingAddress.orEmpty() }.map { (sender, pieces) ->
            Sms(sender, pieces.joinToString("") { it.messageBody.orEmpty() }, pieces.first().timestampMillis)
        }
        val pending = goAsync()
        scope.launch {
            try {
                // Queued here; sent by the capture's sender, which hands over to WorkManager so
                // the send survives this receiver's few seconds of life.
                if (messages.count { runCatching { capture.capture(it) }.getOrDefault(false) } > 0) capture.startSending()
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

/** Sends queued SMS with the app closed. Runs when there is a network; retried with backoff. */
class SmsSendWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val capture: SmsCapture by inject()

    override suspend fun doWork(): Result = if (capture.sendAll()) Result.success() else Result.retry()
}

class AndroidBackgroundSend(private val context: Context) : BackgroundSend {
    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<SmsSendWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // KEEP: one send job at a time; it runs until the queue is empty.
        WorkManager.getInstance(context).enqueueUniqueWork("sms-send", ExistingWorkPolicy.KEEP, request)
    }
}

@Composable
actual fun rememberSmsPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val inbox = remember { AndroidSmsInbox(context) }
    var granted by remember { mutableStateOf(inbox.hasPermission()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = result.values.all { it }
        onResult(granted)
    }
    return granted to { launcher.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)) }
}
