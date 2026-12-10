package ke.co.scxlabs.synchela.domain.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The money, date and badge helpers were ported from the web app by hand, so these tests are
 * the proof that the port agrees with it. Every expected value here is the web's own output
 * for the same input (js/lib/money.js, dates.js, category-badge.js) — if one of these ever
 * fails, the two apps have started showing the person different things.
 */
class MoneyTest {

    @Test
    fun plainIsWhatAnAmountBoxShows() {
        kotlin.test.assertEquals("1250.50", Money.plain(125_050))
        kotlin.test.assertEquals("1200", Money.plain(120_000))
        kotlin.test.assertEquals("0.05", Money.plain(5))
        kotlin.test.assertEquals(125_050L, Money.parse(Money.plain(125_050)))
    }

    @Test
    fun an_amount_reads_as_the_web_app_writes_it() {
        assertEquals("KES 1,250.50", Money.format(125050))
        assertEquals("KES 0.00", Money.format(0))
        assertEquals("KES 12,345.67", Money.format(1234567))
        assertEquals("KES 100.00", Money.format(10000))
    }

    @Test
    fun a_negative_amount_keeps_the_sign_outside_the_currency() {
        assertEquals("-KES 1,250.50", Money.format(-125050))
    }

    @Test
    fun a_requested_sign_is_only_shown_on_positives() {
        assertEquals("+KES 500.00", Money.format(50000, sign = true))
        assertEquals("-KES 500.00", Money.format(-50000, sign = true))
        assertEquals("KES 0.00", Money.format(0, sign = true))
    }

    @Test
    fun without_cents_the_units_are_rounded_not_truncated() {
        assertEquals("KES 50", Money.format(5000, cents = false))
        assertEquals("KES 51", Money.format(5050, cents = false))
    }

    @Test
    fun thousands_are_grouped_at_every_size() {
        assertEquals("KES 1", Money.format(100, cents = false))
        assertEquals("KES 1,000", Money.format(100_000, cents = false))
        assertEquals("KES 12,345", Money.format(1_234_500, cents = false))
        assertEquals("KES 1,234,567", Money.format(123_456_700, cents = false))
    }

    @Test
    fun typed_text_becomes_minor_units_without_a_float() {
        assertEquals(125050, Money.parse("1,250.50"))
        assertEquals(125050, Money.parse("KES 1250.5"))
        assertEquals(125050, Money.parse(" ksh 1250.50 "))
        assertEquals(100, Money.parse("1"))
    }

    @Test
    fun anything_that_is_not_a_plain_amount_is_refused() {
        assertNull(Money.parse("abc"))
        assertNull(Money.parse(""))
        assertNull(Money.parse(null))
        assertNull(Money.parse("1.234"))      // three decimals is not an amount
        assertNull(Money.parse("-50"))         // a minus belongs to the caller, not the text
        assertNull(Money.parse("9999999999999")) // more whole digits than money has
    }
}

class DatesTest {

    @Test
    fun a_month_reads_in_full() {
        assertEquals("November 2026", Dates.formatMonth("2026-11"))
        assertEquals("January 2026", Dates.formatMonth("2026-01"))
    }

    @Test
    fun shifting_a_month_crosses_the_year() {
        assertEquals("2026-09", Dates.shiftMonth("2026-11", -2))
        assertEquals("2027-01", Dates.shiftMonth("2026-11", 2))
        assertEquals("2025-12", Dates.shiftMonth("2026-01", -1))
    }

    @Test
    fun a_day_reads_short_and_with_its_weekday() {
        assertEquals("14 Nov", Dates.formatDay("2026-11-14"))
        assertEquals("Sat, 14 Nov", Dates.formatDayLong("2026-11-14"))
    }

    @Test
    fun a_range_inside_one_month_names_the_month_once() {
        assertEquals("1–15 Nov", Dates.formatRange("2026-11-01", "2026-11-15"))
        assertEquals("14 Nov", Dates.formatRange("2026-11-14", "2026-11-14"))
        assertEquals("28 Oct – 3 Nov", Dates.formatRange("2026-10-28", "2026-11-03"))
    }
}

class CategoryBadgeTest {

    @Test
    fun the_named_categories_get_their_own_glyph() {
        assertEquals("cart", resolveCategoryBadge("Groceries").glyph)
        assertEquals("home", resolveCategoryBadge("Rent").glyph)
        assertEquals("sim", resolveCategoryBadge("Airtime & Data").glyph)
        assertEquals("car", resolveCategoryBadge("Matatus").glyph)
        assertEquals("piggy", resolveCategoryBadge("Ziidi MMF").glyph)
    }

    @Test
    fun the_fallback_glyph_follows_the_kind() {
        assertEquals("income", resolveCategoryBadge("Something odd", kind = "income").glyph)
        assertEquals("tag", resolveCategoryBadge("Something odd", kind = "expense").glyph)
    }

    @Test
    fun an_unknown_category_always_gets_the_same_colour() {
        val first = resolveCategoryBadge("Wholly unknown payee")
        val again = resolveCategoryBadge("Wholly unknown payee")
        assertEquals(first.tone, again.tone)
        assertTrue(first.tone in Tone.entries)
    }
}

class PeriodsTest {

    @Test
    fun any_day_in_a_month_keys_to_the_same_bucket() {
        assertEquals(Periods.key("month", "2026-11-01"), Periods.key("month", "2026-11-14"))
        assertEquals("month:2026-11-01", Periods.key("month", "2026-11-30"))
    }

    @Test
    fun a_week_starts_on_monday_as_the_server_computes_it() {
        // 2026-11-14 is a Saturday; its week began on Monday the 9th.
        assertEquals("week:2026-11-09", Periods.key("week", "2026-11-14"))
        assertEquals("week:2026-11-09", Periods.key("week", "2026-11-09"))
    }

    @Test
    fun a_year_keys_to_its_first_day_and_a_day_to_itself() {
        assertEquals("year:2026-01-01", Periods.key("year", "2026-07-04"))
        assertEquals("day:2026-11-14", Periods.key("day", "2026-11-14"))
    }

    @Test
    fun all_time_has_one_bucket_whatever_the_anchor() {
        assertEquals("all", Periods.key("all", "2026-11-14"))
        assertEquals("all", Periods.key("all", "2020-01-01"))
    }
}

class DeltaTest {
    @kotlin.test.Test
    fun matchesTheWebChip() {
        // Income 1,180 against 1,669 last period: down 29.3%, which is bad news for income.
        kotlin.test.assertEquals(Change("29.3%", up = false, good = false), Delta.describe(118_000, 166_900))
        // Spending down 66.5% is good news.
        kotlin.test.assertEquals(Change("66.5%", up = false, good = true), Delta.describe(269_400, 804_179, goodWhenUp = false))
        kotlin.test.assertEquals(null, Delta.describe(100, 0))
        kotlin.test.assertEquals(Change("0.0%", null, null), Delta.describe(100, 100))
    }
}

class DayGroupsTest {
    private fun tx(id: String, day: String, kind: String, amount: Long, fee: Long = 0) =
        ke.co.scxlabs.synchela.domain.model.LedgerTransaction(id, day, kind, id, amount, fee, null, null, null, null)

    @kotlin.test.Test
    fun groupsConsecutiveDaysAndNetsThem() {
        val groups = DayGroups.of(
            listOf(
                tx("a", "2026-12-10", "income", 30_000),
                tx("b", "2026-12-10", "expense", 10_000, fee = 500),
                tx("c", "2026-12-10", "transfer", 29_200),
                tx("d", "2026-12-09", "expense", 41_400),
            ),
        )
        kotlin.test.assertEquals(listOf("2026-12-10", "2026-12-09"), groups.map { it.day })
        kotlin.test.assertEquals(19_500L, groups[0].netMinor)
        kotlin.test.assertEquals(-41_400L, groups[1].netMinor)
    }
}
