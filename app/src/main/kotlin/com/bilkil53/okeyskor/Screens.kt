package com.bilkil53.okeyskor

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val LabelW = 36.dp
private val DelW = 40.dp

@Composable
private fun TopBar(title: String, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(onClick = onSettings) { Text("⚙ Ayarlar", color = MaterialTheme.colorScheme.onBackground) }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(Modifier.size(14.dp).clip(CircleShape).background(color))
}

@Composable
private fun ModeCard(m: Mode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Palette.Tile,
        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) Palette.Gold else Palette.Ink.copy(alpha = 0.2f)),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(m.label, color = Palette.Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                if (m == Mode.PAIRS) "2 takım (2×2)" else "4 oyuncu",
                color = Palette.Ink.copy(alpha = 0.7f),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
fun Setup(onStart: (Game) -> Unit, onSettings: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(Mode.INDIVIDUAL) }
    var names by rememberSaveable { mutableStateOf(List(4) { "" }) }
    var players by rememberSaveable { mutableStateOf(List(4) { "" }) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TopBar("Okey 101 Skor", onSettings)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Mode.entries.forEach { m -> ModeCard(m, m == mode, Modifier.weight(1f)) { mode = m } }
        }
        val hints = defaultNames(mode)
        hints.indices.forEach { i ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ColorDot(Palette.Players[i])
                OutlinedTextField(
                    value = names[i],
                    onValueChange = { v -> names = names.toMutableList().also { l -> l[i] = v.take(20) } },
                    label = { Text(hints[i]) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            if (mode == Mode.PAIRS) {
                Row(
                    Modifier.padding(start = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (j in 0 until 2) {
                        val k = i * 2 + j
                        OutlinedTextField(
                            value = players[k],
                            onValueChange = { v -> players = players.toMutableList().also { l -> l[k] = v.take(20) } },
                            label = { Text("Oyuncu ${k + 1}") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Button(
            onClick = { onStart(Game(mode, cleanNames(mode, names), players = cleanPlayers(mode, players))) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Başla", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun ScoreTile(name: String, players: String?, total: Int, color: Color, leader: Boolean, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Palette.Tile,
        border = if (leader) BorderStroke(3.dp, Palette.Gold) else null,
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(6.dp).background(color))
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name, color = Palette.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (players != null) {
                    Text(players, color = Palette.Ink.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(total.toString(), color = Palette.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(if (leader) "👑" else " ", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun scoreColor(v: Int): Color {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return when {
        v < 0 -> if (light) Palette.GoodOnLight else Palette.Good
        v >= Pts.PENALTY -> if (light) Palette.BadOnLight else Palette.Bad
        else -> MaterialTheme.colorScheme.onBackground
    }
}

@Composable
private fun QuickChip(label: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(30.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun Board(game: Game, onChange: (Game) -> Unit, onNew: () -> Unit, onSettings: () -> Unit) {
    val n = game.names.size
    val context = LocalContext.current
    var fields by rememberSaveable(game.rounds.size, n) { mutableStateOf(List(n) { "" }) }
    val setField = { i: Int, v: String -> fields = fields.toMutableList().also { l -> l[i] = v } }
    val listState = rememberLazyListState()
    LaunchedEffect(game.rounds.size) {
        if (game.rounds.isNotEmpty()) listState.animateScrollToItem(game.rounds.size - 1)
    }
    var showFinish by rememberSaveable { mutableStateOf(false) }
    var confirmNew by rememberSaveable { mutableStateOf(false) }
    var deleteIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val parsed = fields.map { parseScore(it) }
    val valid = parsed.all { it != null }
    val totals = game.totals()
    val leaders = game.leaders()
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar("Okey 101 · ${game.mode.label}", onSettings)
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(LabelW))
            game.names.forEachIndexed { i, name ->
                ScoreTile(name, game.playersOf(i), totals[i], Palette.Players[i], i in leaders, Modifier.weight(1f).padding(horizontal = 3.dp))
            }
            Spacer(Modifier.width(DelW))
        }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(game.rounds) { idx, r ->
                val bg = if (idx % 2 == 0) MaterialTheme.colorScheme.surface.copy(alpha = 0.5f) else Color.Transparent
                Row(Modifier.fillMaxWidth().background(bg), verticalAlignment = Alignment.CenterVertically) {
                    Text("${idx + 1}", Modifier.width(LabelW), textAlign = TextAlign.Center, color = muted, fontSize = 12.sp)
                    r.scores.forEach {
                        Text(
                            it.toString(),
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = scoreColor(it),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    TextButton(
                        onClick = { deleteIndex = idx },
                        modifier = Modifier.width(DelW),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("✕", color = muted) }
                }
            }
        }
        Surface(Modifier.fillMaxWidth().weight(1.4f, fill = false), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("El ${game.rounds.size + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until n) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ColorDot(Palette.Players[i])
                                Text(game.names[i], fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                            }
                            OutlinedTextField(
                                value = fields[i],
                                onValueChange = { v -> setField(i, v.filter { c -> c.isDigit() || c == '-' }.take(5)) },
                                isError = parsed[i] == null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            )
                            QuickChip("+101", Palette.Plus) { setField(i, Pts.PENALTY.toString()) }
                            QuickChip("−101", Palette.Minus) { setField(i, Pts.FINISH.toString()) }
                            QuickChip("−202", Palette.Okey) { setField(i, Pts.OKEY_FINISH.toString()) }
                        }
                    }
                }
                Text(
                    "+101 ceza · −101 bitiş · −202 okeyle bitiş",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        modifier = Modifier.weight(1.2f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = valid,
                        onClick = { onChange(game.addRound(Round(parsed.map { it ?: 0 }))) },
                    ) { Text("Eli ekle", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = game.rounds.isNotEmpty(),
                        onClick = { onChange(game.undo()) },
                    ) { Text("Geri al") }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = game.rounds.isNotEmpty(),
                        onClick = { showFinish = true },
                    ) { Text("Bitir") }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = game.rounds.isNotEmpty(),
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, shareText(game))
                            context.startActivity(Intent.createChooser(send, "Paylaş"))
                        },
                    ) { Text("Paylaş") }
                }
            }
        }
    }

    deleteIndex?.let { idx ->
        AlertDialog(
            onDismissRequest = { deleteIndex = null },
            title = { Text("El ${idx + 1} silinsin mi?") },
            confirmButton = {
                TextButton(onClick = { onChange(game.removeRound(idx)); deleteIndex = null }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { deleteIndex = null }) { Text("Vazgeç") } },
        )
    }
    if (showFinish) {
        AlertDialog(
            onDismissRequest = { showFinish = false },
            title = { Text("Kazanan: " + leaders.joinToString(", ") { game.names[it] }) },
            text = {
                Column {
                    game.names.forEachIndexed { i, name ->
                        val p = game.playersOf(i)?.let { " ($it)" }.orEmpty()
                        Text("$name$p: ${totals[i]}")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFinish = false; confirmNew = true }) { Text("Yeni oyun") }
            },
            dismissButton = { TextButton(onClick = { showFinish = false }) { Text("Kapat") } },
        )
    }
    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("Oyun silinip yeni oyun başlasın mı?") },
            confirmButton = { TextButton(onClick = { confirmNew = false; onNew() }) { Text("Evet") } },
            dismissButton = { TextButton(onClick = { confirmNew = false }) { Text("Hayır") } },
        )
    }
}

@Composable
fun SettingsScreen(
    mode: ThemeMode,
    onMode: (ThemeMode) -> Unit,
    keepOn: Boolean,
    onKeepOn: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<Release?>(null) }
    var busy by remember { mutableStateOf(false) }
    val fg = MaterialTheme.colorScheme.onBackground

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Geri", color = fg) }
            Text("Ayarlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = fg)
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sürüm", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Text(BuildConfig.VERSION_NAME, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Button(
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            busy = true
                            status = "Kontrol ediliyor..."
                            when (val r = Updater.checkNow(ctx)) {
                                is CheckResult.Found -> {
                                    found = r.release
                                    status = "Yeni sürüm: ${r.release.version}"
                                }
                                CheckResult.UpToDate -> status = "Uygulama güncel."
                                CheckResult.Failed -> status = "Kontrol edilemedi. Bağlantıyı kontrol edip tekrar dene."
                            }
                            busy = false
                        }
                    },
                ) { Text("Güncellemeyi şimdi kontrol et") }
                status?.let { Text(it, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tema", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeMode.entries.forEach { m ->
                        if (m == mode) {
                            Button(onClick = { onMode(m) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text(m.label) }
                        } else {
                            OutlinedButton(onClick = { onMode(m) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) { Text(m.label) }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ekranı açık tut", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = keepOn, onCheckedChange = onKeepOn)
                }
            }
        }
        TextButton(
            onClick = {
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/bilkil53/okey-skor")))
                } catch (e: Exception) {
                    status = "Tarayıcı açılamadı."
                }
            },
        ) { Text("GitHub sayfası", color = fg) }
    }
    found?.let { UpdateDialog(it) { found = null } }
}

@Composable
fun UpdateHost() {
    val ctx = LocalContext.current
    var foundVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var foundUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val v = foundVersion
    val u = foundUrl
    LaunchedEffect(Unit) {
        if (foundVersion == null) {
            Updater.checkIfDue(ctx)?.let { foundVersion = it.version; foundUrl = it.url }
        }
    }
    if (v != null && u != null) {
        UpdateDialog(Release(v, u)) { foundVersion = null; foundUrl = null }
    }
}

@Composable
private fun UpdateDialog(r: Release, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Yeni sürüm: ${r.version}") },
        text = { Text(msg ?: if (busy) "İndiriliyor..." else "Güncellemek ister misin?") },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    scope.launch {
                        busy = true
                        msg = null
                        try {
                            msg = Updater.downloadAndInstall(ctx, r)
                            if (msg == null) onClose()
                        } catch (e: Exception) {
                            msg = "Güncelleme başarısız."
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text("Güncelle") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Sonra") } },
    )
}
