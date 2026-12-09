package ke.co.scxlabs.synchela.ui.screens.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.model.Overview
import ke.co.scxlabs.synchela.ui.components.MoneyText
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.StatCard
import ke.co.scxlabs.synchela.ui.components.TransactionRow
import ke.co.scxlabs.synchela.ui.theme.Synchela

@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel,
    onOpenTransaction: (String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val pending by viewModel.pendingWrites.collectAsState(initial = 0)
    val colors = Synchela.colors
    val overview = state.data

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.bg),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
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
        if (pending > 0) {
            item {
                Notice(
                    message = if (pending == 1) "1 entry waiting to be sent."
                    else "$pending entries waiting to be sent.",
                    tone = NoticeTone.INFO,
                )
            }
        }

        if (overview == null) {
            item { EmptyFirstRun(refreshing = state.refreshing) }
            return@LazyColumn
        }

        item { HeroCard(overview) }
        item { SummaryTiles(overview) }
        item { AccountList(overview) }

        if (overview.recent.isNotEmpty()) {
            item {
                Text(
                    text = "Recent",
                    color = colors.ink2,
                    fontSize = Synchela.fontSizes.sm,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(overview.recent, key = { it.id }) { transaction ->
                TransactionRow(
                    transaction = transaction,
                    onClick = { onOpenTransaction(transaction.id) },
                )
            }
        }
    }
}

/** The hero card: liquid balance, the period it covers, and savings alongside. */
@Composable
private fun HeroCard(overview: Overview) {
    val colors = Synchela.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.heroBrush)
            .padding(Synchela.space.s6),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Text("Balance", color = colors.heroSub, fontSize = Synchela.fontSizes.sm)
        Text(
            text = Money.format(overview.totalBalanceMinor, cents = false),
            color = colors.heroInk,
            fontSize = Synchela.fontSizes.xxl,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = Dates.formatRange(overview.periodFrom, overview.periodTo),
            color = colors.heroSub,
            fontSize = Synchela.fontSizes.xs,
        )
        if (overview.totalSavedMinor != 0L) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(Synchela.shapes.pill))
                    .background(colors.heroFoot)
                    .padding(horizontal = Synchela.space.s3, vertical = Synchela.space.s2),
            ) {
                Text(
                    text = "Saved ${Money.format(overview.totalSavedMinor, cents = false)}",
                    color = colors.heroInk,
                    fontSize = Synchela.fontSizes.xs,
                )
            }
        }
    }
}

@Composable
private fun SummaryTiles(overview: Overview) {
    val previous = overview.previous
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            StatCard(
                label = "Money in",
                amountMinor = overview.flows.incomeMinor,
                previousMinor = previous?.incomeMinor,
                glyph = "income",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "Money out",
                amountMinor = overview.flows.expensesMinor,
                previousMinor = previous?.expensesMinor,
                glyph = "expense",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            StatCard(
                label = "Into savings",
                amountMinor = overview.flows.savedMinor,
                previousMinor = previous?.savedMinor,
                glyph = "piggy",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "Fees",
                amountMinor = overview.flows.feesMinor,
                previousMinor = previous?.feesMinor,
                glyph = "card",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AccountList(overview: Overview) {
    val colors = Synchela.colors
    if (overview.accounts.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.surface)
            .padding(Synchela.space.s4),
    ) {
        Text(
            text = "Accounts",
            color = colors.ink2,
            fontSize = Synchela.fontSizes.sm,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = Synchela.space.s2),
        )
        overview.accounts.forEachIndexed { index, account ->
            if (index > 0) HorizontalDivider(color = colors.line)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = Synchela.space.s3),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(account.name, color = colors.ink, fontSize = Synchela.fontSizes.base)
                MoneyText(account.balanceMinor, cents = false)
            }
        }
    }
}

@Composable
private fun EmptyFirstRun(refreshing: Boolean) {
    val colors = Synchela.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.surface2)
            .padding(Synchela.space.s6),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Text(
            text = if (refreshing) "Fetching your figures…" else "Nothing saved on this device yet",
            color = colors.ink,
            fontSize = Synchela.fontSizes.lg,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Import a statement or forward a message, and your ledger appears here.",
            color = colors.ink3,
            fontSize = Synchela.fontSizes.sm,
        )
    }
}
