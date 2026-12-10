package ke.co.scxlabs.synchela.domain.format

import kotlin.math.abs

/**
 * Amounts are whole minor units (cents): 125050 is KES 1,250.50. A float never touches an
 * amount, so sums stay exact. Ported from the web's js/lib/money.js, including its output
 * format, so the two apps never disagree about what a number looks like.
 */
object Money {

    private const val MAX_WHOLE_DIGITS = 12

    /** 125050 -> "KES 1,250.50". [sign] shows a leading "+" on positives. */
    fun format(minor: Long, sign: Boolean = false, cents: Boolean = true): String {
        val magnitude = abs(minor)
        val units = if (cents) magnitude / 100 else (magnitude + 50) / 100
        val body = buildString {
            append("KES ")
            append(group(units))
            if (cents) {
                append('.')
                append((magnitude % 100).toString().padStart(2, '0'))
            }
        }
        return when {
            minor < 0 -> "-$body"
            sign && minor > 0 -> "+$body"
            else -> body
        }
    }

    /** For an input box: 125050 -> "1250.50", 120000 -> "1200". No grouping, no currency. */
    fun plain(minor: Long): String {
        val cents = minor % 100
        return if (cents == 0L) (minor / 100).toString() else "${minor / 100}.${cents.toString().padStart(2, '0')}"
    }

    /** "1,250.50" or "KES 1250.5" -> 125050. Null for anything that is not a plain amount. */
    fun parse(input: String?): Long? {
        val text = (input ?: "")
            .trim()
            .replace(Regex("^(KES|KSH|KSHS)\\.?\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[,\\s]"), "")
        if (!Regex("^\\d+(\\.\\d{1,2})?$").matches(text)) return null

        val whole = text.substringBefore('.')
        val fraction = text.substringAfter('.', "")
        if (whole.length > MAX_WHOLE_DIGITS) return null
        return whole.toLong() * 100 + fraction.padEnd(2, '0').toLong()
    }

    private fun group(units: Long): String {
        val digits = units.toString()
        if (digits.length <= 3) return digits
        return buildString {
            val lead = digits.length % 3
            if (lead > 0) {
                append(digits, 0, lead)
                if (digits.length > lead) append(',')
            }
            for (index in lead until digits.length step 3) {
                append(digits, index, index + 3)
                if (index + 3 < digits.length) append(',')
            }
        }
    }
}
