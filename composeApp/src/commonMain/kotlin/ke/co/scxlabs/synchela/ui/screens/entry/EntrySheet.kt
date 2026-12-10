package ke.co.scxlabs.synchela.ui.screens.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import ke.co.scxlabs.synchela.data.repository.Saved
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.components.ChoiceField
import ke.co.scxlabs.synchela.ui.components.DateField
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.FilterChips
import ke.co.scxlabs.synchela.ui.components.FormError
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.theme.Synchela

private val KINDS = listOf("expense" to "Expense", "income" to "Income", "transfer" to "Transfer", "import" to "Import PDF")
private val QUICK = listOf(100, 500, 1000, 5000)

/**
 * The web's entry-sheet.js "Record transaction": Expense, Income or Transfer, with the same
 * fields and checks. "Import PDF" goes to the Import screen. [onClose] says whether anything
 * was saved, so the page underneath can refresh.
 */
@Composable
fun EntrySheet(
    viewModel: EntryViewModel,
    kind: String,
    onImport: () -> Unit,
    onClose: (saved: Boolean) -> Unit,
    prefill: EntryDraft? = null,
) {
    val state by viewModel.state.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val toast = LocalToast.current
    val d = state.draft

    LaunchedEffect(kind, prefill) { viewModel.start(kind, prefill) }
    LaunchedEffect(state.saved) {
        when (state.saved) {
            Saved.Sent -> toast("Entry saved.")
            Saved.Queued -> toast("Saved on this phone. It will send when you're back online.")
            else -> return@LaunchedEffect
        }
        onClose(true)
    }

    val wallets = accounts.filter { it.kind == "asset" || it.kind == "liability" }.map { it.id to it.name }
    val cats = accounts.filter { it.kind == (if (d.kind == "income") "income" else "expense") }.map { it.id to it.name }
    val transfer = d.kind == "transfer"

    Sheet("Record transaction", { onClose(false) }) {
        FilterChips(KINDS, d.kind, { k -> if (k == "import") { onClose(false); onImport() } else viewModel.setKind(k) })
        Field("Amount (KES)") {
            TextInput(d.amount, { v -> viewModel.update { it.copy(amount = v.filter { c -> c.isDigit() || c == '.' || c == ',' }) } }, "0.00", keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            QUICK.forEach { q -> ChipButton("+" + ke.co.scxlabs.synchela.domain.format.Money.format(q * 100L, cents = false).removePrefix("KES "), { viewModel.addQuick(q) }) }
        }
        Field(if (transfer) "Description" else "Title / Payee") {
            TextInput(d.title, { v -> viewModel.update { it.copy(title = v) } }, if (transfer) "M-Pesa to Ziidi" else "Naivas Supermarket", imeAction = ImeAction.Next)
        }
        Field(if (transfer) "From wallet" else "Wallet") {
            ChoiceField(wallets, d.accountId, { v -> viewModel.update { it.copy(accountId = v) } }, placeholder = if (wallets.isEmpty()) "Loading wallets…" else "Choose a wallet")
        }
        if (transfer) {
            Field("To wallet") { ChoiceField(wallets, d.toAccountId, { v -> viewModel.update { it.copy(toAccountId = v) } }) }
        } else {
            Field("Category") { ChoiceField(listOf("" to "Uncategorised") + cats, d.categoryId, { v -> viewModel.update { it.copy(categoryId = v) } }) }
        }
        Field("Date") { DateField(d.day, { v -> viewModel.update { it.copy(day = v) } }) }
        if (d.kind == "expense") {
            Field("Fee (KES, optional)") {
                TextInput(d.fee, { v -> viewModel.update { it.copy(fee = v.filter { c -> c.isDigit() || c == '.' }) } }, "0.00", keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
            }
        }
        Field("Note (optional)") { TextInput(d.note, { v -> viewModel.update { it.copy(note = v) } }, "Receipt # or details") }
        FormError(state.error)
        PillButton(if (state.saving) "Saving…" else "Save entry", viewModel::save, Modifier.fillMaxWidth(), enabled = !state.saving)
    }
}
