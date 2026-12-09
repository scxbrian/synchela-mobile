package ke.co.scxlabs.synchela.data.repository

import ke.co.scxlabs.synchela.data.remote.AccountSummaryDto
import ke.co.scxlabs.synchela.data.remote.TransactionDto
import ke.co.scxlabs.synchela.domain.model.AccountRef
import ke.co.scxlabs.synchela.domain.model.AccountSummary
import ke.co.scxlabs.synchela.domain.model.Flows
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import ke.co.scxlabs.synchela.domain.model.Overview
import ke.co.scxlabs.synchela.db.Account as AccountRow
import ke.co.scxlabs.synchela.db.Ledger_transaction as TransactionRow
import ke.co.scxlabs.synchela.db.Overview_snapshot as OverviewRow

/** Database rows to domain objects. The screens never see a row type. */

fun AccountRow.toDomain() = AccountSummary(
    id = id,
    name = name,
    type = type,
    balanceMinor = balance_minor,
)

fun TransactionRow.toDomain() = LedgerTransaction(
    id = id,
    occurredOn = occurred_on,
    kind = kind,
    title = title,
    amountMinor = amount_minor,
    feeMinor = fee_minor,
    category = category,
    account = AccountRef(account_id, account_name),
    toAccount = to_account_id?.let { AccountRef(it, to_account_name) },
    source = source,
)

fun OverviewRow.toDomain(
    accounts: List<AccountSummary>,
    recent: List<LedgerTransaction>,
) = Overview(
    granularity = granularity,
    anchorDate = anchor_date,
    month = month,
    periodFrom = period_from,
    periodTo = period_to,
    totalBalanceMinor = total_balance_minor,
    totalSavedMinor = total_saved_minor,
    flows = Flows(income_minor, expenses_minor, saved_minor, fees_minor),
    previous = prev_income_minor?.let {
        Flows(it, prev_expenses_minor ?: 0, prev_saved_minor ?: 0, prev_fees_minor ?: 0)
    },
    accounts = accounts,
    recent = recent,
)

fun AccountSummaryDto.toDomain() = AccountSummary(id, name, type, balanceMinor)

fun TransactionDto.toDomain() = LedgerTransaction(
    id = id,
    occurredOn = occurredOn,
    kind = kind,
    title = title,
    amountMinor = amountMinor,
    feeMinor = feeMinor,
    category = category,
    account = account?.let { AccountRef(it.id, it.name) },
    toAccount = toAccount?.let { AccountRef(it.id, it.name) },
    source = source,
)
