package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.data.local.JsonCache
import ke.co.scxlabs.synchela.data.remote.PlanDto
import ke.co.scxlabs.synchela.data.remote.ReconcileDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import kotlinx.coroutines.flow.Flow

/** The Account and Settings pages: plan and usage, balance checks, and the ledger reset. */
class AccountRepository(
    private val api: SynchelaApi,
    private val cache: JsonCache,
    private val sms: ke.co.scxlabs.synchela.core.sms.SmsCapture? = null,
) {
    /** The plan as last fetched, so the Account page shows it offline. */
    val plan: Flow<PlanDto?> = cache.observe(PLAN_KEY, PlanDto.serializer())

    suspend fun refreshPlan(): ApiError? = try {
        cache.put(PLAN_KEY, PlanDto.serializer(), api.plan())
        null
    } catch (error: ApiError) {
        error
    }

    /** Null on Free (the server answers 402) or offline: the card simply doesn't show. */
    suspend fun reconcile(): ReconcileDto? = try {
        api.reconcile()
    } catch (_: ApiError) {
        null
    }

    suspend fun syncBalance(accountId: String, balanceMinor: Long): Result<Unit> =
        runCatching { api.setAccountBalance(accountId, balanceMinor) }

    /**
     * Takes a wallet off the overview and out of the totals: one that came in from an old
     * statement or SMS, or that the person has closed. The server archives it; its past
     * transactions stay in the ledger, since the ledger never forgets.
     */
    suspend fun removeAccount(accountId: String): Result<Unit> = runCatching { api.deleteAccount(accountId) }

    /** After a reset the SMS on the phone can be read back in again from scratch. */
    suspend fun resetLedger(keepStructure: Boolean): Result<Unit> = runCatching {
        api.resetLedger(keepStructure)
        sms?.forgetHistory()
    }

    private companion object {
        const val PLAN_KEY = "billing.plan"
    }
}
