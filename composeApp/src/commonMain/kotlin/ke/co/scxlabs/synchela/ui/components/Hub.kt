package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** The web's .hub-menu: a card holding hub rows, with a little inner padding. */
@Composable
fun HubMenu(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth(), padding = PaddingValues(Synchela.space.s2), content = content)
}

/** The small label above a hub menu ("Plan & Billing"). */
@Composable
fun HubLabel(text: String) {
    Text(text, color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = Synchela.space.s2, bottom = Synchela.space.s2))
}

/**
 * The web's .hub-row: an outlined round icon, a title over a muted line, and something on the
 * right (a chip, a switch or ›). [danger] tints it red, as the Delete Account row.
 */
@Composable
fun HubRow(
    title: String,
    meta: String?,
    modifier: Modifier = Modifier,
    glyph: String? = null,
    leading: (@Composable () -> Unit)? = null,
    danger: Boolean = false,
    /** Only the title in another colour (Settings' red "Reset financial data"). */
    titleColor: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = if (onClick != null) ({ Chevron(danger) }) else null,
) {
    val colors = Synchela.colors
    val ink = if (danger) colors.negInk else colors.ink
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (danger) Modifier.background(colors.negWash.copy(alpha = 0.35f)) else Modifier)
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(Synchela.space.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        when {
            leading != null -> leading()
            glyph != null -> Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .then(if (danger) Modifier.background(colors.negWash) else Modifier.border(1.dp, colors.line, CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (glyph.length > 1 && glyph.all { it.isLetter() || it == '-' }) Glyph(glyph, ink, size = 18.dp)
                else Text(glyph, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor ?: ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            if (meta != null) Text(meta, color = if (danger) colors.negInk.copy(alpha = 0.85f) else colors.ink2, fontSize = Synchela.fontSizes.sm)
        }
        trailing?.invoke()
    }
}

@Composable
private fun Chevron(danger: Boolean) {
    Glyph("chevron-right", if (danger) Synchela.colors.negInk else Synchela.colors.ink3, size = 16.dp)
}

enum class ChipTone { FLAT, POS, NEG }

/** The web's .chip: a small status pill ("KES", "Active", "1/3"). */
@Composable
fun StatusChip(text: String, tone: ChipTone = ChipTone.FLAT) {
    val colors = Synchela.colors
    val (fill, ink) = when (tone) {
        ChipTone.POS -> colors.posWash to colors.posInk
        ChipTone.NEG -> colors.negWash to colors.negInk
        ChipTone.FLAT -> colors.surface2 to colors.ink2
    }
    Text(
        text, color = ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(Synchela.shapes.pill)).background(fill).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** The web's .hub-switch, in the accent colour when on. */
@Composable
fun HubSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val colors = Synchela.colors
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.accent,
            checkedThumbColor = Color.White,
            uncheckedTrackColor = colors.surface2,
            uncheckedThumbColor = colors.ink3,
            uncheckedBorderColor = colors.line,
        ),
    )
}

/** Decodes the web's avatar (a data: URL holding a JPEG). Null when missing or unreadable. */
@OptIn(ExperimentalEncodingApi::class)
fun decodeAvatar(dataUrl: String?): ImageBitmap? {
    val payload = dataUrl?.substringAfter("base64,", "")?.takeIf { it.isNotBlank() } ?: return null
    return runCatching { Base64.decode(payload).decodeToImageBitmap() }.getOrNull()
}

/** The person's photo, or their initial on the accent colour when there isn't one. */
@Composable
fun Avatar(name: String, avatarUrl: String?, size: Dp, modifier: Modifier = Modifier) {
    val photo = remember(avatarUrl) { decodeAvatar(avatarUrl) }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(modifier.size(size).clip(CircleShape).background(Synchela.colors.accent), contentAlignment = Alignment.Center) {
        if (photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(initial, color = Color.White, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
