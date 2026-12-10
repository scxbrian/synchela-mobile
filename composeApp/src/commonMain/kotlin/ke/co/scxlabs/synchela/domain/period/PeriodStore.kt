package ke.co.scxlabs.synchela.domain.period

import ke.co.scxlabs.synchela.core.time.Nairobi
import ke.co.scxlabs.synchela.domain.format.Dates
import ke.co.scxlabs.synchela.domain.format.Periods
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The period every "months" screen shows: the web app's `granularity` + `anchorDate`. */
data class Period(val granularity: String = "month", val anchor: LocalDate) {
    val anchorIso: String get() = anchor.toString()
}

/**
 * The period navigator's rules, the same as the web app's js/components/month-nav.js:
 * stepping, the label, and "you can't step into the future".
 */
object PeriodMath {
    val GRANULARITIES: List<Pair<String, String>> = listOf(
        "day" to "Day",
        "week" to "Week",
        "month" to "Month",
        "year" to "Year",
        "all" to "All time",
    )

    fun step(period: Period, dir: Int): Period {
        val a = period.anchor
        return when (period.granularity) {
            "day" -> period.copy(anchor = a.plus(dir, DateTimeUnit.DAY))
            "week" -> period.copy(anchor = a.plus(dir * 7, DateTimeUnit.DAY))
            "month" -> period.copy(anchor = LocalDate(a.year, a.monthNumber, 1).plus(dir, DateTimeUnit.MONTH))
            "year" -> period.copy(anchor = LocalDate(a.year + dir, 1, 1))
            else -> period // "all" has nowhere to go
        }
    }

    fun atLatest(period: Period, today: LocalDate): Boolean {
        if (period.granularity == "all") return true
        return Periods.start(period.granularity, period.anchor) >= Periods.start(period.granularity, today)
    }

    fun label(period: Period, today: LocalDate): String {
        val a = period.anchor
        return when (period.granularity) {
            "all" -> "All time"
            "year" -> a.year.toString()
            "month" -> Dates.formatMonth(Dates.monthOf(a))
            "day" -> when (a) {
                today -> "Today"
                today.plus(-1, DateTimeUnit.DAY) -> "Yesterday"
                else -> Dates.formatDayLong(a.toString())
            }
            else -> { // week, Monday-based
                val monday = Periods.start("week", a)
                val thisMonday = Periods.start("week", today)
                when (monday) {
                    thisMonday -> "This week"
                    thisMonday.plus(-7, DateTimeUnit.DAY) -> "Last week"
                    else -> "Wk · ${Dates.formatDay(monday.toString())}"
                }
            }
        }
    }
}

/**
 * One period for the whole app, so moving to March on Home also shows March on the Ledger and
 * Budgets, as it does on the web. Held in memory: a fresh start opens on this month.
 */
class PeriodStore(private val today: () -> LocalDate = { Nairobi.today() }) {
    private val _period = MutableStateFlow(Period("month", today()))
    val period: StateFlow<Period> = _period.asStateFlow()

    val canStepForward: Boolean get() = !PeriodMath.atLatest(_period.value, today())

    fun step(dir: Int) {
        if (dir > 0 && !canStepForward) return
        _period.value = PeriodMath.step(_period.value, dir)
    }

    fun setGranularity(granularity: String) {
        if (granularity == _period.value.granularity) return
        // Keep the date the person was looking at; only the zoom level changes.
        _period.value = _period.value.copy(granularity = granularity)
    }

    fun resetToToday() {
        _period.value = Period(_period.value.granularity, today())
    }

    fun label(period: Period = _period.value): String = PeriodMath.label(period, today())
}
