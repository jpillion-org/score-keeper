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
    val timestampMs: Long,
)

data class ScoreBoardState(
    val players: List<Player>,
    val highestWins: Boolean = true,
    val history: List<ScoreHistoryEntry> = emptyList(),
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
 * Returns the IDs of players currently in the lead.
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
