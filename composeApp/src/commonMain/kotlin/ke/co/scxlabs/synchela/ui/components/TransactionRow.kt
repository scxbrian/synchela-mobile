package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.format.Tone
import ke.co.scxlabs.synchela.domain.format.resolveCategoryBadge
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * One line of the ledger: the round category badge, the title, where the money moved and
 * when, and the amount. Mirrors js/components/transaction-row.js, including which kinds carry
 * a sign: money in shows "+KES" in green, money out "-KES" in ink, a transfer no sign at all.
 */
@Composable
fun TransactionRow(
    transaction: LedgerTransaction,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = Synchela.colors
    val (glyph, tone) = badgeFor(transaction)
    val sign = when (transaction.kind) {
        "income" -> 1
        "expense", "fee" -> -1
        else -> 0
    }
    val amount = if (sign == 0) Money.format(transaction.amountMinor)
    else Money.format(sign * transaction.amountMinor, sign = true)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.tile))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = Synchela.space.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        ToneBadge(glyph = glyph, tone = tone)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ke.co.scxlabs.synchela.domain.PayeeName.of(transaction.title),
                color = colors.ink,
                fontSize = Synchela.fontSizes.base,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta(transaction, showDate),
                color = colors.ink2,
                fontSize = Synchela.fontSizes.sm,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = amount,
            color = if (sign > 0) colors.posInk else colors.ink,
            fontSize = Synchela.fontSizes.base,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

/** The badge the web picks: transfers get ⇄ on emerald, money in and out their category's. */
fun badgeFor(transaction: LedgerTransaction): Pair<String, Tone?> = when (transaction.kind) {
    "transfer" -> "transfer" to Tone.EMERALD
    "income", "expense", "fee" -> {
        val name = transaction.category ?: if (transaction.kind == "fee") "Fees" else transaction.title
        val badge = resolveCategoryBadge(name, if (transaction.kind == "income") "income" else "expense")
        badge.glyph to badge.tone
    }
    "opening" -> "wallet" to null
    else -> "list" to null
}

/** "M-Pesa to Ziidi · 10 Dec" for a transfer, "Shop · M-Pesa · 10 Dec" otherwise. */
private fun meta(transaction: LedgerTransaction, showDate: Boolean): String {
    val from = transaction.account?.name
    val to = transaction.toAccount?.name
    val where = if (transaction.kind == "transfer" && to != null) "${from ?: "?"} to $to"
    else listOfNotNull(transaction.category, from).joinToString(" · ")
    val parts = buildList {
        if (where.isNotEmpty()) add(where)
        if (showDate) add(Dates.formatDay(transaction.occurredOn))
    }
    val fee = if (transaction.feeMinor > 0) " · incl. ${Money.format(transaction.feeMinor)} fee" else ""
    return parts.joinToString(" · ") + fee
}
