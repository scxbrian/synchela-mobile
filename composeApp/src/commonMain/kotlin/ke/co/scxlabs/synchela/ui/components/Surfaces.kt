package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.domain.format.Change
import ke.co.scxlabs.synchela.domain.format.Tone
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.toneColors

/*
 * The web's surfaces (css/components.css and polish.css): cards, icon tiles, badges, chips
 * and buttons. Screens build from these so the look stays in one place.
 */

/** Which of the web's shadows: --shadow-card, --shadow-tile or --shadow-nav. */
enum class Depth(val light: Dp) { CARD(10.dp), TILE(3.dp), NAV(16.dp) }

/**
 * A soft drop shadow in light mode and a faint 1px outline in dark, as the web's tokens do.
 * Clips and fills with [fill] too, so the shape is set once.
 */
@Composable
fun Modifier.surface(
    shape: Shape,
    fill: Color = Synchela.colors.surface,
    depth: Depth? = Depth.CARD,
): Modifier {
    val colors = Synchela.colors
    val tint = Color(0xFF101814)
    val withDepth = when {
        depth == null -> this
        colors.isDark -> this.border(1.dp, Color.White.copy(alpha = if (depth == Depth.CARD) 0.05f else 0.07f), shape)
        else -> this.shadow(
            elevation = depth.light,
            shape = shape,
            ambientColor = tint.copy(alpha = 0.10f),
            spotColor = tint.copy(alpha = 0.14f),
        )
    }
    return withDepth.clip(shape).background(fill)
}

/** The web's springy press: anything tappable shrinks to 96% while held. */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    return this
        .scale(if (pressed) 0.96f else 1f)
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

/** .card: radius 24, padding 16, white with the card shadow. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(Synchela.space.s4),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Synchela.shapes.card)
    Column(
        modifier = modifier
            .surface(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** .card-head: a bold title on the left and an optional link or control on the right. */
@Composable
fun CardHead(
    title: String,
    modifier: Modifier = Modifier,
    linkLabel: String? = null,
    onLink: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = Synchela.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(bottom = Synchela.space.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) {
        Text(
            text = title,
            color = colors.ink,
            fontSize = Synchela.fontSizes.base,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (linkLabel != null && onLink != null) {
            Text(
                text = linkLabel,
                color = colors.ink2,
                fontSize = Synchela.fontSizes.sm,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onLink).padding(4.dp),
            )
        }
        trailing?.invoke()
    }
}

/** .tile: the white rounded square with a small shadow that leads a stat card. */
@Composable
fun IconTile(
    glyph: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    fill: Color = Synchela.colors.surface,
    tint: Color = Synchela.colors.ink,
    shape: Shape = RoundedCornerShape(Synchela.shapes.tile),
    depth: Depth? = Depth.TILE,
) {
    Box(
        modifier = modifier.size(size).surface(shape, fill, depth),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(name = glyph, tint = tint, size = size * 0.5f)
    }
}

/** .tile--circle with a category tone: the coloured round badge on every transaction. */
@Composable
fun ToneBadge(glyph: String, tone: Tone?, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val colors = Synchela.colors
    val toned = tone?.let { toneColors(it) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(toned?.fill ?: colors.surface2),
        contentAlignment = Alignment.Center,
    ) {
        Glyph(name = glyph, tint = toned?.ink ?: colors.ink, size = size * 0.5f)
    }
}

/** .chip: "↓ 29.3%" on a green or red wash. Green means good news, not "up". */
@Composable
fun ChangeChip(change: Change, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val (fill, ink) = when (change.good) {
        true -> colors.posWash to colors.posInk
        false -> colors.negWash to colors.negInk
        null -> colors.surface2 to colors.ink2
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(fill)
            .padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        when (change.up) {
            true -> Glyph("arrow-up", ink, size = 12.dp)
            false -> Glyph("arrow-down", ink, size = 12.dp)
            null -> Unit
        }
        Text(change.text, color = ink, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.Bold)
    }
}

enum class ButtonStyle { PRIMARY, SOFT, DANGER }

/** .btn: 44 high, fully round. Primary is ink on light, soft is the mint surface. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.PRIMARY,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = Synchela.fontSizes.base,
) {
    val colors = Synchela.colors
    val (fill, ink) = when (style) {
        ButtonStyle.PRIMARY -> colors.ink to colors.onInk
        ButtonStyle.SOFT -> colors.surface2 to colors.ink
        ButtonStyle.DANGER -> colors.negWash to colors.negInk
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(if (enabled) fill else fill.copy(alpha = 0.5f))
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Synchela.space.s5),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = ink, fontSize = fontSize, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** .eyebrow: the small muted label above a group, such as "Plan & Billing". */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Synchela.colors.ink3,
        fontSize = Synchela.fontSizes.sm,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

/** The thin line between rows (.row + .row). */
@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Synchela.colors.line))
}

/**
 * The faint accent glow behind the top of every screen (polish.css, .workspace::before):
 * 13% accent fading out over an ellipse.
 */
@Composable
fun Modifier.accentGlow(): Modifier {
    val accent = Synchela.colors.accent
    return drawBehind {
        val radius = size.width * 0.75f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.13f), Color.Transparent),
                center = Offset(size.width / 2f, 10f),
                radius = radius,
            ),
            size = androidx.compose.ui.geometry.Size(size.width, minOf(size.height, radius)),
        )
    }
}
