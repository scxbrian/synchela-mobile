package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable
import ke.co.scxlabs.synchela.core.network.UploadFile

/** The iOS document picker arrives with the iPhone update. */
@Composable
actual fun rememberFilePicker(mimeTypes: List<String>, onPicked: (UploadFile?) -> Unit): () -> Unit = { onPicked(null) }
