package dev.qnc.scorekeeper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals(0, parseScoreInput("0", ScoreEntryMode.ADD))
        assertEquals(12, parseScoreInput(" 12 ", ScoreEntryMode.SUBTRACT))
        assertEquals(-50, parseScoreInput("-50", ScoreEntryMode.SET))
        assertNull(parseScoreInput("", ScoreEntryMode.ADD))
        assertNull(parseScoreInput("-", ScoreEntryMode.SET))
        assertNull(parseScoreInput("abc", ScoreEntryMode.SET))
    }

    @Test
    fun computeTopThreeRanks_handlesLeadersTiesAndBottomZeros() {
        val clearOrder = listOf(
            Player("1", "Alice", 25),
            Player("2", "Bob", 18),
            Player("3", "Charlie", 12),
            Player("4", "Dave", 5),
        )
        assertEquals(
            mapOf("1" to 1, "2" to 2, "3" to 3),
            computeTopThreeRanks(clearOrder, highestWins = true),
        )
        assertEquals(
            mapOf("4" to 1, "3" to 2, "2" to 3),
            computeTopThreeRanks(clearOrder, highestWins = false),
        )

        val oneScorer = listOf(
            Player("1", "Alice", 9),
            Player("2", "Bob", 0),
            Player("3", "Charlie", 0),
            Player("4", "Dave", 0),
            Player("5", "Eve", 0),
        )
        assertEquals(mapOf("1" to 1), computeTopThreeRanks(oneScorer, highestWins = true))

        val tiedFirst = listOf(
            Player("1", "Alice", 20),
            Player("2", "Bob", 20),
            Player("3", "Charlie", 10),
            Player("4", "Dave", 2),
        )
        assertEquals(
            mapOf("1" to 1, "2" to 1, "3" to 3),
            computeTopThreeRanks(tiedFirst, highestWins = true),
        )
    }

    @Test
    fun multiEditWithinExplicitRound_formatsEditChainAndNetDelta() {
        val players = listOf(
            Player("1", "Alice", 45, colorIndex = 1),
            Player("2", "Bob", 20, colorIndex = 2),
        )
        // Multiple edits for Alice in Round 1: +10, +50, -15 => net +45
        val e1 = ScoreHistoryEntry("e1", "1", "Alice", 0, 10, ScoreEntryMode.ADD, 10, round = 1, timestampMs = 1L)
        val e2 = ScoreHistoryEntry("e2", "1", "Alice", 10, 60, ScoreEntryMode.ADD, 50, round = 1, timestampMs = 2L)
        val e3 = ScoreHistoryEntry("e3", "1", "Alice", 60, 45, ScoreEntryMode.SUBTRACT, 15, round = 1, timestampMs = 3L)
        val e4 = ScoreHistoryEntry("e4", "2", "Bob", 0, 20, ScoreEntryMode.ADD, 20, round = 2, timestampMs = 4L)

        // History is stored newest-first
        val state = ScoreBoardState(players, currentRound = 2, history = listOf(e4, e3, e2, e1))

        val summaries = buildChronologicalRoundSummaries(state)
        assertEquals(2, summaries.size)

        val r1Alice = summaries[0].playerScores.first { it.playerId == "1" }
        assertEquals(45, r1Alice.delta)
        assertEquals(45, r1Alice.totalAfterRound)
        assertEquals("+10 +50 −15", formatEditChain(r1Alice.edits))
        assertEquals("+10+50−15", formatEditChain(r1Alice.edits, separator = ""))
        assertTrue(r1Alice.scoredInRound)

        val r2Alice = summaries[1].playerScores.first { it.playerId == "1" }
        assertEquals(0, r2Alice.delta)
        assertEquals(45, r2Alice.totalAfterRound)
        assertTrue(!r2Alice.scoredInRound)

        val r2Bob = summaries[1].playerScores.first { it.playerId == "2" }
        assertEquals(20, r2Bob.delta)
        assertEquals(20, r2Bob.totalAfterRound)
        assertEquals("+20", formatEditChain(r2Bob.edits))
    }
}
