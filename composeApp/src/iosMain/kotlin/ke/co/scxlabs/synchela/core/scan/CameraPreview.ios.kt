package ke.co.scxlabs.synchela.core.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier

// Phase 8 (iOS): an AVFoundation preview plus Apple's Vision text recognizer, also on-device.
@Composable
actual fun CameraPreview(handle: CameraHandle, modifier: Modifier, onError: (String) -> Unit) {
    LaunchedEffect(Unit) { onError("The camera scanner is coming to iPhone soon.") }
}

@Composable
actual fun rememberCameraPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit> = false to { onResult(false) }

class IosReceiptReader : ReceiptReader {
    override val available = false
    override suspend fun read(jpeg: ByteArray): ReceiptText = error("Receipt reading is coming to iPhone soon.")
}
