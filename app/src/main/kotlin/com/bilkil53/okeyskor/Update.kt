package com.bilkil53.okeyskor

data class Release(val version: String, val url: String)

object UpdateRules {
    const val API = "https://api.github.com/repos/bilkil53/okey-skor/releases/latest"
    const val ASSET_PREFIX = "https://github.com/bilkil53/okey-skor/releases/download/"
    const val MAX_BYTES = 50L * 1024 * 1024
}

/** Son release cevabından sürüm ve APK adresini çıkarır. Şüpheli ya da eksik veri null döner. */
fun parseRelease(json: String?): Release? {
    if (json.isNullOrBlank()) return null
    val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1) ?: return null
    val url = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"").findAll(json)
        .map { it.groupValues[1] }
        .firstOrNull { Regex("^" + Regex.escape(UpdateRules.ASSET_PREFIX) + "[^/]+/okey-skor\\.apk$").matches(it) }
        ?: return null
    return Release(tag.removePrefix("v"), url)
}

private fun versionParts(v: String): List<Int>? {
    val nums = v.removePrefix("v").split('.').map { it.toIntOrNull() ?: return null }
    return if (nums.any { it < 0 }) null else nums
}

/** Çözülemeyen sürümde false döner (güncelleme önerilmez). */
fun isNewer(current: String, latest: String): Boolean {
    val c = versionParts(current) ?: return false
    val l = versionParts(latest) ?: return false
    for (i in 0 until maxOf(c.size, l.size)) {
        val a = c.getOrElse(i) { 0 }
        val b = l.getOrElse(i) { 0 }
        if (a != b) return b > a
    }
    return false
}
