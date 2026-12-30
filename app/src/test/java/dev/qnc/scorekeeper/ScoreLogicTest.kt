package dev.qnc.scorekeeper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScoreLogicTest {

    @Test
    fun computeNewScore_handlesAddSubtractAndSet() {
        assertEquals(24, computeNewScore(9, ScoreEntryMode.ADD, 15))
        assertEquals(-3, computeNewScore(9, ScoreEntryMode.SUBTRACT, 12))
        assertEquals(42, computeNewScore(9, ScoreEntryMode.SET, 42))
        assertEquals(-10, computeNewScore(9, ScoreEntryMode.SET, -10))
    }

    @Test
    fun parseScoreInput_validatesByMode() {
        assertEquals(25, parseScoreInput("25", ScoreEntryMode.ADD))
        assertEquals(12, parseScoreInput(" 12 ", ScoreEntryMode.SUBTRACT))
        assertEquals(-50, parseScoreInput("-50", ScoreEntryMode.SET))
        assertNull(parseScoreInput("", ScoreEntryMode.ADD))
        assertNull(parseScoreInput("-", ScoreEntryMode.SET))
        assertNull(parseScoreInput("abc", ScoreEntryMode.SET))
    }

    @Test
    fun findLeaderIds_handlesHighestLowestAndTies() {
        val players = listOf(
            Player("1", "Alice", 0),
            Player("2", "Bob", 9),
            Player("3", "Charlie", 0),
        )
        assertEquals(setOf("2"), findLeaderIds(players, highestWins = true))
        assertEquals(setOf("1", "3"), findLeaderIds(players, highestWins = false))

        val allTied = listOf(
            Player("1", "A", 0),
            Player("2", "B", 0),
        )
        assertEquals(emptySet<String>(), findLeaderIds(allTied, highestWins = true))
    }
}
