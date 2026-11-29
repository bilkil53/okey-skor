package com.bilkil53.okeyskor

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

private const val PREFS = "okey"
private const val KEY = "game"

private fun load(c: Context): Game? =
    Codec.decode(c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

private fun save(c: Context, g: Game?) {
    val e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
    if (g == null) e.remove(KEY) else e.putString(KEY, Codec.encode(g))
    e.apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = scheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var game by remember { mutableStateOf(load(applicationContext)) }
                    val update = { g: Game? ->
                        game = g
                        save(applicationContext, g)
                    }
                    Column(Modifier.systemBarsPadding().imePadding()) {
                        UpdateHost()
                        val g = game
                        if (g == null) Setup(onStart = { update(it) })
                        else Board(g, onChange = { update(it) }, onNew = { update(null) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Setup(onStart: (Game) -> Unit) {
    var mode by rememberSaveable { mutableStateOf(Mode.INDIVIDUAL) }
    var names by rememberSaveable { mutableStateOf(List(4) { "" }) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Okey 101 Skor", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Mode.entries.forEach { m ->
                if (m == mode) Button(onClick = { mode = m }) { Text(m.label) }
                else OutlinedButton(onClick = { mode = m }) { Text(m.label) }
            }
        }
        val hints = defaultNames(mode)
        hints.indices.forEach { i ->
            OutlinedTextField(
                value = names[i],
                onValueChange = { v -> names = names.toMutableList().also { l -> l[i] = v.take(20) } },
                label = { Text(hints[i]) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Button(
            onClick = { onStart(Game(mode, cleanNames(mode, names))) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Başla") }
    }
}

@Composable
private fun Board(game: Game, onChange: (Game) -> Unit, onNew: () -> Unit) {
    val n = game.names.size
    var fields by rememberSaveable(game.rounds.size, n) { mutableStateOf(List(n) { "" }) }
    val setField = { i: Int, v: String -> fields = fields.toMutableList().also { l -> l[i] = v } }
    val listState = rememberLazyListState()
    LaunchedEffect(game.rounds.size) {
        if (game.rounds.isNotEmpty()) listState.animateScrollToItem(game.rounds.size - 1)
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    var showFinish by remember { mutableStateOf(false) }
    var confirmNew by remember { mutableStateOf(false) }
    var deleteIndex by remember { mutableStateOf<Int?>(null) }
    val parsed = fields.map { parseScore(it) }
    val valid = parsed.all { it != null }
    val totals = game.totals()
    val leaders = game.leaders()

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            game.names.forEachIndexed { i, name ->
                Column(Modifier.weight(1f)) {
                    Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    Text(
                        totals[i].toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (i in leaders) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(Modifier.width(48.dp))
        }
        HorizontalDivider()
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(vertical = 4.dp)) {
            itemsIndexed(game.rounds) { idx, r ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    r.scores.forEach { Text(it.toString(), Modifier.weight(1f)) }
                    TextButton(
                        onClick = { deleteIndex = idx },
                        modifier = Modifier.width(48.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("✕") }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("El ${game.rounds.size + 1}", fontWeight = FontWeight.Bold)
                Text("+101 ceza · −101 bitiş · −202 okeyle bitiş", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0 until n) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            OutlinedTextField(
                                value = fields[i],
                                onValueChange = { v -> setField(i, v.take(6)) },
                                textStyle = MaterialTheme.typography.bodyMedium,
                                isError = parsed[i] == null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                            QuickButton("+101") { setField(i, Pts.PENALTY.toString()) }
                            QuickButton("−101") { setField(i, Pts.FINISH.toString()) }
                            QuickButton("−202") { setField(i, Pts.OKEY_FINISH.toString()) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        enabled = valid,
                        onClick = { onChange(game.addRound(Round(parsed.map { it ?: 0 }))) },
                    ) { Text("Eli ekle") }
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
                    game.names.forEachIndexed { i, name -> Text("$name: ${totals[i]}") }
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
private fun QuickButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
    ) { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
}

@Composable
private fun UpdateHost() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var foundVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var foundUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val found = if (foundVersion != null && foundUrl != null) Release(foundVersion!!, foundUrl!!) else null
    val clear = { foundVersion = null; foundUrl = null }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (foundVersion == null) {
            Updater.checkIfDue(ctx)?.let { foundVersion = it.version; foundUrl = it.url }
        }
    }
    found?.let { r ->
        AlertDialog(
            onDismissRequest = { if (!busy) clear() },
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
                                if (msg == null) clear()
                            } catch (e: Exception) {
                                msg = "Güncelleme başarısız."
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) { Text("Güncelle") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { clear() }) { Text("Sonra") } },
        )
    }
}
