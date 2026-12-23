package com.finora.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finora.app.data.CurrencyFormat
import com.finora.app.data.Tx
import kotlin.math.abs
import kotlin.math.roundToLong

/** Glass bento card. */
@Composable
fun BentoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Palette.GlassStrong, Palette.Glass)))
            .border(1.dp, Palette.Hairline, shape)
            .animateContentSize(Motion.tweenOr(LocalReducedMotion.current, Motion.MICRO))
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun CardTitle(title: String, trailing: String = "") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Text(trailing, color = Palette.Muted, style = MaterialTheme.typography.labelMedium)
    }
}

/** Balance that counts from its previous value. Screen readers get only the final figure. */
@Composable
fun MoneyText(value: Long, format: CurrencyFormat, size: TextUnit, color: Color = Palette.OffWhite) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(1f) }
    var from by remember { mutableStateOf(0L) }
    var target by remember { mutableStateOf(0L) }
    fun current() = from + ((target - from) * progress.value.toDouble()).roundToLong()
    LaunchedEffect(value) {
        from = current()
        target = value
        if (reduced) progress.snapTo(1f) else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(Motion.COUNT_UP, easing = FastOutSlowInEasing))
        }
    }
    Text(
        format.format(current()),
        Modifier.clearAndSetSemantics { contentDescription = format.format(value) },
        color = color,
        fontFamily = LocalMono.current,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, scrollLabels: Boolean = false) {
    val reduced = LocalReducedMotion.current
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        modifier.fillMaxWidth().height(48.dp).clip(shape).background(Palette.Glass)
            .border(1.dp, Palette.Hairline, shape).padding(4.dp),
    ) {
        val width = maxWidth / options.size
        val offset by animateDpAsState(width * selected, Motion.bouncy(reduced))
        Box(Modifier.offset(x = offset).width(width).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Palette.Emerald))
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val color by animateColorAsState(
                    if (index == selected) Palette.OffWhite else Palette.Muted,
                    Motion.tweenOr(reduced, Motion.MICRO),
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                        .selectable(index == selected, role = Role.Tab) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, color = color, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        fontSize = if (scrollLabels) 11.sp else 12.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun FinoraButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, color: Color = Palette.OffWhite) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().clip(shape)
            .background(if (primary) Palette.Emerald else Palette.Glass)
            .border(1.dp, Palette.Hairline, shape)
            .pressable(onClick = onClick)
            .heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = color, fontWeight = FontWeight.SemiBold) }
}

/** Text field with an animated focus border. */
@Composable
fun FinoraField(
    value: TextFieldValue,
    onChange: (TextFieldValue) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    prefix: String = "",
    error: Boolean = false,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    var focused by remember { mutableStateOf(false) }
    val spec = Motion.tweenOr<Color>(LocalReducedMotion.current, Motion.MICRO)
    val border by animateColorAsState(
        when { error -> Palette.Error; focused -> Palette.Mint; else -> Palette.Hairline }, spec,
    )
    val width by animateDpAsState(if (focused || error) 2.dp else 1.dp)
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = hint },
        textStyle = style.copy(color = Palette.OffWhite),
        cursorBrush = SolidColor(Palette.Mint),
        singleLine = true,
        keyboardOptions = keyboard,
        decorationBox = { inner ->
            Row(
                Modifier.clip(shape).background(Palette.Glass).border(width, border, shape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (prefix.isNotEmpty()) Text(prefix, Modifier.padding(end = 8.dp), color = Palette.Mint, style = style)
                Box(Modifier.weight(1f)) {
                    if (value.text.isEmpty()) Text(hint, color = Palette.Muted.copy(alpha = 0.6f), style = style)
                    inner()
                }
            }
        },
    )
}

private val DOT_COLORS = listOf(
    Color(0xFF20C997), Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFA78BFA),
    Color(0xFFF87171), Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFF60A5FA),
)

@Composable
fun CategoryDot(name: String) {
    val color = DOT_COLORS[name.sumOf { it.code } % DOT_COLORS.size]
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) { Text(name.take(1).uppercase(), color = color, fontWeight = FontWeight.Bold) }
}

@Composable
fun RatioBar(ratio: Float) {
    val reduced = LocalReducedMotion.current
    var target by remember { mutableStateOf(if (reduced) ratio else 0f) }
    LaunchedEffect(ratio) { target = ratio }
    val shown by animateFloatAsState(target, Motion.tweenOr(reduced, 600))
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Palette.Glass)) {
        Box(Modifier.fillMaxWidth(shown.coerceIn(0f, 1f)).fillMaxHeight().background(Palette.Mint))
    }
}

@Composable
fun TxRow(tx: Tx, format: CurrencyFormat, modifier: Modifier = Modifier, onDelete: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CategoryDot(tx.category)
        Column(Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)) {
            Text(tx.category, style = MaterialTheme.typography.titleSmall)
            Text(
                tx.at.take(10) + if (tx.note.isEmpty()) "" else " · ${tx.note}",
                color = Palette.Muted, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            (if (tx.income) "+" else "−") + format.format(abs(tx.amount)),
            color = if (tx.income) Palette.Mint else Palette.Error,
            fontFamily = LocalMono.current, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
        )
        if (onDelete != null) {
            Box(
                Modifier.padding(start = 6.dp).size(44.dp).clip(CircleShape)
                    .semantics { contentDescription = "Hapus transaksi" }.pressable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) { Text("×", color = Palette.Muted, fontSize = 22.sp, modifier = Modifier.clearAndSetSemantics {}) }
        }
    }
}

@Composable
fun EmptyText(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(vertical = 20.dp), color = Palette.Muted, textAlign = TextAlign.Center)
}
