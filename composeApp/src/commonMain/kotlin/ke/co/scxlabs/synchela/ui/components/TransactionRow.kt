package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.resolveCategoryBadge
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.toneColors

/**
 * One line of the ledger: category badge, title, where the money moved, and the amount.
 * Mirrors js/components/transaction-row.js.
 */
@Composable
fun TransactionRow(
    transaction: LedgerTransaction,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = Synchela.colors
    val badge = resolveCategoryBadge(transaction.category, transaction.kind)
    val tone = toneColors(badge.tone)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = Synchela.space.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        Glyph(
            name = badge.glyph,
            tint = tone.ink,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tone.fill)
                .padding(10.dp),
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.title,
                color = colors.ink,
                fontSize = Synchela.fontSizes.base,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle(transaction, showDate),
                color = colors.ink3,
                fontSize = Synchela.fontSizes.xs,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // An expense leaves the wallet, so it reads negative even though the ledger stores the
        // amount unsigned: the sign is the direction, which is what `kind` already says.
        MoneyText(
            minor = when (transaction.kind) {
                "expense" -> -transaction.amountMinor
                "income" -> transaction.amountMinor
                else -> transaction.amountMinor
            },
            signed = transaction.kind == "expense" || transaction.kind == "income",
            cents = false,
        )
    }
}

private fun subtitle(transaction: LedgerTransaction, showDate: Boolean): String {
    val parts = buildList {
        if (showDate) add(Dates.formatDay(transaction.occurredOn))
        transaction.category?.let { add(it) }
        if (transaction.kind == "transfer") {
            transaction.toAccount?.name?.let { add("to $it") }
        } else {
            transaction.account?.name?.let { add(it) }
        }
    }
    return parts.joinToString(" · ")
}
