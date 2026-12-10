package ke.co.scxlabs.synchela.core.scan

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** What the phone read off a receipt photo. The photo itself never leaves the phone. */
data class ReceiptText(
    /** The printed text, one physical row per line (label and amount kept together). */
    val text: String,
    /** The KRA eTIMS QR code's contents, when one was found. */
    val qr: String?,
)

/** On-device text and QR reading (ML Kit on Android). */
interface ReceiptReader {
    val available: Boolean

    /** [jpeg] is a photo; throws if nothing could be read. */
    suspend fun read(jpeg: ByteArray): ReceiptText
}

/** The live camera. The platform fills in [capture] and [torch] once the preview is running. */
class CameraHandle {
    var capture: (suspend () -> ByteArray?)? = null
    var torch: ((Boolean) -> Unit)? = null
}

/** A full-bleed camera preview bound to [handle]; [onError] if the camera can't start. */
@Composable
expect fun CameraPreview(handle: CameraHandle, modifier: Modifier, onError: (String) -> Unit)

/** Asks for camera permission when needed. Returns a function that asks; [onResult] gets the answer. */
@Composable
expect fun rememberCameraPermission(onResult: (Boolean) -> Unit): Pair<Boolean, () -> Unit>
