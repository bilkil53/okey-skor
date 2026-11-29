package com.bilkil53.okeyskor

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView

private const val PREFS = "okey"
private const val KEY = "game"

private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

private fun load(c: Context): Game? = Codec.decode(prefs(c).getString(KEY, null))

private fun save(c: Context, g: Game?) {
    val e = prefs(c).edit()
    if (g == null) e.remove(KEY) else e.putString(KEY, Codec.encode(g))
    e.apply()
}

private fun loadTheme(c: Context): ThemeMode =
    try {
        ThemeMode.valueOf(prefs(c).getString("theme", null) ?: ThemeMode.TABLE.name)
    } catch (e: IllegalArgumentException) {
        ThemeMode.TABLE
    }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctx = applicationContext
            var themeMode by remember { mutableStateOf(loadTheme(ctx)) }
            var keepOn by remember { mutableStateOf(prefs(ctx).getBoolean("keepOn", false)) }
            var showSettings by rememberSaveable { mutableStateOf(false) }
            val dark = isDarkTheme(themeMode)

            DisposableEffect(dark) {
                val clear = android.graphics.Color.TRANSPARENT
                val bar = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
                onDispose {}
            }
            val view = LocalView.current
            DisposableEffect(keepOn) {
                view.keepScreenOn = keepOn
                onDispose { view.keepScreenOn = false }
            }
            BackHandler(enabled = showSettings) { showSettings = false }

            OkeyTheme(themeMode) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var game by remember { mutableStateOf(load(ctx)) }
                    val update = { g: Game? ->
                        game = g
                        save(ctx, g)
                    }
                    val felt = if (dark) {
                        Modifier.background(Brush.verticalGradient(listOf(Palette.FeltLight, Palette.Felt, Palette.FeltDark)))
                    } else {
                        Modifier
                    }
                    Column(Modifier.fillMaxSize().then(felt).systemBarsPadding().imePadding()) {
                        UpdateHost()
                        val g = game
                        if (showSettings) {
                            SettingsScreen(
                                mode = themeMode,
                                onMode = {
                                    themeMode = it
                                    prefs(ctx).edit().putString("theme", it.name).apply()
                                },
                                keepOn = keepOn,
                                onKeepOn = {
                                    keepOn = it
                                    prefs(ctx).edit().putBoolean("keepOn", it).apply()
                                },
                                onBack = { showSettings = false },
                            )
                        } else if (g == null) {
                            Setup(onStart = { update(it) }, onSettings = { showSettings = true })
                        } else {
                            Board(
                                g,
                                onChange = { update(it) },
                                onNew = { update(null) },
                                onSettings = { showSettings = true },
                            )
                        }
                    }
                }
            }
        }
    }
}
