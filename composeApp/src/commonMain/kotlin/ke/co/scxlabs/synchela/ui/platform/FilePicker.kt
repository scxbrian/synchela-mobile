package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable
import ke.co.scxlabs.synchela.core.network.UploadFile

/**
 * The system's own document picker, which needs no storage permission. Returns a function that
 * opens it; [onPicked] gets the file, or null if the person backed out or it couldn't be read.
 */
@Composable
expect fun rememberFilePicker(mimeTypes: List<String>, onPicked: (UploadFile?) -> Unit): () -> Unit
