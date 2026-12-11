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
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("has_password") val hasPassword: Boolean = true,
    val onboarding: OnboardingDto? = null,
    /** Older servers don't send it: treat the address as fine rather than nag. */
    @SerialName("email_verified") val emailVerified: Boolean = true,
)

@Serializable
data class OnboardingDto(
    val goal: String? = null,
    val completed: Boolean = true,
    @SerialName("heard_from") val heardFrom: String? = null,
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
    @SerialName("occurred_at") val occurredAt: String? = null,
    val kind: String,
    val title: String,
    @SerialName("amount_minor") val amountMinor: Long = 0,
    @SerialName("fee_minor") val feeMinor: Long = 0,
    val category: String? = null,
    val account: AccountRefDto? = null,
    @SerialName("to_account") val toAccount: AccountRefDto? = null,
    val source: String? = null,
)

/** GET /transactions/{id}: one entry with everything the detail page shows. */
@Serializable
data class TransactionDetailDto(
    val id: String,
    @SerialName("occurred_on") val occurredOn: String,
    @SerialName("occurred_at") val occurredAt: String? = null,
    val kind: String,
    val title: String,
    val note: String? = null,
    @SerialName("amount_minor") val amountMinor: Long = 0,
    @SerialName("fee_minor") val feeMinor: Long = 0,
    val category: String? = null,
    val account: AccountRefDto? = null,
    @SerialName("to_account") val toAccount: AccountRefDto? = null,
    val source: String? = null,
    @SerialName("external_ref") val externalRef: String? = null,
    @SerialName("counterparty_name") val counterpartyName: String? = null,
    @SerialName("counterparty_ref") val counterpartyRef: String? = null,
    @SerialName("balance_after_minor") val balanceAfterMinor: Long? = null,
    @SerialName("exclude_from_totals") val excludeFromTotals: Boolean = false,
)

@Serializable
data class TransactionEnvelopeDto(val transaction: TransactionDetailDto)

/** GET /billing/plan */
@Serializable
data class PlanDto(
    val plan: String = "free",
    /** "free" | "trialing" | "active" */
    val status: String = "free",
    val interval: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("trial_days_left") val trialDaysLeft: Int? = null,
    val limits: PlanLimitsDto = PlanLimitsDto(),
    val prices: List<PriceDto> = emptyList(),
    val offer: OfferDto? = null,
)

@Serializable
data class PlanLimitsDto(
    val statements: UsageLimitDto? = null,
    val rules: UsageLimitDto? = null,
    val budgets: UsageLimitDto? = null,
)

@Serializable
data class PriceDto(val plan: String, @SerialName("amount_minor") val amountMinor: Long = 0)

@Serializable
data class OfferDto(val label: String? = null)

/** GET /reconcile (Pro): where a provider's SMS balance disagrees with the ledger. */
@Serializable
data class ReconcileDto(val providers: List<ReconcileProviderDto> = emptyList())

@Serializable
data class ReconcileProviderDto(
    val provider: String,
    @SerialName("account_id") val accountId: String,
    val mismatches: List<MismatchDto> = emptyList(),
)

@Serializable
data class MismatchDto(
    @SerialName("transaction_id") val transactionId: String? = null,
    val reference: String? = null,
    val title: String? = null,
    @SerialName("occurred_at") val occurredAt: String? = null,
    @SerialName("expected_minor") val expectedMinor: Long = 0,
    @SerialName("reported_minor") val reportedMinor: Long = 0,
    @SerialName("delta_minor") val deltaMinor: Long = 0,
    @SerialName("is_root_cause") val isRootCause: Boolean = false,
    val reason: String? = null,
    @SerialName("fix_hint") val fixHint: String? = null,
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
    /** Net pay and deductions for Home's two pills; `locked` on the Free plan. */
    val payroll: PayrollDto? = null,
)

/** GET /transactions */
@Serializable
data class TransactionsPageDto(
    val granularity: String,
    val month: String,
    @SerialName("all_time") val allTime: Boolean = false,
    val period: PeriodDto? = null,
    val total: Int = 0,
    /** Only on all-time results (a search): the "All-time spotlight" card's figures. */
    val summary: SearchSummaryDto? = null,
    val transactions: List<TransactionDto> = emptyList(),
)

@Serializable
data class SearchSummaryDto(
    @SerialName("tx_count") val txCount: Int = 0,
    @SerialName("spent_minor") val spentMinor: Long = 0,
    @SerialName("received_minor") val receivedMinor: Long = 0,
    @SerialName("transfer_minor") val transferMinor: Long = 0,
    @SerialName("first_seen") val firstSeen: String? = null,
    @SerialName("last_seen") val lastSeen: String? = null,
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

// ---- GET /budgets ----------------------------------------------------------------------

@Serializable
data class BudgetItemDto(
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String,
    @SerialName("monthly_limit_minor") val monthlyLimitMinor: Long? = null,
    /** The monthly limit scaled to the period shown (a week is 12/52 of a month). */
    @SerialName("limit_minor") val limitMinor: Long? = null,
    @SerialName("spent_minor") val spentMinor: Long = 0,
    @SerialName("remaining_minor") val remainingMinor: Long? = null,
    @SerialName("pct_used") val pctUsed: Double? = null,
    /** "ok" | "warning" (80%+) | "exceeded" (100%+) | "unbudgeted" */
    val status: String = "unbudgeted",
)

/**
 * The statutory payroll block. On Free it is an empty calculation with `locked = true`; the
 * same object comes back from PUT /budgets/payroll (without `locked`).
 */
@Serializable
data class PayrollDto(
    @SerialName("has_payroll") val hasPayroll: Boolean = false,
    @SerialName("gross_minor") val grossMinor: Long = 0,
    @SerialName("paye_minor") val payeMinor: Long = 0,
    @SerialName("shif_minor") val shifMinor: Long = 0,
    @SerialName("nssf_minor") val nssfMinor: Long = 0,
    @SerialName("housing_levy_minor") val housingLevyMinor: Long = 0,
    @SerialName("total_deductions_minor") val totalDeductionsMinor: Long = 0,
    @SerialName("net_pay_minor") val netPayMinor: Long = 0,
    @SerialName("effective_tax_rate_pct") val effectiveTaxRatePct: Double = 0.0,
    @SerialName("statutory_deductions_minor") val statutoryDeductionsMinor: Long = 0,
    @SerialName("sacco_minor") val saccoMinor: Long = 0,
    @SerialName("loan_minor") val loanMinor: Long = 0,
    @SerialName("other_deductions_minor") val otherDeductionsMinor: Long = 0,
    /** SACCO, loans and other check-offs together. */
    @SerialName("voluntary_deductions_minor") val voluntaryDeductionsMinor: Long = 0,
    @SerialName("working_days_per_month") val workingDaysPerMonth: Int = 22,
    @SerialName("hours_per_day") val hoursPerDay: Double = 8.0,
    @SerialName("daily_net_minor") val dailyNetMinor: Long = 0,
    @SerialName("hourly_net_minor") val hourlyNetMinor: Long = 0,
    val locked: Boolean = false,
)

/** What the salary sheet sends to PUT /budgets/payroll. */
data class PayrollInput(
    val grossMinor: Long,
    val saccoMinor: Long = 0,
    val loanMinor: Long = 0,
    val otherMinor: Long = 0,
    val workingDays: Int = 22,
    val hoursPerDay: Double = 8.0,
)

@Serializable
data class CreatedAccountDto(val account: CreatedAccountRefDto? = null, val id: String? = null)

@Serializable
data class CreatedAccountRefDto(val id: String)

@Serializable
data class UsageLimitDto(
    val used: Int = 0,
    val limit: Int? = null,
    val unlimited: Boolean = true,
    @SerialName("at_limit") val atLimit: Boolean = false,
)

@Serializable
data class BudgetLimitsDto(val budgets: UsageLimitDto? = null)

@Serializable
data class BudgetsDto(
    val granularity: String,
    @SerialName("period_label") val periodLabel: String = "",
    @SerialName("period_start") val periodStart: String,
    @SerialName("period_end") val periodEnd: String,
    @SerialName("total_budget_minor") val totalBudgetMinor: Long = 0,
    @SerialName("total_spent_minor") val totalSpentMinor: Long = 0,
    @SerialName("total_remaining_minor") val totalRemainingMinor: Long = 0,
    val budgets: List<BudgetItemDto> = emptyList(),
    val payroll: PayrollDto? = null,
    val limits: BudgetLimitsDto? = null,
    val alerts: List<BudgetAlertDto> = emptyList(),
)

/** A budget at 80% ("warning") or over ("exceeded") this period. */
@Serializable
data class BudgetAlertDto(
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String,
    val status: String,
    @SerialName("pct_used") val pctUsed: Int = 0,
    @SerialName("spent_minor") val spentMinor: Long = 0,
    @SerialName("limit_minor") val limitMinor: Long = 0,
)

// ---- GET /insights ---------------------------------------------------------------------

/** One bar in a breakdown: a category, wallet, payment channel or counterparty. */
@Serializable
data class BreakdownDto(val name: String, val minor: Long = 0, val count: Int = 0)

/** The overview block inside /insights. `period` is absent for all-time. */
@Serializable
data class InsightsOverviewDto(
    val granularity: String = "month",
    @SerialName("anchor_date") val anchorDate: String? = null,
    val period: PeriodDto? = null,
    val summary: FlowsDto = FlowsDto(),
)

@Serializable
data class InsightsDto(
    val overview: InsightsOverviewDto,
    val categories: List<BreakdownDto> = emptyList(),
    val wallets: List<BreakdownDto> = emptyList(),
    val channels: List<BreakdownDto> = emptyList(),
    val counterparties: List<BreakdownDto> = emptyList(),
)

// ---- GET /categories/{id} --------------------------------------------------------------

@Serializable
data class CategoryInfoDto(
    val id: String,
    val name: String,
    val kind: String,
    val archived: Boolean = false,
)

@Serializable
data class CategorySummaryDto(
    @SerialName("total_in_minor") val totalInMinor: Long = 0,
    @SerialName("total_out_minor") val totalOutMinor: Long = 0,
    @SerialName("entry_count") val entryCount: Int = 0,
    @SerialName("account_count") val accountCount: Int = 0,
    /** The wallets the money moved through, for "M-Pesa · Ziidi". */
    val accounts: List<String> = emptyList(),
    @SerialName("first_seen") val firstSeen: String? = null,
    @SerialName("last_seen") val lastSeen: String? = null,
)

@Serializable
data class CategoryDetailDto(
    val category: CategoryInfoDto,
    val summary: CategorySummaryDto = CategorySummaryDto(),
    val total: Int = 0,
    val transactions: List<TransactionDto> = emptyList(),
)

/** POST /categories/recategorize */
@Serializable
data class RecategorizeDto(val updated: Int = 0)

/** POST /rules */
@Serializable
data class RuleResultDto(@SerialName("updated_existing_entries") val updatedExistingEntries: Int = 0)

/** POST /categories/{id}/entries */
@Serializable
data class UpdatedDto(
    val updated: Int = 0,
    /** Uncategorised look-alikes (same number, till or shop) the server filed along with them. */
    @SerialName("similar_moved") val similarMoved: Int = 0,
)

/** GET /import/providers */
@Serializable
data class ImportProvidersDto(val providers: List<ImportProviderDto> = emptyList())

@Serializable
data class ImportProviderDto(val key: String, val name: String, val category: String)

/** POST /import/statement (202) and GET /import/jobs/{id}: status is processing, done or failed. */
@Serializable
data class ImportJobDto(
    @SerialName("job_id") val jobId: String? = null,
    val status: String = "processing",
    val stage: String? = null,
    val progress: Int = 0,
    val filename: String? = null,
    val result: ImportResultDto? = null,
    val error: String? = null,
)

@Serializable
data class ImportResultDto(
    @SerialName("account_name") val accountName: String? = null,
    val imported: Int = 0,
    val overwritten: Int = 0,
    @SerialName("duplicates_skipped") val duplicatesSkipped: Int = 0,
    @SerialName("failed_rows") val failedRows: Int = 0,
)

/** POST /import/receipt: what the server made of a receipt's text and QR. */
@Serializable
data class ReceiptDto(
    val merchant: String? = null,
    @SerialName("total_minor") val totalMinor: Long? = null,
    @SerialName("vat_minor") val vatMinor: Long? = null,
    @SerialName("occurred_on") val occurredOn: String? = null,
    @SerialName("invoice_number") val invoiceNumber: String? = null,
    @SerialName("qr_url") val qrUrl: String? = null,
)

@Serializable
data class SmsBatchDto(val results: List<SmsResultDto> = emptyList())

@Serializable
data class SmsResultDto(val status: String = "", val reason: String? = null)
