package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import ke.co.scxlabs.synchela.domain.period.PeriodMath
import ke.co.scxlabs.synchela.domain.period.PeriodStore
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * The bar above Home, Ledger, Insights and Budgets: ‹ December 2026 ›. Tapping the label
 * changes the zoom (day, week, month, year, all time), as the web's period stepper does.
 */
@Composable
fun PeriodNavigator(store: PeriodStore, modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val period by store.period.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }
    val isAll = period.granularity == "all"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bg)
            .padding(horizontal = Synchela.space.s2, vertical = Synchela.space.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = { store.step(-1) },
            enabled = !isAll,
            modifier = Modifier.semantics { contentDescription = "Previous period" },
        ) { Text("‹", fontSize = Synchela.fontSizes.lg) }

        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = "${store.label(period)} ▾",
                color = colors.ink,
                fontSize = Synchela.fontSizes.base,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(Synchela.shapes.pill))
                    .clickable { menuOpen = true }
                    .padding(horizontal = Synchela.space.s3, vertical = Synchela.space.s2),
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                PeriodMath.GRANULARITIES.forEach { (value, label) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                label,
                                fontWeight = if (value == period.granularity) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            store.setGranularity(value)
                            menuOpen = false
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Back to today", color = colors.accent) },
                    onClick = {
                        store.resetToToday()
                        menuOpen = false
                    },
                )
            }
        }

        TextButton(
            onClick = { store.step(1) },
            enabled = store.canStepForward,
            modifier = Modifier.semantics { contentDescription = "Next period" },
        ) { Text("›", fontSize = Synchela.fontSizes.lg) }
    }
}
