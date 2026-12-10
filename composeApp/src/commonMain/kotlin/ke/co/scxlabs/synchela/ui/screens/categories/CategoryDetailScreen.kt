package ke.co.scxlabs.synchela.ui.screens.categories

import androidx.compose.foundation.background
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
import ke.co.scxlabs.synchela.ui.components.Card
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
    val colors = Synchela.colors
    val toast = LocalToast.current
    val data = state.data
    val name = data?.category?.name ?: fallbackName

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
                RoundButton("chevron-left", "Back to categories", size = 40, onClick = onBack)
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
                Eyebrow("${data.transactions.size} shown")
                RoundButton("plus", "Add entries to this category", fill = colors.ink, tint = colors.onInk) {
                    toast("Moving entries into a category arrives with editing.")
                }
            }
        }
        val rows = data.transactions.map { it.toDomain() }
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
            Stat("Total amount in", Money.format(s.totalInMinor, cents = false), colors.posInk, null, Modifier.weight(1f))
            Stat("Total amount out", Money.format(s.totalOutMinor, cents = false), colors.negInk, null, Modifier.weight(1f))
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
