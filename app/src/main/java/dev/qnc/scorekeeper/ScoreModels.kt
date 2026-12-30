package dev.qnc.scorekeeper

import androidx.compose.ui.graphics.Color

data class PlayerColorStyle(
    val name: String,
    val gradientStart: Color,
    val gradientEnd: Color,
    val accent: Color,
    val content: Color = Color(0xFFF8FAFC),
    val buttonContainer: Color = Color(0x2EFFFFFF),
)

/**
 * Refined jewel-tone card palette with rich depth and guaranteed crisp white text contrast.
 */
val PlayerColorPalette: List<PlayerColorStyle> = listOf(
    PlayerColorStyle(
        name = "Obsidian",
        gradientStart = Color(0xFF282F3D),
        gradientEnd = Color(0xFF1A1F29),
        accent = Color(0xFF94A3B8),
    ),
    PlayerColorStyle(
        name = "Amber",
        gradientStart = Color(0xFFC97D06),
        gradientEnd = Color(0xFF8C5103),
        accent = Color(0xFFFBBF24),
    ),
    PlayerColorStyle(
        name = "Sky",
        gradientStart = Color(0xFF0284C7),
        gradientEnd = Color(0xFF075985),
        accent = Color(0xFF38BDF8),
    ),
    PlayerColorStyle(
        name = "Emerald",
        gradientStart = Color(0xFF0B8A55),
        gradientEnd = Color(0xFF065A38),
        accent = Color(0xFF34D399),
    ),
    PlayerColorStyle(
        name = "Gold",
        gradientStart = Color(0xFFA18307),
        gradientEnd = Color(0xFF6B5604),
        accent = Color(0xFFFACC15),
    ),
    PlayerColorStyle(
        name = "Ocean",
        gradientStart = Color(0xFF1D5FBF),
        gradientEnd = Color(0xFF133C7D),
        accent = Color(0xFF60A5FA),
    ),
    PlayerColorStyle(
        name = "Crimson",
        gradientStart = Color(0xFFC1272D),
        gradientEnd = Color(0xFF83161C),
        accent = Color(0xFFF87171),
    ),
    PlayerColorStyle(
        name = "Violet",
        gradientStart = Color(0xFF7C3AED),
        gradientEnd = Color(0xFF4C1D95),
        accent = Color(0xFFA78BFA),
    ),
    PlayerColorStyle(
        name = "Teal",
        gradientStart = Color(0xFF0F766E),
        gradientEnd = Color(0xFF094B47),
        accent = Color(0xFF2DD4BF),
    ),
    PlayerColorStyle(
        name = "Tangerine",
        gradientStart = Color(0xFFD04A14),
        gradientEnd = Color(0xFF8E2D09),
        accent = Color(0xFFFB923C),
    ),
    PlayerColorStyle(
        name = "Rose",
        gradientStart = Color(0xFFBE185D),
        gradientEnd = Color(0xFF801040),
        accent = Color(0xFFF472B6),
    ),
    PlayerColorStyle(
        name = "Indigo",
        gradientStart = Color(0xFF4338CA),
        gradientEnd = Color(0xFF2A2382),
        accent = Color(0xFF818CF8),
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
    val edits: List<ScoreHistoryEntry>,
    val delta: Int,
    val totalAfterRound: Int,
    val scoredInRound: Boolean,
)

data class RoundSummary(
    val round: Int,
    val playerScores: List<PlayerRoundScore>,
)

fun formatEditToken(entry: ScoreHistoryEntry): String = when (entry.mode) {
    ScoreEntryMode.ADD -> "+${entry.inputValue}"
    ScoreEntryMode.SUBTRACT -> "−${entry.inputValue}"
    ScoreEntryMode.SET -> "=${entry.inputValue}"
}

fun formatEditChain(edits: List<ScoreHistoryEntry>, separator: String = " "): String =
    edits.joinToString(separator = separator) { formatEditToken(it) }

fun formatSignedDelta(delta: Int): String = when {
    delta > 0 -> "+$delta"
    delta < 0 -> "−${-delta}"
    else -> "+0"
}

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
 * Returns chronological edits for each player in the active [currentRound].
 */
fun currentRoundEditsByPlayer(state: ScoreBoardState): Map<String, List<ScoreHistoryEntry>> {
    return state.history
        .asReversed()
        .filter { it.round == state.currentRound }
        .groupBy { it.playerId }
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
 * Builds chronological round-by-round summaries (returned oldest round first: R1, R2, ..., RN)
 * showing each player's individual edits in that round, net delta, and running total after that round.
 */
fun buildChronologicalRoundSummaries(state: ScoreBoardState): List<RoundSummary> {
    if (state.history.isEmpty() && state.currentRound <= 1) return emptyList()

    val chronological = state.history.asReversed()
    val maxRound = maxOf(state.currentRound, chronological.maxOfOrNull { it.round } ?: 1)
    val rounds = (1..maxRound).toList()

    val knownPlayers = linkedMapOf<String, Pair<String, Int>>()
    for (p in state.players) {
        knownPlayers[p.id] = p.name to p.colorIndex
    }
    for (entry in chronological) {
        if (entry.playerId !in knownPlayers) {
            knownPlayers[entry.playerId] = entry.playerName to 0
        }
    }
    if (knownPlayers.isEmpty()) return emptyList()

    val runningTotals = mutableMapOf<String, Int>()
    for (id in knownPlayers.keys) {
        val firstEntry = chronological.firstOrNull { it.playerId == id }
        runningTotals[id] = firstEntry?.previousScore ?: 0
    }

    val summaries = mutableListOf<RoundSummary>()
    for (round in rounds) {
        val roundEntries = chronological.filter { it.round == round }
        val roundStartTotals = runningTotals.toMap()
        val editsByPlayer = roundEntries.groupBy { it.playerId }

        for (entry in roundEntries) {
            runningTotals[entry.playerId] = entry.newScore
        }

        val playerRows = knownPlayers.entries.map { (playerId, meta) ->
            val start = roundStartTotals[playerId] ?: 0
            val end = runningTotals[playerId] ?: start
            val playerEdits = editsByPlayer[playerId].orEmpty()
            PlayerRoundScore(
                playerId = playerId,
                playerName = meta.first,
                colorIndex = meta.second,
                edits = playerEdits,
                delta = end - start,
                totalAfterRound = end,
                scoredInRound = playerEdits.isNotEmpty(),
            )
        }
        summaries.add(RoundSummary(round = round, playerScores = playerRows))
    }

    return summaries
}
