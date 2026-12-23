package com.finora.app.data

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class Range(val label: String) {
    HOUR("Per jam"), DAYS7("7 hari"), DAYS30("30 hari"), MONTHS12("12 bln"), YEARS5("5 thn"), ALL("Semua"),
    /** Calendar month of the anchor date; used by the dashboard only. */
    MONTH("Bulan ini"),
}

data class Series(val labels: List<String>, val income: List<Long>, val expense: List<Long>)

fun total(items: List<Tx>, income: Boolean): Long = items.filter { it.income == income }.sumOf { it.amount }

fun filter(items: List<Tx>, range: Range, today: Day, anchor: Day = today): List<Tx> {
    val from = when (range) {
        Range.HOUR -> return items.filter { it.at.startsWith(anchor.iso) }
        Range.MONTH -> return items.filter { it.at.startsWith(anchor.iso.substring(0, 7)) }
        Range.DAYS7 -> (today - 6).iso
        Range.DAYS30 -> (today - 29).iso
        Range.MONTHS12 -> Day.of(today.year, today.month - 11, 1).iso
        Range.YEARS5 -> "${today.year - 4}-01-01"
        Range.ALL -> return items
    }
    return items.filter { it.at.substring(0, 10) >= from }
}

fun series(items: List<Tx>, range: Range, today: Day, anchor: Day = today): Series {
    val keys: List<String>
    val labels: List<String>
    var keyOf: (Tx) -> String? = { it.at.substring(0, 10) }
    when (range) {
        Range.HOUR -> {
            keys = (0..23).map(::pad)
            labels = keys
            keyOf = { if (it.at.startsWith(anchor.iso) && it.at.length >= 13) it.at.substring(11, 13) else null }
        }
        Range.MONTH -> {
            val current = anchor.year == today.year && anchor.month == today.month
            val last = if (current) today.day else (Day.of(anchor.year, anchor.month + 1, 1) - 1).day
            val days = (1..last).map { Day.of(anchor.year, anchor.month, it) }
            keys = days.map { it.iso }
            labels = days.map { "${it.day}" }
        }
        Range.DAYS7, Range.DAYS30 -> {
            val count = if (range == Range.DAYS7) 7 else 30
            val days = (count - 1 downTo 0).map { today - it }
            keys = days.map { it.iso }
            labels = days.map { "${pad(it.day)}/${pad(it.month)}" }
        }
        Range.MONTHS12 -> {
            val months = (11 downTo 0).map { Day.of(today.year, today.month - it, 1) }
            keys = months.map { it.iso.substring(0, 7) }
            labels = months.map { "${pad(it.month)}/${pad(it.year % 100)}" }
            keyOf = { it.at.substring(0, 7) }
        }
        Range.YEARS5, Range.ALL -> {
            val first = if (range == Range.YEARS5) today.year - 4 else {
                val oldest = items.minOfOrNull { it.at.substring(0, 4).toInt() } ?: today.year
                max(min(oldest, today.year - 2), today.year - 14)
            }
            keys = (first..today.year).map { "$it" }
            labels = keys
            keyOf = { it.at.substring(0, 4) }
        }
    }
    val index = keys.withIndex().associate { it.value to it.index }
    val income = LongArray(keys.size)
    val expense = LongArray(keys.size)
    items.forEach { t ->
        val i = keyOf(t)?.let { index[it] } ?: return@forEach
        if (t.income) income[i] += t.amount else expense[i] += t.amount
    }
    return Series(labels, income.toList(), expense.toList())
}

fun expenseByCategory(items: List<Tx>): List<Pair<String, Long>> =
    items.filter { !it.income }
        .groupBy { it.category }
        .map { (name, rows) -> name to rows.sumOf { it.amount } }
        .sortedByDescending { it.second }

/** Rounds a chart maximum up to 1, 2, 4, 8 or 10 times a power of ten. */
fun niceMax(value: Double): Double {
    if (value <= 0) return 1_000_000.0
    val base = 10.0.pow(floor(log10(value)))
    return listOf(1.0, 2.0, 4.0, 8.0, 10.0).map { it * base }.firstOrNull { value <= it } ?: (10 * base)
}
