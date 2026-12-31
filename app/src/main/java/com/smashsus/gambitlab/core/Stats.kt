package com.smashsus.gambitlab.core

import kotlin.math.roundToInt

data class LabelStats(
    val label: String,
    val games: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int
) {
    val scorePct: Double get() = if (games == 0) 0.0 else (wins + 0.5 * draws) / games * 100.0
    val winPct: Double get() = if (games == 0) 0.0 else wins * 100.0 / games
}

data class ColorStats(
    val games: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val avgOpponentElo: Int = 0
) {
    val scorePct: Double get() = if (games == 0) 0.0 else (wins + 0.5 * draws) / games * 100.0
}

data class RatingPoint(val date: String, val rating: Int, val timeClass: String)

data class StatsSummary(
    val totalGames: Int = 0,
    val includedGames: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val scorePct: Double = 0.0,
    val asWhite: ColorStats = ColorStats(),
    val asBlack: ColorStats = ColorStats(),
    val byTimeClass: List<LabelStats> = emptyList(),
    val byOpening: List<LabelStats> = emptyList(),
    val recent: List<GameRecord> = emptyList(),
    val analyzedGames: Int = 0,
    val avgAccuracy: Double = 0.0,
    val avgWhiteAccuracy: Double = 0.0,
    val avgBlackAccuracy: Double = 0.0,
    val avgAcpl: Int = 0,
    val totalBlunders: Int = 0,
    val totalMistakes: Int = 0,
    val totalInaccuracies: Int = 0,
    val ratingHistory: List<RatingPoint> = emptyList(),
    val bestGameId: String? = null,
    val bestAccuracy: Double = 0.0,
    val worstGameId: String? = null,
    val worstAccuracy: Double = 100.0
)

/** Every number the stats screen shows is computed here from stored games and reports. */
object StatsCalculator {

    fun userColor(game: GameRecord, username: String): Int {
        val u = username.trim().lowercase()
        if (u.isEmpty()) return WHITE
        val w = game.white.trim().lowercase()
        val b = game.black.trim().lowercase()
        return when {
            w == u -> WHITE
            b == u -> BLACK
            else -> -1
        }
    }

    /** 1 = win, 0.5 = draw, 0 = loss, -1 = unknown/not a participant. */
    fun scoreFor(game: GameRecord, color: Int): Double {
        if (color < 0) return -1.0
        return when (game.result) {
            "1-0" -> if (color == WHITE) 1.0 else 0.0
            "0-1" -> if (color == BLACK) 1.0 else 0.0
            "1/2-1/2" -> 0.5
            else -> -1.0
        }
    }

    fun compute(
        games: List<GameRecord>,
        reports: Map<String, AnalysisReport>,
        username: String
    ): StatsSummary {
        val included = ArrayList<Pair<GameRecord, Double>>()
        var wins = 0
        var draws = 0
        var losses = 0
        val whiteGames = ArrayList<Pair<GameRecord, Double>>()
        val blackGames = ArrayList<Pair<GameRecord, Double>>()

        for (g in games) {
            val c = userColor(g, username)
            val s = scoreFor(g, c)
            if (s < 0) continue
            included.add(g to s)
            when {
                s > 0.75 -> wins++
                s > 0.25 -> draws++
                else -> losses++
            }
            if (c == WHITE) whiteGames.add(g to s) else blackGames.add(g to s)
        }

        fun colorStats(list: List<Pair<GameRecord, Double>>): ColorStats {
            if (list.isEmpty()) return ColorStats()
            val w = list.count { it.second > 0.75 }
            val d = list.count { it.second > 0.25 && it.second < 0.75 }
            val l = list.count { it.second < 0.25 }
            val elos = list.mapNotNull { (g, _) ->
                val c = userColor(g, username)
                val opp = if (c == WHITE) g.blackElo else g.whiteElo
                if (opp > 0) opp else null
            }
            return ColorStats(list.size, w, d, l, if (elos.isEmpty()) 0 else elos.average().roundToInt())
        }

        fun labelStats(labelOf: (GameRecord) -> String, source: List<Pair<GameRecord, Double>>): List<LabelStats> {
            return source.groupBy { labelOf(it.first) }.map { (label, list) ->
                LabelStats(
                    label = label,
                    games = list.size,
                    wins = list.count { it.second > 0.75 },
                    draws = list.count { it.second > 0.25 && it.second < 0.75 },
                    losses = list.count { it.second < 0.25 }
                )
            }.sortedByDescending { it.games }
        }

        val byTimeClass = labelStats({ g ->
            g.timeClass.replaceFirstChar { it.uppercase() }
        }, included)

        val byOpening = labelStats({ g ->
            g.opening.ifBlank { "Unknown opening" }
        }, included).take(12)

        val recent = included.sortedByDescending { it.first.date.ifBlank { it.first.addedAt.toString() } }
            .map { it.first }.take(12)

        // Analysis aggregates
        var analyzed = 0
        var accSum = 0.0
        var whiteAccSum = 0.0
        var blackAccSum = 0.0
        var acplSum = 0.0
        var blunders = 0
        var mistakes = 0
        var inaccuracies = 0
        var bestId: String? = null
        var bestAcc = 0.0
        var worstId: String? = null
        var worstAcc = 100.0
        for (g in included.map { it.first }) {
            val r = reports[g.id] ?: continue
            analyzed++
            val ownAcc = analysisAccuracyFor(g, r, username)
            accSum += ownAcc
            whiteAccSum += r.whiteAccuracy
            blackAccSum += r.blackAccuracy
            acplSum += (r.whiteAcpl + r.blackAcpl) / 2.0
            blunders += r.totalBlunders
            mistakes += r.totalMistakes
            inaccuracies += r.totalInaccuracies
            if (ownAcc > bestAcc) { bestAcc = ownAcc; bestId = g.id }
            if (ownAcc < worstAcc) { worstAcc = ownAcc; worstId = g.id }
        }

        // Rating history for the user's own elo, chronological.
        val ratingPoints = included.mapNotNull { (g, _) ->
            val c = userColor(g, username)
            val elo = if (c == WHITE) g.whiteElo else g.blackElo
            if (elo > 0) RatingPoint(g.date.ifBlank { "" }, elo, g.timeClass) else null
        }.sortedBy { it.date }

        return StatsSummary(
            totalGames = games.size,
            includedGames = included.size,
            wins = wins,
            draws = draws,
            losses = losses,
            scorePct = if (included.isEmpty()) 0.0 else (wins + 0.5 * draws) / included.size * 100.0,
            asWhite = colorStats(whiteGames),
            asBlack = colorStats(blackGames),
            byTimeClass = byTimeClass,
            byOpening = byOpening,
            recent = recent,
            analyzedGames = analyzed,
            avgAccuracy = if (analyzed == 0) 0.0 else accSum / analyzed,
            avgWhiteAccuracy = if (analyzed == 0) 0.0 else whiteAccSum / analyzed,
            avgBlackAccuracy = if (analyzed == 0) 0.0 else blackAccSum / analyzed,
            avgAcpl = if (analyzed == 0) 0 else (acplSum / analyzed).roundToInt(),
            totalBlunders = blunders,
            totalMistakes = mistakes,
            totalInaccuracies = inaccuracies,
            ratingHistory = ratingPoints,
            bestGameId = bestId,
            bestAccuracy = bestAcc,
            worstGameId = worstId,
            worstAccuracy = worstAcc
        )
    }

    fun analysisAccuracyFor(g: GameRecord, r: AnalysisReport, username: String): Double {
        return when (userColor(g, username)) {
            WHITE -> r.whiteAccuracy
            BLACK -> r.blackAccuracy
            else -> (r.whiteAccuracy + r.blackAccuracy) / 2.0
        }
    }
}
