package ke.co.scxlabs.synchela.ui.screens.categories

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.data.remote.CategoryDetailDto
import ke.co.scxlabs.synchela.data.repository.toDomain
import ke.co.scxlabs.synchela.domain.format.DayGroups
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.ButtonStyle
import ke.co.scxlabs.synchela.ui.components.Card
import ke.co.scxlabs.synchela.ui.components.PillButton
import ke.co.scxlabs.synchela.ui.components.DayHeader
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.LocalToast
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.RowDivider
import ke.co.scxlabs.synchela.ui.components.Segment
import ke.co.scxlabs.synchela.ui.components.TransactionRow
import ke.co.scxlabs.synchela.ui.components.cardSegment
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * One category, laid out as the web's js/views/category-detail.js: ← with the name and its span,
 * rename and delete buttons, a 2×2 totals card, then its transactions by day in one card.
 */
@Composable
fun CategoryDetailScreen(
    categoryId: String,
    fallbackName: String,
    viewModel: CategoryDetailViewModel,
    onBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
) {
    LaunchedEffect(categoryId) { viewModel.show(categoryId) }
    val state by viewModel.state.collectAsState()
    RefreshOnPull(state.refreshing, viewModel::refresh)
    val colors = Synchela.colors
    val toast = LocalToast.current
    val data = state.data
    val name = data?.category?.name ?: fallbackName
    var adding by remember { mutableStateOf(false) }
    if (adding && data != null) {
        AddEntriesSheet(data.category.id, data.category.name, data.category.kind, onClose = { added -> adding = false; if (added) viewModel.refresh() })
    }

    LaunchedEffect(state.deleted) {
        if (state.deleted) {
            toast("Deleted \"$name\".")
            onBack()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenPadding(top = 4.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(bottom = Synchela.space.s4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
            ) {
                RoundButton("arrow-left", "Back to categories", size = 40, fill = androidx.compose.ui.graphics.Color.Transparent, tint = colors.ink, onClick = onBack)
                Column(Modifier.weight(1f)) {
                    Text(name, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Eyebrow(subtitle(data))
                }
                if (data != null) {
                    RoundButton("edit", "Rename category", enabled = !state.busy) { viewModel.startRename(true) }
                    RoundButton("trash", "Delete category", tint = colors.negInk, enabled = !state.busy) { viewModel.askDelete(true) }
                }
            }
        }
        state.error?.let { message ->
            item {
                Notice(
                    message = message,
                    tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                    actionLabel = "Retry",
                    onAction = viewModel::refresh,
                    modifier = Modifier.padding(bottom = Synchela.space.s4),
                )
            }
        }
        if (data == null) {
            item { Text(if (state.refreshing) "Loading…" else "Nothing saved for this category yet.", color = colors.ink2, fontSize = Synchela.fontSizes.sm) }
            return@LazyColumn
        }
        item { Totals(data, Modifier.padding(bottom = Synchela.space.s4)) }

        item {
            Row(
                Modifier.fillMaxWidth().cardSegment(Segment.TOP).padding(top = Synchela.space.s4, bottom = Synchela.space.s4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2),
            ) {
                Text("Transactions", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Eyebrow(if (state.total > state.transactions.size) "${state.transactions.size} of ${state.total}" else "${state.transactions.size} shown")
                RoundButton("plus", "Add entries to this category", fill = androidx.compose.ui.graphics.Color.Transparent, tint = colors.ink) {
                    adding = true
                }
            }
        }
        val rows = state.transactions.map { it.toDomain() }
        if (rows.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().cardSegment(Segment.BOTTOM).padding(bottom = Synchela.space.s5)) {
                    Eyebrow("No transactions in this category yet.")
                }
            }
        } else {
            DayGroups.of(rows).forEachIndexed { gi, group ->
                item(key = "day:${group.day}:$gi") {
                    Column(Modifier.fillMaxWidth().cardSegment(Segment.MIDDLE)) {
                        DayHeader(group.day, netMinor = 0, first = gi == 0)
                    }
                }
                itemsIndexed(group.rows, key = { _, tx -> tx.id }) { index, tx ->
                    Column(Modifier.fillMaxWidth().cardSegment(Segment.MIDDLE)) {
                        if (index > 0) RowDivider()
                        TransactionRow(transaction = tx, onClick = { onOpenTransaction(tx.id) })
                    }
                }
            }
            if (state.hasMore || state.moreError != null) {
                item(key = "more") {
                    Column(
                        Modifier.fillMaxWidth().cardSegment(Segment.MIDDLE).padding(top = Synchela.space.s3),
                        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
                    ) {
                        state.moreError?.let { Notice(message = it, tone = NoticeTone.WARN) }
                        if (state.hasMore) {
                            val left = state.total - state.transactions.size
                            PillButton(
                                if (state.loadingMore) "Loading…" else "Load ${minOf(left, 100)} more ($left left)",
                                viewModel::loadMore, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT, enabled = !state.loadingMore,
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.fillMaxWidth().cardSegment(Segment.BOTTOM).height(Synchela.space.s3)) }
        }
    }

    if (state.renaming) {
        NameDialog(
            title = "Rename category",
            initial = name,
            confirm = "Save",
            busy = state.busy,
            error = state.dialogError,
            onConfirm = viewModel::rename,
            onDismiss = { viewModel.startRename(false) },
        )
    }
    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = { viewModel.askDelete(false) },
            containerColor = colors.surface,
            title = { Text("Delete \"$name\"?", color = colors.ink, fontWeight = FontWeight.Bold) },
            text = { Text("Its entries stay in the ledger and go back to uncategorised.", color = colors.ink2) },
            confirmButton = { TextButton(onClick = viewModel::delete) { Text("Delete", color = colors.negInk, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { viewModel.askDelete(false) }) { Text("Cancel", color = colors.ink2) } },
        )
    }
}

private fun subtitle(data: CategoryDetailDto?): String {
    if (data == null) return "Category"
    val kind = if (data.category.kind == "income") "Income category" else "Expense category"
    val first = data.summary.firstSeen?.take(10)
    val last = data.summary.lastSeen?.take(10)
    val span = if (first != null && last != null) Dates.formatRange(first, last) else "All recorded history"
    return "$kind · $span"
}

/** The web's .cat-icon-btn: a 36 circle on the mint surface. */
@Composable
private fun RoundButton(
    glyph: String,
    label: String,
    size: Int = 36,
    fill: Color = Synchela.colors.surface2,
    tint: Color = Synchela.colors.ink2,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(fill).pressable(enabled = enabled, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(glyph, tint, size = 18.dp) }
}

/** The 2×2 totals: in (green), out (red), which wallets, and how many entries. */
@Composable
private fun Totals(data: CategoryDetailDto, modifier: Modifier = Modifier) {
    val s = data.summary
    val colors = Synchela.colors
    Card(modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(Synchela.space.s5)) {
        Row(Modifier.fillMaxWidth()) {
            Stat("Total amount in", Money.format(s.totalInMinor, cents = false), colors.ink, null, Modifier.weight(1f))
            Stat("Total amount out", Money.format(s.totalOutMinor, cents = false), colors.ink, null, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Synchela.space.s5))
        Row(Modifier.fillMaxWidth()) {
            Stat(
                "Different accounts",
                s.accountCount.toString(),
                colors.ink,
                if (s.accounts.isNotEmpty()) s.accounts.joinToString(" · ") else "No accounts yet",
                Modifier.weight(1f),
            )
            Stat(
                "Number of entries",
                s.entryCount.toString(),
                colors.ink,
                if (s.entryCount == 1) "1 recorded transaction" else "${s.entryCount} recorded transactions",
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String, valueColor: Color, meta: String?, modifier: Modifier) {
    Column(modifier.padding(end = Synchela.space.s2), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Eyebrow(label)
        Text(value, color = valueColor, fontSize = Synchela.fontSizes.xl, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        if (meta != null) Text(meta, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The web's entry picker (category-detail.js): search every entry of this kind, tick the ones
 * that belong here, and move them in one go. Entries already in the category are left out.
 */
@Composable
private fun AddEntriesSheet(categoryId: String, categoryName: String, kind: String, onClose: (added: Boolean) -> Unit) {
    val colors = Synchela.colors
    val toast = LocalToast.current
    val edits = org.koin.compose.koinInject<ke.co.scxlabs.synchela.data.repository.EditRepository>()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ke.co.scxlabs.synchela.data.remote.TransactionDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        kotlinx.coroutines.delay(if (query.isEmpty()) 0 else 300)
        results = null
        picked = emptySet()
        edits.candidates(kind, query).fold(
            onSuccess = { list -> results = list.filter { it.category != categoryName }; error = null },
            onFailure = { e -> results = emptyList(); error = e.message },
        )
    }

    ke.co.scxlabs.synchela.ui.components.Sheet("Add to $categoryName", { onClose(false) }, footer = {
        ke.co.scxlabs.synchela.ui.components.PillButton(
                when {
                    busy -> "Adding…"
                    picked.isEmpty() -> "Choose entries to add"
                    else -> "Add ${picked.size} ${if (picked.size == 1) "entry" else "entries"}"
                },
                {
                    busy = true
                    scope.launch {
                        edits.addToCategory(categoryId, picked.toList()).fold(
                            onSuccess = { (n, similar) ->
                                toast(
                                    "Added $n ${if (n == 1) "entry" else "entries"} to $categoryName" +
                                        if (similar > 0) ", plus $similar similar ${if (similar == 1) "one" else "ones"}." else ".",
                                )
                                onClose(true)
                            },
                            onFailure = { e -> toast(e.message ?: "Could not add selected entries."); busy = false },
                        )
                    }
                },
                Modifier.fillMaxWidth(),
                enabled = !busy && picked.isNotEmpty(),
            )
    }) {
        Text("Pick entries to file here. Older ones from the same number, till or shop follow automatically.", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
        ke.co.scxlabs.synchela.ui.components.TextInput(query, { query = it }, "Search payee, reference or amount", clearable = true)
        val list = results
        when {
            list == null -> Text("Searching…", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
            error != null -> ke.co.scxlabs.synchela.ui.components.FormError(error)
            list.isEmpty() -> Text("Nothing to add${if (query.isBlank()) "" else " for \"$query\""}.", color = colors.ink3, fontSize = Synchela.fontSizes.sm)
            else -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("${list.size} ${if (list.size == 1) "entry" else "entries"}${if (list.size == 100) " (first 100)" else ""}", Modifier.weight(1f))
                    val all = picked.size == list.size
                    ke.co.scxlabs.synchela.ui.components.ChipButton(if (all) "Clear" else "Select all", { picked = if (all) emptySet() else list.map { it.id }.toSet() })
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Synchela.shapes.tile)).background(colors.surface2)) {
                    list.forEach { t ->
                        val on = t.id in picked
                        Row(
                            Modifier.fillMaxWidth().pressable { picked = if (on) picked - t.id else picked + t.id }.padding(end = Synchela.space.s4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.Checkbox(on, { picked = if (on) picked - t.id else picked + t.id }, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = colors.accent, uncheckedColor = colors.ink3))
                            Column(Modifier.weight(1f)) {
                                Text(ke.co.scxlabs.synchela.domain.PayeeName.of(t.title), color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(runCatching { ke.co.scxlabs.synchela.domain.format.Dates.formatDay(t.occurredOn) }.getOrNull(), t.category ?: "Uncategorised").joinToString(" · "),
                                    color = colors.ink3, fontSize = Synchela.fontSizes.xs, maxLines = 1,
                                )
                            }
                            Text(ke.co.scxlabs.synchela.domain.format.Money.format(t.amountMinor, cents = false), color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
