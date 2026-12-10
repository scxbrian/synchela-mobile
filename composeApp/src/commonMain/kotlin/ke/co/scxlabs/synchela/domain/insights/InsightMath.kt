package ke.co.scxlabs.synchela.domain.insights

import ke.co.scxlabs.synchela.data.remote.BreakdownDto
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** One day on the cash-flow chart. */
@Serializable
data class DayFlow(val iso: String, val outMinor: Long, val inMinor: Long)

data class LedgerScore(
    val overall: Int,
    val savingsScore: Int,
    val spendScore: Int,
    /** Null when there was no income to measure against. */
    val savingsRatePct: Int?,
    val savedMinor: Long,
    val categorisedPct: Int,
    val uncategorisedCount: Int,
    val uncategorisedMinor: Long,
) {
    val grade: String
        get() = when {
            overall >= 80 -> "Strong"
            overall >= 60 -> "Steady"
            overall >= 40 -> "Watch"
            else -> "Tight"
        }
}

/** Where a signal's action takes the person. */
enum class SignalTarget { CATEGORIES, LEDGER, BUDGETS }

data class Signal(val title: String, val meta: String, val action: String, val target: SignalTarget)

/**
 * The Insights page's own arithmetic, the same as the web's js/views/insights.js, so a
 * period reads the same on both.
 */
object InsightMath {
    private const val MAX_CHART_DAYS = 92
    private const val UNCATEGORISED = "Uncategorised"

    /**
     * One bucket per day of the period (capped at 92 days; longer periods show the last 31
     * active days instead). Expenses count with their fee; income net of its fee.
     */
    fun dailySeries(from: String?, to: String?, transactions: List<LedgerTransaction>): List<DayFlow> {
        val start = from?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        val end = to?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        if (start != null && end != null && start <= end && start.daysUntil(end) <= MAX_CHART_DAYS) {
            val days = (0..start.daysUntil(end)).map { start.plus(it, DateTimeUnit.DAY).toString() }
            val out = mutableMapOf<String, Long>()
            val inn = mutableMapOf<String, Long>()
            transactions.forEach { tx -> bucket(tx, out, inn) }
            return days.map { DayFlow(it, out[it] ?: 0, inn[it] ?: 0) }
        }
        val out = mutableMapOf<String, Long>()
        val inn = mutableMapOf<String, Long>()
        transactions.forEach { tx -> bucket(tx, out, inn) }
        return (out.keys + inn.keys).toSortedSet().map { DayFlow(it, out[it] ?: 0, inn[it] ?: 0) }.takeLast(31)
    }

    private fun bucket(tx: LedgerTransaction, out: MutableMap<String, Long>, inn: MutableMap<String, Long>) {
        val day = tx.occurredOn.take(10)
        when (tx.kind) {
            "expense" -> out[day] = (out[day] ?: 0) + tx.amountMinor + tx.feeMinor
            "income" -> inn[day] = (inn[day] ?: 0) + maxOf(0, tx.amountMinor - tx.feeMinor)
        }
    }

    fun score(incomeMinor: Long, savedMinor: Long, categories: List<BreakdownDto>): LedgerScore {
        val savingsRate = if (incomeMinor > 0) (savedMinor * 100.0 / incomeMinor).roundToInt() else null
        val savingsScore = if (savingsRate == null) 50 else (savingsRate * 2.5).toInt().coerceIn(0, 100)
        val uncat = categories.firstOrNull { it.name == UNCATEGORISED }
        val total = categories.sumOf { it.minor }
        val uncatMinor = uncat?.minor ?: 0
        val categorisedPct = if (total > 0) maxOf(0, ((total - uncatMinor) * 100.0 / total).roundToInt()) else 100
        val overall = (savingsScore * 0.55 + categorisedPct * 0.45).roundToInt()
        return LedgerScore(
            overall = overall,
            savingsScore = savingsScore,
            spendScore = categorisedPct,
            savingsRatePct = savingsRate,
            savedMinor = savedMinor,
            categorisedPct = categorisedPct,
            uncategorisedCount = uncat?.count ?: 0,
            uncategorisedMinor = uncatMinor,
        )
    }

    /** At most four "where money moved" lines, most actionable first. */
    fun signals(
        spentMinor: Long,
        feesMinor: Long,
        categories: List<BreakdownDto>,
        channels: List<BreakdownDto>,
        score: LedgerScore,
        format: (Long) -> String,
    ): List<Signal> {
        val list = mutableListOf<Signal>()
        if (score.uncategorisedCount > 0) {
            val n = score.uncategorisedCount
            list += Signal(
                "$n uncategorised ${if (n == 1) "expense" else "expenses"}",
                "${format(score.uncategorisedMinor)} has no category yet",
                "Review",
                SignalTarget.CATEGORIES,
            )
        }
        if (feesMinor > 0 && spentMinor > 0) {
            val pct = (feesMinor * 1000.0 / spentMinor).roundToInt() / 10.0
            list += Signal(
                "Transaction fees: ${format(feesMinor)}",
                "$pct% of outflow went to transfer, paybill and withdrawal fees",
                "Ledger",
                SignalTarget.LEDGER,
            )
        }
        channels.firstOrNull()?.takeIf { spentMinor > 0 }?.let { top ->
            list += Signal(
                "Top channel: ${top.name}",
                "${format(top.minor)} (${(top.minor * 100.0 / spentMinor).roundToInt()}% of outflow)",
                "Ledger",
                SignalTarget.LEDGER,
            )
        }
        (categories.firstOrNull { it.name != UNCATEGORISED } ?: categories.firstOrNull())
            ?.takeIf { spentMinor > 0 }
            ?.let { top ->
                list += Signal(
                    "Highest category: ${top.name}",
                    "${format(top.minor)} across ${top.count} ${if (top.count == 1) "entry" else "entries"} " +
                        "(${(top.minor * 100.0 / spentMinor).roundToInt()}%)",
                    "Budgets",
                    SignalTarget.BUDGETS,
                )
            }
        return list.take(4)
    }
}
