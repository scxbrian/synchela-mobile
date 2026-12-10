package ke.co.scxlabs.synchela.ui.platform

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import ke.co.scxlabs.synchela.core.network.UploadFile

@Composable
actual fun rememberFilePicker(mimeTypes: List<String>, onPicked: (UploadFile?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            onPicked(null)
            return@rememberLauncherForActivityResult
        }
        val file = runCatching {
            val resolver = context.contentResolver
            val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: "statement.pdf"
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            UploadFile(name, resolver.getType(uri) ?: mimeTypes.first(), bytes)
        }.getOrNull()
        onPicked(file)
    }
    return { launcher.launch(mimeTypes.toTypedArray()) }
}
