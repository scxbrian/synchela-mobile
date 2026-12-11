package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

/** The iOS photo picker arrives with the iPhone update. */
@Composable
actual fun rememberPhotoPicker(onPicked: (ByteArray?) -> Unit): () -> Unit = { onPicked(null) }
