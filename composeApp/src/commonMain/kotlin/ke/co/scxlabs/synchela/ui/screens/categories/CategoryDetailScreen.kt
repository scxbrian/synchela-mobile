package ke.co.scxlabs.synchela.ui.screens.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.data.remote.CategoryDetailDto
import ke.co.scxlabs.synchela.data.repository.toDomain
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.SectionCard
import ke.co.scxlabs.synchela.ui.components.TransactionRow
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * One category, following the web's js/views/category-detail.js: what came in and went out,
 * how many wallets and entries, the date span, rename, and its transactions (tap to open).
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
    val data = state.data
    val name = data?.category?.name ?: fallbackName

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = ke.co.scxlabs.synchela.ui.components.screenPadding(),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("← Back") }
                if (data != null) TextButton(onClick = { viewModel.startRename(true) }) { Text("Rename") }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
                CategoryTile(name, data?.category?.kind ?: "expense")
                Column {
                    Text(name, color = colors.ink, fontSize = Synchela.fontSizes.xl, fontWeight = FontWeight.Bold)
                    if (data != null) Text(subtitle(data), color = colors.ink3, fontSize = Synchela.fontSizes.xs)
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
                )
            }
        }
        if (data == null) {
            item { Text(if (state.refreshing) "Loading…" else "Nothing saved for this category yet.", color = colors.ink2, fontSize = Synchela.fontSizes.sm) }
            return@LazyColumn
        }
        item { Stats(data) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Transactions", color = colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
                Text("${data.transactions.size} of ${data.total}", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
            }
        }
        if (data.transactions.isEmpty()) {
            item { Text("No transactions in this category yet.", color = colors.ink3, fontSize = Synchela.fontSizes.sm) }
        }
        items(data.transactions, key = { it.id }) { tx ->
            TransactionRow(transaction = tx.toDomain(), onClick = { onOpenTransaction(tx.id) })
        }
    }

    if (state.renaming) {
        NameDialog(
            title = "Rename category",
            initial = name,
            confirm = "Rename",
            busy = state.busy,
            error = state.dialogError,
            onConfirm = viewModel::rename,
            onDismiss = { viewModel.startRename(false) },
        )
    }
}

private fun subtitle(data: CategoryDetailDto): String {
    val kind = if (data.category.kind == "income") "Income category" else "Expense category"
    val first = data.summary.firstSeen?.take(10)
    val last = data.summary.lastSeen?.take(10)
    return if (first != null && last != null) "$kind · ${Dates.formatRange(first, last)}" else kind
}

@Composable
private fun Stats(data: CategoryDetailDto) {
    val s = data.summary
    SectionCard {
        Row(Modifier.fillMaxWidth()) {
            Stat("Total in", Money.format(s.totalInMinor, cents = false), Modifier.weight(1f))
            Stat("Total out", Money.format(s.totalOutMinor, cents = false), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            Stat("Wallets", s.accountCount.toString(), Modifier.weight(1f))
            Stat("Entries", s.entryCount.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.xs)
        Text(value, color = Synchela.colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.SemiBold)
    }
}
