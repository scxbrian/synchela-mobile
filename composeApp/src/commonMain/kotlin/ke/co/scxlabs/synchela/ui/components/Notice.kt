package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import ke.co.scxlabs.synchela.ui.theme.Synchela

enum class NoticeTone { INFO, WARN, ERROR }

/**
 * The band the web app shows above a screen when something is off. Offline-first makes this
 * load-bearing rather than decorative: the numbers below it may be minutes or days old, and
 * the person is entitled to know which.
 */
@Composable
fun Notice(
    message: String,
    modifier: Modifier = Modifier,
    tone: NoticeTone = NoticeTone.WARN,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = Synchela.colors
    val (fill, ink) = when (tone) {
        NoticeTone.INFO -> colors.accentWash to colors.accent
        NoticeTone.WARN -> colors.warnWash to colors.warnInk
        NoticeTone.ERROR -> colors.negWash to colors.negInk
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.tile))
            .background(fill)
            .padding(horizontal = Synchela.space.s4, vertical = Synchela.space.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = message,
            color = ink,
            fontSize = Synchela.fontSizes.sm,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = ink, fontSize = Synchela.fontSizes.sm)
            }
        }
    }
}
