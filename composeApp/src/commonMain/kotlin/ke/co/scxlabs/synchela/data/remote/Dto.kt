package ke.co.scxlabs.synchela.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * These mirror the API's JSON exactly, field name for field name. Nothing is renamed on the
 * way in: a mismatch should fail here, at the edge, and not three layers up.
 */

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    @SerialName("display_name") val displayName: String? = null,
)

/** POST /auth/login and /auth/register. `token` is present only when device_name was sent. */
@Serializable
data class AuthDto(val user: UserDto, val token: String? = null)

/** GET /auth/me */
@Serializable
data class MeDto(val user: UserDto)

@Serializable
data class PeriodDto(val from: String, val to: String)

@Serializable
data class FlowsDto(
    @SerialName("income_minor") val incomeMinor: Long = 0,
    @SerialName("expenses_minor") val expensesMinor: Long = 0,
    @SerialName("saved_minor") val savedMinor: Long = 0,
    @SerialName("fees_minor") val feesMinor: Long = 0,
    val previous: FlowsDto? = null,
)

@Serializable
data class AccountSummaryDto(
    val id: String,
    val name: String,
    val type: String,
    @SerialName("balance_minor") val balanceMinor: Long,
)

@Serializable
data class AccountRefDto(val id: String? = null, val name: String? = null)

@Serializable
data class TransactionDto(
    val id: String,
    @SerialName("occurred_on") val occurredOn: String,
    val kind: String,
    val title: String,
    @SerialName("amount_minor") val amountMinor: Long = 0,
    @SerialName("fee_minor") val feeMinor: Long = 0,
    val category: String? = null,
    val account: AccountRefDto? = null,
    @SerialName("to_account") val toAccount: AccountRefDto? = null,
    val source: String? = null,
)

/** GET /overview */
@Serializable
data class OverviewDto(
    val granularity: String,
    @SerialName("anchor_date") val anchorDate: String,
    val month: String,
    val period: PeriodDto,
    @SerialName("previous_period") val previousPeriod: PeriodDto? = null,
    @SerialName("total_balance_minor") val totalBalanceMinor: Long,
    @SerialName("total_saved_minor") val totalSavedMinor: Long,
    val accounts: List<AccountSummaryDto> = emptyList(),
    val summary: FlowsDto,
    @SerialName("recent_transactions") val recentTransactions: List<TransactionDto> = emptyList(),
)

/** GET /transactions */
@Serializable
data class TransactionsPageDto(
    val granularity: String,
    val month: String,
    @SerialName("all_time") val allTime: Boolean = false,
    val period: PeriodDto? = null,
    val total: Int = 0,
    val summary: FlowsDto? = null,
    val transactions: List<TransactionDto> = emptyList(),
)

/** GET /accounts */
@Serializable
data class AccountsDto(val accounts: List<LedgerAccountDto> = emptyList())

@Serializable
data class LedgerAccountDto(
    val id: String,
    val name: String,
    val kind: String,
    val subtype: String? = null,
    val archived: Boolean = false,
)

/** POST /transactions — the response the server gives back for a created transaction. */
@Serializable
data class CreatedTransactionDto(val id: String? = null)
