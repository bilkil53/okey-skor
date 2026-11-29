package com.bilkil53.okeyskor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTest {
    private val g1 = Game(Mode.INDIVIDUAL, listOf("Ali", "Ayşe", "Can", "Deniz"))
        .addRound(Round(listOf(-101, 0, 101, 40)))
    private val g2 = Game(Mode.PAIRS, listOf("A", "B")).addRound(Round(listOf(10, 10)))

    @Test fun roundTrip() {
        val list = listOf(FinishedGame(1000L, g1), FinishedGame(2000L, g2))
        assertEquals(list, History.decode(History.encode(list)))
    }

    @Test fun roundTripWithPairPlayers() {
        val g = Game(Mode.PAIRS, listOf("A", "B"), players = listOf(listOf("Ali", "Veli"), listOf("Can", "Ece")))
            .addRound(Round(listOf(-101, 50)))
        val list = listOf(FinishedGame(7L, g), FinishedGame(8L, g2))
        assertEquals(list, History.decode(History.encode(list)))
    }

    @Test fun emptyAndBad() {
        assertTrue(History.decode(null).isEmpty())
        assertTrue(History.decode("").isEmpty())
        // Bozuk kayıt atlanır, sağlam olan kalır.
        val text = "@1\nYANLIS\nA\tB\n" + History.encode(listOf(FinishedGame(5L, g2)))
        assertEquals(listOf(FinishedGame(5L, g2)), History.decode(text))
    }

    @Test fun addSkipsEmptyGameAndCaps() {
        val empty = Game(Mode.PAIRS, listOf("A", "B"))
        assertTrue(History.add(emptyList(), empty, 1L).isEmpty())
        var list = emptyList<FinishedGame>()
        for (i in 1..(History.MAX_GAMES + 5)) list = History.add(list, g2, i.toLong())
        assertEquals(History.MAX_GAMES, list.size)
        assertEquals(6L, list.first().endedAt)
    }

    @Test fun remove() {
        val list = listOf(FinishedGame(1L, g1), FinishedGame(2L, g2))
        assertEquals(listOf(FinishedGame(2L, g2)), History.remove(list, 1L))
    }

    @Test fun statsWinsAndAverage() {
        val g3 = Game(Mode.INDIVIDUAL, listOf("ali", "Ayşe", "Can", "Deniz"))
            .addRound(Round(listOf(50, -101, 0, 0)))
        val s = History.stats(listOf(FinishedGame(1L, g1), FinishedGame(2L, g3), FinishedGame(3L, g2)))
        val ali = s.first { it.name.lowercase() == "ali" }
        assertEquals(2, ali.played)
        assertEquals(1, ali.wins)
        assertEquals(-25.5, ali.avgTotal, 0.001)
        assertEquals("ali", ali.name) // son yazım
        // Beraberlikte iki taraf da kazanmış sayılır.
        assertEquals(1, s.first { it.name == "A" }.wins)
        assertEquals(1, s.first { it.name == "B" }.wins)
        // Sıra: galibiyet çok olan önce, eşitse ortalaması düşük olan.
        assertEquals("Ayşe", s[0].name)
    }
}
