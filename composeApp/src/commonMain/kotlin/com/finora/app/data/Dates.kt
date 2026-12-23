package com.finora.app.data

/** Wall-clock time supplied by the platform. */
data class Stamp(val date: Day, val hour: Int, val minute: Int, val second: Int) {
    val time: String get() = "${pad(hour)}:${pad(minute)}:${pad(second)}"
}

val MONTHS = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember",
)

fun pad(n: Int): String = n.toString().padStart(2, '0')

/** Calendar date stored as days since 1970-01-01, so date arithmetic works on every target. */
data class Day(val epoch: Long) {
    val year: Int
    val month: Int
    val day: Int

    init {
        // Howard Hinnant's civil_from_days algorithm.
        val z = epoch + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        day = (doy - (153 * mp + 2) / 5 + 1).toInt()
        month = (if (mp < 10) mp + 3 else mp - 9).toInt()
        year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
    }

    val iso: String get() = "$year-${pad(month)}-${pad(day)}"
    val long: String get() = "$day ${MONTHS[month - 1]} $year"
    operator fun minus(days: Int) = Day(epoch - days)

    companion object {
        /** [month] may fall outside 1..12; it rolls into the neighbouring years. */
        fun of(year: Int, month: Int, day: Int): Day {
            var y = year + (month - 1).floorDiv(12)
            val m = (month - 1).mod(12) + 1
            if (m <= 2) y -= 1
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return Day(era * 146097L + doe - 719468)
        }

        fun parse(iso: String): Day? {
            if (iso.length < 10) return null
            val y = iso.substring(0, 4).toIntOrNull() ?: return null
            val m = iso.substring(5, 7).toIntOrNull() ?: return null
            val d = iso.substring(8, 10).toIntOrNull() ?: return null
            return of(y, m, d).takeIf { it.iso == iso.substring(0, 10) }
        }
    }
}
