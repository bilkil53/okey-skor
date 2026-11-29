package com.bilkil53.okeyskor

/** Oyun modu: bireysel (4 oyuncu) ya da eşli (2 takım). */
enum class Mode(val label: String, val sides: Int) {
    INDIVIDUAL("Bireysel", 4),
    PAIRS("Eşli", 2),
}

/** 101 hazır puanları. */
object Pts {
    const val PENALTY = 101
    const val FINISH = -101
    const val OKEY_FINISH = -202
    const val MAX_ABS = 9999
}

data class Round(val scores: List<Int>)

data class Game(
    val mode: Mode,
    val names: List<String>,
    val rounds: List<Round> = emptyList(),
) {
    init {
        require(names.size == mode.sides) { "İsim sayısı mod ile uyuşmuyor" }
        require(rounds.all { it.scores.size == names.size }) { "El puanı sayısı hatalı" }
    }

    fun totals(): List<Int> = names.indices.map { i -> rounds.sumOf { it.scores[i] } }

    /** En düşük toplam kazanır. El yoksa kimse lider değildir. */
    fun leaders(): List<Int> {
        if (rounds.isEmpty()) return emptyList()
        val t = totals()
        val best = t.min()
        return t.indices.filter { t[it] == best }
    }

    fun addRound(r: Round): Game {
        require(r.scores.size == names.size) { "El puanı sayısı hatalı" }
        return copy(rounds = rounds + r)
    }

    fun undo(): Game = copy(rounds = rounds.dropLast(1))

    fun removeRound(index: Int): Game =
        if (index in rounds.indices) copy(rounds = rounds.filterIndexed { i, _ -> i != index }) else this
}

/** Boş alan 0 sayılır. Sayı değilse ya da sınır dışıysa null döner. */
fun parseScore(text: String): Int? {
    val t = text.trim()
    if (t.isEmpty()) return 0
    val v = t.toIntOrNull() ?: return null
    return if (kotlin.math.abs(v) <= Pts.MAX_ABS) v else null
}

fun defaultNames(mode: Mode): List<String> =
    if (mode == Mode.PAIRS) listOf("Takım 1", "Takım 2") else List(4) { "Oyuncu ${it + 1}" }

/** Boş isimleri varsayılanla doldurur, tab/satır sonunu temizler. */
fun cleanNames(mode: Mode, raw: List<String>): List<String> {
    val d = defaultNames(mode)
    return d.indices.map { i ->
        val s = raw.getOrNull(i).orEmpty().replace(Regex("[\\t\\r\\n]"), " ").trim().take(20)
        s.ifEmpty { d[i] }
    }
}

/** Paylaşım metni: mod, el sayısı, toplamlar, önde olan. */
fun shareText(g: Game): String {
    val t = g.totals()
    val lines = mutableListOf("Okey 101 (${g.mode.label}) - ${g.rounds.size} el")
    g.names.forEachIndexed { i, n -> lines += "$n: ${t[i]}" }
    val lead = g.leaders()
    if (lead.isNotEmpty()) lines += "Önde: " + lead.joinToString(", ") { g.names[it] }
    return lines.joinToString("\n")
}
