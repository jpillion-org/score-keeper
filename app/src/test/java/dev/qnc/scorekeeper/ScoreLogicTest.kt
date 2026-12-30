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
        assertEquals(0, parseScoreInput("0", ScoreEntryMode.ADD))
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

        // When one player leads and 4 others are still at 0, only label 1st
        val oneScorer = listOf(
            Player("1", "Alice", 9),
            Player("2", "Bob", 0),
            Player("3", "Charlie", 0),
            Player("4", "Dave", 0),
            Player("5", "Eve", 0),
        )
        assertEquals(mapOf("1" to 1), computeTopThreeRanks(oneScorer, highestWins = true))

        // Two-way tie for 1st gives both 1st and next player 3rd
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
    fun resolveRoundForEntry_advancesWhenCyclingBackToPlayer() {
        val players = listOf(
            Player("1", "Alice", 10),
            Player("2", "Bob", 5),
            Player("3", "Charlie", 0),
        )
        val entryA = ScoreHistoryEntry("e1", "1", "Alice", 0, 10, ScoreEntryMode.ADD, 10, round = 1, timestampMs = 1L)
        val entryB = ScoreHistoryEntry("e2", "2", "Bob", 0, 5, ScoreEntryMode.ADD, 5, round = 1, timestampMs = 2L)

        // Back-to-back entry for Bob stays in Round 1
        val stateAfterB = ScoreBoardState(players, currentRound = 1, history = listOf(entryB, entryA))
        assertEquals(1, resolveRoundForEntry(stateAfterB, "2"))
        // Charlie hasn't scored yet in Round 1 -> stays in Round 1
        assertEquals(1, resolveRoundForEntry(stateAfterB, "3"))
        // Alice already scored and Bob scored since -> starts Round 2
        assertEquals(2, resolveRoundForEntry(stateAfterB, "1"))
    }

    @Test
    fun buildRoundSummaries_computesPerRoundDeltasAndRunningTotals() {
        val players = listOf(
            Player("1", "Alice", 25, colorIndex = 1),
            Player("2", "Bob", 12, colorIndex = 2),
        )
        val e1 = ScoreHistoryEntry("e1", "1", "Alice", 0, 10, ScoreEntryMode.ADD, 10, round = 1, timestampMs = 1L)
        val e2 = ScoreHistoryEntry("e2", "2", "Bob", 0, 7, ScoreEntryMode.ADD, 7, round = 1, timestampMs = 2L)
        val e3 = ScoreHistoryEntry("e3", "1", "Alice", 10, 25, ScoreEntryMode.ADD, 15, round = 2, timestampMs = 3L)
        val e4 = ScoreHistoryEntry("e4", "2", "Bob", 7, 12, ScoreEntryMode.ADD, 5, round = 2, timestampMs = 4L)

        val state = ScoreBoardState(players, currentRound = 2, history = listOf(e4, e3, e2, e1))
        val summaries = buildRoundSummaries(state)

        assertEquals(2, summaries.size)
        // Newest round first
        assertEquals(2, summaries[0].round)
        assertEquals(15, summaries[0].playerScores[0].delta)
        assertEquals(25, summaries[0].playerScores[0].totalAfterRound)
        assertEquals(5, summaries[0].playerScores[1].delta)
        assertEquals(12, summaries[0].playerScores[1].totalAfterRound)

        assertEquals(1, summaries[1].round)
        assertEquals(10, summaries[1].playerScores[0].delta)
        assertEquals(10, summaries[1].playerScores[0].totalAfterRound)
        assertEquals(7, summaries[1].playerScores[1].delta)
        assertEquals(7, summaries[1].playerScores[1].totalAfterRound)
    }
}
