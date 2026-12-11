package ke.co.scxlabs.synchela.core.notify

import androidx.compose.runtime.Composable

/** iPhone notifications arrive with the iPhone update. */
class IosNotifier : Notifier {
    override val supported = false
    override fun allowed() = false
    override fun show(id: Int, channel: NotifyChannel, title: String, text: String) = Unit
    override fun openSystemSettings() = Unit
}

@Composable
actual fun rememberNotificationPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit> = false to { onResult(false) }
