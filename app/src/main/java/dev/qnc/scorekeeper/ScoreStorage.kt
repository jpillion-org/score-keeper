package dev.qnc.scorekeeper

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val PREFS_NAME = "score_keeper_prefs"
private const val KEY_STATE_JSON = "board_state_v1"
private const val MAX_HISTORY_ITEMS = 300

class ScoreStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): ScoreBoardState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return defaultInitialState()
        return runCatching { decodeState(raw) }.getOrElse { defaultInitialState() }
    }

    fun save(state: ScoreBoardState) {
        val json = encodeState(state)
        prefs.edit().putString(KEY_STATE_JSON, json).apply()
    }

    private fun defaultInitialState(): ScoreBoardState = ScoreBoardState(
        players = listOf(
            Player(id = UUID.randomUUID().toString(), name = "Player 1", score = 0, colorIndex = 2),
            Player(id = UUID.randomUUID().toString(), name = "Player 2", score = 0, colorIndex = 3),
        ),
        highestWins = true,
        currentRound = 1,
        history = emptyList(),
    )

    private fun encodeState(state: ScoreBoardState): String {
        val root = JSONObject()
        root.put("highestWins", state.highestWins)
        root.put("currentRound", state.currentRound)

        val playersArr = JSONArray()
        for (p in state.players) {
            playersArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("score", p.score)
                    put("colorIndex", p.colorIndex)
                },
            )
        }
        root.put("players", playersArr)

        val historyArr = JSONArray()
        for (h in state.history.take(MAX_HISTORY_ITEMS)) {
            historyArr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("playerId", h.playerId)
                    put("playerName", h.playerName)
                    put("previousScore", h.previousScore)
                    put("newScore", h.newScore)
                    put("mode", h.mode.name)
                    put("inputValue", h.inputValue)
                    put("round", h.round)
                    put("timestampMs", h.timestampMs)
                },
            )
        }
        root.put("history", historyArr)
        return root.toString()
    }

    private fun decodeState(raw: String): ScoreBoardState {
        val root = JSONObject(raw)
        val highestWins = root.optBoolean("highestWins", true)
        val currentRound = root.optInt("currentRound", 1).coerceAtLeast(1)

        val players = mutableListOf<Player>()
        val playersArr = root.optJSONArray("players")
        if (playersArr != null) {
            for (i in 0 until playersArr.length()) {
                val obj = playersArr.optJSONObject(i) ?: continue
                players.add(
                    Player(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.optString("name", "Player ${i + 1}"),
                        score = obj.optInt("score", 0),
                        colorIndex = obj.optInt("colorIndex", i % PlayerColorPalette.size),
                    ),
                )
            }
        }

        val history = mutableListOf<ScoreHistoryEntry>()
        val historyArr = root.optJSONArray("history")
        if (historyArr != null) {
            for (i in 0 until historyArr.length()) {
                val obj = historyArr.optJSONObject(i) ?: continue
                val modeName = obj.optString("mode", ScoreEntryMode.ADD.name)
                val mode = runCatching { ScoreEntryMode.valueOf(modeName) }.getOrDefault(ScoreEntryMode.ADD)
                history.add(
                    ScoreHistoryEntry(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        playerId = obj.optString("playerId", ""),
                        playerName = obj.optString("playerName", ""),
                        previousScore = obj.optInt("previousScore", 0),
                        newScore = obj.optInt("newScore", 0),
                        mode = mode,
                        inputValue = obj.optInt("inputValue", 0),
                        round = obj.optInt("round", 1).coerceAtLeast(1),
                        timestampMs = obj.optLong("timestampMs", 0L),
                    ),
                )
            }
        }

        val effectiveRound = maxOf(currentRound, history.maxOfOrNull { it.round } ?: 1)

        return ScoreBoardState(
            players = players,
            highestWins = highestWins,
            currentRound = effectiveRound,
            history = history,
        )
    }
}
