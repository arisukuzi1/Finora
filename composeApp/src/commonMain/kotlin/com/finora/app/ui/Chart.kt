package com.finora.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finora.app.data.CurrencyFormat
import com.finora.app.data.Series
import com.finora.app.data.niceMax
import kotlin.math.roundToInt

/** Income and expense area chart. Draws in from the left; tap or drag to read a point. */
@Composable
fun AreaChart(data: Series, format: CurrencyFormat, height: Dp, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val reveal = remember { Animatable(0f) }
    var hover by remember(data) { mutableStateOf<Int?>(null) }
    val measurer = rememberTextMeasurer()
    val mono = LocalMono.current
    LaunchedEffect(data) {
        if (reduced) reveal.snapTo(1f) else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(750, easing = Motion.Emphasized))
        }
    }
    val description = "Grafik. Total pemasukan ${format.format(data.income.sum())}, " +
        "total pengeluaran ${format.format(data.expense.sum())}"
    Canvas(
        modifier.fillMaxWidth().height(height)
            .semantics { contentDescription = description }
            .pointerInput(data) {
                fun pick(x: Float) {
                    val left = 40.dp.toPx()
                    val last = data.labels.lastIndex
                    hover = ((x - left) / (size.width - left) * last).roundToInt().coerceIn(0, last)
                }
                detectTapGestures { pick(it.x) }
            }
            .pointerInput(data) {
                val left = 40.dp.toPx()
                detectHorizontalDragGestures { change, _ ->
                    val last = data.labels.lastIndex
                    hover = ((change.position.x - left) / (size.width - left) * last).roundToInt().coerceIn(0, last)
                }
            },
    ) {
        val left = 40.dp.toPx()
        val top = 20.dp.toPx()
        val bottom = size.height - 20.dp.toPx()
        val max = niceMax((data.income + data.expense).maxOrNull()?.toDouble() ?: 0.0)
        val last = data.labels.lastIndex.coerceAtLeast(1)
        fun x(i: Int) = left + (size.width - left) * i / last
        fun y(v: Long) = (bottom - (bottom - top) * (v / max)).toFloat()
        val axis = TextStyle(color = Palette.Muted, fontSize = 9.sp, fontFamily = mono)

        for (step in 0..4) {
            val gy = bottom - (bottom - top) * step / 4
            drawLine(Palette.Hairline, Offset(left, gy), Offset(size.width, gy))
            val label = measurer.measure(format.compact(max * step / 4), axis)
            drawText(label, topLeft = Offset(0f, gy - label.size.height / 2))
        }
        val every = (data.labels.size / 6).coerceAtLeast(1)
        data.labels.forEachIndexed { i, text ->
            if (i % every == 0) {
                val label = measurer.measure(text, axis)
                val lx = (x(i) - label.size.width / 2).coerceIn(left, size.width - label.size.width)
                drawText(label, topLeft = Offset(lx, bottom + 4.dp.toPx()))
            }
        }

        fun series(values: List<Long>, color: Color) {
            if (values.isEmpty()) return
            val line = Path().apply {
                moveTo(x(0), y(values[0]))
                for (i in 1..values.lastIndex) {
                    val mid = (x(i - 1) + x(i)) / 2
                    cubicTo(mid, y(values[i - 1]), mid, y(values[i]), x(i), y(values[i]))
                }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(x(values.lastIndex), bottom)
                lineTo(x(0), bottom)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.3f), Color.Transparent), top, bottom))
            drawPath(line, color, style = Stroke(2.dp.toPx()))
        }
        clipRect(right = left + (size.width - left) * reveal.value) {
            series(data.income, Palette.Mint)
            series(data.expense, Palette.Error)
        }

        hover?.takeIf { it in data.labels.indices }?.let { i ->
            drawLine(Palette.SoftMint, Offset(x(i), top), Offset(x(i), bottom))
            drawCircle(Palette.Mint, 4.dp.toPx(), Offset(x(i), y(data.income[i])))
            drawCircle(Palette.Error, 4.dp.toPx(), Offset(x(i), y(data.expense[i])))
            val tip = measurer.measure(
                "${data.labels[i]}  +${format.compact(data.income[i].toDouble())}  −${format.compact(data.expense[i].toDouble())}",
                axis.copy(color = Palette.OffWhite, fontSize = 11.sp),
            )
            drawText(tip, topLeft = Offset(size.width - tip.size.width, 0f))
        }
    }
}
