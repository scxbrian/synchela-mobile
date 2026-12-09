package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp

/**
* The icon set.
*
* The web app draws from one SVG sprite (assets/icons.svg, 38 glyphs) referenced by name. The
* same names are used here so screens read the same, but the vectors themselves still have to
* be converted from that sprite — until they are, [GlyphRegistry] is empty and every glyph
* draws as a neutral dot. That is on purpose: a stand-in Material icon that looks nearly right
* is harder to notice than a dot, and these badges carry meaning.
*
* To finish: convert each symbol in assets/icons.svg to an ImageVector (or drop the SVGs into
* composeResources/drawable) and register it below. Nothing else has to change.
*/
object GlyphRegistry {
/** glyph name, exactly as the web uses it, to its vector. */
val vectors: MutableMap<String, ImageVector> = mutableMapOf()

/** Every name the web app's sprite defines, so a missing one is obvious in review. */
val known: Set<String> = setOf(
    "home", "list", "camera", "chart", "gauge", "plus", "contrast",
    "arrow-up", "arrow-down", "income", "expense", "wallet", "transfer",
    "message", "bank", "cash", "phone", "logout", "chevron-left", "chevron-right",
    "tag", "edit", "trash", "close", "utensils", "car", "bolt", "sim", "piggy",
    "card", "cart", "health", "film", "repeat", "briefcase", "gift", "education",
    "settings", "user",
)
}

@Composable
fun Glyph(
name: String,
tint: Color,
modifier: Modifier = Modifier,
) {
val vector = GlyphRegistry.vectors[name]
if (vector != null) {
    Icon(
        painter = rememberVectorPainter(image = vector),
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
    return
}
Canvas(modifier = modifier.size(16.dp)) {
    drawCircle(color = tint, radius = size.minDimension / 4f)
}
}
