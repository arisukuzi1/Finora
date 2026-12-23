package com.finora.app

import com.finora.app.data.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatsTest {
    private val today = Day.of(2026, 3, 1)
    private fun tx(id: Long, income: Boolean, amount: Long, at: String) =
        Tx(id, income, amount, "Lainnya", "", "$at 10:00:00")

    @Test fun dates() {
        assertEquals("1970-01-01", Day(0).iso)
        assertEquals("2026-02-28", (today - 1).iso)
        assertEquals("2028-02-29", (Day.of(2028, 3, 1) - 1).iso)
        assertEquals("2025-04-01", Day.of(2026, 3 - 11, 1).iso)
        assertNull(Day.parse("2026-02-30"))
        for (e in -800L..40_000L) Day(e).let { assertEquals(e, Day.of(it.year, it.month, it.day).epoch) }
    }

    @Test fun money() {
        val rp = CurrencyFormat()
        assertEquals("Rp1.250.000", rp.format(1_250_000))
        assertEquals("-Rp500", rp.format(-500))
        assertEquals("1,5jt", rp.compact(1_500_000.0))
        assertEquals("35rb", rp.compact(35_000.0))
        assertEquals("CHF 1,000", CurrencyFormat("CHF", ',', false).format(1000))
    }

    @Test fun totalsAndRanges() {
        val items = listOf(tx(1, true, 100, "2026-03-01"), tx(2, false, 30, "2026-02-23"), tx(3, false, 5, "2026-02-22"))
        assertEquals(100, total(items, true))
        assertEquals(35, total(items, false))
        assertEquals(2, filter(items, Range.DAYS7, today).size)
        assertEquals(1, filter(items, Range.MONTH, today).size)
        val week = series(items, Range.DAYS7, today)
        assertEquals(7, week.labels.size)
        assertEquals(30, week.expense.first())
        assertEquals(100, week.income.last())
        assertEquals(28, series(items, Range.MONTH, today, Day.of(2026, 2, 1)).labels.size)
        assertEquals(24, series(items, Range.HOUR, today).labels.size)
        assertEquals(12, series(items, Range.MONTHS12, today).labels.size)
        assertEquals(3, series(items, Range.ALL, today).labels.size)
        assertEquals(2_000_000.0, niceMax(1_500_000.0))
    }

    @Test fun backup() {
        val items = listOf(tx(1, true, 100, "2026-03-01"))
        assertEquals(items, Backup.decode(Backup.encode(items)))
        assertEquals(0, Backup.decode("""[{"kind":"out","amount":-1,"category":"x","at":"2026-01-01"}]""").size)
    }
}
