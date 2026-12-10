package ke.co.scxlabs.synchela.domain.period

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeriodMathTest {
    private val today = LocalDate(2026, 12, 10) // a Thursday

    @Test
    fun monthStepsFromTheFirstAndCrossesYears() {
        val p = Period("month", LocalDate(2026, 1, 31))
        assertEquals(LocalDate(2025, 12, 1), PeriodMath.step(p, -1).anchor)
        assertEquals(LocalDate(2026, 2, 1), PeriodMath.step(p, 1).anchor)
    }

    @Test
    fun weekAndDayAndYearStep() {
        assertEquals(LocalDate(2026, 12, 3), PeriodMath.step(Period("week", today), -1).anchor)
        assertEquals(LocalDate(2026, 12, 9), PeriodMath.step(Period("day", today), -1).anchor)
        assertEquals(LocalDate(2025, 1, 1), PeriodMath.step(Period("year", today), -1).anchor)
        assertEquals(today, PeriodMath.step(Period("all", today), -1).anchor)
    }

    @Test
    fun cannotStepIntoTheFuture() {
        assertTrue(PeriodMath.atLatest(Period("month", LocalDate(2026, 12, 1)), today))
        assertTrue(PeriodMath.atLatest(Period("week", LocalDate(2026, 12, 7)), today)) // same Monday
        assertFalse(PeriodMath.atLatest(Period("month", LocalDate(2026, 11, 30)), today))
        assertTrue(PeriodMath.atLatest(Period("all", today), today))
    }

    @Test
    fun labelsMatchTheWeb() {
        assertEquals("December 2026", PeriodMath.label(Period("month", today), today))
        assertEquals("Today", PeriodMath.label(Period("day", today), today))
        assertEquals("Yesterday", PeriodMath.label(Period("day", LocalDate(2026, 12, 9)), today))
        assertEquals("This week", PeriodMath.label(Period("week", today), today))
        assertEquals("Last week", PeriodMath.label(Period("week", LocalDate(2026, 12, 2)), today))
        assertEquals("Wk · 23 Nov", PeriodMath.label(Period("week", LocalDate(2026, 11, 25)), today))
        assertEquals("2026", PeriodMath.label(Period("year", today), today))
        assertEquals("All time", PeriodMath.label(Period("all", today), today))
    }

    @Test
    fun storeRefusesToStepPastToday() {
        val store = PeriodStore { today }
        store.step(1)
        assertEquals(LocalDate(2026, 12, 10), store.period.value.anchor)
        store.step(-1)
        assertEquals(LocalDate(2026, 11, 1), store.period.value.anchor)
        store.setGranularity("year")
        assertEquals("2026", store.label())
    }
}
