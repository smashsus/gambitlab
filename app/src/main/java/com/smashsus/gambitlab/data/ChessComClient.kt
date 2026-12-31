package com.smashsus.gambitlab.data

import com.smashsus.gambitlab.core.GameRecord
import com.smashsus.gambitlab.core.Pgn
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ChessComException(message: String) : Exception(message)

/**
 * Pulls public games for a Chess.com account from the public read-only API:
 *   GET https://api.chess.com/pub/player/{user}/games/archives
 *   GET <archive url>  ->  { "games": [ { "pgn": "...", "url": "...", "time_class": "..." } ] }
 */
class ChessComClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "GambitLab/1.0 (Android; open-source chess study app)")
            .header("Accept", "application/json")
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        404 -> "Account not found on Chess.com"
                        429 -> "Chess.com rate limit hit — wait a bit and try again"
                        else -> "Chess.com returned HTTP ${resp.code}"
                    }
                    throw ChessComException(hint)
                }
                return resp.body?.string() ?: throw ChessComException("Empty response from Chess.com")
            }
        } catch (e: ChessComException) {
            throw e
        } catch (e: Exception) {
            throw ChessComException("Network error: ${e.message ?: "could not reach Chess.com"}")
        }
    }

    fun fetchArchives(username: String): List<String> {
        val clean = username.trim().lowercase()
        if (clean.isBlank()) throw ChessComException("Enter a Chess.com username")
        val json = JSONObject(get("https://api.chess.com/pub/player/$clean/games/archives"))
        val arr = json.optJSONArray("archives") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val u = arr.optString(i)
            if (u.isNotBlank()) out.add(u)
        }
        return out
    }

    data class ImportResult(
        val records: List<GameRecord>,
        val archivesFetched: Int,
        val skipped: Int,
        val message: String = ""
    )

    /**
     * Fetch the most recent [monthsBack] monthly archives (newest first) and parse their games.
     * PGNs that fail standard-chess replay (variants, Chess960, corrupt) are skipped and counted.
     */
    fun importPlayerGames(
        username: String,
        monthsBack: Int = 6,
        maxGames: Int = 150,
        onProgress: (String) -> Unit = {}
    ): ImportResult {
        val archives = fetchArchives(username)
        if (archives.isEmpty()) throw ChessComException("No public games found for \"$username\"")
        val selected = archives.takeLast(monthsBack.coerceAtLeast(1))
        val records = ArrayList<GameRecord>()
        var fetched = 0
        var skipped = 0
        for (url in selected.reversed()) {
            if (records.size >= maxGames) break
            onProgress("Fetching ${url.substringAfterLast("/games/")} …")
            val body = try {
                JSONObject(get(url))
            } catch (e: ChessComException) {
                skipped++
                continue
            }
            val games = body.optJSONArray("games") ?: continue
            fetched++
            for (i in 0 until games.length()) {
                if (records.size >= maxGames) break
                val g = games.optJSONObject(i) ?: continue
                val pgn = g.optString("pgn", "")
                if (pgn.isBlank()) { skipped++; continue }
                val first = Pgn.parse(pgn).firstOrNull()
                if (first == null) { skipped++; continue }
                val rec = Pgn.toRecord(first, "chess.com", g.optString("url", ""))
                if (rec == null) { skipped++; continue }
                val tcClass = g.optString("time_class", "").lowercase()
                val finalRec = if (tcClass.isNotBlank()) rec.copy(timeClass = tcClass) else rec
                if (records.none { it.id == finalRec.id }) records.add(finalRec)
            }
        }
        val msg = if (records.isEmpty()) "No standard-format games could be imported (all variants or empty archives)." else ""
        return ImportResult(records, fetched, skipped, msg)
    }
}

/**
 * Pulls public games for a Lichess account through the public export API:
 *   GET https://lichess.org/api/games/user/{user}?max=N  (Accept: application/x-chess-pgn)
 * The response is a concatenated PGN stream; variants are skipped during record building.
 */
class LichessClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(70, TimeUnit.SECONDS)
        .build()

    fun importPlayerGames(
        username: String,
        maxGames: Int = 50,
        onProgress: (String) -> Unit = {}
    ): ChessComClient.ImportResult {
        val clean = username.trim().lowercase()
        if (clean.isBlank()) throw ChessComException("Enter a Lichess username")
        val count = maxGames.coerceIn(1, 200)
        val url = "https://lichess.org/api/games/user/$clean?max=$count&opening=true&clocks=false&evals=false&pgnInJson=false"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "GambitLab/1.0 (Android; open-source chess study app)")
            .header("Accept", "application/x-chess-pgn")
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        404 -> "Account not found on Lichess"
                        429 -> "Lichess rate limit hit — wait a bit and try again"
                        else -> "Lichess returned HTTP ${resp.code}"
                    }
                    throw ChessComException(hint)
                }
                onProgress("Parsing Lichess games…")
                val body = resp.body?.string() ?: ""
                val parsed = Pgn.parse(body)
                val records = ArrayList<GameRecord>()
                var skipped = 0
                for (g in parsed) {
                    val rec = Pgn.toRecord(g, "lichess")
                    if (rec == null) {
                        skipped++
                        continue
                    }
                    if (records.none { it.id == rec.id }) records.add(rec)
                }
                val msg = when {
                    parsed.isEmpty() -> "No public games found for \"$username\" on Lichess."
                    records.isEmpty() -> "No standard-format games could be imported from Lichess (variants only or private account)."
                    else -> ""
                }
                return ChessComClient.ImportResult(records, 1, skipped, msg)
            }
        } catch (e: ChessComException) {
            throw e
        } catch (e: Exception) {
            throw ChessComException("Network error: ${e.message ?: "could not reach Lichess"}")
        }
    }
}
