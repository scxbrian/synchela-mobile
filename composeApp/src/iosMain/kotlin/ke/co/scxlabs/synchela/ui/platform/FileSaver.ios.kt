package ke.co.scxlabs.synchela.ui.platform

import androidx.compose.runtime.Composable

// Phase 8 (iOS): UIDocumentPickerViewController(forExporting:) or the share sheet.
@Composable
actual fun rememberFileSaver(mimeType: String, onSaved: (Boolean) -> Unit): (fileName: String, bytes: ByteArray) -> Unit =
    { _, _ -> onSaved(false) }
