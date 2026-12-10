package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.ui.theme.Synchela

/** The web's `.card` with a `.card-head`: a titled surface. */
@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Synchela.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.surface)
            .padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        if (title != null || trailing != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title ?: "", color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
                trailing?.invoke()
            }
        }
        content()
    }
}

/** A thin rounded progress track, filled to [fraction]. */
@Composable
fun ProgressTrack(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(Synchela.space.s2)
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(colors.track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(Synchela.space.s2)
                .clip(RoundedCornerShape(Synchela.shapes.pill))
                .background(color),
        )
    }
}

/** The small "PRO" pill beside a locked feature. */
@Composable
fun ProPill() {
    val colors = Synchela.colors
    Box(
        Modifier
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(colors.warnWash)
            .padding(horizontal = Synchela.space.s2, vertical = Synchela.space.s1),
    ) {
        Text("PRO", color = colors.warnInk, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
    }
}
