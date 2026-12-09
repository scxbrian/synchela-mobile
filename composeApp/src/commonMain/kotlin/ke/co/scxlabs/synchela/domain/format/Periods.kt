package ke.co.scxlabs.synchela.domain.format

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * The cache key for a period.
 *
 * Two screens asking for "this month" must land in the same bucket whichever day of the month
 * they anchor on, so the anchor is first normalised to the period's own start — the same
 * normalisation the server does in `_resolve_ledger_period`, including a week that starts on
 * Monday.
 */
object Periods {

    fun key(granularity: String, anchorDate: String): String {
        if (granularity == "all") return "all"
        val anchor = runCatching { LocalDate.parse(anchorDate) }.getOrNull()
            ?: return "$granularity:$anchorDate"
        return "$granularity:${start(granularity, anchor)}"
    }

    fun start(granularity: String, anchor: LocalDate): LocalDate = when (granularity) {
        "week" -> anchor.minus(anchor.dayOfWeek.ordinal, kotlinx.datetime.DateTimeUnit.DAY)
        "month" -> LocalDate(anchor.year, anchor.monthNumber, 1)
        "year" -> LocalDate(anchor.year, 1, 1)
        else -> anchor // "day", and anything the server adds later
    }

    /** Monday, matching the server's `anchor - timedelta(days=anchor.weekday())`. */
    val WEEK_STARTS_ON: DayOfWeek = DayOfWeek.MONDAY
}
