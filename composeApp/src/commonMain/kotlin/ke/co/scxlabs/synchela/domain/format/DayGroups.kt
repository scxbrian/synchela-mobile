package ke.co.scxlabs.synchela.domain.format

import ke.co.scxlabs.synchela.domain.model.LedgerTransaction

/** One day's entries under a "THU, 10 DEC   +KES 205" header. */
data class DayGroup(val day: String, val rows: List<LedgerTransaction>) {
    /** The web's groupNetMinor: money in less money out, fees included; transfers don't count. */
    val netMinor: Long
        get() = rows.sumOf { r ->
            when (r.kind) {
                "income" -> r.amountMinor - r.feeMinor
                "expense" -> -(r.amountMinor + r.feeMinor)
                else -> 0L
            }
        }
}

object DayGroups {
    /** The web's groupByDay: consecutive rows with the same date share a group, order kept. */
    fun of(rows: List<LedgerTransaction>): List<DayGroup> {
        val groups = mutableListOf<DayGroup>()
        rows.forEach { row ->
            val last = groups.lastOrNull()
            if (last != null && last.day == row.occurredOn) groups[groups.lastIndex] = last.copy(rows = last.rows + row)
            else groups += DayGroup(row.occurredOn, listOf(row))
        }
        return groups
    }

    /** The web's "Uncategorised" filter: spending with no category yet. */
    fun isUncategorisedExpense(row: LedgerTransaction): Boolean =
        row.kind == "expense" && (row.category.isNullOrBlank() || row.category == "Uncategorised")
}
