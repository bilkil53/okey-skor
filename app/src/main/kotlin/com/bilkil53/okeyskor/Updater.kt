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

sealed interface CheckResult {
    data object UpToDate : CheckResult
    data object Failed : CheckResult
    data class Found(val release: Release) : CheckResult
}

object Updater {
    private const val PREFS = "okey"
    private const val LAST = "lastCheck"
    private const val DAY = 24L * 60 * 60 * 1000

    /** Günde en çok bir kez sorar. İnternet/sunucu hatasında sessizce null döner. */
    suspend fun checkIfDue(ctx: Context): Release? = withContext(Dispatchers.IO) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(LAST, 0L)
        if (last in 1..now && now - last < DAY) return@withContext null
        val body = try {
            httpGet(UpdateRules.API)
        } catch (e: Exception) {
            return@withContext null
        }
        // Sunucu cevap verdiyse (hata kodu dahil) bugün tekrar sorma.
        prefs.edit().putLong(LAST, now).apply()
        if (body == null) return@withContext null
        val r = parseRelease(body) ?: return@withContext null
        if (isNewer(BuildConfig.VERSION_NAME, r.version)) r else null
    }

    /** Ayarlardaki düğme: günlük sınır olmadan hemen kontrol eder. */
    suspend fun checkNow(ctx: Context): CheckResult = withContext(Dispatchers.IO) {
        try {
            val r = httpGet(UpdateRules.API)?.let { parseRelease(it) } ?: return@withContext CheckResult.Failed
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(LAST, System.currentTimeMillis()).apply()
            if (isNewer(BuildConfig.VERSION_NAME, r.version)) CheckResult.Found(r) else CheckResult.UpToDate
        } catch (e: Exception) {
            CheckResult.Failed
        }
    }

    /** Başarıda null, hatada kullanıcıya gösterilecek mesaj döner. */
    suspend fun downloadAndInstall(ctx: Context, r: Release): String? =
        withContext(Dispatchers.IO) { download(ctx, r) }

    private fun hostOk(u: URL): Boolean =
        u.protocol == "https" && (u.host == "github.com" || u.host == "api.github.com" || u.host.endsWith(".githubusercontent.com"))

    /** Yönlendirmeleri elle izler: en çok 3 adım, sadece https ve GitHub sunucuları. */
    private fun open(url: String): HttpURLConnection {
        var target = URL(url)
        repeat(4) {
            if (!hostOk(target)) throw IOException("izinsiz adres")
            val c = target.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", "okey-skor")
            if (c.responseCode !in 301..308) return c
            val loc = c.getHeaderField("Location")
            c.disconnect()
            if (loc == null) throw IOException("yönlendirme bozuk")
            target = URL(target, loc)
        }
        throw IOException("çok fazla yönlendirme")
    }

    private fun httpGet(url: String): String? {
        val c = open(url)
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
            try {
                ctx.startActivity(i)
            } catch (e: Exception) {
                return "Ayarlar açılamadı. Ayarlar'dan bu uygulamaya kurulum izni ver."
            }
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
        return try {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".updates", apk)
            val view = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(view)
            null
        } catch (e: Exception) {
            "Kurulum ekranı açılamadı."
        }
    }
}
