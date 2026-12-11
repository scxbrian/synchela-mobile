package ke.co.scxlabs.synchela.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import ke.co.scxlabs.synchela.ui.components.SmsHistoryChoice
import ke.co.scxlabs.synchela.ui.components.SmsSendProgress
import ke.co.scxlabs.synchela.ui.theme.Synchela
import org.koin.compose.koinInject

/**
 * "SMS capture": turn on reading of new M-Pesa and bank messages, and optionally send the
 * last 30 days or everything already on the phone, with a live count while it sends. Only
 * messages from known money senders ever leave it.
 */
@Composable
fun SmsSheet(onClose: () -> Unit) {
    val colors = Synchela.colors
    val capture = koinInject<SmsCapture>()
    val toast = LocalToast.current
    var on by remember { mutableStateOf(capture.enabled) }
    var count by remember { mutableIntStateOf(capture.capturedCount) }
    var denied by remember { mutableStateOf(false) }

    val (_, ask) = rememberSmsPermission { granted ->
        denied = !granted
        if (granted) { capture.enabled = true; on = true; toast("SMS capture is on. Choose how far back to read.") }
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
        if (on) {
            Text("On · $count messages captured", color = colors.accent, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
            SmsSendProgress()
            SmsHistoryChoice(onQueued = { history, queued ->
                count = capture.capturedCount
                toast(if (queued == 0) "No new money messages in ${history.label.lowercase()}." else "Sending $queued messages. You can close this; it carries on.")
            })
            PillButton(
                "Turn off", { capture.enabled = false; on = false; toast("SMS capture is off.") },
                Modifier.fillMaxWidth(), style = ButtonStyle.SOFT,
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
