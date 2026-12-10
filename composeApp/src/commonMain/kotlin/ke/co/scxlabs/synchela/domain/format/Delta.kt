package ke.co.scxlabs.synchela.domain.format

import kotlin.math.abs
import kotlin.math.roundToLong

/** What a stat card's chip shows. [up] null means unchanged; [good] picks green or red. */
data class Change(val text: String, val up: Boolean?, val good: Boolean?)

/**
 * The web's js/lib/delta.js: this period against the last. Null when there is nothing
 * meaningful to compare against. [goodWhenUp] says which direction is good news: income going
 * up is good, spending going up is not. The arrow shows direction; the colour shows judgement.
 */
object Delta {
    fun describe(current: Long, previous: Long?, goodWhenUp: Boolean = true): Change? {
        if (previous == null || previous == 0L) return null
        val ratio = (current - previous).toDouble() / abs(previous).toDouble()
        val tenths = (abs(ratio) * 1000).roundToLong() // percent to one decimal, as an integer
        if (tenths == 0L) return Change("0.0%", up = null, good = null)
        val up = ratio > 0
        return Change("${tenths / 10}.${tenths % 10}%", up = up, good = goodWhenUp == up)
    }
}
