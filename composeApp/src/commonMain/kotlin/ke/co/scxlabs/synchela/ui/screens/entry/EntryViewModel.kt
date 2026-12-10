package ke.co.scxlabs.synchela.ui.screens.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.LedgerAccountDto
import ke.co.scxlabs.synchela.data.repository.CategoriesRepository
import ke.co.scxlabs.synchela.data.repository.EditRepository
import ke.co.scxlabs.synchela.data.repository.Saved
import ke.co.scxlabs.synchela.domain.format.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The web's entry-sheet draft. */
data class EntryDraft(
    val kind: String = "expense",
    val amount: String = "",
    val title: String = "",
    val accountId: String = "",
    val toAccountId: String = "",
    val categoryId: String = "",
    val day: String = Nairobi.today().toString(),
    val fee: String = "",
    val note: String = "",
)

data class EntryUiState(
    val draft: EntryDraft = EntryDraft(),
    val saving: Boolean = false,
    val error: String? = null,
    /** Set once saved; the sheet closes and says how it went. */
    val saved: Saved? = null,
)

class EntryViewModel(
    private val categories: CategoriesRepository,
    private val edits: EditRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EntryUiState())
    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    val accounts: StateFlow<List<LedgerAccountDto>> = categories.observeAccounts()
        .map { it?.accounts.orEmpty().filterNot { a -> a.archived } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Opens a fresh draft of [kind] ("expense", "income" or "transfer"). */
    fun start(kind: String, prefill: EntryDraft? = null) {
        val wallets = wallets()
        // A scanned receipt with no matching payment was most likely paid in cash.
        val first = if (prefill != null) wallets.firstOrNull { it.subtype == "cash" } ?: wallets.getOrNull(0) else wallets.getOrNull(0)
        _state.value = EntryUiState(
            (prefill ?: EntryDraft(kind = kind)).copy(
                accountId = first?.id.orEmpty(),
                toAccountId = wallets.getOrNull(1)?.id ?: wallets.getOrNull(0)?.id.orEmpty(),
            ),
        )
        viewModelScope.launch {
            categories.refreshAccounts()
            // The list may have arrived only now; fill in wallets the draft is still missing.
            val w = wallets()
            val pick = if (prefill != null) w.firstOrNull { it.subtype == "cash" } ?: w.getOrNull(0) else w.getOrNull(0)
            update { d ->
                d.copy(
                    accountId = d.accountId.ifEmpty { pick?.id.orEmpty() },
                    toAccountId = d.toAccountId.ifEmpty { w.getOrNull(1)?.id ?: w.getOrNull(0)?.id.orEmpty() },
                )
            }
        }
    }

    fun wallets() = accounts.value.filter { it.kind == "asset" || it.kind == "liability" }

    fun update(change: (EntryDraft) -> EntryDraft) = _state.update { it.copy(draft = change(it.draft), error = null) }

    fun setKind(kind: String) = update { it.copy(kind = kind, categoryId = "") }

    fun addQuick(amount: Int) = update { d ->
        val current = Money.parse(d.amount) ?: 0L
        d.copy(amount = Money.plain(current + amount * 100L))
    }

    fun save() {
        val d = _state.value.draft
        val amount = Money.parse(d.amount)
        val fee = if (d.kind == "expense" && d.fee.isNotBlank()) Money.parse(d.fee) else 0L
        val problem = when {
            amount == null || amount <= 0 -> "Enter a valid amount greater than zero."
            d.title.isBlank() -> "Enter a title or description."
            d.accountId.isEmpty() -> "Select a wallet."
            d.kind == "transfer" && (d.toAccountId.isEmpty() || d.toAccountId == d.accountId) -> "Choose two different wallets for a transfer."
            fee == null || fee < 0 -> "Enter a valid fee, or leave it empty."
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        val payload = buildJsonObject {
            put("kind", d.kind)
            put("title", d.title.trim())
            put("amount_minor", amount!!)
            put("occurred_at", "${d.day}T12:00:00+03:00")
            put("account_id", d.accountId)
            if (d.kind == "transfer" || d.categoryId.isEmpty()) put("category_id", JsonNull) else put("category_id", d.categoryId)
            if (d.kind == "transfer") put("to_account_id", d.toAccountId) else put("to_account_id", JsonNull)
            put("fee_minor", fee ?: 0L)
            d.note.trim().takeIf { it.isNotEmpty() }?.let { put("note", it) } ?: put("note", JsonNull)
        }
        viewModelScope.launch {
            when (val result = edits.createEntry(payload)) {
                is Saved.Failed -> _state.update { it.copy(saving = false, error = result.message) }
                else -> _state.update { it.copy(saving = false, saved = result) }
            }
        }
    }
}
