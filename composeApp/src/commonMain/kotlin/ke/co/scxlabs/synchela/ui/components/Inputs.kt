package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.ui.theme.Synchela
import ke.co.scxlabs.synchela.ui.theme.manrope

/**
 * The web's .input: 50 high, radius 14, the mint surface with a thin line, and a 2dp accent
 * ring once focused. A ✕ clears it when [clearable].
 */
@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    clearable: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    /** Shows dots instead of the characters. */
    password: Boolean = false,
    /** A password field showing its text (the eye is on): keeps the password keyboard. */
    passwordKeyboard: Boolean = password,
    /** Something on the right, such as the show-password eye. */
    trailing: (@Composable () -> Unit)? = null,
    /** Taller, for the full-page sign-in forms. */
    height: androidx.compose.ui.unit.Dp = 50.dp,
) {
    val colors = Synchela.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        interactionSource = source,
        visualTransformation = if (password) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(keyboardType = if (passwordKeyboard) KeyboardType.Password else keyboardType, imeAction = imeAction, autoCorrectEnabled = !passwordKeyboard),
        textStyle = TextStyle(color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.SemiBold, fontFamily = manrope()),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(if (focused) Modifier.border(2.dp, colors.accent, shape) else Modifier.border(1.dp, colors.line, shape))
            .clip(shape)
            .background(if (focused) colors.surface else colors.surface2),
        decorationBox = { inner ->
            Row(
                modifier = Modifier.padding(start = Synchela.space.s4, end = Synchela.space.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = colors.ink3, fontSize = Synchela.fontSizes.base, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                if (clearable && value.isNotEmpty()) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).pressable { onValueChange("") }.semantics { contentDescription = "Clear" },
                        contentAlignment = Alignment.Center,
                    ) { Glyph("close", colors.ink, size = 18.dp) }
                }
                trailing?.invoke()
            }
        },
    )
}

/** The web's .chip-btn row: 36 high pills that scroll sideways; the active one is ink. */
@Composable
fun <T> FilterChips(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Synchela.colors
    LazyRow(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        items(options, key = { it.second }) { (value, label) ->
            val active = value == selected
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(Synchela.shapes.pill))
                    .background(if (active) colors.ink else colors.surface2)
                    .pressable { onSelect(value) }
                    .padding(horizontal = Synchela.space.s4),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (active) colors.onInk else colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** "THU, 10 DEC" on the left and the day's net ("+KES 205") on the right. */
@Composable
fun DayHeader(dayIso: String, netMinor: Long, first: Boolean, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = if (first) 0.dp else Synchela.space.s4, bottom = Synchela.space.s1),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            Dates.formatDayLong(dayIso).uppercase(),
            color = colors.ink3,
            fontSize = Synchela.fontSizes.xs,
            fontWeight = FontWeight.Bold,
            letterSpacing = androidx.compose.ui.unit.TextUnit(0.5f, androidx.compose.ui.unit.TextUnitType.Sp),
        )
        if (netMinor != 0L) {
            Text(
                (if (netMinor > 0) "+" else "-") + Money.format(kotlin.math.abs(netMinor), cents = false),
                color = colors.ink3,
                fontSize = Synchela.fontSizes.sm,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** Where a piece of a long card sits, so a card can span many list items. */
enum class Segment { TOP, MIDDLE, BOTTOM, ALONE }

/**
 * One slice of a card that spans several LazyColumn items (a card holding a long list). The
 * slices share the card's fill and only the ends are rounded; the dark outline is drawn on the
 * whole-card ends only, so the pieces read as one card.
 */
@Composable
fun Modifier.cardSegment(segment: Segment): Modifier {
    val r = Synchela.shapes.card
    val shape: Shape = when (segment) {
        Segment.TOP -> RoundedCornerShape(topStart = r, topEnd = r)
        Segment.BOTTOM -> RoundedCornerShape(bottomStart = r, bottomEnd = r)
        Segment.ALONE -> RoundedCornerShape(r)
        Segment.MIDDLE -> RoundedCornerShape(0.dp)
    }
    return this.clip(shape).background(Synchela.colors.surface).padding(horizontal = Synchela.space.s4)
}

/** The web's .chip-btn used as a small action ("+ Add", "Auto-categorize past"). */
@Composable
fun ChipButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = Synchela.colors
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(Synchela.shapes.pill))
            .background(colors.surface2.copy(alpha = if (enabled) 1f else 0.5f))
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Synchela.space.s4),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (enabled) colors.ink else colors.ink3, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
