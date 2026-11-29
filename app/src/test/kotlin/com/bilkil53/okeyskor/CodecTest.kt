package com.bilkil53.okeyskor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CodecTest {
    @Test fun roundTrip() {
        val g = Game(Mode.INDIVIDUAL, listOf("Ali", "Ayşe", "Can", "Deniz"))
            .addRound(Round(listOf(-101, 0, 101, 40)))
            .addRound(Round(listOf(30, -202, 0, 55)))
        assertEquals(g, Codec.decode(Codec.encode(g)))
    }

    @Test fun roundTripNoRounds() {
        val g = Game(Mode.PAIRS, listOf("A", "B"))
        assertEquals(g, Codec.decode(Codec.encode(g)))
    }

    @Test fun roundTripWithPlayers() {
        val g = Game(Mode.PAIRS, listOf("Biz", "Onlar"), players = listOf(listOf("Ali", "Veli"), listOf("Can", "Deniz")))
            .addRound(Round(listOf(-101, 60)))
        assertEquals(g, Codec.decode(Codec.encode(g)))
    }

    @Test fun oldFormatWithoutPlayersStillLoads() {
        val g = Codec.decode("PAIRS\nA\tB\n1,2\n")
        assertEquals(Game(Mode.PAIRS, listOf("A", "B"), listOf(Round(listOf(1, 2)))), g)
    }

    @Test fun badDataReturnsNull() {
        assertNull(Codec.decode(null))
        assertNull(Codec.decode(""))
        assertNull(Codec.decode("YANLIS\nA\tB"))
        assertNull(Codec.decode("PAIRS\nA\tB\n1,x"))
        assertNull(Codec.decode("PAIRS\nA\tB\n1,2,3"))
        assertNull(Codec.decode("PAIRS\nA"))
        assertNull(Codec.decode("PAIRS"))
        assertNull(Codec.decode("PAIRS\nA\tB\nP:x\ty\tz"))
        assertNull(Codec.decode("INDIVIDUAL\nA\tB\tC\tD\nP:a\tb\tc\td"))
    }
}
