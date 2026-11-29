package com.bilkil53.okeyskor

/**
 * Oyunu düz metne çevirir. Biçim:
 *   satır 1: mod adı
 *   satır 2: isimler (tab ile ayrılmış)
 *   sonraki satırlar: bir el, puanlar virgülle ayrılmış
 */
object Codec {
    fun encode(g: Game): String = buildString {
        append(g.mode.name).append('\n')
        append(g.names.joinToString("\t")).append('\n')
        g.rounds.forEach { append(it.scores.joinToString(",")).append('\n') }
    }

    /** Bozuk ya da eksik veri uygulamayı çökertmez, null döner. */
    fun decode(text: String?): Game? {
        if (text.isNullOrBlank()) return null
        return try {
            val lines = text.lines().filter { it.isNotEmpty() }
            val mode = Mode.valueOf(lines[0])
            val names = lines[1].split('\t')
            val rounds = lines.drop(2).map { l -> Round(l.split(',').map { it.toInt() }) }
            Game(mode, names, rounds)
        } catch (e: Exception) {
            null
        }
    }
}
