package com.bilkil53.okeyskor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {
    private fun indiv() = Game(Mode.INDIVIDUAL, defaultNames(Mode.INDIVIDUAL))
    private fun pairs() = Game(Mode.PAIRS, defaultNames(Mode.PAIRS))

    @Test fun totalsAndLeaderIndividual() {
        val g = indiv()
            .addRound(Round(listOf(-101, 0, 101, 40)))
            .addRound(Round(listOf(30, -202, 0, 55)))
        assertEquals(listOf(-71, -202, 101, 95), g.totals())
        assertEquals(listOf(1), g.leaders())
    }

    @Test fun pairsTwoSides() {
        val g = pairs().addRound(Round(listOf(-101, 60))).addRound(Round(listOf(101, 0)))
        assertEquals(listOf(0, 60), g.totals())
        assertEquals(listOf(0), g.leaders())
    }

    @Test fun tieReturnsAllLeaders() {
        val g = pairs().addRound(Round(listOf(10, 10)))
        assertEquals(listOf(0, 1), g.leaders())
    }

    @Test fun noRoundsNoLeader() {
        assertTrue(indiv().leaders().isEmpty())
        assertEquals(listOf(0, 0, 0, 0), indiv().totals())
    }

    @Test fun undoAndRemove() {
        val g = pairs().addRound(Round(listOf(1, 2))).addRound(Round(listOf(3, 4)))
        assertEquals(listOf(1, 2), g.undo().totals())
        assertEquals(listOf(3, 4), g.removeRound(0).totals())
        assertEquals(g, g.removeRound(5))
        assertTrue(pairs().undo().rounds.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun wrongRoundSizeRejected() {
        pairs().addRound(Round(listOf(1, 2, 3)))
    }

    @Test fun parseScoreRules() {
        assertEquals(0, parseScore(""))
        assertEquals(0, parseScore("  "))
        assertEquals(-101, parseScore("-101"))
        assertEquals(45, parseScore(" 45 "))
        assertNull(parseScore("abc"))
        assertNull(parseScore("-"))
        assertNull(parseScore("10000"))
        assertNull(parseScore("99999999999"))
    }

    @Test fun cleanNamesFillsDefaults() {
        assertEquals(listOf("Ali", "Takım 2"), cleanNames(Mode.PAIRS, listOf(" Ali ", "")))
        assertEquals(listOf("A B", "Takım 2"), cleanNames(Mode.PAIRS, listOf("A\tB", "  ")))
        assertEquals(20, cleanNames(Mode.PAIRS, listOf("x".repeat(50), "y"))[0].length)
    }

    @Test fun shareTextFormat() {
        val g = pairs().addRound(Round(listOf(-101, 60))).addRound(Round(listOf(61, 2)))
        assertEquals("Okey 101 (Eşli) - 2 el\nTakım 1: -40\nTakım 2: 62\nÖnde: Takım 1", shareText(g))
        assertEquals("Okey 101 (Eşli) - 0 el\nTakım 1: 0\nTakım 2: 0", shareText(pairs()))
    }

    @Test fun cleanPlayersRules() {
        assertTrue(cleanPlayers(Mode.PAIRS, listOf("", " ", "", "")).isEmpty())
        assertTrue(cleanPlayers(Mode.INDIVIDUAL, listOf("Ali", "Veli", "Can", "Deniz")).isEmpty())
        assertEquals(
            listOf(listOf("Ali", "Oyuncu 2"), listOf("Oyuncu 3", "D E")),
            cleanPlayers(Mode.PAIRS, listOf(" Ali ", "", "", "D\tE")),
        )
    }

    @Test fun shareTextWithPlayers() {
        val g = Game(Mode.PAIRS, listOf("Biz", "Onlar"), players = listOf(listOf("Ali", "Veli"), listOf("Can", "Deniz")))
            .addRound(Round(listOf(-101, 60)))
        assertEquals("Okey 101 (Eşli) - 1 el\nBiz (Ali & Veli): -101\nOnlar (Can & Deniz): 60\nÖnde: Biz", shareText(g))
    }

    @Test fun stepScoreAddsAndClamps() {
        assertEquals("50", stepScore("", 50))
        assertEquals("-50", stepScore("", -50))
        assertEquals("150", stepScore("100", 50))
        assertEquals("0", stepScore("50", -50))
        assertEquals("50", stepScore("abc", 50))
        assertEquals("9999", stepScore("9990", 50))
    }
}
