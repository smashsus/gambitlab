package com.smashsus.gambitlab.core

import kotlin.math.abs

/**
 * Pure-Kotlin chess engine: alpha-beta negamax with iterative deepening,
 * quiescence search, transposition table, killers/history and piece-square evaluation.
 * No native libraries and no paid components.
 */
class Engine {
    data class Limits(val maxDepth: Int = 5, val timeMs: Long = 400)
    data class Result(
        val bestMove: Move?,
        val scoreCp: Int,   // centipawns from the side-to-move's point of view
        val mateIn: Int = 0, // plies to forced mate, 0 when not a mate score
        val pv: List<Move> = emptyList(),
        val depth: Int = 0,
        val nodes: Long = 0
    )

    private val ttSize = 1 shl 16
    private val ttMask = ttSize - 1
    private val ttKey = LongArray(ttSize)
    private val ttDepth = IntArray(ttSize)
    private val ttScore = IntArray(ttSize)
    private val ttFlag = ByteArray(ttSize) // 1 exact, 2 lower, 3 upper
    private val ttMove = IntArray(ttSize)

    private val killer1 = IntArray(64)
    private val killer2 = IntArray(64)
    private val history = IntArray(64 * 64)

    private val pvTable = Array(64) { IntArray(64) }
    private val pvLen = IntArray(64)

    private var nodes = 0L
    private var startNanos = 0L
    private var timeLimitNanos = 0L
    private var stopped = false
    private var maxPlyReached = 0

    fun search(state: ChessState, limits: Limits): Result {
        nodes = 0L
        stopped = false
        startNanos = System.nanoTime()
        timeLimitNanos = limits.timeMs * 1_000_000L
        for (i in 0 until 64) { killer1[i] = 0; killer2[i] = 0; pvLen[i] = 0 }
        java.util.Arrays.fill(history, 0)

        val rootMoves = state.legalMoves()
        if (rootMoves.isEmpty()) {
            val score = if (state.isInCheck(state.side)) -MATE else 0
            return Result(null, score, 0, emptyList(), 0, 0)
        }

        var bestMove = rootMoves[0]
        var bestScore = -INF
        var bestPv: List<Move> = listOf(bestMove)
        var completedDepth = 0
        var orderedRoot = rootMoves

        for (depth in 1..limits.maxDepth) {
            val outcome = searchRoot(state, orderedRoot, depth)
            if (outcome == null || stopped) break
            bestMove = outcome.first
            bestScore = outcome.second
            completedDepth = depth
            orderedRoot = listOf(bestMove) + orderedRoot.filter { it != bestMove }
            bestPv = extractPv(state, depth)
            val elapsed = System.nanoTime() - startNanos
            if (abs(bestScore) > MATE - 1000) break
            // Don't start another iteration if the current one already ate most of the budget.
            if (elapsed > timeLimitNanos * 45 / 100) break
        }

        var mateIn = 0
        if (bestScore > MATE - 1000) mateIn = MATE - bestScore
        else if (bestScore < -MATE + 1000) mateIn = -(MATE + bestScore)

        return Result(bestMove, bestScore.coerceIn(-MATE, MATE), mateIn, bestPv, completedDepth, nodes)
    }

    private fun searchRoot(state: ChessState, moves: List<Move>, depth: Int): Pair<Move, Int>? {
        var alpha = -INF
        var bestMove = moves[0]
        var bestScore = -INF
        for (m in moves) {
            val next = state.apply(m)
            val score = -negamax(next, depth - 1, -INF, -alpha, 1)
            if (stopped) return null
            if (score > bestScore) {
                bestScore = score
                bestMove = m
                pvTable[0][0] = encodeMove(m)
                val childLen = pvLen[1]
                for (i in 0 until minOf(childLen, 62)) pvTable[0][1 + i] = pvTable[1][i]
                pvLen[0] = 1 + minOf(childLen, 62)
            }
            if (score > alpha) alpha = score
        }
        return bestMove to bestScore
    }

    private fun negamax(state: ChessState, depth: Int, alphaIn: Int, beta: Int, ply: Int): Int {
        nodes++
        if ((nodes and 1023L) == 0L && timeUp()) {
            stopped = true
            return 0
        }
        if (ply > maxPlyReached) maxPlyReached = ply
        pvLen[ply] = 0
        if (ply >= 60) return evalForSide(state)
        if (state.halfmove >= 100) return 0
        if (depth <= 0) return quiesce(state, alphaIn, beta, ply)

        val key = state.hash
        val slot = (key ushr 16).toInt() and ttMask
        var ttBest: Move? = null
        if (ttDepth[slot] > 0 && ttKey[slot] == key) {
            if (ttMove[slot] != 0) ttBest = decodeMove(ttMove[slot])
            if (ttDepth[slot] >= depth) {
                val probe = adjustMateFromTt(ttScore[slot], ply)
                val flag = ttFlag[slot]
                if (flag.toInt() == 1) return probe
                if (flag.toInt() == 2 && probe >= beta) return probe
                if (flag.toInt() == 3 && probe <= alphaIn) return probe
            }
        }

        val inCheck = state.isInCheck(state.side)
        val moves = state.legalMoves()
        if (moves.isEmpty()) return if (inCheck) -MATE + ply else 0

        val ordered = orderMoves(state, moves, ttBest, ply)
        var alpha = alphaIn
        var bestScore = -INF
        var bestMove = ordered[0]
        val originalAlpha = alphaIn

        for (m in ordered) {
            val next = state.apply(m)
            val score = -negamax(next, depth - 1, -beta, -alpha, ply + 1)
            if (stopped) return 0
            if (score > bestScore) {
                bestScore = score
                bestMove = m
                pvTable[ply][0] = encodeMove(m)
                val childLen = pvLen[ply + 1]
                for (i in 0 until minOf(childLen, 62)) pvTable[ply][1 + i] = pvTable[ply + 1][i]
                pvLen[ply] = 1 + minOf(childLen, 62)
            }
            if (score > alpha) alpha = score
            if (alpha >= beta) {
                val quiet = state.board[m.to] == 0 && (m.flag and FLAG_EP) == 0 && m.promo == 0
                if (quiet) {
                    if (killer1[ply] != encodeMove(m)) {
                        killer2[ply] = killer1[ply]
                        killer1[ply] = encodeMove(m)
                    }
                    val h = m.from * 64 + m.to
                    history[h] = minOf(history[h] + depth * depth, 50_000)
                }
                break
            }
        }

        // Store in TT
        val flag = when {
            bestScore <= originalAlpha -> 3
            bestScore >= beta -> 2
            else -> 1
        }
        if (depth >= ttDepth[slot] || ttKey[slot] != key) {
            ttKey[slot] = key
            ttDepth[slot] = depth
            ttScore[slot] = adjustMateToTt(bestScore, ply)
            ttFlag[slot] = flag.toByte()
            ttMove[slot] = encodeMove(bestMove)
        }
        return bestScore
    }

    private fun quiesce(state: ChessState, alphaIn: Int, beta: Int, ply: Int): Int {
        nodes++
        if ((nodes and 1023L) == 0L && timeUp()) {
            stopped = true
            return 0
        }
        pvLen[ply] = 0
        if (ply >= 60) return evalForSide(state)
        val inCheck = state.isInCheck(state.side)
        var alpha = alphaIn
        var best = if (inCheck) -INF else alpha
        if (!inCheck) {
            val stand = evalForSide(state)
            if (stand >= beta) return stand
            if (stand > alpha) alpha = stand
            best = alpha
        }
        val all = state.legalMoves()
        if (all.isEmpty()) return if (inCheck) -MATE + ply else 0
        val tactical = if (inCheck) all else all.filter { isTactical(state, it) }
        if (tactical.isEmpty()) return alpha
        val ordered = orderTactical(state, tactical, ply)
        for (m in ordered) {
            val next = state.apply(m)
            val score = -quiesce(next, -beta, -alpha, ply + 1)
            if (stopped) return 0
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun isTactical(state: ChessState, m: Move): Boolean =
        state.board[m.to] != 0 || (m.flag and FLAG_EP) != 0 || m.promo != 0

    private fun orderMoves(state: ChessState, moves: List<Move>, ttBest: Move?, ply: Int): List<Move> {
        if (moves.size <= 1) return moves
        val scored = arrayOfNulls<Move>(moves.size)
        val scores = IntArray(moves.size)
        for (i in moves.indices) {
            val m = moves[i]
            scored[i] = m
            scores[i] = moveScore(state, m, ttBest, ply)
        }
        // Simple insertion sort (move lists are small).
        for (i in 1 until scored.size) {
            val m = scored[i]!!
            val s = scores[i]
            var j = i - 1
            while (j >= 0 && scores[j] < s) {
                scored[j + 1] = scored[j]
                scores[j + 1] = scores[j]
                j--
            }
            scored[j + 1] = m
            scores[j + 1] = s
        }
        return scored.map { it!! }
    }

    private fun orderTactical(state: ChessState, moves: List<Move>, ply: Int): List<Move> {
        return moves.sortedByDescending { m ->
            val victim = state.board[m.to]
            var s = 0
            if (victim != 0) s = 100_000 + typeOf(victim) * 100 - typeOf(state.board[m.from])
            else if ((m.flag and FLAG_EP) != 0) s = 100_000 + PAWN * 100 - PAWN
            if (m.promo != 0) s += 90_000 + m.promo * 100
            s
        }
    }

    private fun moveScore(state: ChessState, m: Move, ttBest: Move?, ply: Int): Int {
        if (ttBest != null && m == ttBest) return 2_000_000
        val victim = state.board[m.to]
        if (victim != 0) return 100_000 + typeOf(victim) * 100 - typeOf(state.board[m.from])
        if ((m.flag and FLAG_EP) != 0) return 100_000 + PAWN * 100 - PAWN
        if (m.promo != 0) return 90_000 + m.promo * 100
        val enc = encodeMove(m)
        if (killer1[ply] == enc) return 80_000
        if (killer2[ply] == enc) return 70_000
        return history[m.from * 64 + m.to]
    }

    private fun timeUp(): Boolean = System.nanoTime() - startNanos >= timeLimitNanos

    private fun extractPv(state: ChessState, maxDepth: Int): List<Move> {
        val out = ArrayList<Move>()
        val len = minOf(pvLen[0], maxDepth + 2, 24)
        for (i in 0 until len) {
            val m = decodeMove(pvTable[0][i])
            if (m.from !in 0..63 || m.to !in 0..63) break
            out.add(m)
        }
        return out
    }

    private fun encodeMove(m: Move): Int =
        m.from or (m.to shl 6) or (m.promo shl 12) or (m.flag shl 15)

    private fun decodeMove(e: Int): Move = Move(
        from = e and 63,
        to = (e ushr 6) and 63,
        promo = (e ushr 12) and 7,
        flag = (e ushr 15) and 15
    )

    private fun adjustMateToTt(score: Int, ply: Int): Int = when {
        score > MATE - 1000 -> score + ply
        score < -MATE + 1000 -> score - ply
        else -> score
    }

    private fun adjustMateFromTt(score: Int, ply: Int): Int = when {
        score > MATE - 1000 -> score - ply
        score < -MATE + 1000 -> score + ply
        else -> score
    }

    fun evaluateWhite(state: ChessState): Int = evaluate(state)
    private fun evalForSide(state: ChessState): Int {
        val e = evaluate(state)
        return if (state.side == WHITE) e else -e
    }

    companion object {
        const val INF = 1_000_000
        const val MATE = 100_000

        private val MATERIAL = intArrayOf(0, 100, 320, 330, 500, 900, 0)

        // Tables are written from rank 8 (top) down to rank 1 (bottom).
        private val PST_PAWN = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            50, 50, 50, 50, 50, 50, 50, 50,
            10, 10, 20, 30, 30, 20, 10, 10,
            5, 5, 10, 25, 25, 10, 5, 5,
            0, 0, 0, 20, 20, 0, 0, 0,
            5, -5, -10, 0, 0, -10, -5, 5,
            5, 10, 10, -20, -20, 10, 10, 5,
            0, 0, 0, 0, 0, 0, 0, 0
        )
        private val PST_KNIGHT = intArrayOf(
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50
        )
        private val PST_BISHOP = intArrayOf(
            -20, -10, -10, -10, -10, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 10, 10, 5, 0, -10,
            -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 10, 10, 10, 10, 0, -10,
            -10, 10, 10, 10, 10, 10, 10, -10,
            -10, 5, 0, 0, 0, 0, 5, -10,
            -20, -10, -10, -10, -10, -10, -10, -20
        )
        private val PST_ROOK = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            5, 10, 10, 10, 10, 10, 10, 5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            0, 0, 0, 5, 5, 0, 0, 0
        )
        private val PST_QUEEN = intArrayOf(
            -20, -10, -10, -5, -5, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 5, 5, 5, 0, -10,
            -5, 0, 5, 5, 5, 5, 0, -5,
            0, 0, 5, 5, 5, 5, 0, -5,
            -10, 5, 5, 5, 5, 5, 0, -10,
            -10, 0, 5, 0, 0, 0, 0, -10,
            -20, -10, -10, -5, -5, -10, -10, -20
        )
        private val PST_KING_MG = intArrayOf(
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -20, -30, -30, -40, -40, -30, -30, -20,
            -10, -20, -20, -20, -20, -20, -20, -10,
            20, 20, 0, 0, 0, 0, 20, 20,
            20, 30, 10, 0, 0, 10, 30, 20
        )
        private val PST_KING_EG = intArrayOf(
            -50, -40, -30, -20, -20, -30, -40, -50,
            -30, -20, -10, 0, 0, -10, -20, -30,
            -30, -10, 20, 30, 30, 20, -10, -30,
            -30, -10, 30, 40, 40, 30, -10, -30,
            -30, -10, 30, 40, 40, 30, -10, -30,
            -30, -10, 20, 30, 30, 20, -10, -30,
            -30, -30, 0, 0, 0, 0, -30, -30,
            -50, -30, -30, -30, -30, -30, -30, -50
        )

        private fun pst(type: Int, white: Boolean, sq: Int): Int {
            val idx = if (white) sq xor 56 else sq
            return when (type) {
                PAWN -> PST_PAWN[idx]
                KNIGHT -> PST_KNIGHT[idx]
                BISHOP -> PST_BISHOP[idx]
                ROOK -> PST_ROOK[idx]
                QUEEN -> PST_QUEEN[idx]
                KING -> PST_KING_MG[idx]
                else -> 0
            }
        }

        fun evaluate(state: ChessState): Int {
            val b = state.board
            var score = 0
            var nonPawnMaterial = 0
            var bishopsW = 0
            var bishopsB = 0
            val pawnFilesW = IntArray(8)
            val pawnFilesB = IntArray(8)
            val pawnsW = ArrayList<Int>()
            val pawnsB = ArrayList<Int>()

            for (sq in 0..63) {
                val p = b[sq]
                if (p == 0) continue
                val c = colorOf(p)
                val t = typeOf(p)
                val sign = if (c == WHITE) 1 else -1
                score += sign * (MATERIAL[t] + pst(t, c == WHITE, sq))
                if (t != PAWN && t != KING) nonPawnMaterial += MATERIAL[t]
                when (t) {
                    PAWN -> {
                        if (c == WHITE) { pawnFilesW[sq % 8]++; pawnsW.add(sq) }
                        else { pawnFilesB[sq % 8]++; pawnsB.add(sq) }
                    }
                    BISHOP -> if (c == WHITE) bishopsW++ else bishopsB++
                }
            }
            val endgame = nonPawnMaterial <= 1300
            if (endgame) {
                for (sq in 0..63) {
                    val p = b[sq]
                    if (p == pieceOf(WHITE, KING)) score += PST_KING_EG[sq xor 56] - PST_KING_MG[sq xor 56]
                    else if (p == pieceOf(BLACK, KING)) score -= PST_KING_EG[sq] - PST_KING_MG[sq]
                }
            }
            if (bishopsW >= 2) score += 30
            if (bishopsB >= 2) score -= 30

            // Pawn structure: doubled and isolated.
            for (f in 0..7) {
                if (pawnFilesW[f] > 1) score -= 12 * (pawnFilesW[f] - 1)
                if (pawnFilesB[f] > 1) score += 12 * (pawnFilesB[f] - 1)
                val wNeighbors = (if (f > 0) pawnFilesW[f - 1] else 0) + (if (f < 7) pawnFilesW[f + 1] else 0)
                val bNeighbors = (if (f > 0) pawnFilesB[f - 1] else 0) + (if (f < 7) pawnFilesB[f + 1] else 0)
                if (pawnFilesW[f] > 0 && wNeighbors == 0) score -= 14 * pawnFilesW[f]
                if (pawnFilesB[f] > 0 && bNeighbors == 0) score += 14 * pawnFilesB[f]
            }
            // Passed pawns.
            for (sq in pawnsW) {
                val f = sq % 8
                val r = sq / 8
                var passed = true
                for (pf in maxOf(0, f - 1)..minOf(7, f + 1)) {
                    for (psq in pawnsB) {
                        if (psq % 8 == pf && psq / 8 > r) { passed = false; break }
                    }
                    if (!passed) break
                }
                if (passed) score += 10 + r * 6
            }
            for (sq in pawnsB) {
                val f = sq % 8
                val r = sq / 8
                var passed = true
                for (pf in maxOf(0, f - 1)..minOf(7, f + 1)) {
                    for (psq in pawnsW) {
                        if (psq % 8 == pf && psq / 8 < r) { passed = false; break }
                    }
                    if (!passed) break
                }
                if (passed) score -= 10 + (7 - r) * 6
            }
            // Side to move has a tiny tempo bonus.
            score += if (state.side == WHITE) 8 else -8
            return score
        }
    }
}
