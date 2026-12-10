package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.ui.icons.SynchelaIcons

/**
 * One of the web's icons (assets/icons.svg) by its web name, tinted like the web's
 * currentColor. An unknown name draws the "tag" icon rather than nothing.
 */
@Composable
fun Glyph(
    name: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Icon(
        imageVector = SynchelaIcons.byName[name] ?: SynchelaIcons.tag,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}
