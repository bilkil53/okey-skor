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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val LabelW = 36.dp
private val DelW = 40.dp

/** Okey taşı gibi alttan kalın gölge. Kırpmadan (clip) önce uygulanmalı. */
private fun Modifier.tileShadow(color: Color = Palette.TileShadow, radius: Dp = 14.dp, depth: Dp = 4.dp) =
    drawBehind {
        drawRoundRect(color, topLeft = Offset(0f, depth.toPx()), size = size, cornerRadius = CornerRadius(radius.toPx()))
    }

@Composable
private fun IconBox(icon: ImageVector, desc: String, enabled: Boolean = true, onClick: () -> Unit) {
    val fg = MaterialTheme.colorScheme.onBackground
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = fg.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, desc, Modifier.size(20.dp), tint = if (enabled) fg else fg.copy(alpha = 0.35f))
        }
    }
}

@Composable
private fun TopBar(
    title: AnnotatedString,
    subtitle: String,
    onSettings: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f))
        }
        actions()
        IconBox(OkeyIcons.Settings, "Ayarlar", onClick = onSettings)
    }
}

@Composable
private fun ColorDot(color: Color, size: Dp = 14.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/** Oyuncu sırasını gösteren küçük okey taşı. */
@Composable
private fun TileBadge(i: Int) {
    Box(
        Modifier.size(width = 24.dp, height = 32.dp).clip(RoundedCornerShape(5.dp)).background(Palette.Tile),
        contentAlignment = Alignment.Center,
    ) {
        Text("${i + 1}", color = Palette.TileInk[i], fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

@Composable
private fun SectionLabel(text: String, color: Color = MaterialTheme.colorScheme.onBackground) {
    Text(text.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = color.copy(alpha = 0.75f))
}

@Composable
private fun ModeCard(m: Mode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.tileShadow().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Palette.Tile,
        border = BorderStroke(3.dp, if (selected) Palette.Gold else Color.Transparent),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(m.label, color = Palette.Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                if (m == Mode.PAIRS) "2 takım, 2×2" else "4 oyuncu",
                color = Palette.Ink.copy(alpha = 0.75f),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
fun Setup(onStart: (Game) -> Unit, onSettings: () -> Unit, onHistory: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(Mode.INDIVIDUAL) }
    var names by rememberSaveable { mutableStateOf(List(4) { "" }) }
    var players by rememberSaveable { mutableStateOf(List(4) { "" }) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val title = buildAnnotatedString {
            append("Okey ")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("101") }
        }
        TopBar(title, "Skor tabelası", onSettings) { IconBox(OkeyIcons.Stats, "Geçmiş ve istatistik", onClick = onHistory) }
        Row(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Mode.entries.forEach { m -> ModeCard(m, m == mode, Modifier.weight(1f)) { mode = m } }
        }
        SectionLabel(if (mode == Mode.PAIRS) "Takımlar" else "Oyuncular")
        val hints = defaultNames(mode)
        hints.indices.forEach { i ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TileBadge(i)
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
                    Modifier.padding(start = 36.dp),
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
            modifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(56.dp).tileShadow(buttonShadow(), 14.dp, 4.dp),
            shape = RoundedCornerShape(14.dp),
        ) { Text("Oyunu başlat", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun buttonShadow(): Color =
    if (isDarkScheme()) Palette.GoldDeep else lerp(MaterialTheme.colorScheme.primary, Color.Black, 0.35f)

@Composable
private fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.background.luminance() <= 0.5f

/** Toplam puan taşı. Lider altın çerçeve ve taç alır. */
@Composable
private fun ScoreTile(name: String, players: String?, total: Int, color: Color, leader: Boolean, modifier: Modifier) {
    Box(modifier.padding(top = 10.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().tileShadow(if (leader) Palette.GoldDeep else Palette.TileShadow, 10.dp),
            shape = RoundedCornerShape(10.dp),
            color = Palette.Tile,
            border = if (leader) BorderStroke(3.dp, Palette.Gold) else null,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(name, color = Palette.Ink.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (players != null) {
                    Text(players, color = Palette.Ink.copy(alpha = 0.75f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(total.toString(), color = color, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                ColorDot(color, 8.dp)
            }
        }
        if (leader) {
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = (-10).dp).size(width = 28.dp, height = 18.dp)
                    .clip(RoundedCornerShape(6.dp)).background(Palette.Gold),
                contentAlignment = Alignment.Center,
            ) { Icon(OkeyIcons.Crown, "Önde", Modifier.size(width = 16.dp, height = 12.dp), tint = Palette.Ink) }
        }
    }
}

@Composable
private fun scoreColor(v: Int): Color {
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return when {
        v <= Pts.OKEY_FINISH -> if (light) Palette.Okey else Palette.OkeyOnDark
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
private fun StepChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(30.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(10.dp),
    ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun Board(game: Game, onChange: (Game) -> Unit, onFinish: () -> Unit, onSettings: () -> Unit, onHistory: () -> Unit) {
    val n = game.names.size
    val context = LocalContext.current
    var fields by rememberSaveable(game.rounds.size, n) { mutableStateOf(List(n) { "" }) }
    val setField = { i: Int, v: String -> fields = fields.toMutableList().also { l -> l[i] = v } }
    val listState = rememberLazyListState()
    LaunchedEffect(game.rounds.size) {
        if (game.rounds.isNotEmpty()) listState.animateScrollToItem(game.rounds.size - 1)
    }
    var deleteIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    val parsed = fields.map { parseScore(it) }
    val valid = parsed.all { it != null }
    val totals = game.totals()
    val leaders = game.leaders()
    val muted = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val share = {
            val send = Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, shareText(game))
            context.startActivity(Intent.createChooser(send, "Paylaş"))
        }
        TopBar(
            AnnotatedString("Okey 101 · ${game.mode.label}"),
            if (game.rounds.isEmpty()) "Henüz el yok" else "${game.rounds.size} el oynandı",
            onSettings,
        ) {
            IconBox(OkeyIcons.Share, "Paylaş", enabled = game.rounds.isNotEmpty(), onClick = share)
            IconBox(OkeyIcons.Stats, "Geçmiş ve istatistik", onClick = onHistory)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Spacer(Modifier.width(LabelW))
            game.names.forEachIndexed { i, name ->
                ScoreTile(name, game.playersOf(i), totals[i], Palette.TileInk[i], i in leaders, Modifier.weight(1f).padding(horizontal = 3.dp))
            }
            Spacer(Modifier.width(DelW))
        }
        val listBg = if (isDarkScheme()) Color.Black.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        LazyColumn(
            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(listBg),
            state = listState,
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            itemsIndexed(game.rounds) { idx, r ->
                val bg = if (idx % 2 == 1) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f) else Color.Transparent
                Row(Modifier.fillMaxWidth().height(36.dp).background(bg), verticalAlignment = Alignment.CenterVertically) {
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
        Surface(
            Modifier.fillMaxWidth().weight(1.4f, fill = false),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("El ${game.rounds.size + 1}", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("Boş alan 0 sayılır", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until n) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ColorDot(Palette.Players[i], 8.dp)
                                Text(game.names[i], fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                            }
                            OutlinedTextField(
                                value = fields[i],
                                onValueChange = { v -> setField(i, v.filter { c -> c.isDigit() || c == '-' }.take(5)) },
                                isError = parsed[i] == null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold,
                                    color = parsed[i]?.takeIf { fields[i].isNotBlank() }?.let { scoreColor(it) }
                                        ?: MaterialTheme.colorScheme.onSurface,
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                StepChip("−50", Modifier.weight(1f)) { setField(i, stepScore(fields[i], -50)) }
                                StepChip("+50", Modifier.weight(1f)) { setField(i, stepScore(fields[i], 50)) }
                            }
                            QuickChip("+101", Palette.Plus) { setField(i, Pts.PENALTY.toString()) }
                            QuickChip("−101", Palette.Minus) { setField(i, Pts.FINISH.toString()) }
                            QuickChip("−202", Palette.Okey) { setField(i, Pts.OKEY_FINISH.toString()) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(2f).height(50.dp).tileShadow(buttonShadow(), 12.dp, 3.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = valid,
                        onClick = { onChange(game.addRound(Round(parsed.map { it ?: 0 }))) },
                    ) { Text("Eli ekle", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                    OutlinedButton(
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = game.rounds.isNotEmpty(),
                        onClick = { onChange(game.undo()) },
                    ) { Text("Geri al") }
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = game.rounds.isNotEmpty(),
                        onClick = share,
                    ) {
                        Icon(OkeyIcons.Share, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paylaş")
                    }
                    Button(
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = game.rounds.isNotEmpty(),
                        onClick = onFinish,
                    ) { Text("Kaydet", fontWeight = FontWeight.Bold) }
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconBox(OkeyIcons.Back, "Geri", onClick = onBack)
            Text("Ayarlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = fg)
        }
        Surface(
            Modifier.fillMaxWidth().padding(bottom = 4.dp).tileShadow(radius = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Palette.Tile,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Sürüm", Palette.Ink)
                Text(BuildConfig.VERSION_NAME, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Palette.Ink)
                Button(
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Felt, contentColor = Palette.Tile),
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
                status?.let { Text(it, color = Palette.Ink) }
            }
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Tema", MaterialTheme.colorScheme.onSurface)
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
                    Column(Modifier.weight(1f)) {
                        Text("Ekranı açık tut", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Oyun sırasında ekran kararmaz", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                    }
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

private fun fmtAvg(v: Double): String = String.format(java.util.Locale.ROOT, "%.1f", v)

private fun fmtDate(ms: Long): String =
    java.text.SimpleDateFormat("d MMM yyyy HH:mm", java.util.Locale.forLanguageTag("tr")).format(java.util.Date(ms))

@Composable
fun HistoryScreen(history: List<FinishedGame>, onDelete: (Long) -> Unit, onBack: () -> Unit) {
    val fg = MaterialTheme.colorScheme.onBackground
    val onCard = MaterialTheme.colorScheme.onSurface
    val muted = onCard.copy(alpha = 0.7f)
    val stats = remember(history) { History.stats(history) }
    val newestFirst = remember(history) { history.asReversed() }
    var deleteAt by rememberSaveable { mutableStateOf<Long?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBox(OkeyIcons.Back, "Geri", onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text("Geçmiş ve istatistik", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = fg)
            }
        }
        if (history.isEmpty()) {
            item {
                Text(
                    "Henüz kayıtlı oyun yok. Bir oyunu \"Kaydet\" ile kaydedince burada görünür.",
                    color = fg,
                )
            }
        } else {
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("İstatistik · ${history.size} oyun", fontSize = 12.sp, color = muted)
                        Row {
                            Text("İsim", Modifier.weight(2f), fontSize = 12.sp, color = muted)
                            Text("Oyun", Modifier.weight(1f), textAlign = TextAlign.End, fontSize = 12.sp, color = muted)
                            Text("Galibiyet", Modifier.weight(1.4f), textAlign = TextAlign.End, fontSize = 12.sp, color = muted)
                            Text("Ort. puan", Modifier.weight(1.4f), textAlign = TextAlign.End, fontSize = 12.sp, color = muted)
                        }
                        stats.forEach { st ->
                            Row {
                                Text(st.name, Modifier.weight(2f), color = onCard, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${st.played}", Modifier.weight(1f), textAlign = TextAlign.End, color = onCard)
                                Text("${st.wins}", Modifier.weight(1.4f), textAlign = TextAlign.End, color = onCard)
                                Text(fmtAvg(st.avgTotal), Modifier.weight(1.4f), textAlign = TextAlign.End, color = onCard)
                            }
                        }
                        Text("Ort. puan: oyun sonu toplamın ortalaması (düşük iyi).", fontSize = 11.sp, color = muted)
                    }
                }
            }
            item { Text("Oyunlar", fontWeight = FontWeight.Bold, color = fg) }
            items(newestFirst, key = { it.endedAt }) { f ->
                val g = f.game
                val totals = g.totals()
                val leaders = g.leaders()
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${fmtDate(f.endedAt)} · ${g.mode.label} · ${g.rounds.size} el",
                                Modifier.weight(1f),
                                fontSize = 12.sp,
                                color = muted,
                            )
                            TextButton(onClick = { deleteAt = f.endedAt }) { Text("✕", color = muted) }
                        }
                        g.names.forEachIndexed { i, n ->
                            Row(Modifier.padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                ColorDot(Palette.Players[i])
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    n + g.playersOf(i)?.let { " ($it)" }.orEmpty() + if (i in leaders) " 👑" else "",
                                    Modifier.weight(1f),
                                    color = onCard,
                                    fontWeight = if (i in leaders) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text("${totals[i]}", color = onCard, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    deleteAt?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteAt = null },
            title = { Text("Bu oyun geçmişten silinsin mi?") },
            confirmButton = { TextButton(onClick = { onDelete(t); deleteAt = null }) { Text("Sil") } },
            dismissButton = { TextButton(onClick = { deleteAt = null }) { Text("Vazgeç") } },
        )
    }
}
