package dev.qnc.scorekeeper

import androidx.compose.ui.graphics.Color

data class PlayerColorStyle(
    val name: String,
    val container: Color,
    val content: Color,
    val buttonContainer: Color,
)

/**
 * Curated high-contrast card palette inspired by the reference screenshot.
 */
val PlayerColorPalette: List<PlayerColorStyle> = listOf(
    PlayerColorStyle(
        name = "Charcoal",
        container = Color(0xFF1D1F21),
        content = Color(0xFFF3F5F7),
        buttonContainer = Color(0x2BFFFFFF),
    ),
    PlayerColorStyle(
        name = "Amber",
        container = Color(0xFFD39200),
        content = Color(0xFF231A04),
        buttonContainer = Color(0x73FFF3D1),
    ),
    PlayerColorStyle(
        name = "Sky",
        container = Color(0xFF53A3D8),
        content = Color(0xFF0C2231),
        buttonContainer = Color(0x6CE2F3FF),
    ),
    PlayerColorStyle(
        name = "Emerald",
        container = Color(0xFF0A8B51),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Yellow",
        container = Color(0xFFCAC02B),
        content = Color(0xFF221F05),
        buttonContainer = Color(0x6EFFFBE0),
    ),
    PlayerColorStyle(
        name = "Ocean",
        container = Color(0xFF0064A1),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Crimson",
        container = Color(0xFFB81D1D),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Purple",
        container = Color(0xFF7B2CBF),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Teal",
        container = Color(0xFF0E8074),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Orange",
        container = Color(0xFFD85B17),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Rose",
        container = Color(0xFFC2255C),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
    PlayerColorStyle(
        name = "Indigo",
        container = Color(0xFF3B5BDB),
        content = Color(0xFFFFFFFF),
        buttonContainer = Color(0x38FFFFFF),
    ),
)

fun colorStyleForIndex(index: Int): PlayerColorStyle {
    val safeIndex = ((index % PlayerColorPalette.size) + PlayerColorPalette.size) % PlayerColorPalette.size
    return PlayerColorPalette[safeIndex]
}

enum class ScoreEntryMode {
    ADD,
    SUBTRACT,
    SET,
}

data class Player(
    val id: String,
    val name: String,
    val score: Int = 0,
    val colorIndex: Int = 0,
)

data class ScoreHistoryEntry(
    val id: String,
    val playerId: String,
    val playerName: String,
    val previousScore: Int,
    val newScore: Int,
    val mode: ScoreEntryMode,
    val inputValue: Int,
    val round: Int = 1,
    val timestampMs: Long,
)

data class ScoreBoardState(
    val players: List<Player>,
    val highestWins: Boolean = true,
    val currentRound: Int = 1,
    val history: List<ScoreHistoryEntry> = emptyList(),
)

data class PlayerRoundScore(
    val playerId: String,
    val playerName: String,
    val colorIndex: Int,
    val delta: Int,
    val totalAfterRound: Int,
    val scoredInRound: Boolean,
)

data class RoundSummary(
    val round: Int,
    val playerScores: List<PlayerRoundScore>,
)

/**
 * Pure calculation for applying a score entry to a player's current score.
 */
fun computeNewScore(currentScore: Int, mode: ScoreEntryMode, amount: Int): Int = when (mode) {
    ScoreEntryMode.ADD -> currentScore + amount
    ScoreEntryMode.SUBTRACT -> currentScore - amount
    ScoreEntryMode.SET -> amount
}

/**
 * Parses a numeric input string safely. Allows a leading '-' only in SET mode.
 */
fun parseScoreInput(raw: String, mode: ScoreEntryMode): Int? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed == "-") return null
    val parsed = trimmed.toIntOrNull() ?: return null
    return when (mode) {
        ScoreEntryMode.ADD, ScoreEntryMode.SUBTRACT -> if (parsed >= 0) parsed else -parsed
        ScoreEntryMode.SET -> parsed
    }
}

/**
 * Determines which round a new score entry for [playerId] should be recorded in.
 *
 * Keeps back-to-back edits for the same player in the same round, while automatically
 * advancing to the next round once you cycle back to a player who already scored in
 * [currentRound] after another player scored (or after every player in a 1-player game).
 */
fun resolveRoundForEntry(
    state: ScoreBoardState,
    playerId: String,
): Int {
    val currentRoundEntries = state.history.filter { it.round == state.currentRound }
    if (currentRoundEntries.isEmpty()) return state.currentRound

    val playerAlreadyScoredInRound = currentRoundEntries.any { it.playerId == playerId }
    if (!playerAlreadyScoredInRound) return state.currentRound

    if (state.players.size <= 1) return state.currentRound + 1

    // history is stored newest-first; if the most recent entry in this round was a different
    // player, cycling back to a player who already scored signals the start of the next round.
    val lastEntryInRound = currentRoundEntries.first()
    return if (lastEntryInRound.playerId != playerId) {
        state.currentRound + 1
    } else {
        state.currentRound
    }
}

/**
 * Computes 1st, 2nd, and 3rd place labels for players using competition ranking.
 *
 * Returns an empty map when fewer than 2 distinct scores exist (e.g. all tied at 0),
 * and suppresses noisy bottom-place tie badges when 3+ players are tied at the worst score.
 */
fun computeTopThreeRanks(
    players: List<Player>,
    highestWins: Boolean,
): Map<String, Int> {
    if (players.size < 2) return emptyMap()
    val distinctScores = players.map { it.score }.toSet()
    if (distinctScores.size <= 1) return emptyMap()

    val worstScore = if (highestWins) {
        players.minOf { it.score }
    } else {
        players.maxOf { it.score }
    }
    val worstTieCount = players.count { it.score == worstScore }

    val ranks = mutableMapOf<String, Int>()
    for (player in players) {
        val strictlyBetterCount = players.count { other ->
            if (highestWins) other.score > player.score else other.score < player.score
        }
        val rank = strictlyBetterCount + 1
        val isCrowdedBottomTie = player.score == worstScore && worstTieCount >= 3
        if (rank in 1..3 && !isCrowdedBottomTie) {
            ranks[player.id] = rank
        }
    }
    return ranks
}

fun rankLabel(rank: Int): String = when (rank) {
    1 -> "1st"
    2 -> "2nd"
    3 -> "3rd"
    else -> "${rank}th"
}

/**
 * Returns the IDs of players currently in 1st place.
 * Returns empty set if there are no players or all players share the exact same score.
 */
fun findLeaderIds(players: List<Player>, highestWins: Boolean): Set<String> {
    if (players.isEmpty()) return emptySet()
    if (players.size == 1) return setOf(players.first().id)

    val distinctScores = players.map { it.score }.toSet()
    if (distinctScores.size <= 1) return emptySet()

    val winningScore = if (highestWins) {
        players.maxOf { it.score }
    } else {
        players.minOf { it.score }
    }
    return players.filter { it.score == winningScore }.map { it.id }.toSet()
}

/**
 * Builds chronological round-by-round summaries (returned newest round first)
 * showing each player's net change during that round and running total after that round.
 */
fun buildRoundSummaries(state: ScoreBoardState): List<RoundSummary> {
    if (state.history.isEmpty()) return emptyList()

    // History is newest-first; process oldest-first to track accurate running totals.
    val chronological = state.history.asReversed()
    val rounds = chronological.map { it.round }.distinct().sorted()

    val knownPlayers = linkedMapOf<String, Pair<String, Int>>()
    for (p in state.players) {
        knownPlayers[p.id] = p.name to p.colorIndex
    }
    for (entry in chronological) {
        if (entry.playerId !in knownPlayers) {
            knownPlayers[entry.playerId] = entry.playerName to 0
        }
    }

    val runningTotals = mutableMapOf<String, Int>()
    for (id in knownPlayers.keys) {
        val firstEntry = chronological.firstOrNull { it.playerId == id }
        runningTotals[id] = firstEntry?.previousScore ?: 0
    }

    val summaries = mutableListOf<RoundSummary>()
    for (round in rounds) {
        val roundEntries = chronological.filter { it.round == round }
        val roundStartTotals = runningTotals.toMap()
        val scoredIds = mutableSetOf<String>()

        for (entry in roundEntries) {
            runningTotals[entry.playerId] = entry.newScore
            scoredIds.add(entry.playerId)
        }

        val playerRows = knownPlayers.entries.map { (playerId, meta) ->
            val start = roundStartTotals[playerId] ?: 0
            val end = runningTotals[playerId] ?: start
            PlayerRoundScore(
                playerId = playerId,
                playerName = meta.first,
                colorIndex = meta.second,
                delta = end - start,
                totalAfterRound = end,
                scoredInRound = playerId in scoredIds,
            )
        }
        summaries.add(RoundSummary(round = round, playerScores = playerRows))
    }

    return summaries.asReversed()
}
