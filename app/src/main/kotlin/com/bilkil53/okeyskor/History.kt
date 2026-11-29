package com.bilkil53.okeyskor

/** Bitmiş ve geçmişe kaydedilmiş bir oyun. endedAt: bitiş zamanı (epoch ms). */
data class FinishedGame(val endedAt: Long, val game: Game)

/** Bir isim için özet: oynadığı oyun, kazandığı oyun, oyun sonu ortalama toplam. */
data class PlayerStat(val name: String, val played: Int, val wins: Int, val avgTotal: Double)

object History {
    /** Geçmişte tutulacak en fazla oyun; eskiler atılır. */
    const val MAX_GAMES = 200

    /**
     * Biçim: her oyun "@<bitiş ms>" satırıyla başlar, ardından Codec biçimi gelir.
     * İsim satırı her zaman tab içerir (en az 2 isim), puan satırı sayı/virgüldür,
     * mod satırı enum adıdır; bu yüzden "@" ile başlayan satır başka bir şeyle karışmaz.
     */
    fun encode(list: List<FinishedGame>): String = buildString {
        list.forEach { f ->
            append('@').append(f.endedAt).append('\n')
            append(Codec.encode(f.game))
        }
    }

    /** Bozuk kayıtlar atlanır; geri kalanı okunur. */
    fun decode(text: String?): List<FinishedGame> {
        if (text.isNullOrBlank()) return emptyList()
        val out = mutableListOf<FinishedGame>()
        var time: Long? = null
        val body = StringBuilder()
        fun flush() {
            val t = time
            val g = Codec.decode(body.toString())
            if (t != null && g != null) out += FinishedGame(t, g)
            body.setLength(0)
        }
        for (line in text.lines()) {
            if (line.startsWith("@")) {
                flush()
                time = line.drop(1).toLongOrNull()
            } else if (line.isNotEmpty()) {
                body.append(line).append('\n')
            }
        }
        flush()
        return out
    }

    /** En yeni oyun en sonda tutulur. El girilmemiş oyun kaydedilmez. */
    fun add(list: List<FinishedGame>, g: Game, now: Long): List<FinishedGame> =
        if (g.rounds.isEmpty()) list else (list + FinishedGame(now, g)).takeLast(MAX_GAMES)

    fun remove(list: List<FinishedGame>, endedAt: Long): List<FinishedGame> =
        list.filterNot { it.endedAt == endedAt }

    /**
     * İsme göre (büyük/küçük harf farkı gözetmeden) toplar. Berabere biten oyunda
     * öndeki herkes kazanmış sayılır. Sıralama: galibiyet çok, sonra ortalama düşük.
     */
    fun stats(list: List<FinishedGame>): List<PlayerStat> {
        data class Acc(var name: String, var played: Int = 0, var wins: Int = 0, var sum: Long = 0)
        val map = LinkedHashMap<String, Acc>()
        list.forEach { f ->
            val totals = f.game.totals()
            val leaders = f.game.leaders()
            f.game.names.forEachIndexed { i, n ->
                val a = map.getOrPut(n.lowercase()) { Acc(n) }
                a.name = n // en son kullanılan yazımı göster
                a.played++
                if (i in leaders) a.wins++
                a.sum += totals[i]
            }
        }
        return map.values
            .map { PlayerStat(it.name, it.played, it.wins, it.sum.toDouble() / it.played) }
            .sortedWith(compareByDescending<PlayerStat> { it.wins }.thenBy { it.avgTotal })
    }
}
