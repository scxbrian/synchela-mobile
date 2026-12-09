package ke.co.scxlabs.synchela.core.time

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * The ledger is kept in Nairobi time, the same as the server (app/core/clock.py). Using the
 * device's own zone would put a late-evening payment in yesterday for a traveller.
 */
object Nairobi {
    val zone: TimeZone = TimeZone.of("Africa/Nairobi")

    fun today(): LocalDate = Clock.System.todayIn(zone)

    fun nowEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()
}
