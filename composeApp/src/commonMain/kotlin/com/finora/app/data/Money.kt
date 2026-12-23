package com.finora.app.data

import kotlin.math.abs
import kotlin.math.roundToLong

data class CurrencyFormat(
    val symbol: String = "Rp",
    val groupSeparator: Char = '.',
    val indonesian: Boolean = true,
) {
    private val spacer = if (symbol.length >= 3 && symbol.last().isLetter()) " " else ""
    val prefix: String get() = symbol + spacer

    fun group(value: Long): String =
        abs(value).toString().reversed().chunked(3).joinToString(groupSeparator.toString()).reversed()

    fun format(value: Long): String = (if (value < 0) "-" else "") + prefix + group(value)

    /** Short form for chart axis labels, e.g. 1,5jt. */
    fun compact(value: Double): String {
        val v = abs(value)
        return when {
            v >= 1e9 -> one(v / 1e9) + if (indonesian) "M" else "B"
            v >= 1e6 -> one(v / 1e6) + if (indonesian) "jt" else "M"
            v >= 1e3 -> (v / 1e3).roundToLong().toString() + if (indonesian) "rb" else "K"
            else -> v.roundToLong().toString()
        }
    }

    private fun one(v: Double): String {
        val tenths = (v * 10).roundToLong()
        val text = if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
        return if (indonesian) text.replace('.', ',') else text
    }
}
