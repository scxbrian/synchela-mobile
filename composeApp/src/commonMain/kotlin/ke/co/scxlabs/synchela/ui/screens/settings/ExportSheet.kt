package ke.co.scxlabs.synchela.ui.screens.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.repository.ExportRepository
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.platform.rememberFileSaver
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** "Export ledger backup": a full JSON backup, or a CSV for Excel / Google Sheets. */
@Composable
fun ExportSheet(onClose: () -> Unit) {
    val export = koinInject<ExportRepository>()
    val toast = LocalToast.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val saved: (Boolean) -> Unit = { ok ->
        busy = null
        if (ok) { toast("Backup saved."); onClose() }
    }
    val saveJson = rememberFileSaver("application/json", saved)
    val saveCsv = rememberFileSaver("text/csv", saved)

    fun run(csv: Boolean) {
        error = null
        busy = "Collecting your entries…"
        scope.launch {
            try {
                val snapshot = export.fetch { n -> busy = "Collected $n entries…" }
                busy = "Choose where to save it"
                if (csv) saveCsv(export.fileName("csv"), export.csv(snapshot))
                else saveJson(export.fileName("json"), export.json(snapshot))
            } catch (e: ApiError) {
                busy = null
                error = if (e.isOffline) "You're offline. A backup needs a connection to collect everything." else e.message ?: "Couldn't make the backup."
            }
        }
    }

    Sheet("Export ledger backup", onClose) {
        Text(
            "Every account and transaction, all time. You choose where the file goes: Downloads, Google Drive, or anywhere else.",
            color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm,
        )
        error?.let { Notice(message = it, tone = NoticeTone.ERROR) }
        busy?.let { Notice(message = it, tone = NoticeTone.INFO) }
        PillButton("Spreadsheet (CSV)", { run(csv = true) }, Modifier.fillMaxWidth(), enabled = busy == null)
        Text("Opens in Excel or Google Sheets. Spending shows as negative amounts.", color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.xs)
        PillButton("Full backup (JSON)", { run(csv = false) }, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT, enabled = busy == null)
        Text("Everything the server holds about your entries, for safekeeping or moving elsewhere.", color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.xs)
    }
}
