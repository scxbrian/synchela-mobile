package ke.co.scxlabs.synchela.domain.model

/** The signed-in person. */
data class Session(val userId: String, val email: String, val displayName: String?)

/** An account as the overview lists it: `type` is already resolved by the server. */
data class AccountSummary(
    val id: String,
    val name: String,
    val type: String,
    val balanceMinor: Long,
)

data class AccountRef(val id: String?, val name: String?)

data class LedgerTransaction(
    val id: String,
    val occurredOn: String,
    val kind: String,
    val title: String,
    val amountMinor: Long,
    val feeMinor: Long,
    val category: String?,
    val account: AccountRef?,
    val toAccount: AccountRef?,
    val source: String?,
)

/** The four numbers the summary band shows. `saved` is savings movement, not net flow. */
data class Flows(
    val incomeMinor: Long,
    val expensesMinor: Long,
    val savedMinor: Long,
    val feesMinor: Long,
)

data class Overview(
    val granularity: String,
    val anchorDate: String,
    val month: String,
    val periodFrom: String,
    val periodTo: String,
    /** Liquid money only. Savings and MMF balances are in [totalSavedMinor]. */
    val totalBalanceMinor: Long,
    val totalSavedMinor: Long,
    val flows: Flows,
    val previous: Flows?,
    val accounts: List<AccountSummary>,
    val recent: List<LedgerTransaction>,
)

/**
 * What every offline-first screen shows: whatever is cached, plus whether a refresh is in
 * flight and whether the last one failed. `data` being non-null with `error` set is the
 * normal offline case, not a contradiction.
 */
data class Loaded<T>(
    val data: T? = null,
    val refreshing: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val syncedAtMillis: Long? = null,
) {
    val isEmpty: Boolean get() = data == null
}
