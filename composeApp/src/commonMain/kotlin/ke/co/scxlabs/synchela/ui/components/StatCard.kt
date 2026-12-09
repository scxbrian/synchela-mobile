package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * One of the four tiles under the hero card: an icon, a label, the number, and the change
 * against the previous period. Mirrors js/components/stat-card.js.
 */
@Composable
fun StatCard(
    label: String,
    amountMinor: Long,
    modifier: Modifier = Modifier,
    previousMinor: Long? = null,
    glyph: String = "wallet",
) {
    val colors = Synchela.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Synchela.shapes.tile))
            .background(colors.surface2)
            .padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Glyph(
                name = glyph,
                tint = colors.accent,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.accentWash)
                    .padding(6.dp),
            )
            Text(label, color = colors.ink3, fontSize = Synchela.fontSizes.xs)
        }
        Text(
            text = Money.format(amountMinor, cents = false),
            color = colors.ink,
            fontSize = Synchela.fontSizes.lg,
            fontWeight = FontWeight.Bold,
        )
        if (previousMinor != null) {
            Delta(nowMinor = amountMinor, thenMinor = previousMinor)
        }
    }
}

/**
 * The web's js/lib/delta.js: the change against the previous period, as a percentage when
 * there is something to compare against.
 */
@Composable
private fun Delta(nowMinor: Long, thenMinor: Long) {
    val colors = Synchela.colors
    if (thenMinor == 0L) {
        Text(
            text = if (nowMinor == 0L) "No change" else "New this period",
            color = colors.ink3,
            fontSize = Synchela.fontSizes.xs,
        )
        return
    }
    val change = (nowMinor - thenMinor) * 100.0 / thenMinor
    val rounded = change.toInt()
    Text(
        text = buildString {
            append(if (rounded > 0) "+" else "")
            append(rounded)
            append("% vs last period")
        },
        color = if (rounded >= 0) colors.posInk else colors.negInk,
        fontSize = Synchela.fontSizes.xs,
    )
}
