package ke.co.scxlabs.synchela.ui.screens.importing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.network.UploadFile
import ke.co.scxlabs.synchela.data.remote.ImportProviderDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.data.repository.ImportJobs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MAX_PDF_BYTES = 10 * 1024 * 1024

/** The web's FALLBACK_PROVIDERS, for when the list can't be fetched. */
private val FALLBACK = listOf(
    ImportProviderDto("mpesa", "Safaricom M-Pesa", "mobile_money"),
    ImportProviderDto("etica", "Etica Capital MMF", "mmf"),
    ImportProviderDto("coop", "Co-operative Bank", "bank"),
    ImportProviderDto("equity", "Equity Bank", "bank"),
)

data class ImportUiState(
    val providers: List<ImportProviderDto> = FALLBACK,
    val category: String = "mobile_money",
    val providerKey: String = "mpesa",
    val file: UploadFile? = null,
    val password: String = "",
    val uploading: Boolean = false,
    val result: String? = null,
    /** Free plan out of statement imports (402). */
    val needsPro: Boolean = false,
    // "Request support"
    val requestOpen: Boolean = false,
    val reqCategory: String = "mmf",
    val reqName: String = "",
    val reqNotes: String = "",
    val reqFile: UploadFile? = null,
    val requesting: Boolean = false,
    val message: String? = null,
)

class ImportViewModel(private val api: SynchelaApi, private val jobs: ImportJobs) : ViewModel() {
    private val _state = MutableStateFlow(ImportUiState())
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val list = runCatching { api.importProviders().providers }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return@launch
            _state.update { s -> s.copy(providers = list, providerKey = list.firstOrNull { it.category == s.category }?.key.orEmpty()) }
        }
    }

    fun setCategory(category: String) = _state.update { s ->
        s.copy(category = category, providerKey = s.providers.firstOrNull { it.category == category }?.key.orEmpty(), result = null)
    }

    fun update(change: (ImportUiState) -> ImportUiState) = _state.update(change)

    fun pick(file: UploadFile?) {
        if (file == null) return
        if (file.bytes.size > MAX_PDF_BYTES) {
            _state.update { it.copy(message = "Statement PDF must be 10 MB or smaller.") }
            return
        }
        _state.update { it.copy(file = file, result = null) }
    }

    fun upload() {
        val s = _state.value
        val file = s.file ?: return say("Choose a statement PDF to upload.")
        if (s.providerKey.isEmpty()) return say("Select a supported institution first, or request support below.")
        _state.update { it.copy(uploading = true, result = null, needsPro = false) }
        viewModelScope.launch {
            try {
                val job = api.uploadStatement(s.providerKey, file, s.password.trim())
                jobs.track(job)
                _state.update { it.copy(uploading = false, file = null, password = "", result = "Uploaded! Processing in the background. Feel free to keep browsing.", message = "Statement queued. We'll show you when it's ready.") }
            } catch (e: ApiError) {
                val pro = e is ApiError.Http && e.status == 402
                _state.update {
                    it.copy(
                        uploading = false,
                        needsPro = pro,
                        result = when {
                            e.isOffline -> "You're offline. Uploading a statement needs a connection."
                            else -> e.message ?: "Could not upload statement PDF."
                        },
                    )
                }
            }
        }
    }

    fun request() {
        val s = _state.value
        if (s.reqName.isBlank()) return
        if ((s.reqFile?.bytes?.size ?: 0) > MAX_PDF_BYTES) return say("The sample PDF must be 10 MB or smaller.")
        _state.update { it.copy(requesting = true) }
        viewModelScope.launch {
            try {
                api.requestProvider(s.reqCategory, s.reqName.trim(), s.reqNotes.trim(), s.reqFile)
                _state.update { it.copy(requesting = false, requestOpen = false, reqName = "", reqNotes = "", reqFile = null, message = "Request submitted for ${s.reqName.trim()}.") }
            } catch (e: ApiError) {
                _state.update { it.copy(requesting = false, message = if (e.isOffline) "You're offline. Try again with a connection." else e.message ?: "Could not submit institution request.") }
            }
        }
    }

    private fun say(text: String) = _state.update { it.copy(message = text) }

    fun messageShown() = _state.update { it.copy(message = null) }
}
