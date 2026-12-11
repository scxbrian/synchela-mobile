package ke.co.scxlabs.synchela.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import ke.co.scxlabs.synchela.domain.format.Periods
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SearchResult(
    val rows: List<LedgerTransaction>,
    val total: Int,
    val summary: ke.co.scxlabs.synchela.data.remote.SearchSummaryDto?,
)

class LedgerRepository(
    private val db: SynchelaDatabase,
    private val api: SynchelaApi,
    private val cache: ke.co.scxlabs.synchela.data.local.JsonCache,
) {
    /** The full entry for the detail page, as last fetched; null until the first fetch lands. */
    fun observeDetail(id: String): Flow<ke.co.scxlabs.synchela.data.remote.TransactionDetailDto?> =
        cache.observe("tx.detail:$id", ke.co.scxlabs.synchela.data.remote.TransactionDetailDto.serializer())

    suspend fun refreshDetail(id: String): ApiError? = try {
        cache.put("tx.detail:$id", ke.co.scxlabs.synchela.data.remote.TransactionDetailDto.serializer(), api.transaction(id))
        null
    } catch (error: ApiError) {
        error
    }

    fun periodKey(granularity: String, anchorDate: String) = Periods.key(granularity, anchorDate)

    fun observe(granularity: String, anchorDate: String, limit: Long = PAGE, offset: Long = 0):
        Flow<List<LedgerTransaction>> =
        db.transactionQueries.selectByPeriod(periodKey(granularity, anchorDate), limit, offset)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    fun observeOne(id: String): Flow<LedgerTransaction?> =
        db.transactionQueries.selectOne(id)
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { it?.toDomain() }

    fun cachedCount(granularity: String, anchorDate: String): Long =
        db.transactionQueries.countByPeriod(periodKey(granularity, anchorDate)).executeAsOne()

    suspend fun refresh(
        granularity: String,
        anchorDate: String,
        kind: String? = null,
        account: String? = null,
    ): Result<Int> {
        val key = periodKey(granularity, anchorDate)
        val page = try {
            api.transactions(granularity, anchorDate, kind = kind, account = account, limit = PAGE.toInt())
        } catch (error: ApiError) {
            return Result.failure(error)
        }

        val syncedAt = Nairobi.nowEpochMillis()
        db.transaction {
            page.transactions.forEach { tx ->
                db.transactionQueries.upsert(
                    id = tx.id,
                    occurred_on = tx.occurredOn,
                    occurred_at = tx.occurredAt,
                    kind = tx.kind,
                    title = tx.title,
                    amount_minor = tx.amountMinor,
                    fee_minor = tx.feeMinor,
                    category = tx.category,
                    account_id = tx.account?.id,
                    account_name = tx.account?.name,
                    to_account_id = tx.toAccount?.id,
                    to_account_name = tx.toAccount?.name,
                    source = tx.source,
                    period_key = key,
                    synced_at = syncedAt,
                )
            }
            db.transactionQueries.deleteStaleInPeriod(key, syncedAt)
        }
        return Result.success(page.total)
    }

    /** An all-time search, as the web's Ledger does: the rows, how many match, and the spotlight. */
    suspend fun search(query: String, limit: Int = PAGE.toInt()): Result<SearchResult> =
        try {
            val page = api.transactions(
                granularity = "all",
                anchorDate = Nairobi.today().toString(),
                query = query,
                allTime = true,
                limit = limit,
            )
            Result.success(SearchResult(page.transactions.map { it.toDomain() }, page.total, page.summary))
        } catch (error: ApiError) {
            Result.failure(error)
        }

    companion object {
        const val PAGE = 100L
    }
}
