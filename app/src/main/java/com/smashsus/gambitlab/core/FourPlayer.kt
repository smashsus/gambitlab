package com.smashsus.gambitlab.core

/**
 * Four-player chess ("Quadra" variant, free-for-all) on the classic 14x14 board
 * with 3x3 corners cut out (160 playable squares).
 *
 * Armies sit on the four sides, clockwise: Red (top) -> Blue (right) -> Yellow (bottom) -> Green (left).
 * Every army has the standard 16 pieces. Pawns advance clockwise around the board, may move two
 * squares from their starting line, capture diagonally, and auto-promote to a queen on their 8th rank.
 * No castling, no en passant. A player with no legal moves (checkmate or stalemate) is eliminated
 * and their pieces leave the board. Last player standing wins.
 */
const val FP_RED = 0
const val FP_BLUE = 1
const val FP_YELLOW = 2
const val FP_GREEN = 3
const val FP_SIZE = 14
const val FP_SQUARES = FP_SIZE * FP_SIZE // 196
const val FP_PROMO_QUEEN = 0

val FP_COLOR_NAMES = listOf("Red", "Blue", "Yellow", "Green")
val FP_COLOR_HEX = listOf(0xFFE85D5D, 0xFF5D8BE8, 0xFFE8C05D, 0xFF5DC97A)

data class FpMove(val from: Int, val to: Int)

fun fpColorOf(piece: Int): Int = if (piece == 0) -1 else piece / 8
fun fpTypeOf(piece: Int): Int = piece and 7
fun fpPieceOf(color: Int, type: Int): Int = if (type == 0) 0 else color * 8 + type

fun fpRow(sq: Int): Int = sq / FP_SIZE
fun fpCol(sq: Int): Int = sq % FP_SIZE
fun fpSq(r: Int, c: Int): Int = r * FP_SIZE + c
fun fpInBounds(r: Int, c: Int): Boolean = r in 0 until FP_SIZE && c in 0 until FP_SIZE

/** True when (r,c) is inside one of the four removed 3x3 corners. */
fun fpIsHole(r: Int, c: Int): Boolean {
    val top = r < 3
    val bottom = r >= FP_SIZE - 3
    val left = c < 3
    val right = c >= FP_SIZE - 3
    return (top || bottom) && (left || right)
}

fun fpPlayable(r: Int, c: Int): Boolean = fpInBounds(r, c) && !fpIsHole(r, c)

fun fpSquareName(sq: Int): String = "${'a' + fpCol(sq)}${fpRow(sq) + 1}"

/** Forward direction (dr, dc) for each army. */
fun fpForward(color: Int): IntArray = when (color) {
    FP_RED -> intArrayOf(1, 0)
    FP_BLUE -> intArrayOf(0, -1)
    FP_YELLOW -> intArrayOf(-1, 0)
    else -> intArrayOf(0, 1)
}

/** Pawn starting line (row or column index depending on army). */
fun fpPawnStart(color: Int): Int = when (color) {
    FP_RED -> 1
    FP_BLUE -> 12
    FP_YELLOW -> 12
    else -> 1
}

/** Promotion line: 8th rank from the player's side. */
fun fpPromotionLine(color: Int): Int = when (color) {
    FP_RED -> 7
    FP_BLUE -> 6
    FP_YELLOW -> 6
    else -> 7
}

private val FP_KNIGHT_DELTAS = intArrayOf(1, 2, 2, 1, 2, -1, 1, -2, -1, -2, -2, -1, -2, 1, -1, 2)
private val FP_KING_DELTAS = intArrayOf(1, 1, 1, 0, 1, -1, 0, 1, 0, -1, -1, 1, -1, 0, -1, -1)
private val FP_BISHOP_DIRS = intArrayOf(1, 1, 1, -1, -1, 1, -1, -1)
private val FP_ROOK_DIRS = intArrayOf(1, 0, -1, 0, 0, 1, 0, -1)

class FourPlayerState(
    val board: IntArray,
    val turn: Int = FP_RED,
    val eliminated: Int = 0,
    val moveCount: Int = 0,
    val lastMove: FpMove? = null,
    val winner: Int = -1,
    val note: String = ""
) {
    fun copy(): FourPlayerState = FourPlayerState(board.copyOf(), turn, eliminated, moveCount, lastMove, winner, note)

    fun isActive(color: Int): Boolean = (eliminated and (1 shl color)) == 0
    fun activeColors(): List<Int> = (0..3).filter { isActive(it) }

    fun kingSquare(color: Int): Int {
        val k = fpPieceOf(color, KING)
        for (sq in 0 until FP_SQUARES) if (board[sq] == k) return sq
        return -1
    }

    fun isInCheck(color: Int): Boolean {
        if (!isActive(color)) return false
        val k = kingSquare(color)
        if (k < 0) return false
        return attackedByAnyOther(board, k, color)
    }

    fun legalMoves(): List<FpMove> {
        if (winner >= 0) return emptyList()
        return legalMovesFor(board, turn, turn)
    }

    fun legalMovesFrom(sq: Int): List<FpMove> = legalMoves().filter { it.from == sq }

    fun pseudoMovesFor(board: IntArray, color: Int): List<FpMove> {
        val out = ArrayList<FpMove>(24)
        for (sq in 0 until FP_SQUARES) {
            val p = board[sq]
            if (p == 0 || fpColorOf(p) != color) continue
            val r = fpRow(sq)
            val c = fpCol(sq)
            when (fpTypeOf(p)) {
                PAWN -> {
                    val f = fpForward(color)
                    val fr = f[0]
                    val fc = f[1]
                    // diagonal captures
                    val sideR = -fc
                    val sideC = fr
                    for (s in intArrayOf(-1, 1)) {
                        val nr = r + fr + s * sideR
                        val nc = c + fc + s * sideC
                        if (!fpPlayable(nr, nc)) continue
                        val tp = board[fpSq(nr, nc)]
                        if (tp != 0 && fpColorOf(tp) != color) out.add(FpMove(sq, fpSq(nr, nc)))
                    }
                    // forward one
                    val r1 = r + fr
                    val c1 = c + fc
                    if (fpPlayable(r1, c1) && board[fpSq(r1, c1)] == 0) {
                        out.add(FpMove(sq, fpSq(r1, c1)))
                        // double step from start line
                        val startLine = fpPawnStart(color)
                        val onStart = if (fr != 0) r == startLine else c == startLine
                        if (onStart) {
                            val r2 = r + 2 * fr
                            val c2 = c + 2 * fc
                            if (fpPlayable(r2, c2) && board[fpSq(r2, c2)] == 0) out.add(FpMove(sq, fpSq(r2, c2)))
                        }
                    }
                }
                KNIGHT -> {
                    var i = 0
                    while (i < 16) {
                        val nr = r + FP_KNIGHT_DELTAS[i]
                        val nc = c + FP_KNIGHT_DELTAS[i + 1]
                        if (fpPlayable(nr, nc)) {
                            val tp = board[fpSq(nr, nc)]
                            if (tp == 0 || fpColorOf(tp) != color) out.add(FpMove(sq, fpSq(nr, nc)))
                        }
                        i += 2
                    }
                }
                KING -> {
                    var i = 0
                    while (i < 16) {
                        val nr = r + FP_KING_DELTAS[i]
                        val nc = c + FP_KING_DELTAS[i + 1]
                        if (fpPlayable(nr, nc)) {
                            val tp = board[fpSq(nr, nc)]
                            if (tp == 0 || fpColorOf(tp) != color) out.add(FpMove(sq, fpSq(nr, nc)))
                        }
                        i += 2
                    }
                }
                else -> {
                    val dirs: IntArray = when (fpTypeOf(p)) {
                        BISHOP -> FP_BISHOP_DIRS
                        ROOK -> FP_ROOK_DIRS
                        else -> intArrayOf(1, 1, 1, -1, -1, 1, -1, -1, 1, 0, -1, 0, 0, 1, 0, -1)
                    }
                    var i = 0
                    while (i < dirs.size) {
                        val dr = dirs[i]
                        val dc = dirs[i + 1]
                        var nr = r + dr
                        var nc = c + dc
                        while (fpPlayable(nr, nc)) {
                            val t = fpSq(nr, nc)
                            val tp = board[t]
                            if (tp == 0) {
                                out.add(FpMove(sq, t))
                            } else {
                                if (fpColorOf(tp) != color) out.add(FpMove(sq, t))
                                break
                            }
                            nr += dr
                            nc += dc
                        }
                        i += 2
                    }
                }
            }
        }
        return out
    }

    private fun attackedBy(board: IntArray, sq: Int, by: Int): Boolean {
        val r = fpRow(sq)
        val c = fpCol(sq)
        // Pawns: a pawn of `by` attacks sq if sq is diagonally forward from that pawn.
        val f = fpForward(by)
        val fr = f[0]
        val fc = f[1]
        val sideR = -fc
        val sideC = fr
        for (s in intArrayOf(-1, 1)) {
            val pr = r - fr - s * sideR
            val pc = c - fc - s * sideC
            if (fpPlayable(pr, pc)) {
                val p = board[fpSq(pr, pc)]
                if (p == fpPieceOf(by, PAWN)) return true
            }
        }
        val n = fpPieceOf(by, KNIGHT)
        var i = 0
        while (i < 16) {
            val nr = r + FP_KNIGHT_DELTAS[i]
            val nc = c + FP_KNIGHT_DELTAS[i + 1]
            if (fpPlayable(nr, nc) && board[fpSq(nr, nc)] == n) return true
            i += 2
        }
        val k = fpPieceOf(by, KING)
        i = 0
        while (i < 16) {
            val kr = r + FP_KING_DELTAS[i]
            val kc = c + FP_KING_DELTAS[i + 1]
            if (fpPlayable(kr, kc) && board[fpSq(kr, kc)] == k) return true
            i += 2
        }
        // Diagonal sliders
        val bishop = fpPieceOf(by, BISHOP)
        val queen = fpPieceOf(by, QUEEN)
        i = 0
        while (i < 8) {
            val dr = FP_BISHOP_DIRS[i]
            val dc = FP_BISHOP_DIRS[i + 1]
            var nr = r + dr
            var nc = c + dc
            while (fpPlayable(nr, nc)) {
                val p = board[fpSq(nr, nc)]
                if (p != 0) {
                    if (p == bishop || p == queen) return true
                    break
                }
                nr += dr
                nc += dc
            }
            i += 2
        }
        // Orthogonal sliders
        val rook = fpPieceOf(by, ROOK)
        i = 0
        while (i < 8) {
            val dr = FP_ROOK_DIRS[i]
            val dc = FP_ROOK_DIRS[i + 1]
            var nr = r + dr
            var nc = c + dc
            while (fpPlayable(nr, nc)) {
                val p = board[fpSq(nr, nc)]
                if (p != 0) {
                    if (p == rook || p == queen) return true
                    break
                }
                nr += dr
                nc += dc
            }
            i += 2
        }
        return false
    }

    private fun attackedByAnyOther(board: IntArray, sq: Int, color: Int): Boolean {
        for (other in 0..3) {
            if (other == color || !isActive(other)) continue
            if (attackedBy(board, sq, other)) return true
        }
        return false
    }

    fun legalMovesFor(board: IntArray, color: Int, side: Int): List<FpMove> {
        val pseudo = pseudoMovesFor(board, color)
        val out = ArrayList<FpMove>(pseudo.size)
        for (m in pseudo) {
            val nb = board.copyOf()
            applyToBoard(nb, m)
            val k = nb.indexOf(fpPieceOf(color, KING))
            if (k < 0) continue
            if (!attackedByAnyOther(nb, k, color)) out.add(m)
        }
        return out
    }

    private fun applyToBoard(b: IntArray, m: FpMove) {
        val moving = b[m.from]
        val color = fpColorOf(moving)
        val type = fpTypeOf(moving)
        b[m.from] = 0
        if (type == PAWN) {
            val line = fpPromotionLine(color)
            val f = fpForward(color)
            val atLine = if (f[0] != 0) fpRow(m.to) == line else fpCol(m.to) == line
            b[m.to] = if (atLine) fpPieceOf(color, QUEEN) else moving
        } else {
            b[m.to] = moving
        }
    }

    private fun nextActive(after: Int, eliminatedMask: Int): Int {
        var t = (after + 1) % 4
        var guard = 0
        while ((eliminatedMask and (1 shl t)) != 0 && guard < 8) {
            t = (t + 1) % 4
            guard++
        }
        return t
    }

    /** Apply a move and pass the turn. Does not run elimination checks; call [resolve] afterwards. */
    fun applyMove(move: FpMove): FourPlayerState {
        if (winner >= 0) return this
        val nb = board.copyOf()
        applyToBoard(nb, move)
        val nTurn = nextActive(turn, eliminated)
        return FourPlayerState(nb, nTurn, eliminated, moveCount + 1, move, -1, "")
    }

    /**
     * Resolve end-of-turn state: eliminate players with no legal moves, skip eliminated turns,
     * and detect the last player standing. Idempotent once the game has a winner.
     */
    fun resolve(): FourPlayerState {
        if (winner >= 0) return this
        var b = board.copyOf()
        var mask = eliminated
        var t = turn
        var noteText = note
        var guard = 0
        while (guard < 8) {
            guard++
            // Count active players
            val active = (0..3).filter { (mask and (1 shl it)) == 0 }
            if (active.size <= 1) {
                val w = active.firstOrNull() ?: -1
                return FourPlayerState(b, t, mask, moveCount, lastMove, w, if (w >= 0) "${FP_COLOR_NAMES[w]} wins — last player standing" else "Draw")
            }
            if ((mask and (1 shl t)) != 0) {
                t = nextActive(t, mask)
                continue
            }
            // Does the player to move have legal moves?
            val moves = legalMovesFor(b, t, t)
            if (moves.isEmpty()) {
                val wasCheck = attackedByAnyOther(b, b.indexOf(fpPieceOf(t, KING)).coerceAtLeast(0), t)
                // Remove all pieces of the eliminated player
                for (sq in 0 until FP_SQUARES) {
                    if (b[sq] != 0 && fpColorOf(b[sq]) == t) b[sq] = 0
                }
                mask = mask or (1 shl t)
                noteText = if (wasCheck) "${FP_COLOR_NAMES[t]} is checkmated and eliminated" else "${FP_COLOR_NAMES[t]} is stalemated and eliminated"
                val remaining = (0..3).filter { (mask and (1 shl it)) == 0 }
                if (remaining.size <= 1) {
                    val w = remaining.firstOrNull() ?: -1
                    return FourPlayerState(b, t, mask, moveCount, lastMove, w, if (w >= 0) "${FP_COLOR_NAMES[w]} wins — last player standing" else "Draw")
                }
                t = nextActive(t, mask)
                continue
            }
            return FourPlayerState(b, t, mask, moveCount, lastMove, -1, noteText)
        }
        return FourPlayerState(b, t, mask, moveCount, lastMove, winner, noteText)
    }

    fun notation(move: FpMove): String {
        val p = board[move.from]
        if (p == 0) return "?"
        val type = fpTypeOf(p)
        val color = fpColorOf(p)
        val sb = StringBuilder()
        if (type != PAWN) sb.append(pieceLetter(type))
        if (board[move.to] != 0) sb.append('x')
        sb.append(fpSquareName(move.to))
        if (type == PAWN) {
            val f = fpForward(color)
            val line = fpPromotionLine(color)
            val atLine = if (f[0] != 0) fpRow(move.to) == line else fpCol(move.to) == line
            if (atLine) sb.append("=Q")
        }
        return sb.toString()
    }

    companion object {
        private val BACK_RANK = intArrayOf(ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK)

        fun initial(): FourPlayerState {
            val b = IntArray(FP_SQUARES)
            // Red: top, back rank row 0 cols 3..10, pawns row 1 cols 3..10
            for (i in 0 until 8) {
                b[fpSq(0, 3 + i)] = fpPieceOf(FP_RED, BACK_RANK[i])
                b[fpSq(1, 3 + i)] = fpPieceOf(FP_RED, PAWN)
            }
            // Blue: right, back rank col 13 rows 3..10, pawns col 12 rows 3..10
            for (i in 0 until 8) {
                b[fpSq(3 + i, 13)] = fpPieceOf(FP_BLUE, BACK_RANK[i])
                b[fpSq(3 + i, 12)] = fpPieceOf(FP_BLUE, PAWN)
            }
            // Yellow: bottom, back rank row 13 cols 10..3 (rotated 180), pawns row 12 cols 3..10
            for (i in 0 until 8) {
                b[fpSq(13, 10 - i)] = fpPieceOf(FP_YELLOW, BACK_RANK[i])
                b[fpSq(12, 3 + i)] = fpPieceOf(FP_YELLOW, PAWN)
            }
            // Green: left, back rank col 0 rows 10..3 (rotated), pawns col 1 rows 3..10
            for (i in 0 until 8) {
                b[fpSq(10 - i, 0)] = fpPieceOf(FP_GREEN, BACK_RANK[i])
                b[fpSq(3 + i, 1)] = fpPieceOf(FP_GREEN, PAWN)
            }
            return FourPlayerState(b, FP_RED, 0, 0, null, -1, "Red to move")
        }
    }
}
