package ke.co.scxlabs.synchela.ui.screens.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.data.repository.LedgerRepository
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.components.MoneyText
import ke.co.scxlabs.synchela.ui.theme.Synchela
import org.koin.compose.koinInject

@Composable
fun TransactionDetailScreen(
    transactionId: String,
    onBack: () -> Unit,
    repository: LedgerRepository = koinInject(),
) {
    val tx by repository.observeOne(transactionId).collectAsState(initial = null)
    val colors = Synchela.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("← Back") }
            Text(
                text = "Transaction",
                color = colors.ink,
                fontSize = Synchela.fontSizes.lg,
                fontWeight = FontWeight.Bold,
            )
        }

        val item = tx
        if (item == null) {
            Text(
                text = "Transaction not found in local cache.",
                color = colors.ink3,
                fontSize = Synchela.fontSizes.sm,
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Synchela.shapes.card))
                .background(colors.surface)
                .padding(Synchela.space.s5),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
        ) {
            Text(
                text = item.kind.replaceFirstChar { it.uppercase() },
                color = colors.ink3,
                fontSize = Synchela.fontSizes.xs,
            )
            MoneyText(
                minor = if (item.kind == "expense") -item.amountMinor else item.amountMinor,
                signed = item.kind == "expense" || item.kind == "income",
                cents = true,
            )
            Text(
                text = item.title,
                color = colors.ink,
                fontSize = Synchela.fontSizes.base,
                fontWeight = FontWeight.SemiBold,
            )

            HorizontalDivider(color = colors.line)

            DetailRow("Date", Dates.formatDay(item.occurredOn))
            DetailRow("Category", item.category ?: "Uncategorised")
            item.account?.name?.let { DetailRow("Account", it) }
            item.toAccount?.name?.let { DetailRow("To account", it) }
            if (item.feeMinor > 0L) {
                DetailRow("Fee", Money.format(item.feeMinor, cents = true))
            }
            item.source?.let { DetailRow("Source", it.uppercase()) }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = Synchela.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = colors.ink3, fontSize = Synchela.fontSizes.sm)
        Text(
            text = value,
            color = colors.ink,
            fontSize = Synchela.fontSizes.sm,
            fontWeight = FontWeight.Medium,
        )
    }
}
