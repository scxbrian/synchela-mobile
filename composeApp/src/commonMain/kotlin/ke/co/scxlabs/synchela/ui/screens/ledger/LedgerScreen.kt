package ke.co.scxlabs.synchela.ui.screens.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.TransactionRow
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.datetime.LocalDate

private val KIND_FILTERS: List<Pair<String?, String>> = listOf(
    null to "All",
    "expense" to "Expenses",
    "income" to "Income",
    "transfer" to "Transfers",
)

@Composable
fun LedgerScreen(
    viewModel: LedgerViewModel,
    onOpenTransaction: (String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val colors = Synchela.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.bg),
        contentPadding = PaddingValues(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Ledger",
                    color = colors.ink,
                    fontSize = Synchela.fontSizes.xl,
                    fontWeight = FontWeight.Bold,
                )
                if (state.query.isBlank()) {
                    MonthStepper(
                        anchorDate = state.anchorDate,
                        onPrev = { viewModel.stepMonth(-1) },
                        onNext = { viewModel.stepMonth(1) },
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(Synchela.shapes.card),
                placeholder = { Text("Search all transactions…") },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        TextButton(onClick = { viewModel.onQueryChange("") }) {
                            Text("Clear")
                        }
                    }
                } else null,
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
                items(KIND_FILTERS, key = { it.second }) { (kind, label) ->
                    FilterChip(
                        selected = state.kindFilter == kind,
                        onClick = { viewModel.setKindFilter(kind) },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (state.error != null) {
            item {
                Notice(
                    message = state.error!!,
                    tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                    actionLabel = "Retry",
                    onAction = viewModel::refresh,
                )
            }
        }

        if (state.transactions.isEmpty()) {
            item {
                val emptyText = when {
                    state.searching -> "Searching…"
                    state.refreshing -> "Loading transactions…"
                    state.query.isNotBlank() -> "No transactions matched \"${state.query}\"."
                    else -> "No transactions recorded for this month."
                }
                Text(
                    text = emptyText,
                    color = colors.ink3,
                    fontSize = Synchela.fontSizes.sm,
                    modifier = Modifier.padding(vertical = Synchela.space.s6),
                )
            }
        } else {
            items(state.transactions, key = { it.id }) { tx ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Synchela.shapes.card))
                        .background(colors.surface)
                        .padding(horizontal = Synchela.space.s3),
                ) {
                    TransactionRow(
                        transaction = tx,
                        onClick = { onOpenTransaction(tx.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthStepper(
    anchorDate: LocalDate,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = Synchela.colors
    val start = LocalDate(anchorDate.year, anchorDate.monthNumber, 1).toString()
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onPrev) { Text("<") }
        Text(
            text = Dates.formatMonth(start),
            color = colors.ink,
            fontSize = Synchela.fontSizes.sm,
            fontWeight = FontWeight.SemiBold,
        )
        TextButton(onClick = onNext) { Text(">") }
    }
}
