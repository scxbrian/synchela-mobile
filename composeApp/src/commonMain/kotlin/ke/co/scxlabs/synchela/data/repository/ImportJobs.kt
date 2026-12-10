package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.remote.ImportJobDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The web's lib/import-jobs.js: one statement import at a time, polled until it finishes,
 * shown as a bar above the nav so the person can keep browsing meanwhile.
 */
class ImportJobs(private val api: SynchelaApi) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _job = MutableStateFlow<ImportJobDto?>(null)
    val job: StateFlow<ImportJobDto?> = _job.asStateFlow()
    private var polling: Job? = null

    fun track(job: ImportJobDto) {
        _job.value = job
        val id = job.jobId ?: return
        polling?.cancel()
        polling = scope.launch {
            var misses = 0
            while (true) {
                delay(1_500)
                val next = try {
                    api.importJob(id)
                } catch (e: ApiError) {
                    // A blip in signal: keep trying for a while. A 404 means the server forgot it.
                    misses += 1
                    if ((e is ApiError.Http && e.status == 404) || misses > 40) {
                        _job.value = ImportJobDto(jobId = id, status = "failed", error = if (e is ApiError.Http && e.status == 404) "The server lost track of this import. Check the ledger, then try again if it's missing." else "Lost connection while importing. Check the ledger in a moment.")
                        return@launch
                    }
                    continue
                }
                misses = 0
                _job.value = next
                if (next.status != "processing") return@launch
            }
        }
    }

    fun dismiss() {
        polling?.cancel()
        _job.value = null
    }
}
