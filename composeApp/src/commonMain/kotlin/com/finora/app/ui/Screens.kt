package com.finora.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finora.app.data.*

private val PagePadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 170.dp)

@Composable
private fun Page(title: String, subtitle: String, content: LazyListScope.() -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") {
            Column(Modifier.entrance(0)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(subtitle, color = Palette.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        content()
    }
}

@Composable
private fun MiniCard(label: String, value: Long, color: androidx.compose.ui.graphics.Color, format: CurrencyFormat, modifier: Modifier) {
    BentoCard(modifier) {
        Text(label, color = Palette.Muted, style = MaterialTheme.typography.labelMedium)
        MoneyText(value, format, 15.sp, color)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinoraDatePicker(initial: Day, onDismiss: () -> Unit, onPick: (Day) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.epoch * 86_400_000L)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPick(Day(it.floorDiv(86_400_000L))) } ?: onDismiss() }) {
                Text("Pilih")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    ) { DatePicker(state) }
}

@Composable
fun DashboardScreen(all: List<Tx>, today: Day, format: CurrencyFormat) {
    var period by rememberSaveable { mutableStateOf(1) }
    var picked by rememberSaveable { mutableStateOf(today.epoch) }
    var picking by remember { mutableStateOf(false) }
    val anchor = if (period == 2) Day(picked) else today
    val range = if (period == 1) Range.MONTH else Range.HOUR
    val shown = remember(all, range, anchor, today) { filter(all, range, today, anchor) }
    val chart = remember(all, range, anchor, today) { series(all, range, today, anchor) }
    val categories = remember(shown) { expenseByCategory(shown) }
    val balance = remember(all) { total(all, true) - total(all, false) }
    val subtitle = when (period) {
        0 -> "Aktivitas hari ini"
        1 -> "Aktivitas ${MONTHS[today.month - 1]} ${today.year}"
        else -> "Aktivitas ${anchor.long}"
    }

    Page("Financial Report", subtitle) {
        item(key = "period") {
            Segmented(
                listOf("Hari ini", "Bulan ini", "Pilih tanggal"), period,
                { if (it == 2) picking = true else period = it }, Modifier.entrance(1),
            )
        }
        item(key = "balance") {
            BentoCard(Modifier.entrance(2)) {
                Text("Saldo bersih", color = Palette.Muted)
                MoneyText(balance, format, 30.sp)
            }
        }
        item(key = "inout") {
            Row(Modifier.entrance(3), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniCard("Pemasukan", total(shown, true), Palette.Mint, format, Modifier.weight(1f))
                MiniCard("Pengeluaran", total(shown, false), Palette.Error, format, Modifier.weight(1f))
            }
        }
        item(key = "chart") {
            BentoCard(Modifier.entrance(4)) {
                CardTitle("Analitik arus kas", "● Masuk / Keluar")
                Spacer(Modifier.height(8.dp))
                AreaChart(chart, format, 200.dp)
            }
        }
        item(key = "categories") {
            BentoCard(Modifier.entrance(5)) {
                CardTitle("Pengeluaran per kategori", format.format(total(shown, false)))
                if (categories.isEmpty()) EmptyText("Belum ada pengeluaran di periode ini.")
                val max = categories.firstOrNull()?.second ?: 1L
                categories.take(5).forEach { (name, value) ->
                    key(name) {
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CategoryDot(name)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CardTitle(name, format.format(value))
                                RatioBar(value.toFloat() / max)
                            }
                        }
                    }
                }
            }
        }
        item(key = "recent") {
            BentoCard(Modifier.entrance(6)) {
                CardTitle("Transaksi terbaru", "${shown.size} transaksi")
                if (shown.isEmpty()) EmptyText("Belum ada transaksi.\nKetuk tombol + untuk mulai.")
                shown.take(4).forEach { TxRow(it, format) }
            }
        }
    }
    if (picking) FinoraDatePicker(Day(picked), { picking = false }) {
        picked = it.epoch
        period = 2
        picking = false
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(all: List<Tx>, format: CurrencyFormat, onDelete: (Tx) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(all, kind, query) {
        val q = query.trim()
        all.filter {
            (kind != 1 || it.income) && (kind != 2 || !it.income) &&
                (q.isEmpty() || it.category.contains(q, true) || it.note.contains(q, true))
        }
    }
    val reduced = LocalReducedMotion.current
    Page("Transaksi", "Semua catatan pemasukan dan pengeluaran") {
        item(key = "filter") { Segmented(listOf("Semua", "Pemasukan", "Pengeluaran"), kind, { kind = it }, Modifier.entrance(1)) }
        item(key = "search") {
            var field by remember { mutableStateOf(TextFieldValue(query)) }
            FinoraField(field, { field = it; query = it.text }, "Cari kategori atau catatan…", Modifier.entrance(2))
        }
        item(key = "count") { CardTitle("Riwayat", "${shown.size} transaksi") }
        if (shown.isEmpty()) item(key = "empty") { EmptyText("Tidak ada transaksi yang cocok.") }
        // Lazy rows: only visible ones are composed; removal and reorder animate.
        items(shown, key = { it.id }) { tx ->
            TxRow(
                tx, format,
                if (reduced) Modifier else Modifier.animateItem(),
                onDelete = { onDelete(tx) },
            )
        }
    }
}

@Composable
fun AnalyticsScreen(all: List<Tx>, today: Day, format: CurrencyFormat) {
    var selected by rememberSaveable { mutableStateOf(1) }
    val range = Range.entries[selected]
    val shown = remember(all, range, today) { filter(all, range, today) }
    val chart = remember(all, range, today) { series(all, range, today) }
    val income = total(shown, true)
    val expense = total(shown, false)
    Page("Analitik", "Tren arus kas berdasarkan rentang waktu") {
        item(key = "range") {
            Segmented(
                Range.entries.filter { it != Range.MONTH }.map { it.label }, selected, { selected = it },
                Modifier.entrance(1), scrollLabels = true,
            )
        }
        item(key = "inout") {
            Row(Modifier.entrance(2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniCard("Pemasukan", income, Palette.Mint, format, Modifier.weight(1f))
                MiniCard("Pengeluaran", expense, Palette.Error, format, Modifier.weight(1f))
            }
        }
        item(key = "net") {
            BentoCard(Modifier.entrance(3)) {
                Text("Selisih", color = Palette.Muted)
                MoneyText(income - expense, format, 26.sp, if (income >= expense) Palette.Mint else Palette.Warning)
            }
        }
        item(key = "chart") {
            BentoCard(Modifier.entrance(4)) {
                CardTitle("Tren pemasukan dan pengeluaran")
                Spacer(Modifier.height(8.dp))
                AreaChart(chart, format, 240.dp)
            }
        }
    }
}

@Composable
fun SettingsScreen(onBackup: () -> Unit, onRestore: () -> Unit, onCsv: () -> Unit, onSample: () -> Unit, onWipe: () -> Unit) {
    Page("Pengaturan", "Cadangan dan privasi data") {
        item(key = "storage") {
            BentoCard(Modifier.entrance(1)) {
                CardTitle("Penyimpanan lokal")
                Text(
                    "Semua data tersimpan di HP ini. Aplikasi bekerja sepenuhnya offline, tanpa cloud dan tanpa akun. " +
                        "Menghapus aplikasi ikut menghapus datanya, jadi salin cadangan secara berkala.",
                    Modifier.padding(vertical = 10.dp), color = Palette.Muted,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinoraButton("Salin cadangan ke clipboard", onBackup)
                    FinoraButton("Pulihkan dari clipboard", onRestore)
                    FinoraButton("Bagikan sebagai CSV", onCsv)
                }
            }
        }
        item(key = "other") {
            BentoCard(Modifier.entrance(2)) {
                CardTitle("Lainnya")
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinoraButton("Isi data contoh", onSample)
                    FinoraButton("Hapus semua data", onWipe, color = Palette.Error)
                    Text("Finora 3.0 · Compose Multiplatform, offline", color = Palette.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
