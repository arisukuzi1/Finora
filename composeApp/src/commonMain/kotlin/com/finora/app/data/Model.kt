package com.finora.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

val EXPENSE_CATEGORIES = listOf(
    "Makanan", "Transportasi", "Belanja", "Tagihan", "Pendidikan", "Hiburan", "Kesehatan", "Lainnya",
)
val INCOME_CATEGORIES = listOf("Gaji", "Bisnis", "Freelance", "Hadiah", "Investasi", "Lainnya")

/** [at] is "yyyy-MM-dd HH:mm:ss". */
data class Tx(
    val id: Long,
    val income: Boolean,
    val amount: Long,
    val category: String,
    val note: String,
    val at: String,
)

fun List<Tx>.newestFirst(): List<Tx> = sortedWith(compareByDescending<Tx> { it.at }.thenByDescending { it.id })

/** Same JSON layout as Finora 2.0 backups, so old clipboard backups can still be restored. */
object Backup {
    fun encode(items: List<Tx>): String = buildJsonArray {
        items.forEach { t ->
            add(buildJsonObject {
                put("id", t.id)
                put("kind", if (t.income) "in" else "out")
                put("amount", t.amount)
                put("category", t.category)
                put("note", t.note)
                put("at", t.at)
            })
        }
    }.toString()

    /** Invalid rows are skipped; text that is not a JSON array throws. */
    fun decode(text: String): List<Tx> {
        val rows = Json.parseToJsonElement(text.trim()).jsonArray
        return rows.mapIndexedNotNull { index, element ->
            val o = element.jsonObject
            val kind = o.string("kind")
            val amount = o.string("amount").toLongOrNull() ?: 0L
            val category = o.string("category")
            var at = o.string("at")
            if ((kind != "in" && kind != "out") || amount <= 0 || category.isEmpty() || Day.parse(at) == null) {
                return@mapIndexedNotNull null
            }
            if (at.length == 10) at += " 12:00:00"
            Tx(index + 1L, kind == "in", amount, category, o.string("note"), at)
        }.newestFirst()
    }

    private fun JsonObject.string(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull ?: ""

    fun csv(items: List<Tx>): String = buildString {
        append("id,tanggal,jenis,nominal,kategori,catatan\n")
        items.forEach { t ->
            append("${t.id},${t.at},${if (t.income) "Pemasukan" else "Pengeluaran"},${t.amount},")
            append("${cell(t.category)},${cell(t.note)}\n")
        }
    }

    private fun cell(value: String): String {
        // A leading =, +, - or @ would be run as a formula by spreadsheet apps.
        val safe = if (value.isNotEmpty() && value[0] in "=+-@") "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
