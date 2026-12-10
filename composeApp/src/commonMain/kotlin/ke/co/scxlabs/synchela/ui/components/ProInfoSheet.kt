package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.ui.screens.onboarding.ALWAYS_FREE
import ke.co.scxlabs.synchela.ui.screens.onboarding.TRIAL_FEATURES
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * What Pro includes, in place of the web's plan sheet. Store rules: no prices, no buying and
 * no pointing elsewhere to buy. Pro on the account simply shows up here.
 */
@Composable
fun ProInfoSheet(onDismiss: () -> Unit) {
    val colors = Synchela.colors
    Sheet("SyncHela Pro", onDismiss) {
        Text("Pro is part of your SyncHela account. When your account has it, it's on here too.", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
        TRIAL_FEATURES.forEach { (glyph, text) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentWash), contentAlignment = Alignment.Center) {
                    Glyph(glyph, colors.accent, size = 16.dp)
                }
                Text(text, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
            }
        }
        Text("Always free", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
        ALWAYS_FREE.forEach { line ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Glyph("check", colors.accent, size = 14.dp)
                Text(line, color = colors.ink2, fontSize = Synchela.fontSizes.sm)
            }
        }
        PillButton("Got it", onDismiss, Modifier.fillMaxWidth(), style = ButtonStyle.SOFT)
    }
}
