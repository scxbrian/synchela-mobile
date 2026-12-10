package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

/**
 * The system's "save as" screen, so the person picks the folder (Downloads, Drive...) and no
 * storage permission is needed. Returns a function taking the file name and its bytes;
 * [onSaved] says whether it was written.
 */
@Composable
expect fun rememberFileSaver(mimeType: String, onSaved: (Boolean) -> Unit): (fileName: String, bytes: ByteArray) -> Unit
