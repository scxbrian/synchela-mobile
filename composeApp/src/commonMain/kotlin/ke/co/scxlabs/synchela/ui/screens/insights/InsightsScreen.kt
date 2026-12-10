package ke.co.scxlabs.synchela.ui.screens.insights

import ke.co.scxlabs.synchela.ui.components.RefreshOnPull
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ke.co.scxlabs.synchela.data.remote.BreakdownDto
import ke.co.scxlabs.synchela.data.repository.InsightsSnapshot
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Money
import ke.co.scxlabs.synchela.domain.insights.DayFlow
import ke.co.scxlabs.synchela.domain.insights.InsightMath
import ke.co.scxlabs.synchela.domain.insights.LedgerScore
import ke.co.scxlabs.synchela.domain.insights.Signal
import ke.co.scxlabs.synchela.domain.insights.SignalTarget
import ke.co.scxlabs.synchela.ui.components.Notice
import ke.co.scxlabs.synchela.ui.components.NoticeTone
import ke.co.scxlabs.synchela.ui.components.ProPill
import ke.co.scxlabs.synchela.ui.components.ProgressTrack
import ke.co.scxlabs.synchela.ui.components.SectionCard
import ke.co.scxlabs.synchela.ui.theme.Synchela
import kotlin.math.roundToInt

/**
 * Insights, following the web's js/views/insights.js: the period's outflow, a daily chart with
 * a cumulative pace line, "where money moved" signals, the ledger score, then breakdowns by
 * channel, category, wallet and counterparty. On Free only the current month is open.
 */
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onSeePlans: () -> Unit,
    onOpen: (SignalTarget) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    RefreshOnPull(state.refreshing, viewModel::refresh)
    val colors = Synchela.colors
    val snap = state.data

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = ke.co.scxlabs.synchela.ui.components.screenPadding(),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s4),
    ) {
        state.error?.let { message ->
            item {
                Notice(
                    message = message,
                    tone = if (state.offline) NoticeTone.WARN else NoticeTone.ERROR,
                    actionLabel = "Retry",
                    onAction = viewModel::refresh,
                )
            }
        }

        if (state.lockedMessage != null) {
            item { LockedCard(state.lockedMessage!!, onSeePlans, viewModel::showThisMonth) }
            return@LazyColumn
        }

        if (snap == null) {
            item {
                Text(
                    if (state.refreshing) "Loading insights…" else "No insights saved on this device yet.",
                    color = colors.ink2,
                    fontSize = Synchela.fontSizes.sm,
                )
            }
            return@LazyColumn
        }

        val ov = snap.insights.overview
        val spent = ov.summary.expensesMinor
        val income = ov.summary.incomeMinor
        val fees = ov.summary.feesMinor
        val score = InsightMath.score(income, ov.summary.savedMinor, snap.insights.categories)
        val kes = { m: Long -> Money.format(m, cents = false) }

        item { OutflowHero(snap, spent, income, fees) }
        if (snap.days.isNotEmpty()) item { ChartCard(snap.days, spent) }
        val signals = InsightMath.signals(spent, fees, snap.insights.categories, snap.insights.channels, score, kes)
        if (signals.isNotEmpty()) item { SignalsCard(signals, onOpen) }
        item { ScoreCard(score) }

        val hasActivity = spent > 0 || income > 0 || snap.insights.categories.isNotEmpty()
        if (!hasActivity) {
            item {
                Notice(
                    message = "No activity in this period yet. Record an expense or sync M-Pesa SMS to see channels, categories and wallets.",
                    tone = NoticeTone.INFO,
                )
            }
        } else {
            val i = snap.insights
            item { BreakdownCard("Payment channels", i.channels, i.channels.sumOf { it.minor }.takeIf { it > 0 } ?: spent, "No payment channel data yet.") }
            item { BreakdownCard("Spending by category", i.categories, i.categories.sumOf { it.minor }.takeIf { it > 0 } ?: spent, "No categorised expenses yet.") }
            item { BreakdownCard("Outflow by wallet", i.wallets, i.wallets.sumOf { it.minor }.takeIf { it > 0 } ?: spent, "No wallet outflows yet.") }
            item { BreakdownCard("Top counterparties", i.counterparties, spent, "No counterparties recorded yet.") }
        }
    }
}

@Composable
private fun LockedCard(message: String, onSeePlans: () -> Unit, onThisMonth: () -> Unit) {
    val colors = Synchela.colors
    SectionCard(title = "Insights for this period", trailing = { ProPill() }) {
        Text(message, color = colors.ink2, fontSize = Synchela.fontSizes.sm)
        Text(
            "Free shows this month's insights. Pro opens every day, week, year and all time.",
            color = colors.ink2,
            fontSize = Synchela.fontSizes.sm,
        )
        Button(onClick = onSeePlans, modifier = Modifier.fillMaxWidth()) { Text("What's in Pro") }
        TextButton(onClick = onThisMonth, modifier = Modifier.fillMaxWidth()) { Text("Show this month") }
    }
}

@Composable
private fun OutflowHero(snap: InsightsSnapshot, spent: Long, income: Long, fees: Long) {
    val colors = Synchela.colors
    val ov = snap.insights.overview
    val label = when (ov.granularity) {
        "day" -> "Daily outflow"
        "week" -> "Weekly outflow"
        "year" -> "Yearly outflow"
        "all" -> "All-time outflow"
        else -> "Monthly outflow"
    }
    val burn = if (income > 0) (spent * 100.0 / income).roundToInt() else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Synchela.shapes.card))
            .background(colors.heroBrush)
            .padding(Synchela.space.s6),
        verticalArrangement = Arrangement.spacedBy(Synchela.space.s2),
    ) {
        Text(label, color = colors.heroSub, fontSize = Synchela.fontSizes.sm)
        Text(Money.format(spent, cents = false), color = colors.heroInk, fontSize = Synchela.fontSizes.xxl, fontWeight = FontWeight.ExtraBold)
        val foot = buildString {
            append(if (burn != null) "$burn% of period income" else "Recorded outflows")
            if (fees > 0) append(" · ${Money.format(fees)} in fees")
        }
        Text(foot, color = colors.heroSub, fontSize = Synchela.fontSizes.xs)
        Text(
            ov.period?.let { Dates.formatRange(it.from, it.to) } ?: "All recorded history",
            color = colors.heroSub,
            fontSize = Synchela.fontSizes.xs,
        )
    }
}

/** Bars for each day's outflow (and a thinner inflow bar), with the running total as a line. */
@Composable
private fun ChartCard(days: List<DayFlow>, summarySpent: Long) {
    val colors = Synchela.colors
    val outColor = colors.neg
    val inColor = colors.pos
    val paceColor = colors.accent
    val gridColor = colors.line
    val totalOut = days.sumOf { it.outMinor }.takeIf { it > 0 } ?: summarySpent
    val peak = days.maxOf { it.outMinor }
    val activeDays = days.count { it.outMinor > 0 }

    SectionCard(title = "Daily outflow & pace", trailing = { Text("${days.size}d", color = colors.ink3, fontSize = Synchela.fontSizes.xs) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(Synchela.space.s3)) {
            Legend(outColor, "Outflow")
            Legend(inColor, "Inflow")
            Legend(paceColor, "Running total")
        }
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val maxVal = maxOf(1L, days.maxOf { maxOf(it.outMinor, it.inMinor) }).toFloat()
            val cumTotal = maxOf(1L, days.sumOf { it.outMinor }).toFloat()
            val slot = size.width / days.size
            val barW = (slot * 0.56f).coerceIn(3f, 24f)
            listOf(0f, 0.5f, 1f).forEach { f ->
                drawLine(gridColor, Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1f)
            }
            var running = 0L
            val pace = Path()
            days.forEachIndexed { i, d ->
                val cx = slot * i + slot / 2
                if (d.inMinor > 0) {
                    val h = maxOf(3f, d.inMinor / maxVal * size.height)
                    drawRoundRect(inColor.copy(alpha = 0.7f), Offset(cx - barW * 0.25f, size.height - h), Size(barW * 0.5f, h), CornerRadius(3f))
                }
                if (d.outMinor > 0) {
                    val h = maxOf(3f, d.outMinor / maxVal * size.height)
                    drawRoundRect(outColor, Offset(cx - barW / 2, size.height - h), Size(barW, h), CornerRadius(3f))
                }
                running += d.outMinor
                val y = size.height - running / cumTotal * size.height
                if (i == 0) pace.moveTo(cx, y) else pace.lineTo(cx, y)
            }
            if (running > 0 && days.size > 1) drawPath(pace, paceColor, style = Stroke(width = 2.5f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Dates.formatDay(days.first().iso), color = colors.ink3, fontSize = Synchela.fontSizes.xs)
            Text(Dates.formatDay(days.last().iso), color = colors.ink3, fontSize = Synchela.fontSizes.xs)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Kpi("Avg / day", Money.format(totalOut / days.size, cents = false))
            Kpi("Peak day", Money.format(peak, cents = false))
            Kpi("Spend days", "$activeDays / ${days.size}")
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Synchela.space.s1)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, color = Synchela.colors.ink2, fontSize = Synchela.fontSizes.xs)
    }
}

@Composable
private fun Kpi(label: String, value: String) {
    Column {
        Text(label, color = Synchela.colors.ink3, fontSize = Synchela.fontSizes.xs)
        Text(value, color = Synchela.colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SignalsCard(signals: List<Signal>, onOpen: (SignalTarget) -> Unit) {
    val colors = Synchela.colors
    SectionCard(title = "Where money moved") {
        signals.forEach { sig ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(sig.title, color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold)
                    Text(sig.meta, color = colors.ink3, fontSize = Synchela.fontSizes.xs)
                }
                TextButton(onClick = { onOpen(sig.target) }) { Text(sig.action) }
            }
        }
    }
}

@Composable
private fun ScoreCard(score: LedgerScore) {
    val colors = Synchela.colors
    SectionCard(
        title = "Ledger score",
        trailing = { Text("${score.overall} / 100 · ${score.grade}", color = colors.ink, fontSize = Synchela.fontSizes.sm, fontWeight = FontWeight.SemiBold) },
    ) {
        ScoreLine(
            "Savings score",
            score.savingsScore,
            score.savingsRatePct?.let { "$it% kept · ${Money.format(score.savedMinor, sign = true, cents = false)}" }
                ?: "Record income to measure your savings rate",
        )
        ScoreLine(
            "Spend discipline",
            score.spendScore,
            "${score.categorisedPct}% categorised" +
                if (score.uncategorisedCount > 0) " (${score.uncategorisedCount} uncategorised)" else "",
        )
    }
}

@Composable
private fun ScoreLine(label: String, value: Int, meta: String) {
    val colors = Synchela.colors
    Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s1)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.ink, fontSize = Synchela.fontSizes.sm)
            Text("$value / 100", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
        }
        ProgressTrack(value / 100f, colors.accent)
        Text(meta, color = colors.ink3, fontSize = Synchela.fontSizes.xs)
    }
}

@Composable
private fun BreakdownCard(title: String, items: List<BreakdownDto>, total: Long, empty: String) {
    val colors = Synchela.colors
    SectionCard(title = title) {
        if (items.isEmpty()) {
            Text(empty, color = colors.ink3, fontSize = Synchela.fontSizes.sm)
        }
        items.take(4).forEach { item ->
            val pct = if (total > 0) (item.minor * 100.0 / total).roundToInt().coerceAtMost(100) else 0
            Column(verticalArrangement = Arrangement.spacedBy(Synchela.space.s1), modifier = Modifier.padding(vertical = Synchela.space.s1)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(item.name, color = colors.ink, fontSize = Synchela.fontSizes.sm, modifier = Modifier.weight(1f))
                    Text("${Money.format(item.minor, cents = false)} · $pct%", color = colors.ink2, fontSize = Synchela.fontSizes.sm)
                }
                ProgressTrack(pct / 100f, colors.accent)
                Text("${item.count} ${if (item.count == 1) "transaction" else "transactions"}", color = colors.ink3, fontSize = Synchela.fontSizes.xs)
            }
        }
    }
}
