package ke.co.scxlabs.synchela.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.domain.format.Periods
import ke.co.scxlabs.synchela.db.SynchelaDatabase
import ke.co.scxlabs.synchela.domain.model.Overview
import ke.co.scxlabs.synchela.domain.model.PayrollSummary
import ke.co.scxlabs.synchela.data.local.JsonCache
import ke.co.scxlabs.synchela.data.remote.PayrollDto
import ke.co.scxlabs.synchela.data.remote.TransactionDto
import kotlinx.serialization.Serializable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Offline-first: the screen reads the database and only the database, and a refresh writes to
 * it. So a cold start with no signal shows the last known numbers immediately, and a
 * successful refresh updates the screen without the screen asking again.
 *
 * The overview is cached as the server computed it rather than re-derived on the device: the
 * roll-up rules (what counts as liquid, what counts as saved, which rows are excluded) live
 * in one place, and an offline screen that recomputed them would quietly disagree.
 */
/**
 * The parts of the overview response that have no column in the overview table. Kept as JSON
 * beside it, so adding them needed no database migration.
 */
@Serializable
data class OverviewExtras(
    val previousFrom: String? = null,
    val previousTo: String? = null,
    val payroll: PayrollDto? = null,
    val accountDeltas: Map<String, Long> = emptyMap(),
    /** Account ids in order of most recent activity, the order the web shows the tiles in. */
    val accountOrder: List<String> = emptyList(),
)

class OverviewRepository(
    private val db: SynchelaDatabase,
    private val api: SynchelaApi,
    private val cache: JsonCache,
) {
    fun periodKey(granularity: String, anchorDate: String) = Periods.key(granularity, anchorDate)

    fun observe(granularity: String, anchorDate: String): Flow<Overview?> {
        val key = periodKey(granularity, anchorDate)
        val snapshot = db.overviewQueries.select(key)
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
        val accounts = db.accountQueries.selectAll()
            .asFlow()
            .mapToList(Dispatchers.Default)
        val recent = db.transactionQueries.selectRecent(RECENT_LIMIT)
            .asFlow()
            .mapToList(Dispatchers.Default)

        val extras = cache.observe(extrasKey(key), OverviewExtras.serializer())

        return combine(snapshot, accounts, recent, extras) { row, accountRows, recentRows, extra ->
            row?.toDomain(
                accounts = accountRows.map { it.toDomain() },
                recent = recentRows.map { it.toDomain() },
            )?.copy(
                previousFrom = extra?.previousFrom,
                previousTo = extra?.previousTo,
                payroll = extra?.payroll?.let {
                    PayrollSummary(
                        locked = it.locked,
                        hasPayroll = it.hasPayroll && it.grossMinor > 0,
                        netPayMinor = it.netPayMinor,
                        totalDeductionsMinor = it.totalDeductionsMinor,
                        effectiveTaxRatePct = it.effectiveTaxRatePct,
                    )
                },
                accountDeltas = extra?.accountDeltas.orEmpty(),
            )?.let { overview ->
                val rank = extra?.accountOrder.orEmpty().withIndex().associate { (i, id) -> id to i }
                overview.copy(accounts = overview.accounts.sortedBy { rank[it.id] ?: Int.MAX_VALUE })
            }
        }
    }

    /** Returns null on success, or the error to show beside the cached data. */
    suspend fun refresh(granularity: String, anchorDate: String): ApiError? {
        val key = periodKey(granularity, anchorDate)
        val fetched = try {
            api.overview(granularity, anchorDate)
        } catch (error: ApiError) {
            return error
        }

        val syncedAt = Nairobi.nowEpochMillis()
        db.transaction {
            db.overviewQueries.upsert(
                period_key = key,
                granularity = fetched.granularity,
                anchor_date = fetched.anchorDate,
                month = fetched.month,
                period_from = fetched.period.from,
                period_to = fetched.period.to,
                total_balance_minor = fetched.totalBalanceMinor,
                total_saved_minor = fetched.totalSavedMinor,
                income_minor = fetched.summary.incomeMinor,
                expenses_minor = fetched.summary.expensesMinor,
                saved_minor = fetched.summary.savedMinor,
                fees_minor = fetched.summary.feesMinor,
                prev_income_minor = fetched.summary.previous?.incomeMinor,
                prev_expenses_minor = fetched.summary.previous?.expensesMinor,
                prev_saved_minor = fetched.summary.previous?.savedMinor,
                prev_fees_minor = fetched.summary.previous?.feesMinor,
                synced_at = syncedAt,
            )

            fetched.accounts.forEach { account ->
                db.accountQueries.upsert(
                    id = account.id,
                    name = account.name,
                    type = account.type,
                    balance_minor = account.balanceMinor,
                    archived = 0L,
                    synced_at = syncedAt,
                )
            }
            // An account closed or renamed on another device must not linger here.
            db.accountQueries.deleteMissing(syncedAt)

            fetched.recentTransactions.forEach { tx ->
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
                    period_key = Periods.key("month", "${fetched.month}-01"),
                    synced_at = syncedAt,
                )
            }
            db.syncQueries.putState(SYNC_KEY_OVERVIEW, syncedAt.toString(), syncedAt)
        }
        cache.put(
            extrasKey(key),
            OverviewExtras.serializer(),
            OverviewExtras(
                previousFrom = fetched.previousPeriod?.from,
                previousTo = fetched.previousPeriod?.to,
                payroll = fetched.payroll,
                accountDeltas = accountDeltas(fetched.recentTransactions),
                accountOrder = fetched.recentTransactions
                    .flatMap { listOfNotNull(it.account?.id, it.toAccount?.id) }
                    .distinct(),
            ),
        )
        return null
    }

    fun lastSyncedAt(): Flow<Long?> = db.syncQueries.getState(SYNC_KEY_OVERVIEW)
        .asFlow()
        .mapToOneOrNull(Dispatchers.Default)
        .map { it?.state_value?.toLongOrNull() }

    private fun extrasKey(periodKey: String) = "overview.extras:$periodKey"

    companion object {
        /**
         * The web's computeAccountDeltas: each recent entry's effect on its account(s), fees
         * included, summed per account. Only the sign is shown.
         */
        fun accountDeltas(transactions: List<TransactionDto>): Map<String, Long> {
            val deltas = mutableMapOf<String, Long>()
            fun add(id: String?, delta: Long) {
                if (id != null) deltas[id] = (deltas[id] ?: 0L) + delta
            }
            transactions.forEach { tx ->
                val amount = tx.amountMinor
                val fee = tx.feeMinor
                when (tx.kind) {
                    "income" -> add(tx.account?.id, amount - fee)
                    "expense" -> add(tx.account?.id, -(amount + fee))
                    "transfer" -> {
                        add(tx.account?.id, -(amount + fee))
                        add(tx.toAccount?.id, amount)
                    }
                }
            }
            return deltas
        }

        const val RECENT_LIMIT = 5L
        const val SYNC_KEY_OVERVIEW = "overview.synced_at"
    }
}
