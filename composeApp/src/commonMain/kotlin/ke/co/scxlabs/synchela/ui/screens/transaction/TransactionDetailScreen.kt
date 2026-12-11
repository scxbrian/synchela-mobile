package ke.co.scxlabs.synchela.ui.screens.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.data.remote.TransactionDetailDto
import ke.co.scxlabs.synchela.data.repository.LedgerRepository
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.Field
import ke.co.scxlabs.synchela.ui.components.FormError
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.Sheet
import ke.co.scxlabs.synchela.ui.components.TextInput
import androidx.compose.ui.text.withStyle
import kotlinx.coroutines.launch
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.RowDivider
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.surface
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.datetime.Instant
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject

/**
 * One entry, laid out as the web's js/views/transaction-detail.js: a centred hero (badge, who,
 * amount, status, when), then "Details" and "Your notes" cards. Editing arrives in phase 3; until
 * then the edit buttons say so.
 */
@Composable
fun TransactionDetailScreen(
    transactionId: String,
    onBack: () -> Unit,
    onSearchLedger: (String) -> Unit = {},
    repository: LedgerRepository = koinInject(),
    edits: ke.co.scxlabs.synchela.data.repository.EditRepository = koinInject(),
    categoriesRepo: ke.co.scxlabs.synchela.data.repository.CategoriesRepository = koinInject(),
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var editing by remember { mutableStateOf<String?>(null) }
    val detail by repository.observeDetail(transactionId).collectAsState(initial = null)
    val cached by repository.observeOne(transactionId).collectAsState(initial = null)
    var error by remember { mutableStateOf<String?>(null) }
    val colors = Synchela.colors
    val toast = LocalToast.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(transactionId) {
        error = repository.refreshDetail(transactionId)?.let {
            if (it.isOffline) "Showing what's saved on this phone. Not connected." else it.message ?: "Could not load this transaction."
        }
    }

    // The full record once fetched; until then the ledger's cached row fills the page.
    val tx: TransactionDetailDto? = detail ?: cached?.let { c ->
        TransactionDetailDto(
            id = c.id, occurredOn = c.occurredOn, kind = c.kind, title = c.title,
            amountMinor = c.amountMinor, feeMinor = c.feeMinor, category = c.category, source = c.source,
            account = c.account?.let { ke.co.scxlabs.synchela.data.remote.AccountRefDto(it.id, it.name) },
            toAccount = c.toAccount?.let { ke.co.scxlabs.synchela.data.remote.AccountRefDto(it.id, it.name) },
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Synchela.space.s4).padding(bottom = Synchela.space.s8),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s5),
    ) {
        // .tx-topbar
        Row(Modifier.fillMaxWidth().padding(top = Synchela.space.s2), verticalAlignment = Alignment.CenterVertically) {
            GhostButton("Back", onClick = onBack) { Glyph("arrow-left", colors.ink, size = 22.dp) }
            Text("Transaction", color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = Synchela.space.s2))
            GhostButton("Share receipt", onClick = { toast("Sharing a receipt arrives in a later update.") }) {
                Text("↗", color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        error?.let { Notice(it, tone = NoticeTone.WARN) }

        if (tx == null) {
            Text(if (error == null) "Loading…" else "This transaction isn't saved on this phone yet.", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
            return@Column
        }

        Hero(tx, onCounterparty = { onSearchLedger(cleanQuery(tx)) })

        Section("Details") {
            Item("bank", "Account", accountLine(tx))
            tx.externalRef?.takeIf { it.isNotBlank() }?.let { ref ->
                Item("#", "Reference code", ref, action = {
                    GhostButton("Copy reference code", onClick = {
                        clipboard.setText(AnnotatedString(ref))
                        toast("Copied $ref")
                    }) { Glyph("copy", colors.ink2, size = 18.dp) }
                })
            }
            Item("tag", "Transaction fee", Money.format(tx.feeMinor, cents = true))
            tx.balanceAfterMinor?.let { Item("wallet", "Balance after", Money.format(it, cents = true), last = true) }
        }

        Section("Your notes") {
            Item("✎", "Name", tx.title, action = { GhostButton("Edit name", onClick = { editing = "name" }) { Glyph("edit", colors.ink2, size = 18.dp) } })
            if (tx.kind == "income" || tx.kind == "expense") {
                Item("tag", "Category", tx.category ?: "Uncategorised", action = {
                    GhostButton("Change category", onClick = { editing = "category" }) { Glyph("chevron-right", colors.ink2, size = 18.dp) }
                })
            }
            Item("≡", "Note", tx.note?.takeIf { it.isNotBlank() } ?: "Add a note", action = {
                GhostButton("Edit note", onClick = { editing = "note" }) { Glyph("edit", colors.ink2, size = 18.dp) }
            })
            var counted by remember(tx.excludeFromTotals) { mutableStateOf(!tx.excludeFromTotals) }
            var switching by remember { mutableStateOf(false) }
            Item(
                "⊘",
                "Count in totals",
                if (!counted) "Excluded from income, spending, and insights" else "Included in period income, spending, and insights",
                last = true,
                action = {
                    Switch(
                        checked = counted,
                        enabled = !switching,
                        onCheckedChange = { next ->
                            counted = next
                            switching = true
                            scope.launch {
                                edits.setCounted(tx.id, next).fold(
                                    onSuccess = { toast(if (next) "Included in totals." else "Excluded from totals.") },
                                    onFailure = { e -> counted = !next; toast(e.message ?: "Could not update setting.") },
                                )
                                switching = false
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = Color.White),
                    )
                },
            )
        }
    }

    val current = tx ?: return
    when (editing) {
        "name" -> TextEditSheet("Edit name", "Name", current.title, "e.g. Naivas Westlands", required = true, onClose = { editing = null }) { value ->
            edits.rename(current.id, value).map { "Name updated." }
        }
        "note" -> TextEditSheet("Edit note", "Note", current.note.orEmpty(), "Receipt # or details", required = false, onClose = { editing = null }) { value ->
            edits.setNote(current.id, value.ifBlank { null }).map { "Note saved." }
        }
        "category" -> CategorySheet(current, categoriesRepo, edits, onClose = { editing = null })
    }
}

/** One text field and Save; [save] returns the toast to show, or the error. */
@Composable
private fun TextEditSheet(
    title: String,
    label: String,
    initial: String,
    placeholder: String,
    required: Boolean,
    onClose: () -> Unit,
    save: suspend (String) -> Result<String>,
) {
    val toast = LocalToast.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var text by remember { mutableStateOf(initial) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Sheet(title, onClose) {
        Field(label) { TextInput(text, { text = it; error = null }, placeholder) }
        FormError(error)
        PillButton(
            if (busy) "Saving…" else "Save",
            {
                busy = true
                scope.launch {
                    save(text.trim()).fold(
                        onSuccess = { toast(it); onClose() },
                        onFailure = { e -> error = e.message; busy = false },
                    )
                }
            },
            Modifier.fillMaxWidth(),
            enabled = !busy && (!required || text.isNotBlank()),
        )
    }
}

private val PHONE = Regex("^(?:\\+?254|0)[17]\\d{8}$")

/** The web's extractRuleTarget: who "always categorise this way" should match on. */
private data class RuleTarget(val matchType: String, val matchValue: String, val label: String)

private fun ruleTarget(tx: TransactionDetailDto): RuleTarget? {
    val ref = tx.counterpartyRef?.trim().orEmpty()
    if (ref.isNotEmpty()) {
        val digits = ref.replace(Regex("[\\s\\-()]"), "")
        return if (PHONE.matches(digits)) RuleTarget("counterparty_ref", digits, digits) else RuleTarget("counterparty_ref", ref, "Account/Till $ref")
    }
    val name = (tx.counterpartyName ?: tx.title).replace(Regex("^(?:Sent to|Received from)\\s+", RegexOption.IGNORE_CASE), "").trim()
    if (name.isEmpty()) return null
    val digits = name.replace(Regex("[\\s\\-()]"), "")
    return if (PHONE.matches(digits)) RuleTarget("counterparty_ref", digits, digits) else RuleTarget("merchant_key", name, name)
}

/** Pick a category of the entry's kind, and optionally remember the payee for next time. */
@Composable
private fun CategorySheet(
    tx: TransactionDetailDto,
    categoriesRepo: ke.co.scxlabs.synchela.data.repository.CategoriesRepository,
    edits: ke.co.scxlabs.synchela.data.repository.EditRepository,
    onClose: () -> Unit,
) {
    val colors = Synchela.colors
    val toast = LocalToast.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val all by categoriesRepo.observeAccounts().collectAsState(initial = null)
    LaunchedEffect(Unit) { categoriesRepo.refreshAccounts() }
    val options = all?.accounts.orEmpty().filter { it.kind == tx.kind && !it.archived }
    var chosen by remember { mutableStateOf(options.firstOrNull { it.name == tx.category }?.id) }
    val target = remember(tx) { ruleTarget(tx) }
    var remember by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Sheet("Change category", onClose) {
        if (options.isEmpty()) Text(if (all == null) "Loading categories…" else "No ${tx.kind} categories yet. Add one on the Categories tab.", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Synchela.shapes.tile)).background(colors.surface2)) {
            options.forEach { c ->
                val on = c.id == chosen || (chosen == null && c.name == tx.category)
                Row(
                    Modifier.fillMaxWidth().pressable { chosen = c.id; error = null }.padding(horizontal = Synchela.space.s4, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(c.name, color = if (on) colors.accent else colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
                    if (on) Glyph("check", colors.accent, size = 18.dp)
                }
            }
        }
        if (target != null) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable { remember = !remember }, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(remember, { remember = it }, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = colors.accent, uncheckedColor = colors.ink3))
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        append("Always categorise ")
                        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)) { append(target.label) }
                        append(" this way")
                    },
                    color = colors.ink2, fontSize = Synchela.fontSizes.sm,
                )
            }
        }
        FormError(error)
        PillButton(
            if (busy) "Saving…" else "Save category",
            {
                val id = chosen ?: return@PillButton
                val name = options.firstOrNull { it.id == id }?.name
                busy = true
                scope.launch {
                    when (val r = edits.setCategory(tx.id, id)) {
                        is ke.co.scxlabs.synchela.data.repository.Saved.Failed -> { error = r.message; busy = false; return@launch }
                        ke.co.scxlabs.synchela.data.repository.Saved.Queued -> { toast("Saved on this phone. It will send when you're back online."); onClose(); return@launch }
                        ke.co.scxlabs.synchela.data.repository.Saved.Sent -> Unit
                    }
                    var moved = 0
                    if (remember && target != null && name != "Uncategorised") {
                        edits.addRule(target.matchType, target.matchValue, id).onSuccess { moved = it }
                    }
                    toast(if (moved > 0) "Category saved & updated $moved past ${if (moved == 1) "entry" else "entries"}." else "Category updated.")
                    onClose()
                }
            },
            Modifier.fillMaxWidth(),
            enabled = !busy && chosen != null,
        )
    }
}

/** The centred badge, who it was with (tap to search them), the amount, status and when. */
@Composable
private fun Hero(tx: TransactionDetailDto, onCounterparty: () -> Unit) {
    val colors = Synchela.colors
    val (glyph, wash, ink) = when (tx.kind) {
        "income" -> Triple("income", colors.posWash, colors.posInk)
        "transfer" -> Triple("transfer", colors.accentWash, colors.accent)
        else -> Triple("expense", colors.negWash, colors.negInk)
    }
    val sign = when (tx.kind) { "income" -> "+"; "transfer" -> ""; else -> "-" }
    val status = when (tx.kind) {
        "income" -> "Received"
        "transfer" -> tx.toAccount?.name?.let { "Moved to $it" } ?: "Transfer"
        else -> "Sent"
    }
    val amountColor = when (tx.kind) { "income" -> colors.posInk; "transfer" -> colors.ink; else -> colors.negInk }
    Column(Modifier.fillMaxWidth().padding(horizontal = Synchela.space.s3), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(wash), contentAlignment = Alignment.Center) { Glyph(glyph, ink, size = 24.dp) }
        Spacer(Modifier.height(Synchela.space.s4))
        Row(
            Modifier.clip(RoundedCornerShape(Synchela.shapes.pill)).pressable(onClick = onCounterparty).padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(ke.co.scxlabs.synchela.domain.PayeeName.of(tx.title), color = colors.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Text("›", color = colors.ink3, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(Synchela.space.s2))
        Text(sign + Money.format(tx.amountMinor, cents = true), color = amountColor, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(Synchela.space.s2))
        Text(status, color = colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
        Text("${timestamp(tx)} · ${accountLine(tx)}", color = colors.ink3, fontSize = Synchela.fontSizes.sm, textAlign = TextAlign.Center)
    }
}

/** .tx-section: a bold label over a .tx-group-card. */
@Composable
private fun Section(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Text(label, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = Synchela.space.s1))
        Column(
            Modifier.fillMaxWidth().surface(RoundedCornerShape(Synchela.shapes.card)).padding(horizontal = Synchela.space.s5, vertical = Synchela.space.s1),
            content = content,
        )
    }
}

/** .tx-item: an icon square, a title over a muted value, and an optional control. */
@Composable
private fun Item(icon: String, title: String, sub: String, last: Boolean = false, action: (@Composable () -> Unit)? = null) {
    val colors = Synchela.colors
    Row(Modifier.fillMaxWidth().padding(vertical = Synchela.space.s4), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface2), contentAlignment = Alignment.Center) {
            if (icon.length > 1 && icon.all { it.isLetter() || it == '-' }) Glyph(icon, colors.ink2, size = 18.dp)
            else Text(icon, color = colors.ink2, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(start = Synchela.space.s1)) {
            Text(title, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            Text(sub, color = colors.ink3, fontSize = Synchela.fontSizes.sm)
        }
        action?.invoke()
    }
    if (!last) RowDivider()
}

/** .tx-ghost-btn: a 40 round, see-through button. */
@Composable
private fun GhostButton(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).pressable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

private fun accountLine(tx: TransactionDetailDto): String {
    val from = tx.account?.name
    val to = tx.toAccount?.name
    return when {
        tx.kind == "transfer" && from != null && to != null -> "$from → $to"
        from != null -> from
        else -> "No account"
    }
}

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "1 Dec 2026 · 11:59 am" in Nairobi time, or the day alone when the time isn't known. */
internal fun timestamp(tx: TransactionDetailDto): String {
    val at = tx.occurredAt ?: return Dates.formatDayLong(tx.occurredOn)
    val local = runCatching { Instant.parse(at).toLocalDateTime(Nairobi.zone) }.getOrNull()
        ?: return Dates.formatDayLong(tx.occurredOn)
    val hour12 = if (local.hour % 12 == 0) 12 else local.hour % 12
    val ampm = if (local.hour < 12) "am" else "pm"
    val minute = local.minute.toString().padStart(2, '0')
    return "${local.dayOfMonth} ${MONTHS[local.monthNumber - 1]} ${local.year} · $hour12:$minute $ampm"
}

/** The web's cleanSpotlightQuery: who it was with, without "Sent to" / "Received from". */
private fun cleanQuery(tx: TransactionDetailDto): String =
    (tx.counterpartyName ?: tx.title).replace(Regex("^(?:Sent to|Received from)\\s+", RegexOption.IGNORE_CASE), "").trim()
