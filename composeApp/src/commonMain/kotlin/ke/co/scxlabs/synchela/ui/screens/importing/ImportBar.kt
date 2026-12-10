package ke.co.scxlabs.synchela.ui.screens.importing

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.data.repository.ImportJobs
import ke.co.scxlabs.synchela.ui.components.ChipButton
import ke.co.scxlabs.synchela.ui.theme.Synchela

/**
 * The web's #import-job-bar, above the nav: "Reading statement… 40%", then
 * "M-Pesa: 120 imported · Ready". When it finishes, the page underneath refreshes by itself.
 */
@Composable
fun ImportBar(jobs: ImportJobs, onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val job by jobs.job.collectAsState()
    val current = job ?: return
    val colors = Synchela.colors
    LaunchedEffect(current.status) { if (current.status == "done") onFinished() }
    val pct by animateFloatAsState(current.progress.coerceIn(5, 100) / 100f)
    Column(
        modifier.fillMaxWidth().padding(horizontal = Synchela.space.s3).clip(RoundedCornerShape(18.dp))
            .background(if (current.status == "failed") colors.negWash else colors.surface)
            .padding(horizontal = Synchela.space.s4, vertical = Synchela.space.s3),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
            val title = when (current.status) {
                "processing" -> current.stage ?: "Processing statement…"
                "done" -> current.result.let { r ->
                    "${r?.accountName ?: "Statement"}: ${r?.imported ?: 0} imported" + (if ((r?.overwritten ?: 0) > 0) " · ${r?.overwritten} updated" else "") + " · Ready"
                }
                else -> current.error ?: "Statement import failed."
            }
            Text(
                title, color = if (current.status == "failed") colors.negInk else colors.ink,
                fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            if (current.status == "processing") {
                Text("${current.progress.coerceIn(5, 95)}%", color = colors.ink2, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
            } else {
                ChipButton("Dismiss", jobs::dismiss)
            }
        }
        if (current.status == "processing") {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.track)) {
                Box(Modifier.fillMaxWidth(pct).height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.accent))
            }
        }
    }
}
