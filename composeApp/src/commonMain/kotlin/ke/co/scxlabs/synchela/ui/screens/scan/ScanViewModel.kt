package ke.co.scxlabs.synchela.ui.screens.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ke.co.scxlabs.synchela.core.network.ApiError
import ke.co.scxlabs.synchela.core.scan.ReceiptReader
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.ReceiptDto
import ke.co.scxlabs.synchela.data.remote.SynchelaApi
import ke.co.scxlabs.synchela.data.remote.TransactionDto
import ke.co.scxlabs.synchela.data.repository.EditRepository
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.screens.entry.EntryDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.abs

/**
 * The receipt scanner. The photo is read on the phone (text + KRA QR); only that text goes to
 * the server, which picks out shop, total, VAT, date and invoice number. Then we look for the
 * payment it belongs to (same amount within a few days, usually an M-Pesa till payment) so
 * the receipt is attached to it instead of counting the spend twice. No match: log it as new,
 * which is how cash spending, which never sends an SMS, gets in.
 */
class ScanViewModel(
    private val api: SynchelaApi,
    private val reader: ReceiptReader,
    private val edits: EditRepository,
) : ViewModel() {
    enum class Stage { CAMERA, READING, REVIEW }

    data class State(
        val stage: Stage = Stage.CAMERA,
        val status: String = "",
        val receipt: ReceiptDto? = null,
        val readText: String = "",
        val matches: List<TransactionDto> = emptyList(),
        val error: String? = null,
        val needsPro: Boolean = false,
        val attaching: String? = null,
        /** Set once a receipt was attached; the screen says so and closes. */
        val attachedTo: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    val readerAvailable get() = reader.available

    fun reset() = _state.update { State() }

    fun photo(jpeg: ByteArray?) {
        if (jpeg == null) {
            _state.update { it.copy(error = "That photo couldn't be taken. Try again.") }
            return
        }
        _state.update { State(stage = Stage.READING, status = "Reading the receipt…") }
        viewModelScope.launch {
            val read = runCatching { reader.read(jpeg) }.getOrElse { e ->
                fail(e.message ?: "Couldn't read that photo.")
                return@launch
            }
            if (read.text.isBlank() && read.qr == null) {
                fail("No text found. Lay the receipt flat in good light and fill the frame.")
                return@launch
            }
            _state.update { it.copy(readText = read.text, status = "Picking out the total…") }
            val receipt = try {
                api.parseReceipt(read.text, read.qr)
            } catch (e: ApiError) {
                val pro = e is ApiError.Http && e.status == 402
                fail(
                    when {
                        pro -> e.message ?: "Receipt scanning is part of Pro."
                        e.isOffline -> "You're offline. The receipt was read, but matching it needs a connection."
                        else -> e.message ?: "Couldn't read the receipt."
                    },
                    needsPro = pro,
                    readText = read.text,
                )
                return@launch
            }
            _state.update { it.copy(status = "Looking for the payment…") }
            val matches = runCatching { matchesFor(receipt) }.getOrDefault(emptyList())
            _state.update { it.copy(stage = Stage.REVIEW, receipt = receipt, matches = matches, error = null) }
        }
    }

    private fun fail(message: String, needsPro: Boolean = false, readText: String = "") =
        _state.update { State(stage = Stage.REVIEW, error = message, needsPro = needsPro, readText = readText) }

    /** The person corrected a misread total: look for the payment again. */
    fun setTotal(input: String) {
        val minor = Money.parse(input)?.takeIf { it > 0 } ?: return
        val receipt = _state.value.receipt?.copy(totalMinor = minor) ?: return
        _state.update { it.copy(receipt = receipt, matches = emptyList()) }
        viewModelScope.launch {
            val matches = runCatching { matchesFor(receipt) }.getOrDefault(emptyList())
            _state.update { it.copy(matches = matches) }
        }
    }

    /** Expenses of the same amount (± KES 1, fee or not) within 3 days of the receipt. */
    private suspend fun matchesFor(receipt: ReceiptDto): List<TransactionDto> {
        val total = receipt.totalMinor ?: return emptyList()
        val today = Nairobi.today()
        val day = receipt.occurredOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
        val anchors = listOf(day.minus(DatePeriod(days = 3)), day, day.plus(DatePeriod(days = 3)))
            .map { LocalDate(it.year, it.monthNumber, 1) }.distinct()
        val seen = mutableMapOf<String, TransactionDto>()
        for (month in anchors) {
            // The server serves at most 200 a page; a busy month can need a few.
            var offset = 0
            while (offset < 1_000) {
                val page = api.transactions(granularity = "month", anchorDate = month.toString(), kind = "expense", limit = 200, offset = offset).transactions
                page.forEach { seen[it.id] = it }
                if (page.size < 200) break
                offset += 200
            }
        }
        val words = receipt.merchant.orEmpty().lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        return seen.values
            .filter { t -> abs(t.amountMinor - total) <= 100 || abs(t.amountMinor - t.feeMinor - total) <= 100 }
            .mapNotNull { t ->
                val on = runCatching { LocalDate.parse(t.occurredOn) }.getOrNull() ?: return@mapNotNull null
                val gap = abs(day.daysUntil(on))
                if (gap > 3) null else t to gap
            }
            .sortedWith(
                compareBy<Pair<TransactionDto, Int>> { it.second }
                    .thenByDescending { (t, _) -> words.count { w -> t.title.lowercase().contains(w) } },
            )
            .take(3)
            .map { it.first }
    }

    /** The receipt as a note: shop, VAT, invoice and the KRA link. */
    fun noteText(): String {
        val r = _state.value.receipt ?: return ""
        return listOfNotNull(
            r.merchant?.let { "Receipt: $it" } ?: "Receipt",
            r.vatMinor?.let { "VAT ${Money.format(it)}" },
            r.invoiceNumber?.let { "Invoice $it" },
            r.qrUrl?.let { "KRA: $it" },
        ).joinToString(" · ")
    }

    fun attach(tx: TransactionDto) {
        if (_state.value.attaching != null) return
        _state.update { it.copy(attaching = tx.id, error = null) }
        viewModelScope.launch {
            val existing = runCatching { api.transaction(tx.id).note }.getOrNull()?.trim().orEmpty()
            val add = noteText()
            val note = when {
                existing.isEmpty() -> add
                existing.contains(add) -> existing
                else -> "$existing\n$add"
            }
            edits.setNote(tx.id, note).fold(
                onSuccess = { _state.update { it.copy(attaching = null, attachedTo = ke.co.scxlabs.synchela.domain.PayeeName.of(tx.title)) } },
                onFailure = { e -> _state.update { it.copy(attaching = null, error = e.message ?: "Couldn't attach the receipt.") } },
            )
        }
    }

    /** A new expense with what the receipt says, for the entry sheet to finish. */
    fun draft(): EntryDraft {
        val r = _state.value.receipt
        return EntryDraft(
            kind = "expense",
            amount = r?.totalMinor?.let(Money::plain).orEmpty(),
            title = r?.merchant.orEmpty(),
            day = r?.occurredOn ?: Nairobi.today().toString(),
            note = noteText(),
        )
    }
}
