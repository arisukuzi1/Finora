package com.finora.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.finora.app.data.*
import kotlinx.coroutines.delay

class Draft(val income: Boolean, val amount: Long, val category: String, val note: String, val date: Day)

/** Groups digits while typing and keeps the cursor after the same digit. */
private fun formatAmount(value: TextFieldValue, format: CurrencyFormat): TextFieldValue {
    val digits = value.text.filter { it.isDigit() }.take(12)
    val text = if (digits.isEmpty()) "" else format.group(digits.toLong())
    var remaining = value.text.take(value.selection.end).count { it.isDigit() }
    var cursor = 0
    while (cursor < text.length && remaining > 0) {
        if (text[cursor].isDigit()) remaining--
        cursor++
    }
    return TextFieldValue(text, TextRange(cursor))
}

@Composable
fun AddSheet(visible: Boolean, today: Day, format: CurrencyFormat, onClose: () -> Unit, onSave: (Draft) -> Unit) {
    val reduced = LocalReducedMotion.current
    AnimatedVisibility(visible, enter = fadeIn(Motion.tweenOr(reduced, 220)), exit = fadeOut(Motion.tweenOr(reduced, 220))) {
        Box(Modifier.fillMaxSize().background(Color(0xB3020B09)).pointerInput(Unit) { detectTapGestures { onClose() } })
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible,
            enter = if (reduced) EnterTransition.None else slideInVertically(tween(Motion.PAGE, easing = Motion.Emphasized)) { it },
            exit = if (reduced) ExitTransition.None else slideOutVertically(tween(250)) { it },
        ) {
            SheetForm(today, format, onClose, onSave)
        }
    }
}

@Composable
private fun SheetForm(today: Day, format: CurrencyFormat, onClose: () -> Unit, onSave: (Draft) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(0) }
    val categories = if (kind == 1) INCOME_CATEGORIES else EXPENSE_CATEGORIES
    var category by rememberSaveable { mutableStateOf(EXPENSE_CATEGORIES[0]) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var amount by remember { mutableStateOf(TextFieldValue(amountText, TextRange(amountText.length))) }
    var noteText by rememberSaveable { mutableStateOf("") }
    var note by remember { mutableStateOf(TextFieldValue(noteText, TextRange(noteText.length))) }
    var epoch by rememberSaveable { mutableStateOf(today.epoch) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(Motion.PAGE.toLong())
        focus.requestFocus()
    }

    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Palette.Forest)
            .pointerInput(Unit) { detectTapGestures {} }
            .navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Transaksi baru", style = MaterialTheme.typography.titleLarge)
        Segmented(listOf("Pengeluaran", "Pemasukan"), kind, {
            if (it != kind) {
                kind = it
                category = (if (it == 1) INCOME_CATEGORIES else EXPENSE_CATEGORIES)[0]
            }
        })
        Text("Nominal", color = Palette.Muted)
        FinoraField(
            amount,
            { amount = formatAmount(it, format); amountText = amount.text; error = false },
            "0",
            prefix = format.prefix,
            error = error,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = LocalMono.current),
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            focusRequester = focus,
        )
        AnimatedVisibility(error) {
            Text("Isi nominal lebih dari nol", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.Error)
        }
        Text("Kategori", color = Palette.Muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { name ->
                val on = name == category
                val color by animateColorAsState(if (on) Palette.Emerald else Palette.Glass, Motion.tweenOr(reduced = LocalReducedMotion.current, millis = Motion.MICRO))
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(color)
                        .semantics { selected = on }
                        .pressable(role = Role.RadioButton) { category = name }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) { Text(name, fontWeight = FontWeight.SemiBold) }
            }
        }
        Text("Catatan", color = Palette.Muted)
        FinoraField(note, { note = it; noteText = it.text }, "Contoh: makan siang")
        Text("Tanggal", color = Palette.Muted)
        FinoraButton(Day(epoch).long, { picking = true })
        FinoraButton("Simpan transaksi", {
            val value = amount.text.filter { it.isDigit() }.toLongOrNull() ?: 0L
            if (value <= 0) error = true
            else if (!saved) {
                saved = true
                onSave(Draft(kind == 1, value, category, note.text.trim(), Day(epoch)))
            }
        }, primary = true)
        FinoraButton("Batal", onClose)
    }
    if (picking) FinoraDatePicker(Day(epoch), { picking = false }) { epoch = it.epoch; picking = false }
}
