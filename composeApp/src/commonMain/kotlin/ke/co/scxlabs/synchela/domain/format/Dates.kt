package ke.co.scxlabs.synchela.domain.format

import kotlinx.datetime.LocalDate

/** Ported from js/lib/dates.js so dates read identically in both apps. */
object Dates {

    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    private val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    private fun shortMonth(monthNumber: Int) = MONTHS[monthNumber - 1].take(3)

    fun parseIso(iso: String): LocalDate = LocalDate.parse(iso)

    /** "2026-11" -> "November 2026" */
    /** "2026-12" -> "December": the web's period stepper names the month alone. */
    fun monthName(month: String): String {
        val index = month.substringAfter('-').toIntOrNull() ?: return month
        return MONTHS[index - 1]
    }

    fun formatMonth(month: String): String {
        val year = month.substringBefore('-')
        val index = month.substringAfter('-').toIntOrNull() ?: return month
        return "${MONTHS[index - 1]} $year"
    }

    /** shiftMonth("2026-11", -2) -> "2026-09" */
    fun shiftMonth(month: String, delta: Int): String {
        val year = month.substringBefore('-').toInt()
        val index = year * 12 + (month.substringAfter('-').toInt() - 1) + delta
        val shiftedMonth = (index % 12) + 1
        return "${(index / 12).toString().padStart(4, '0')}-${shiftedMonth.toString().padStart(2, '0')}"
    }

    /** "2026-11-14" -> "14 Nov" */
    fun formatDay(iso: String): String {
        val date = parseIso(iso)
        return "${date.dayOfMonth} ${shortMonth(date.monthNumber)}"
    }

    /** "2026-11-14" -> "Sat, 14 Nov": the heading above each day in the ledger. */
    fun formatDayLong(iso: String): String {
        val date = parseIso(iso)
        return "${DAYS[date.dayOfWeek.ordinal]}, ${date.dayOfMonth} ${shortMonth(date.monthNumber)}"
    }

    /** formatRange("2026-11-01", "2026-11-15") -> "1–15 Nov" */
    fun formatRange(fromIso: String, toIso: String): String {
        val from = parseIso(fromIso)
        val to = parseIso(toIso)
        if (from.year == to.year && from.monthNumber == to.monthNumber) {
            if (from.dayOfMonth == to.dayOfMonth) return formatDay(toIso)
            return "${from.dayOfMonth}–${to.dayOfMonth} ${shortMonth(to.monthNumber)}"
        }
        return "${formatDay(fromIso)} – ${formatDay(toIso)}"
    }

    fun monthOf(date: LocalDate): String =
        "${date.year}-${date.monthNumber.toString().padStart(2, '0')}"
}
