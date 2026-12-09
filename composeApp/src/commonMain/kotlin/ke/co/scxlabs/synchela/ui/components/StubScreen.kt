package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * A destination that exists in the shell but has no screen yet. Having the route navigable
 * from the start keeps the shell honest: every tab leads somewhere, and what is missing is
 * visible rather than absent.
 */
@Composable
fun StubScreen(title: String, note: String) {
    val colors = Synchela.colors
    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(Synchela.space.s6),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s3, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = colors.ink, fontSize = Synchela.fontSizes.xl, fontWeight = FontWeight.Bold)
        Text(
            text = note,
            color = colors.ink3,
            fontSize = Synchela.fontSizes.sm,
            textAlign = TextAlign.Center,
        )
    }
}
