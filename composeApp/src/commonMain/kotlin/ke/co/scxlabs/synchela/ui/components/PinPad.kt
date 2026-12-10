package ke.co.scxlabs.synchela.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * The PIN boxes: one per digit, the filled ones show a dot. [shake] changes on every wrong
 * PIN and the row shakes once; [error] tints the boxes red until the next digit.
 */
@Composable
fun PinBoxes(length: Int, filled: Int, error: Boolean, shake: Int, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val offset = remember { Animatable(0f) }
    LaunchedEffect(shake) {
        if (shake == 0) return@LaunchedEffect
        for (x in listOf(-14f, 12f, -8f, 5f, 0f)) offset.animateTo(x, spring(stiffness = Spring.StiffnessHigh))
    }
    Row(
        modifier.graphicsLayer { translationX = offset.value * density },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(length) { i ->
            val on = i < filled
            val border by animateColorAsState(
                when {
                    error -> colors.negInk
                    i == filled -> colors.accent
                    else -> colors.line
                },
            )
            Box(
                Modifier.size(width = 52.dp, height = 58.dp).clip(RoundedCornerShape(16.dp))
                    .background(colors.surface).border(if (i == filled || error) 2.dp else 1.dp, border, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (on) Box(Modifier.size(14.dp).background(if (error) colors.negInk else colors.ink, CircleShape))
            }
        }
    }
}

/**
 * Our own number pad, so the phone's keyboard never covers the cards. [corner] fills the
 * empty bottom-left key (the fingerprint / face button on the lock screen).
 */
@Composable
fun Keypad(
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    corner: (@Composable () -> Unit)? = null,
) {
    val rows = listOf("123", "456", "789")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { row.forEach { d -> Key(d.toString(), enabled) { onDigit(d) } } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 76.dp, height = 60.dp), contentAlignment = Alignment.Center) { corner?.invoke() }
            Key("0", enabled) { onDigit('0') }
            Box(
                Modifier.size(width = 76.dp, height = 60.dp).clip(CircleShape).pressable(enabled = enabled, onClick = onDelete)
                    .semantics { contentDescription = "Delete" },
                contentAlignment = Alignment.Center,
            ) { Text("⌫", color = Synchela.colors.ink, fontSize = 24.sp) }
        }
    }
}

@Composable
private fun Key(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = Synchela.colors
    Box(
        Modifier.size(width = 76.dp, height = 60.dp).clip(RoundedCornerShape(22.dp)).background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(22.dp))
            .pressable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = colors.ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold) }
}

/** Collects digits up to [length] and hands the full PIN to [onComplete]. */
class PinEntry(val length: Int) {
    var digits by androidx.compose.runtime.mutableStateOf("")
        private set
    var error by androidx.compose.runtime.mutableStateOf(false)
    var shake by androidx.compose.runtime.mutableStateOf(0)
        private set

    fun type(d: Char, onComplete: (String) -> Unit) {
        if (digits.length >= length) return
        error = false
        digits += d
        if (digits.length == length) onComplete(digits)
    }

    fun delete() {
        error = false
        digits = digits.dropLast(1)
    }

    fun wrong() {
        error = true
        shake += 1
        digits = ""
    }

    fun reset() {
        digits = ""
        error = false
    }
}

@Composable
fun rememberPinEntry(length: Int) = remember(length) { PinEntry(length) }
