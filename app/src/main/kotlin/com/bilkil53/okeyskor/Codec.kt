package com.bilkil53.okeyskor

/**
 * Oyunu düz metne çevirir. Biçim:
 *   satır 1: mod adı
 *   satır 2: isimler (tab ile ayrılmış)
 *   isteğe bağlı: "P:" ile başlayan satır, eşli mod oyuncuları (tab ile ayrılmış, 4 ad)
 *   sonraki satırlar: bir el, puanlar virgülle ayrılmış
 * "P:" satırı olmayan eski kayıtlar da okunur.
 */
object Codec {
    private const val PLAYERS = "P:"

    fun encode(g: Game): String = buildString {
        append(g.mode.name).append('\n')
        append(g.names.joinToString("\t")).append('\n')
        if (g.players.isNotEmpty()) append(PLAYERS).append(g.players.flatten().joinToString("\t")).append('\n')
        g.rounds.forEach { append(it.scores.joinToString(",")).append('\n') }
    }

    /** Bozuk ya da eksik veri uygulamayı çökertmez, null döner. */
    fun decode(text: String?): Game? {
        if (text.isNullOrBlank()) return null
        return try {
            val lines = text.lines().filter { it.isNotEmpty() }
            val mode = Mode.valueOf(lines[0])
            val names = lines[1].split('\t')
            var rest = lines.drop(2)
            var players = emptyList<List<String>>()
            if (rest.firstOrNull()?.startsWith(PLAYERS) == true) {
                val p = rest[0].removePrefix(PLAYERS).split('\t')
                if (p.size != 4) return null
                players = p.chunked(2)
                rest = rest.drop(1)
            }
            val rounds = rest.map { l -> Round(l.split(',').map { it.toInt() }) }
            Game(mode, names, rounds, players)
        } catch (e: Exception) {
            null
        }
    }
}
