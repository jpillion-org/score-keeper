package dev.qnc.scorekeeper

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val PREFS_NAME = "score_keeper_prefs"
private const val KEY_STATE_JSON = "board_state_v1"
private const val STATE_FILE_NAME = "score_keeper_state_v2.json"
private const val STATE_TMP_NAME = "score_keeper_state_v2.json.tmp"
private const val MAX_HISTORY_ITEMS = 1000

/**
 * Durable local storage that persists game state atomically to internal storage (fsync + rename)
 * with a synchronous SharedPreferences backup so closing the app or rebooting never loses progress.
 */
class ScoreStorage(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val stateFile = File(appContext.filesDir, STATE_FILE_NAME)
    private val tempFile = File(appContext.filesDir, STATE_TMP_NAME)

    @Synchronized
    fun load(): ScoreBoardState {
        // Prefer atomic internal storage file, falling back to SharedPreferences (including v1.x data).
        val fileJson = runCatching {
            if (stateFile.exists() && stateFile.length() > 0L) stateFile.readText(Charsets.UTF_8) else null
        }.getOrNull()

        if (!fileJson.isNullOrBlank()) {
            val decoded = runCatching { decodeState(fileJson) }.getOrNull()
            if (decoded != null) return decoded
        }

        val prefsJson = prefs.getString(KEY_STATE_JSON, null)
        if (!prefsJson.isNullOrBlank()) {
            val decoded = runCatching { decodeState(prefsJson) }.getOrNull()
            if (decoded != null) {
                // Migrate immediately into atomic internal file storage.
                save(decoded)
                return decoded
            }
        }

        return defaultInitialState()
    }

    @Synchronized
    fun save(state: ScoreBoardState) {
        val json = encodeState(state)
        // 1. Atomic file write with fsync so sudden process kill or phone reboot cannot corrupt state.
        runCatching {
            FileOutputStream(tempFile).use { fos ->
                fos.write(json.toByteArray(Charsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }
            if (!tempFile.renameTo(stateFile)) {
                stateFile.writeText(json, Charsets.UTF_8)
                tempFile.delete()
            }
        }
        // 2. Synchronous SharedPreferences commit as secondary backup.
        prefs.edit().putString(KEY_STATE_JSON, json).commit()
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
