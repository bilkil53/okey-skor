package com.bilkil53.okeyskor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    private const val PREFS = "okey"
    private const val LAST = "lastCheck"
    private const val DAY = 24L * 60 * 60 * 1000

    /** Günde en çok bir kez sorar. İnternet/sunucu hatasında sessizce null döner. */
    suspend fun checkIfDue(ctx: Context): Release? = withContext(Dispatchers.IO) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(LAST, 0L) < DAY) return@withContext null
        val body = try {
            httpGet(UpdateRules.API)
        } catch (e: Exception) {
            null
        } ?: return@withContext null
        prefs.edit().putLong(LAST, now).apply()
        val r = parseRelease(body) ?: return@withContext null
        if (isNewer(BuildConfig.VERSION_NAME, r.version)) r else null
    }

    /** Başarıda null, hatada kullanıcıya gösterilecek mesaj döner. */
    suspend fun downloadAndInstall(ctx: Context, r: Release): String? =
        withContext(Dispatchers.IO) { download(ctx, r) }

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "okey-skor")
        return c
    }

    private fun httpGet(url: String): String? {
        val c = open(url)
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (c.responseCode != 200) return null
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun download(ctx: Context, r: Release): String? {
        if (!r.url.startsWith(UpdateRules.ASSET_PREFIX)) return "Güncelleme adresi geçersiz."
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            return "Açılan ekranda bu uygulamaya kurulum izni ver, sonra tekrar Güncelle'ye bas."
        }
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val part = File(dir, "okey-skor.apk.part")
        val apk = File(dir, "okey-skor.apk")
        part.delete()
        apk.delete()
        try {
            val c = open(r.url)
            try {
                if (c.responseCode != 200) return "İndirme başarısız (${c.responseCode})."
                val expected = c.contentLengthLong
                if (expected > UpdateRules.MAX_BYTES) return "Dosya beklenenden büyük."
                var total = 0L
                c.inputStream.use { inp ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = inp.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > UpdateRules.MAX_BYTES) throw IOException("çok büyük")
                            out.write(buf, 0, n)
                        }
                    }
                }
                if (total == 0L || (expected >= 0 && total != expected)) {
                    part.delete()
                    return "İndirme yarım kaldı, tekrar dene."
                }
            } finally {
                c.disconnect()
            }
            if (!part.renameTo(apk)) return "Dosya kaydedilemedi."
        } catch (e: Exception) {
            part.delete()
            return "İndirme başarısız. İnternet bağlantını kontrol et."
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".updates", apk)
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(view)
        return null
    }
}
