package ke.co.scxlabs.synchela.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * An amount. [signed] colours it by direction the way the web app does: money in is positive
 * green, money out is negative red, and anything else is plain ink.
 */
@Composable
fun MoneyText(
    minor: Long,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    cents: Boolean = true,
    size: TextUnit = Synchela.fontSizes.base,
    weight: FontWeight = FontWeight.SemiBold,
) {
    val colors = Synchela.colors
    Text(
        text = Money.format(minor, sign = signed, cents = cents),
        modifier = modifier,
        color = when {
            !signed -> colors.ink
            minor > 0 -> colors.posInk
            minor < 0 -> colors.negInk
            else -> colors.ink2
        },
        fontSize = size,
        fontWeight = weight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
