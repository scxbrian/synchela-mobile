package ke.co.scxlabs.synchela.domain.insights

import ke.co.scxlabs.synchela.data.remote.BreakdownDto
import ke.co.scxlabs.synchela.domain.model.LedgerTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InsightMathTest {
    private fun tx(day: String, kind: String, amount: Long, fee: Long = 0) =
        LedgerTransaction("id-$day-$kind-$amount", day, kind, "t", amount, fee, null, null, null, null)

    @Test
    fun dailySeriesFillsEveryDayAndCountsFees() {
        val days = InsightMath.dailySeries(
            "2026-12-01", "2026-12-03",
            listOf(tx("2026-12-01", "expense", 1_000, 30), tx("2026-12-03", "income", 5_000, 50), tx("2026-12-03", "transfer", 9_999)),
        )
        assertEquals(listOf("2026-12-01", "2026-12-02", "2026-12-03"), days.map { it.iso })
        assertEquals(1_030, days[0].outMinor)
        assertEquals(0, days[1].outMinor)
        assertEquals(4_950, days[2].inMinor)
    }

    @Test
    fun allTimeShowsTheLast31ActiveDays() {
        val rows = (1..40).map { tx("2026-01-${it.toString().padStart(2, '0')}".let { d -> if (it > 31) "2026-02-${(it - 31).toString().padStart(2, '0')}" else d }, "expense", 100) }
        val days = InsightMath.dailySeries(null, null, rows)
        assertEquals(31, days.size)
        assertEquals("2026-02-09", days.last().iso)
    }

    @Test
    fun scoreMatchesTheWeb() {
        val cats = listOf(BreakdownDto("Food", 7_500, 3), BreakdownDto("Uncategorised", 2_500, 2))
        val s = InsightMath.score(incomeMinor = 100_000, savedMinor = 20_000, categories = cats)
        assertEquals(20, s.savingsRatePct)
        assertEquals(50, s.savingsScore)   // 20% × 2.5
        assertEquals(75, s.categorisedPct)
        assertEquals(61, s.overall)        // 50×0.55 + 75×0.45 = 61.25
        assertEquals("Steady", s.grade)
        assertEquals(2, s.uncategorisedCount)
    }

    @Test
    fun noIncomeGivesAMiddleSavingsScore() {
        val s = InsightMath.score(0, 0, emptyList())
        assertNull(s.savingsRatePct)
        assertEquals(50, s.savingsScore)
        assertEquals(100, s.categorisedPct)
    }

    @Test
    fun signalsPutUncategorisedFirstAndStopAtFour() {
        val cats = listOf(BreakdownDto("Uncategorised", 1_000, 1), BreakdownDto("Food", 5_000, 4))
        val score = InsightMath.score(0, 0, cats)
        val list = InsightMath.signals(10_000, 200, cats, listOf(BreakdownDto("M-Pesa", 8_000, 9)), score) { "KES ${it / 100}" }
        assertEquals(4, list.size)
        assertEquals(SignalTarget.CATEGORIES, list[0].target)
        assertEquals("Highest category: Food", list[3].title)
    }
}
