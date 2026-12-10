package ke.co.scxlabs.synchela.ui.screens.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.ui.components.Glyph
import ke.co.scxlabs.synchela.ui.components.pressable
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.delay

/** One bar per step; the done ones fill, the current one fills as you arrive. */
@Composable
internal fun StepBar(count: Int, index: Int, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(count) { i ->
            val fill by animateFloatAsState(if (i <= index) 1f else 0f, tween(380))
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(colors.track)) {
                Box(Modifier.fillMaxWidth(fill).height(4.dp).clip(CircleShape).background(colors.accent))
            }
        }
    }
}

/** The floating white card each step's picture sits in. */
@Composable
internal fun Stage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier.fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = colors.accent.copy(alpha = 0.18f), spotColor = colors.accent.copy(alpha = 0.18f))
            .clip(shape).background(colors.surface).border(1.dp, colors.line, shape)
            .padding(Synchela.space.s4),
    ) { content() }
}

/** A row of the picture: an icon tile, two lines, and something on the right. It rises in after [delayMs]. */
@Composable
internal fun StageRow(glyph: String, title: String, sub: String, delayMs: Int = 0, tint: Color? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    val colors = Synchela.colors
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        rise.animateTo(1f, tween(420))
    }
    Row(
        Modifier.fillMaxWidth().graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 14.dp.toPx() }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background((tint ?: colors.accent).copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
            Glyph(glyph, tint ?: colors.accent, size = 18.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = colors.ink3, fontSize = Synchela.fontSizes.xs, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** The small rounded figure on the right of a [StageRow]. */
@Composable
internal fun Pill(text: String, tone: Color? = null) {
    val colors = Synchela.colors
    Text(
        text,
        color = tone ?: colors.ink,
        fontSize = Synchela.fontSizes.xs,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.clip(CircleShape).background((tone ?: colors.ink).copy(alpha = 0.08f)).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** Uppercase green label over each title. */
@Composable
internal fun Kicker(text: String) {
    Text(text.uppercase(), color = Synchela.colors.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
}

@Composable
internal fun Title(text: String) {
    Text(text, color = Synchela.colors.ink, fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
internal fun Sub(text: String) {
    Text(text, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm, lineHeight = 20.sp)
}

/** A big tappable card with an icon, a title and a line, ticked when chosen. */
@Composable
internal fun ChoiceCard(glyph: String, title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(20.dp)
    val edge by animateColorAsState(if (selected) colors.accent else colors.line)
    val fill by animateColorAsState(if (selected) colors.accentWash else colors.surface)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(fill).border(if (selected) 2.dp else 1.dp, edge, shape)
            .pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (selected) colors.accent else colors.surface2), contentAlignment = Alignment.Center) {
            Glyph(glyph, if (selected) Color.White else colors.ink2, size = 20.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontSize = Synchela.fontSizes.base, fontWeight = FontWeight.Bold)
            Text(desc, color = colors.ink2, fontSize = Synchela.fontSizes.xs, lineHeight = 16.sp)
        }
        Tick(selected)
    }
}

/** The round check on the right of a choice. */
@Composable
internal fun Tick(on: Boolean, size: Dp = 24.dp) {
    val colors = Synchela.colors
    val pop by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    Box(
        Modifier.size(size).clip(CircleShape).background(if (on) colors.accent else Color.Transparent)
            .border(if (on) 0.dp else 1.5.dp, if (on) colors.accent else colors.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Glyph("check", Color.White, Modifier.graphicsLayer { scaleX = pop; scaleY = pop }, size = size * 0.6f)
    }
}

/** A chip with an optional icon; filled green and ticked when on. */
@Composable
internal fun ToggleChip(text: String, on: Boolean, onClick: () -> Unit, glyph: String? = null) {
    val colors = Synchela.colors
    val fill by animateColorAsState(if (on) colors.accent else colors.surface)
    val ink = if (on) Color.White else colors.ink
    Row(
        Modifier.clip(CircleShape).background(fill).border(1.dp, if (on) colors.accent else colors.line, CircleShape)
            .pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (on) Glyph("check", ink, size = 14.dp) else if (glyph != null) Glyph(glyph, colors.ink2, size = 14.dp)
        Text(text, color = ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
    }
}

/** A white section card inside a step (statement upload, SMS, payslip). */
@Composable
internal fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = Synchela.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(colors.surface).border(1.dp, colors.line, shape).padding(Synchela.space.s4),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3),
    ) { content() }
}

/** The big check on "You're ready", springing in. */
@Composable
internal fun DoneBadge() {
    val colors = Synchela.colors
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 260f)) }
    Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(112.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(CircleShape).background(colors.accent.copy(alpha = 0.12f)))
        Box(
            Modifier.size(76.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(CircleShape).background(colors.accent),
            contentAlignment = Alignment.Center,
        ) { Glyph("check", Color.White, size = 38.dp) }
    }
}
