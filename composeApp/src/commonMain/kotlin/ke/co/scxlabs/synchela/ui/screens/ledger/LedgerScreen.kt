package ke.co.scxlabs.synchela.ui.screens.ledger

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.data.remote.SearchSummaryDto
import ke.co.scxlabs.synchela.domain.format.DayGroups
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.components.DayHeader
import ke.co.scxlabs.synchela.ui.components.Eyebrow
import ke.co.scxlabs.synchela.ui.components.FilterChips
import ke.co.scxlabs.synchela.ui.components.GranularityPill
import ke.co.scxlabs.synchela.ui.components.MonthStepper
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.RowDivider
import ke.co.scxlabs.synchela.ui.components.Segment
import ke.co.scxlabs.synchela.ui.components.TextInput
import ke.co.scxlabs.synchela.ui.components.TransactionRow
import ke.co.scxlabs.synchela.ui.components.cardSegment
import ke.co.scxlabs.synchela.ui.components.screenPadding
import ke.co.scxlabs.synchela.ui.components.surface
import ke.co.scxlabs.synchela.ui.theme.Synchela

/** The web's chips, in its order and words. */
private val KINDS: List<Pair<String?, String>> = listOf(
    null to "All",
    "expense" to "Spending",
    "income" to "Income",
    "transfer" to "Transfers",
    "uncategorised" to "Uncategorised",
)

/** The Ledger, laid out as the web's js/views/ledger.js: one card holding everything. */
@Composable
fun LedgerScreen(
    viewModel: LedgerViewModel,
    periods: PeriodStore,
    onOpenTransaction: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(state.refreshing, viewModel::refresh)
    val colors = Synchela.colors
    val searching = state.query.isNotBlank()
    val groups = DayGroups.of(state.transactions)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenPadding(top = 4.dp),
    ) {
        item { GranularityPill(periods, Modifier.padding(bottom = Synchela.space.s4)) }

        item {
            Column(
                Modifier.fillMaxWidth().cardSegment(Segment.TOP).padding(top = Synchela.space.s4, bottom = Synchela.space.s4),
                verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Transactions", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                        Text(countLabel(state), color = colors.ink3, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
                    }
                    MonthStepper(periods)
                }
                TextInput(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Search Spotify, Kenya Power, Naivas, Pochi, or phone…",
                    clearable = true,
                )
                FilterChips(KINDS, state.kindFilter, viewModel::setKindFilter)
            }
        }

        val spotlight = state.spotlight
        if (searching && spotlight != null) {
            item {
                Column(Modifier.fillMaxWidth().cardSegment(Segment.MIDDLE).padding(bottom = Synchela.space.s4)) {
                    Spotlight(state.query.trim(), spotlight)
                    Spacer(Modifier.height(Synchela.space.s5))
                    RowDivider()
                }
            }
        }

        if (state.error != null) {
            item {
                Column(Modifier.fillMaxWidth().cardSegment(Segment.MIDDLE).padding(bottom = Synchela.space.s3)) {
                    Notice(
                        message = state.error!!,
                        tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                        actionLabel = "Retry",
                        onAction = viewModel::refresh,
                    )
                }
            }
        }

        if (groups.isEmpty()) {
            item {
                val filtered = searching || state.kindFilter != null
                Column(Modifier.fillMaxWidth().cardSegment(Segment.BOTTOM).padding(top = Synchela.space.s2, bottom = Synchela.space.s6)) {
                    Text(
                        text = when {
                            state.searching -> "Searching…"
                            state.refreshing -> "Loading transactions…"
                            filtered -> "Nothing matches"
                            else -> "Nothing recorded in this period"
                        },
                        color = colors.ink,
                        fontSize = Synchela.fontSizes.base,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!state.searching && !state.refreshing) {
                        Text(
                            text = if (filtered) "Try a different search or filter." else "Transactions appear here as they are recorded.",
                            color = colors.ink3,
                            fontSize = Synchela.fontSizes.sm,
                        )
                    }
                }
            }
        } else {
            groups.forEachIndexed { gi, group ->
                item(key = "day:${group.day}:$gi") {
                    Column(Modifier.fillMaxWidth().cardSegment(Segment.MIDDLE)) {
                        DayHeader(group.day, group.netMinor, first = gi == 0)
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
}

private fun countLabel(state: LedgerUiState): String {
    if (state.kindFilter == "uncategorised") return "${state.transactions.size} uncategorised"
    val total = if (state.kindFilter == null) state.total ?: state.transactions.size else state.transactions.size
    val allTime = if (state.query.isNotBlank()) " · all time" else ""
    return "$total ${if (total == 1) "entry" else "entries"}$allTime"
}

/** The web's spotlightCard: what you sent and received to a name, across all time. */
@Composable
private fun Spotlight(label: String, s: SearchSummaryDto) {
    val colors = Synchela.colors
    val count = s.txCount
    var leftLabel = "Total spent"
    var leftMinor = s.spentMinor
    var rightLabel = "Avg per entry"
    var rightValue = Money.format(if (count > 0) s.spentMinor / count else 0, cents = false)
    when {
        s.spentMinor > 0 && s.receivedMinor > 0 -> {
            leftLabel = "Money sent"
            rightLabel = "Money received"
            rightValue = Money.format(s.receivedMinor, cents = false)
        }
        s.receivedMinor > 0 && s.spentMinor == 0L -> {
            leftLabel = "Total received"
            leftMinor = s.receivedMinor
            rightLabel = "Avg received"
            rightValue = Money.format(if (count > 0) s.receivedMinor / count else 0, cents = false)
        }
        s.spentMinor == 0L && s.receivedMinor == 0L && s.transferMinor > 0 -> {
            leftLabel = "Total moved"
            leftMinor = s.transferMinor
            rightLabel = "Transfers"
            rightValue = "$count ${if (count == 1) "entry" else "entries"}"
        }
    }
    val span = if (s.firstSeen != null && s.lastSeen != null) Dates.formatRange(s.firstSeen.take(10), s.lastSeen.take(10)) else "All time"
    val shape = RoundedCornerShape(Synchela.shapes.card)
    Column(
        Modifier.fillMaxWidth().surface(shape, depth = null).border(1.dp, colors.line, shape).padding(Synchela.space.s5),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
        // The web puts the span at the right; a phone is too narrow for that and the name.
        Column {
            Eyebrow("All-time spotlight")
            Text(label, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Eyebrow("$span · $count ${if (count == 1) "entry" else "entries"}")
        }
        Row {
            Column(Modifier.weight(1f)) {
                Eyebrow(leftLabel)
                Text(Money.format(leftMinor, cents = false), color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f)) {
                Eyebrow(rightLabel)
                Text(rightValue, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
