package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

/**
 * The system photo picker (no storage permission needed). [onPicked] gets the photo already
 * cropped to a square and shrunk to a small JPEG, ready to be a profile picture; null if the
 * person backed out or the image couldn't be read.
 */
@Composable
expect fun rememberPhotoPicker(onPicked: (ByteArray?) -> Unit): () -> Unit
