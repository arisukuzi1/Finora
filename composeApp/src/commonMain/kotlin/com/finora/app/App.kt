package com.finora.app

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finora.app.data.*
import com.finora.app.ui.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val TABS = listOf("Dashboard", "Transaksi", "Analitik", "Pengaturan")

private class Confirm(val title: String, val message: String, val action: String, val run: () -> Unit)

/**
 * @param backHandler platform hook for the system back button or gesture.
 */
@Composable
fun App(platform: PlatformServices, backHandler: @Composable (Boolean, () -> Unit) -> Unit = { _, _ -> }) {
    val reduced = remember { platform.reduceMotion() }
    FinoraTheme {
        CompositionLocalProvider(LocalReducedMotion provides reduced) {
            val repository = remember { Repository(platform) }
            var items by remember { mutableStateOf<List<Tx>?>(null) }
            var broken by remember { mutableStateOf(false) }
            // Saved across rotation so the splash plays only on a cold start.
            var splashDone by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                try {
                    items = repository.load()
                } catch (e: Exception) {
                    broken = true
                }
            }
            LaunchedEffect(Unit) {
                if (!splashDone) {
                    delay(if (reduced) 300L else Motion.SPLASH)
                    splashDone = true
                }
            }
            Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Palette.Forest, Palette.DeepForest, Palette.Charcoal))),
            ) {
                Crossfade(
                    targetState = splashDone && items != null,
                    animationSpec = Motion.tweenOr(reduced, Motion.PAGE),
                ) { ready ->
                    val loaded = items
                    if (ready && loaded != null) Main(platform, repository, loaded, { items = it }, backHandler)
                    else if (broken) Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Data Finora tidak bisa dibaca. File tidak diubah.", color = Palette.Error)
                    } else Splash(loading = items == null)
                }
            }
        }
    }
}

@Composable
private fun Main(
    platform: PlatformServices,
    repository: Repository,
    items: List<Tx>,
    setItems: (List<Tx>) -> Unit,
    backHandler: @Composable (Boolean, () -> Unit) -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val format = remember { platform.currency() }
    val scope = rememberCoroutineScope()
    val writes = remember { Mutex() }
    val clipboard = LocalClipboardManager.current
    val focus = LocalFocusManager.current
    val holder = rememberSaveableStateHolder()
    var tab by rememberSaveable { mutableStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Confirm?>(null) }
    var message by remember { mutableStateOf("") }
    var messageVisible by remember { mutableStateOf(false) }
    var messageJob by remember { mutableStateOf<Job?>(null) }
    var today by remember { mutableStateOf(platform.now().date) }
    // Keeps "today" correct when the app stays open past midnight.
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            today = platform.now().date
        }
    }

    fun toast(text: String) {
        messageJob?.cancel()
        message = text
        messageVisible = true
        messageJob = scope.launch {
            delay(2600)
            messageVisible = false
        }
    }

    fun commit(next: List<Tx>, done: String) {
        val sorted = next.newestFirst()
        setItems(sorted)
        scope.launch {
            try {
                writes.withLock { repository.save(sorted) }
                toast(done)
            } catch (e: Exception) {
                toast("Gagal menyimpan data")
            }
        }
    }

    fun nextId() = (items.maxOfOrNull { it.id } ?: 0L) + 1
    fun closeSheet() {
        focus.clearFocus()
        adding = false
    }

    backHandler(adding || tab != 0) { if (adding) closeSheet() else tab = 0 }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            transitionSpec = { sharedAxis(reduced) },
        ) { page ->
            holder.SaveableStateProvider(page) {
                when (page) {
                    0 -> DashboardScreen(items, today, format)
                    1 -> TransactionsScreen(items, format) { tx ->
                        confirm = Confirm("Hapus transaksi?", "Tindakan ini tidak bisa dibatalkan.", "Hapus") {
                            commit(items.filter { it.id != tx.id }, "Transaksi dihapus")
                        }
                    }
                    2 -> AnalyticsScreen(items, today, format)
                    else -> SettingsScreen(
                        onBackup = {
                            clipboard.setText(AnnotatedString(Backup.encode(items)))
                            toast("${items.size} transaksi disalin. Tempel ke Catatan untuk disimpan.")
                        },
                        onRestore = {
                            val restored = try {
                                clipboard.getText()?.text?.let(Backup::decode)
                            } catch (e: Exception) {
                                null
                            }
                            if (restored.isNullOrEmpty()) toast("Clipboard tidak berisi cadangan yang valid")
                            else confirm = Confirm(
                                "Pulihkan dari clipboard?",
                                "Semua transaksi saat ini akan diganti dengan isi cadangan di clipboard.",
                                "Pulihkan",
                            ) { commit(restored, "${restored.size} transaksi dipulihkan") }
                        },
                        onCsv = { platform.shareText("finora-transaksi.csv", Backup.csv(items)) },
                        onSample = {
                            confirm = Confirm("Isi data contoh?", "Menambahkan 45 transaksi contoh ke data yang ada.", "Tambah") {
                                commit(items + sampleData(today, nextId()), "Data contoh ditambahkan")
                            }
                        },
                        onWipe = {
                            confirm = Confirm("Hapus semua data?", "Semua transaksi akan dihapus permanen dari HP ini.", "Hapus semua") {
                                commit(emptyList(), "Semua data dihapus")
                            }
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = tab <= 1 && !adding,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 22.dp, bottom = 90.dp),
            enter = scaleIn(Motion.bouncy(reduced), initialScale = 0.5f) + fadeIn(Motion.tweenOr(reduced, Motion.MICRO)),
            exit = scaleOut(Motion.tweenOr(reduced, Motion.MICRO), targetScale = 0.5f) + fadeOut(Motion.tweenOr(reduced, Motion.MICRO)),
        ) {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Palette.Mint, Palette.Emerald)))
                    .semantics { contentDescription = "Tambah transaksi" }
                    .pressable(scaleTo = 0.92f) { adding = true },
                contentAlignment = Alignment.Center,
            ) { Text("+", color = Palette.OffWhite, fontSize = 28.sp) }
        }

        NavBar(tab, { focus.clearFocus(); tab = it }, Modifier.align(Alignment.BottomCenter))

        AnimatedVisibility(
            messageVisible,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp),
            enter = fadeIn(Motion.tweenOr(reduced, Motion.MICRO)) + slideInVertically(Motion.tweenOr(reduced, Motion.MICRO)) { -it },
            exit = fadeOut(Motion.tweenOr(reduced, Motion.MICRO)),
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = Palette.SoftMint, contentColor = Palette.DeepForest) {
                Text(message, Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
            }
        }

        AddSheet(adding, today, format, ::closeSheet) { draft ->
            val tx = Tx(
                nextId(), draft.income, draft.amount, draft.category, draft.note,
                "${draft.date.iso} ${platform.now().time}",
            )
            closeSheet()
            commit(items + tx, "Transaksi disimpan")
        }
    }

    confirm?.let { pending ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(pending.title) },
            text = { Text(pending.message) },
            confirmButton = { TextButton(onClick = { confirm = null; pending.run() }) { Text(pending.action) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun NavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    Box(modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Box(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Palette.DeepForest.copy(alpha = 0.94f))
                .border(1.dp, Palette.Hairline, RoundedCornerShape(20.dp)).padding(4.dp),
        ) { Segmented(TABS, selected, onSelect, scrollLabels = true) }
    }
}
