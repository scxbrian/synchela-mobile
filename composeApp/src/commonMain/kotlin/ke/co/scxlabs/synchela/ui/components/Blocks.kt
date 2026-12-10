package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.ui.theme.Synchela

/** The web's #sheet: a bottom sheet with a bold title and Close, then its content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    /** Pinned under the scrolling part, so the main action never scrolls out of reach. */
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Synchela.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = Synchela.shapes.card, topEnd = Synchela.shapes.card),
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = Synchela.space.s5)
                .padding(bottom = if (footer == null) Synchela.space.s6 else Synchela.space.s3).then(if (footer == null) Modifier.imePadding() else Modifier),
            verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                ChipButton("Close", onDismiss)
            }
            content()
        }
        if (footer != null) {
            Box(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = Synchela.space.s5).padding(top = Synchela.space.s2, bottom = Synchela.space.s5).imePadding()) {
                footer()
            }
        }
    }
}

/** The web's .field: a small label over its input. */
@Composable
fun Field(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Text(label, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
        content()
    }
}

/** .form-error */
@Composable
fun FormError(text: String?) {
    if (text != null) Text(text, color = Synchela.colors.negInk, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
}

/** The amber PRO tag. */
@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    Box(modifier.clip(RoundedCornerShape(Synchela.shapes.pill)).background(colors.warnWash).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text("PRO", color = colors.warnInk, fontSize = Synchela.fontSizes.xs, fontWeight = FontWeight.ExtraBold)
    }
}

/** The web's proLock: what a Pro feature does, and a button to the plans. */
@Composable
fun ProLock(title: String, body: String, cta: String, onCta: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    Card(modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(Synchela.space.s5)) {
        ProBadge()
        Text(title, color = colors.ink, fontSize = Synchela.fontSizes.lg, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = Synchela.space.s3))
        Text(body, color = colors.ink2, fontSize = Synchela.fontSizes.sm, modifier = Modifier.padding(top = Synchela.space.s1, bottom = Synchela.space.s4))
        PillButton(cta, onCta, Modifier.fillMaxWidth())
    }
}

/** A thin rounded progress track, filled to [fraction]. */
@Composable
fun Meter(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Int = 5) {
    Box(modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(Synchela.shapes.pill)).background(Synchela.colors.track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height.dp).clip(RoundedCornerShape(Synchela.shapes.pill)).background(color))
    }
}
