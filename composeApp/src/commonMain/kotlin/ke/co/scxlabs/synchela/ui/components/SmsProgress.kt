package ke.co.scxlabs.synchela.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.core.sms.SmsCapture
import ke.co.scxlabs.synchela.core.sms.SmsHistory
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * "Sending your messages · 340 sent · 1,210 left", with a bar. Shows only while SMS are
 * queued, so it can sit anywhere (Home, onboarding, the SMS sheet) and vanish when done.
 */
@Composable
fun SmsSendProgress(modifier: Modifier = Modifier) {
    val colors = Synchela.colors
    val capture = koinInject<SmsCapture>()
    val progress by capture.progress.collectAsState(null)
    val p = progress ?: return
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .padding(horizontal = Synchela.space.s4, vertical = Synchela.space.s3),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Sending your messages", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
            Text("${grouped(p.sent)} sent · ${grouped(p.left)} left", color = colors.ink2, fontSize = Synchela.fontSizes.xs)
        }
        // Drawn, not laid out: a new count repaints the bar without measuring anything.
        val fill = colors.accent
        val fraction = p.fraction.coerceIn(0.02f, 1f)
        Box(
            Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.accentWash)
                .drawBehind { drawRect(fill, size = size.copy(width = size.width * fraction)) },
        )
        Text(
            "Keeps going in the background. New entries appear in your ledger as they're read.",
            color = colors.ink3, fontSize = Synchela.fontSizes.xs,
        )
    }
}

/**
 * The two ways to bring in the messages already on the phone. Picking one queues them and
 * starts sending at once; [SmsSendProgress] then shows the count.
 */
@Composable
fun SmsHistoryChoice(modifier: Modifier = Modifier, onQueued: (SmsHistory, Int) -> Unit = { _, _ -> }) {
    val colors = Synchela.colors
    val capture = koinInject<SmsCapture>()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<SmsHistory?>(null) }
    var done by remember { mutableStateOf(SmsHistory.entries.filter { capture.covers(it) }.toSet()) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Synchela.space.s2)) {
        Text("Add the messages already on this phone", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            SmsHistory.entries.forEach { history ->
                val covered = history in done
                PillButton(
                    when {
                        busy == history -> "Reading…"
                        covered -> "${history.label} ✓"
                        else -> history.label
                    },
                    {
                        busy = history
                        scope.launch {
                            val queued = withContext(Dispatchers.Default) { capture.backfill(history) }
                            done = SmsHistory.entries.filter { capture.covers(it) }.toSet()
                            busy = null
                            onQueued(history, queued)
                        }
                    },
                    Modifier.weight(1f),
                    style = if (history == SmsHistory.ALL_TIME) ButtonStyle.PRIMARY else ButtonStyle.SOFT,
                    enabled = busy == null && !covered,
                )
            }
        }
        Text(
            "All time reads every money message still on the phone: handy when you can't get old statements. Anything already in your ledger isn't added twice.",
            color = colors.ink3, fontSize = Synchela.fontSizes.xs,
        )
    }
}

private fun grouped(n: Long): String = n.toString().reversed().chunked(3).joinToString(",").reversed()
