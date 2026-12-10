package ke.co.scxlabs.synchela.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.core.sms.SmsCapture
import ke.co.scxlabs.synchela.core.sms.SmsSenders
import ke.co.scxlabs.synchela.core.sms.rememberSmsPermission
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * "SMS capture": turn on reading of new M-Pesa and bank messages, and optionally send the
 * last 30 days already on the phone. Only messages from known money senders ever leave it.
 */
@Composable
fun SmsSheet(onClose: () -> Unit) {
    val colors = Synchela.colors
    val capture = koinInject<SmsCapture>()
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(capture.enabled) }
    var busy by remember { mutableStateOf<String?>(null) }
    var count by remember { mutableIntStateOf(capture.capturedCount) }
    var denied by remember { mutableStateOf(false) }

    val (_, ask) = rememberSmsPermission { granted ->
        denied = !granted
        if (granted) { capture.enabled = true; on = true; toast("SMS capture is on.") }
    }

    fun backfill() {
        busy = "Reading the last 30 days…"
        scope.launch {
            val queued = withContext(Dispatchers.Default) { capture.backfill(30) }
            busy = if (queued == 0) null else "Sending $queued messages…"
            capture.send()
            count = capture.capturedCount
            busy = null
            toast(if (queued == 0) "No money messages in the last 30 days." else "Sent $queued messages. New entries appear in your ledger shortly.")
        }
    }

    Sheet("SMS capture", onClose) {
        if (!capture.supported) {
            Notice(message = "iPhones don't let apps read SMS. Forwarding through a Shortcuts automation is coming.", tone = NoticeTone.INFO)
            return@Sheet
        }
        Text(
            "SyncHela reads new money messages from ${SmsSenders.names.joinToString(", ")} as they arrive, even with the app closed, and adds them to your ledger. Messages from anyone else, and one-time codes, never leave the phone. The server keeps the transaction, not the message.",
            color = colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        if (denied) {
            Notice(message = "Android didn't allow it. Open the phone's Settings → Apps → SyncHela → Permissions → SMS. If it says \"Restricted setting\", first tap ⋮ on the SyncHela app page and choose \"Allow restricted settings\".", tone = NoticeTone.ERROR)
        }
        busy?.let { Notice(message = it, tone = NoticeTone.INFO) }

        if (on) {
            Text("On · $count messages captured", color = colors.accent, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
            PillButton("Add the last 30 days too", ::backfill, Modifier.fillMaxWidth(), enabled = busy == null)
            Text(
                "Messages already in your ledger (from a statement or earlier) are recognised and not added twice.",
                color = colors.ink3, fontSize = Synchela.fontSizes.xs,
            )
            PillButton(
                "Turn off", { capture.enabled = false; on = false; toast("SMS capture is off.") },
                Modifier.fillMaxWidth(), style = ButtonStyle.SOFT, enabled = busy == null,
            )
        } else {
            PillButton(
                "Turn on SMS capture",
                { if (capture.hasPermission()) { capture.enabled = true; on = true; toast("SMS capture is on.") } else ask() },
                Modifier.fillMaxWidth(),
            )
            Text("Android will ask to allow SyncHela to read SMS.", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
        }
    }
}
