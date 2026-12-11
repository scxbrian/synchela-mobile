package ke.co.scxlabs.synchela.core.sms

import androidx.compose.runtime.Composable

/** iPhones never let apps read SMS; capture there goes through a Shortcuts automation instead. */
class IosSmsInbox : SmsInbox {
    override val supported = false
    override fun hasPermission() = false
    override fun read(sinceMillis: Long, untilMillis: Long): List<Sms> = emptyList()
}

class IosBackgroundSend : BackgroundSend {
    override fun schedule() = Unit
}

@Composable
actual fun rememberSmsPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit> = false to { onResult(false) }
