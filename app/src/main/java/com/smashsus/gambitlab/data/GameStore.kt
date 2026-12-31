package com.smashsus.gambitlab.data

import android.content.Context
import com.smashsus.gambitlab.core.AnalysisReport
import com.smashsus.gambitlab.core.GameRecord
import com.smashsus.gambitlab.core.PuzzleProgress
import com.smashsus.gambitlab.core.QueueState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AppSettings(
    val username: String = "",
    val analysisMs: Long = 350,
    val theme: String = "dark",      // "dark" | "light"
    val boardTheme: Int = 0,         // index into board palettes
    val blindfold: Boolean = false,  // hide pieces during bot games
    val sound: Boolean = false,
    val autoAnalyzeOnImport: Boolean = true
)

data class AppState(
    val loaded: Boolean = false,
    val games: List<GameRecord> = emptyList(),
    val reports: Map<String, AnalysisReport> = emptyMap(),
    val queue: List<String> = emptyList(),
    val progress: QueueState = QueueState(),
    val settings: AppSettings = AppSettings(),
    val puzzles: PuzzleProgress = PuzzleProgress()
) {
    fun game(id: String): GameRecord? = games.firstOrNull { it.id == id }
    fun report(id: String): AnalysisReport? = reports[id]
}

/** Single source of truth. Persists to JSON files in the app's private storage. */
class GameStore(context: Context) {
    private val dir: File = context.filesDir
    private val gamesFile = File(dir, "games.json")
    private val reportsFile = File(dir, "reports.json")
    private val settingsFile = File(dir, "settings.json")
    private val queueFile = File(dir, "queue.json")
    private val puzzlesFile = File(dir, "puzzles.json")

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()
    private val lock = Any()

    init {
        load()
    }

    private fun load() {
        try {
            val games = ArrayList<GameRecord>()
            if (gamesFile.exists()) {
                val arr = JSONArray(gamesFile.readText())
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { games.add(JsonCodec.gameFromJson(it)) }
                }
            }
            val reports = HashMap<String, AnalysisReport>()
            if (reportsFile.exists()) {
                val obj = JSONObject(reportsFile.readText())
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    obj.optJSONObject(k)?.let { reports[k] = JsonCodec.reportFromJson(it) }
                }
            }
            val queue = ArrayList<String>()
            if (queueFile.exists()) {
                val arr = JSONArray(queueFile.readText())
                for (i in 0 until arr.length()) queue.add(arr.optString(i))
            }
            var settings = AppSettings()
            if (settingsFile.exists()) {
                val o = JSONObject(settingsFile.readText())
                settings = AppSettings(
                    username = o.optString("username", ""),
                    analysisMs = o.optLong("analysisMs", 350),
                    theme = o.optString("theme", "dark"),
                    boardTheme = o.optInt("boardTheme", 0),
                    blindfold = o.optBoolean("blindfold", false),
                    sound = o.optBoolean("sound", false),
                    autoAnalyzeOnImport = o.optBoolean("autoAnalyzeOnImport", true)
                )
            }
            var puzzles = PuzzleProgress()
            if (puzzlesFile.exists()) {
                puzzles = JsonCodec.puzzleProgressFromJson(JSONObject(puzzlesFile.readText()))
            }
            _state.value = AppState(
                loaded = true,
                games = games,
                reports = reports,
                queue = queue,
                settings = settings,
                puzzles = puzzles
            )
        } catch (e: Exception) {
            _state.value = AppState(loaded = true)
        }
    }

    private fun writeGames(games: List<GameRecord>) {
        try {
            val arr = JSONArray()
            for (g in games) arr.put(JsonCodec.gameToJson(g))
            gamesFile.writeText(arr.toString())
        } catch (_: Exception) {
        }
    }

    private fun writeReports(reports: Map<String, AnalysisReport>) {
        try {
            val obj = JSONObject()
            for ((k, v) in reports) obj.put(k, JsonCodec.reportToJson(v))
            reportsFile.writeText(obj.toString())
        } catch (_: Exception) {
        }
    }

    private fun writeQueue(queue: List<String>) {
        try {
            queueFile.writeText(JSONArray(queue).toString())
        } catch (_: Exception) {
        }
    }

    private fun writeSettings(settings: AppSettings) {
        try {
            val o = JSONObject().apply {
                put("username", settings.username)
                put("analysisMs", settings.analysisMs)
                put("theme", settings.theme)
                put("boardTheme", settings.boardTheme)
                put("blindfold", settings.blindfold)
                put("sound", settings.sound)
                put("autoAnalyzeOnImport", settings.autoAnalyzeOnImport)
            }
            settingsFile.writeText(o.toString())
        } catch (_: Exception) {
        }
    }

    private fun writePuzzles(p: PuzzleProgress) {
        try {
            puzzlesFile.writeText(JsonCodec.puzzleProgressToJson(p).toString())
        } catch (_: Exception) {
        }
    }

    /** Adds new games, skipping duplicates by id. Returns how many were added. */
    fun addGames(records: List<GameRecord>): Int {
        var added = 0
        synchronized(lock) {
            val current = _state.value
            val existing = current.games.map { it.id }.toSet()
            val fresh = ArrayList<GameRecord>()
            for (r in records) {
                if (r.id !in existing) {
                    val analyzed = current.reports.containsKey(r.id)
                    fresh.add(r.copy(analyzed = analyzed))
                }
            }
            added = fresh.size
            if (added > 0) {
                val merged = fresh + current.games
                _state.value = current.copy(games = merged)
                writeGames(merged)
            }
        }
        return added
    }

    fun deleteGame(id: String) {
        synchronized(lock) {
            val current = _state.value
            val games = current.games.filter { it.id != id }
            val reports = current.reports.filterKeys { it != id }
            val queue = current.queue.filter { it != id }
            _state.value = current.copy(games = games, reports = reports, queue = queue)
            writeGames(games)
            writeReports(reports)
            writeQueue(queue)
        }
    }

    fun clearGames() {
        synchronized(lock) {
            val current = _state.value
            _state.value = current.copy(games = emptyList(), reports = emptyMap(), queue = emptyList())
            writeGames(emptyList())
            writeReports(emptyMap())
            writeQueue(emptyList())
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        synchronized(lock) {
            val updated = transform(_state.value.settings)
            _state.update { it.copy(settings = updated) }
            writeSettings(updated)
        }
    }

    /** Append ids to the background analysis queue (duplicates skipped). */
    fun enqueueGames(ids: List<String>) {
        synchronized(lock) {
            val current = _state.value
            val queue = (current.queue + ids).distinct()
            _state.value = current.copy(queue = queue)
            writeQueue(queue)
        }
    }

    fun dequeue(id: String) {
        synchronized(lock) {
            val current = _state.value
            val queue = current.queue.filter { it != id }
            _state.value = current.copy(queue = queue)
            writeQueue(queue)
        }
    }

    fun clearQueue() {
        synchronized(lock) {
            val current = _state.value
            _state.value = current.copy(queue = emptyList(), progress = QueueState())
            writeQueue(emptyList())
        }
    }

    /** Persist a finished report, mark the game analyzed and remove it from the queue. */
    fun saveReport(report: AnalysisReport) {
        synchronized(lock) {
            val current = _state.value
            val reports = current.reports + (report.gameId to report)
            val games = current.games.map { if (it.id == report.gameId) it.copy(analyzed = true) else it }
            val queue = current.queue.filter { it != report.gameId }
            _state.value = current.copy(reports = reports, games = games, queue = queue)
            writeReports(reports)
            writeGames(games)
            writeQueue(queue)
        }
    }

    fun saveProgress(progress: QueueState) {
        _state.update { it.copy(progress = progress) }
    }

    fun recordPuzzle(puzzleId: String, solved: Boolean) {
        synchronized(lock) {
            val current = _state.value
            val p = current.puzzles
            val newSolved = if (solved && puzzleId !in p.solved) p.solved + puzzleId else p.solved
            val streak = if (solved) p.currentStreak + 1 else 0
            val updated = PuzzleProgress(
                solved = newSolved,
                attempted = p.attempted + 1,
                solvedCount = if (solved) p.solvedCount + 1 else p.solvedCount,
                currentStreak = streak,
                bestStreak = maxOf(p.bestStreak, streak)
            )
            _state.update { it.copy(puzzles = updated) }
            writePuzzles(updated)
        }
    }

    fun resetPuzzles() {
        synchronized(lock) {
            _state.update { it.copy(puzzles = PuzzleProgress()) }
            writePuzzles(PuzzleProgress())
        }
    }
}

/** Tiny service locator; initialized once from the Application class. */
object AppGraph {
    lateinit var store: GameStore
        private set

    fun init(context: Context) {
        if (!::store.isInitialized) {
            store = GameStore(context.applicationContext)
        }
    }
}
