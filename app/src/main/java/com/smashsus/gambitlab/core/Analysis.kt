package com.smashsus.gambitlab.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

class AnalysisCancelledException : Exception("Analysis cancelled")

/** Game analysis: turns an engine pass over a game into a "deep report". */
object AnalysisEngine {

    data class Settings(val moveTimeMs: Long = 350, val maxDepth: Int = 6)

    fun depthForTime(ms: Long): Int = when {
        ms <= 120 -> 4
        ms <= 300 -> 5
        ms <= 700 -> 6
        ms <= 1500 -> 7
        else -> 8
    }

    private fun capEval(cp: Int): Int = cp.coerceIn(-1200, 1200)

    /** Expected score percentage (0..100) for side-to-move from a cp score. */
    fun winPercent(cp: Int): Double {
        val c = cp.coerceIn(-1000, 1000)
        return 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * c)) - 1.0)
    }

    fun accuracyOf(beforeCp: Int, afterCp: Int): Double {
        val wBefore = winPercent(beforeCp)
        val wAfter = winPercent(afterCp)
        val drop = (wBefore - wAfter).coerceAtLeast(0.0)
        val acc = 103.1668 * exp(-0.04354 * drop) - 3.1669
        return acc.coerceIn(0.0, 100.0)
    }

    fun classify(cpLoss: Int): String = when {
        cpLoss <= 5 -> "best"
        cpLoss <= 20 -> "excellent"
        cpLoss < 50 -> "good"
        cpLoss < 100 -> "inaccuracy"
        cpLoss < 250 -> "mistake"
        else -> "blunder"
    }

    fun statesFor(game: GameRecord): Pair<List<ChessState>, List<Move>> {
        var st = if (game.startFen != null) ChessState.fromFen(game.startFen) else ChessState.start()
        val states = ArrayList<ChessState>()
        val moves = ArrayList<Move>()
        states.add(st)
        for (san in game.movesSan) {
            val m = st.parseSan(san) ?: break
            st = st.apply(m)
            moves.add(m)
            states.add(st)
        }
        return states to moves
    }

    /**
     * Analyze every position of [game]. [onProgress] receives (ply done, total plies).
     * [shouldCancel] is polled between positions so background workers can stop cleanly.
     */
    fun analyzeGame(
        game: GameRecord,
        settings: Settings,
        engine: Engine = Engine(),
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        shouldCancel: () -> Boolean = { false }
    ): AnalysisReport {
        val (states, moves) = statesFor(game)
        val n = moves.size
        if (n == 0) {
            return AnalysisReport(gameId = game.id, createdAt = System.currentTimeMillis(), summary = "No moves to analyze.")
        }
        val limits = Engine.Limits(maxDepth = settings.maxDepth.coerceIn(1, 10), timeMs = settings.moveTimeMs.coerceAtLeast(30))
        val whiteEval = IntArray(n + 1) // white POV centipawns, capped for comparison
        val bestSan = arrayOfNulls<String>(n)
        val bestMoves = arrayOfNulls<Move>(n)
        val mateFlags = BooleanArray(n + 1)

        for (i in 0..n) {
            if (shouldCancel()) throw AnalysisCancelledException()
            val st = states[i]
            val res = engine.search(st, limits)
            val whiteScore = if (st.side == WHITE) res.scoreCp else -res.scoreCp
            val capped = capEval(whiteScore)
            whiteEval[i] = capped
            mateFlags[i] = abs(res.scoreCp) > Engine.MATE - 1000
            if (i < n) {
                val bm = res.bestMove ?: moves.getOrNull(i)
                bestMoves[i] = bm
                if (bm != null) bestSan[i] = st.moveToSan(bm)
            }
            onProgress(i + 1, n + 1)
        }

        val analyses = ArrayList<MoveAnalysis>(n)
        for (i in 0 until n) {
            val st = states[i]
            val color = st.side
            val san = game.movesSan[i]
            val evalBeforeWhite = whiteEval[i]
            val evalAfterWhite = whiteEval[i + 1]
            val bestPov = if (color == WHITE) evalBeforeWhite else -evalBeforeWhite
            val actualPov = if (color == WHITE) evalAfterWhite else -evalAfterWhite
            val loss = max(0, bestPov - actualPov)
            var cls = classify(loss)
            val played = moves[i]
            val bm = bestMoves[i]
            if (bm != null && played == bm) cls = "best"
            val acc = accuracyOf(bestPov, actualPov)
            analyses.add(
                MoveAnalysis(
                    ply = i + 1,
                    moveNumber = i / 2 + if (game.startFen != null && ChessState.fromFen(game.startFen).side == BLACK) 1 else 1,
                    san = san,
                    color = color,
                    classification = cls,
                    cpLoss = loss,
                    evalBefore = evalBeforeWhite,
                    evalAfter = evalAfterWhite,
                    bestMoveSan = bestSan[i] ?: "",
                    accuracy = acc,
                    isMate = mateFlags[i + 1]
                )
            )
        }

        val whiteMoves = analyses.filter { it.color == WHITE }
        val blackMoves = analyses.filter { it.color == BLACK }

        val whiteAcc = if (whiteMoves.isEmpty()) 0.0 else whiteMoves.map { it.accuracy }.average()
        val blackAcc = if (blackMoves.isEmpty()) 0.0 else blackMoves.map { it.accuracy }.average()
        val whiteAcpl = if (whiteMoves.isEmpty()) 0 else whiteMoves.map { it.cpLoss }.average().roundToInt()
        val blackAcpl = if (blackMoves.isEmpty()) 0 else blackMoves.map { it.cpLoss }.average().roundToInt()

        val labels = listOf("best", "excellent", "good", "inaccuracy", "mistake", "blunder")
        val whiteCounts = labels.associateWith { l -> whiteMoves.count { it.classification == l } }
        val blackCounts = labels.associateWith { l -> blackMoves.count { it.classification == l } }

        fun phaseAcc(movesOfSide: List<MoveAnalysis>, fromPly: Int, toPly: Int): Double {
            val slice = movesOfSide.filter { it.ply in fromPly..toPly }
            return if (slice.isEmpty()) 0.0 else slice.map { it.accuracy }.average()
        }
        val openingEnd = 20
        val middleEnd = 60
        val whitePhases = listOf(
            phaseAcc(whiteMoves, 1, openingEnd),
            phaseAcc(whiteMoves, openingEnd + 1, middleEnd),
            phaseAcc(whiteMoves, middleEnd + 1, n)
        )
        val blackPhases = listOf(
            phaseAcc(blackMoves, 1, openingEnd),
            phaseAcc(blackMoves, openingEnd + 1, middleEnd),
            phaseAcc(blackMoves, middleEnd + 1, n)
        )

        val opening = OpeningBook.findOpening(game.movesSan)?.name ?: game.opening
        val summary = buildString {
            append("White ")
            append(whiteAcc.roundToInt()).append("% accuracy")
            append(" · Black ").append(blackAcc.roundToInt()).append("% accuracy. ")
            append("Blunders: W ").append(whiteCounts["blunder"] ?: 0)
            append(" / B ").append(blackCounts["blunder"] ?: 0).append(". ")
            append("Mistakes: W ").append(whiteCounts["mistake"] ?: 0)
            append(" / B ").append(blackCounts["mistake"] ?: 0).append(". ")
            append("Average centipawn loss: W ").append(whiteAcpl).append(" / B ").append(blackAcpl).append(".")
        }

        return AnalysisReport(
            gameId = game.id,
            depth = settings.maxDepth,
            moveTimeMs = settings.moveTimeMs,
            whiteAccuracy = whiteAcc,
            blackAccuracy = blackAcc,
            whiteAcpl = whiteAcpl,
            blackAcpl = blackAcpl,
            whiteCounts = whiteCounts,
            blackCounts = blackCounts,
            moves = analyses,
            evalGraph = whiteEval.toList(),
            whitePhaseAccuracy = whitePhases,
            blackPhaseAccuracy = blackPhases,
            openingName = opening,
            createdAt = System.currentTimeMillis(),
            summary = summary
        )
    }

    /** Largest swing moments, biggest first. */
    fun keyMoments(report: AnalysisReport, limit: Int = 5): List<MoveAnalysis> =
        report.moves.sortedByDescending { it.cpLoss }.take(limit)
}
