package com.smashsus.gambitlab.data

import com.smashsus.gambitlab.core.AnalysisReport
import com.smashsus.gambitlab.core.GameRecord
import com.smashsus.gambitlab.core.MoveAnalysis
import com.smashsus.gambitlab.core.PuzzleProgress
import org.json.JSONArray
import org.json.JSONObject

/** JSON (de)serializers for everything stored on disk. Pure Android org.json. */
object JsonCodec {

    fun gameToJson(g: GameRecord): JSONObject = JSONObject().apply {
        put("id", g.id)
        put("source", g.source)
        put("url", g.url)
        put("white", g.white)
        put("black", g.black)
        put("whiteElo", g.whiteElo)
        put("blackElo", g.blackElo)
        put("result", g.result)
        put("date", g.date)
        put("timeControl", g.timeControl)
        put("timeClass", g.timeClass)
        put("eco", g.eco)
        put("opening", g.opening)
        put("event", g.event)
        put("movesSan", JSONArray(g.movesSan))
        put("rawPgn", g.rawPgn)
        put("addedAt", g.addedAt)
        put("analyzed", g.analyzed)
        if (g.startFen != null) put("startFen", g.startFen)
    }

    fun gameFromJson(o: JSONObject): GameRecord {
        val arr = o.optJSONArray("movesSan") ?: JSONArray()
        val moves = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) moves.add(arr.optString(i))
        return GameRecord(
            id = o.optString("id"),
            source = o.optString("source", "pgn"),
            url = o.optString("url", ""),
            white = o.optString("white", "White"),
            black = o.optString("black", "Black"),
            whiteElo = o.optInt("whiteElo", 0),
            blackElo = o.optInt("blackElo", 0),
            result = o.optString("result", "*"),
            date = o.optString("date", ""),
            timeControl = o.optString("timeControl", ""),
            timeClass = o.optString("timeClass", "rapid"),
            eco = o.optString("eco", ""),
            opening = o.optString("opening", "Unknown opening"),
            event = o.optString("event", ""),
            movesSan = moves,
            startFen = if (o.has("startFen") && !o.isNull("startFen")) o.optString("startFen") else null,
            rawPgn = o.optString("rawPgn", ""),
            addedAt = o.optLong("addedAt", 0L),
            analyzed = o.optBoolean("analyzed", false)
        )
    }

    fun moveAnalysisToJson(m: MoveAnalysis): JSONObject = JSONObject().apply {
        put("ply", m.ply)
        put("moveNumber", m.moveNumber)
        put("san", m.san)
        put("color", m.color)
        put("classification", m.classification)
        put("cpLoss", m.cpLoss)
        put("evalBefore", m.evalBefore)
        put("evalAfter", m.evalAfter)
        put("bestMoveSan", m.bestMoveSan)
        put("accuracy", m.accuracy)
        put("isMate", m.isMate)
    }

    fun moveAnalysisFromJson(o: JSONObject): MoveAnalysis = MoveAnalysis(
        ply = o.optInt("ply"),
        moveNumber = o.optInt("moveNumber"),
        san = o.optString("san"),
        color = o.optInt("color"),
        classification = o.optString("classification", "good"),
        cpLoss = o.optInt("cpLoss"),
        evalBefore = o.optInt("evalBefore"),
        evalAfter = o.optInt("evalAfter"),
        bestMoveSan = o.optString("bestMoveSan", ""),
        accuracy = o.optDouble("accuracy", 100.0),
        isMate = o.optBoolean("isMate", false)
    )

    private fun intListToJson(list: List<Int>): JSONArray = JSONArray().apply { list.forEach { put(it) } }
    private fun doubleListToJson(list: List<Double>): JSONArray = JSONArray().apply { list.forEach { put(it) } }
    private fun countMapToJson(map: Map<String, Int>): JSONObject = JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }

    fun reportToJson(r: AnalysisReport): JSONObject = JSONObject().apply {
        put("gameId", r.gameId)
        put("depth", r.depth)
        put("moveTimeMs", r.moveTimeMs)
        put("whiteAccuracy", r.whiteAccuracy)
        put("blackAccuracy", r.blackAccuracy)
        put("whiteAcpl", r.whiteAcpl)
        put("blackAcpl", r.blackAcpl)
        put("whiteCounts", countMapToJson(r.whiteCounts))
        put("blackCounts", countMapToJson(r.blackCounts))
        put("moves", JSONArray().apply { r.moves.forEach { put(moveAnalysisToJson(it)) } })
        put("evalGraph", intListToJson(r.evalGraph))
        put("whitePhaseAccuracy", doubleListToJson(r.whitePhaseAccuracy))
        put("blackPhaseAccuracy", doubleListToJson(r.blackPhaseAccuracy))
        put("openingName", r.openingName)
        put("createdAt", r.createdAt)
        put("summary", r.summary)
    }

    fun reportFromJson(o: JSONObject): AnalysisReport {
        val movesArr = o.optJSONArray("moves") ?: JSONArray()
        val moves = ArrayList<MoveAnalysis>(movesArr.length())
        for (i in 0 until movesArr.length()) {
            movesArr.optJSONObject(i)?.let { moves.add(moveAnalysisFromJson(it)) }
        }
        fun readInts(arr: JSONArray?): List<Int> {
            if (arr == null) return emptyList()
            val out = ArrayList<Int>(arr.length())
            for (i in 0 until arr.length()) out.add(arr.optInt(i))
            return out
        }
        fun readDoubles(arr: JSONArray?): List<Double> {
            if (arr == null) return emptyList()
            val out = ArrayList<Double>(arr.length())
            for (i in 0 until arr.length()) out.add(arr.optDouble(i, 0.0))
            return out
        }
        fun readCounts(jo: JSONObject?): Map<String, Int> {
            if (jo == null) return emptyMap()
            val out = LinkedHashMap<String, Int>()
            val keys = jo.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = jo.optInt(k)
            }
            return out
        }
        return AnalysisReport(
            gameId = o.optString("gameId"),
            depth = o.optInt("depth"),
            moveTimeMs = o.optLong("moveTimeMs"),
            whiteAccuracy = o.optDouble("whiteAccuracy", 0.0),
            blackAccuracy = o.optDouble("blackAccuracy", 0.0),
            whiteAcpl = o.optInt("whiteAcpl"),
            blackAcpl = o.optInt("blackAcpl"),
            whiteCounts = readCounts(o.optJSONObject("whiteCounts")),
            blackCounts = readCounts(o.optJSONObject("blackCounts")),
            moves = moves,
            evalGraph = readInts(o.optJSONArray("evalGraph")),
            whitePhaseAccuracy = readDoubles(o.optJSONArray("whitePhaseAccuracy")),
            blackPhaseAccuracy = readDoubles(o.optJSONArray("blackPhaseAccuracy")),
            openingName = o.optString("openingName", ""),
            createdAt = o.optLong("createdAt"),
            summary = o.optString("summary", "")
        )
    }

    fun puzzleProgressToJson(p: PuzzleProgress): JSONObject = JSONObject().apply {
        put("solved", JSONArray().apply { p.solved.forEach { put(it) } })
        put("attempted", p.attempted)
        put("solvedCount", p.solvedCount)
        put("currentStreak", p.currentStreak)
        put("bestStreak", p.bestStreak)
    }

    fun puzzleProgressFromJson(o: JSONObject): PuzzleProgress {
        val solved = LinkedHashSet<String>()
        val arr = o.optJSONArray("solved")
        if (arr != null) for (i in 0 until arr.length()) solved.add(arr.optString(i))
        return PuzzleProgress(
            solved = solved,
            attempted = o.optInt("attempted"),
            solvedCount = o.optInt("solvedCount"),
            currentStreak = o.optInt("currentStreak"),
            bestStreak = o.optInt("bestStreak")
        )
    }
}
