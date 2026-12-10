package ke.co.scxlabs.synchela.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import ke.co.scxlabs.synchela.core.network.ApiClient
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.BudgetsDto
import ke.co.scxlabs.synchela.data.remote.PayrollDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import ke.co.scxlabs.synchela.domain.format.Periods
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Offline-first like Home: the screen reads the last answer for its period from the database,
 * and a refresh replaces it. The server's response is kept whole (as JSON in sync_state) rather
 * than in its own tables: budgets are a small roll-up the server computes, and re-deriving
 * spent-vs-limit on the device would drift from the web.
 *
 * Setting a limit or a salary is online only. Those are settings, not ledger entries, so they
 * don't go through the outbox; a failure is shown and nothing is half-saved.
 */
class BudgetsRepository(
    private val db: SynchelaDatabase,
    private val api: SynchelaApi,
) {
    private val json = ApiClient.DefaultJson

    private fun cacheKey(granularity: String, anchorDate: String) =
        "budgets:${Periods.key(if (granularity == "all") "month" else granularity, anchorDate)}"

    fun observe(granularity: String, anchorDate: String): Flow<BudgetsDto?> =
        db.syncQueries.getState(cacheKey(granularity, anchorDate))
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { row ->
                row?.state_value?.let { runCatching { json.decodeFromString(BudgetsDto.serializer(), it) }.getOrNull() }
            }

    /** Returns null on success, or the error to show beside the cached figures. */
    suspend fun refresh(granularity: String, anchorDate: String): ApiError? {
        val fetched = try {
            api.budgets(granularity, anchorDate)
        } catch (error: ApiError) {
            return error
        }
        db.syncQueries.putState(
            cacheKey(granularity, anchorDate),
            json.encodeToString(BudgetsDto.serializer(), fetched),
            Nairobi.nowEpochMillis(),
        )
        return null
    }

    suspend fun setLimit(categoryId: String, limitMinor: Long): Result<Unit> =
        runCatching { api.setBudget(categoryId, limitMinor) }

    suspend fun removeLimit(categoryId: String): Result<Unit> =
        runCatching { api.removeBudget(categoryId) }

    suspend fun setSalary(input: ke.co.scxlabs.synchela.data.remote.PayrollInput): Result<PayrollDto> =
        runCatching { api.setPayroll(input) }

    suspend fun clearSalary(): Result<Unit> = runCatching { api.clearPayroll() }

    /** A new expense category, with its monthly limit when one is given (the web's "+ Add"). */
    suspend fun createCategory(name: String, limitMinor: Long?): Result<Unit> = runCatching {
        val id = api.createCategory(name, "expense")
        if (id != null && limitMinor != null && limitMinor > 0) api.setBudget(id, limitMinor)
    }
}
