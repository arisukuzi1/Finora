package com.finora.app.data

import com.finora.app.PlatformServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Offline store: one JSON document, replaced atomically by the platform. */
class Repository(private val platform: PlatformServices) {
    /** Throws if the stored file is unreadable, so it is never silently overwritten. */
    suspend fun load(): List<Tx> = withContext(Dispatchers.Default) {
        platform.loadData()?.let(Backup::decode) ?: emptyList()
    }

    suspend fun save(items: List<Tx>) = withContext(Dispatchers.Default) {
        platform.saveData(Backup.encode(items))
    }
}

fun sampleData(today: Day, firstId: Long): List<Tx> {
    val spend = longArrayOf(15_000, 35_000, 50_000, 120_000, 350_000)
    val earn = longArrayOf(3_000_000, 5_000_000, 8_000_000)
    return List(45) { i ->
        val income = Random.nextFloat() < 0.22f
        val categories = if (income) INCOME_CATEGORIES else EXPENSE_CATEGORIES
        Tx(
            id = firstId + i,
            income = income,
            amount = if (income) earn[i % 3] else spend[i % 5],
            category = categories.random(),
            note = "",
            at = "${(today - Random.nextInt(40)).iso} ${pad(i % 13 + 8)}:10:00",
        )
    }
}
