package com.smashsus.gambitlab.core

/**
 * Standard chess rules, clean-room implementation.
 * Squares: a1 = 0 ... h8 = 63. White pieces 1..6, black pieces 9..14 (color * 8 + type).
 */
const val WHITE = 0
const val BLACK = 1

const val PAWN = 1
const val KNIGHT = 2
const val BISHOP = 3
const val ROOK = 4
const val QUEEN = 5
const val KING = 6

const val FLAG_DOUBLE = 1
const val FLAG_EP = 2
const val FLAG_CASTLE = 4

const val CASTLE_WK = 1
const val CASTLE_WQ = 2
const val CASTLE_BK = 4
const val CASTLE_BQ = 8

fun pieceOf(color: Int, type: Int): Int = if (type == 0) 0 else color * 8 + type
fun colorOf(piece: Int): Int = if (piece == 0) -1 else if (piece >= 8) BLACK else WHITE
fun typeOf(piece: Int): Int = piece and 7

data class Move(val from: Int, val to: Int, val promo: Int = 0, val flag: Int = 0)

fun sqName(sq: Int): String = "${'a' + sq % 8}${sq / 8 + 1}"
fun parseSq(name: String): Int {
    if (name.length < 2) return -1
    val f = name[0] - 'a'
    val r = name[1] - '1'
    if (f !in 0..7 || r !in 0..7) return -1
    return r * 8 + f
}

fun pieceLetter(type: Int): String = when (type) {
    KNIGHT -> "N"
    BISHOP -> "B"
    ROOK -> "R"
    QUEEN -> "Q"
    KING -> "K"
    else -> ""
}

private val KNIGHT_DELTAS = intArrayOf(1, 2, 2, 1, 2, -1, 1, -2, -1, -2, -2, -1, -2, 1, -1, 2)
private val KING_DELTAS = intArrayOf(1, 1, 1, 0, 1, -1, 0, 1, 0, -1, -1, 1, -1, 0, -1, -1)
private val BISHOP_DIRS = intArrayOf(1, 1, 1, -1, -1, 1, -1, -1)
private val ROOK_DIRS = intArrayOf(1, 0, -1, 0, 0, 1, 0, -1)

// Zobrist tables, deterministic.
private val zRnd = java.util.Random(0x5EED1234L)
private val zPiece: Array<LongArray> = Array(16) { LongArray(64) { zRnd.nextLong() } }
private val zSide: Long = zRnd.nextLong()
private val zCastle: LongArray = LongArray(16) { zRnd.nextLong() }
private val zEp: LongArray = LongArray(65) { zRnd.nextLong() }

class ChessState(
    val board: IntArray,
    val side: Int = WHITE,
    val castling: Int = 15,
    val ep: Int = -1,
    val halfmove: Int = 0,
    val fullmove: Int = 1
) {
    val hash: Long by lazy(LazyThreadSafetyMode.NONE) {
        var h = 0L
        for (sq in 0..63) {
            val p = board[sq]
            if (p != 0) h = h xor zPiece[p][sq]
        }
        if (side == BLACK) h = h xor zSide
        h = h xor zCastle[castling and 15]
        h = h xor zEp[if (ep in 0..63) ep else 64]
        h
    }

    fun copy(): ChessState = ChessState(board.copyOf(), side, castling, ep, halfmove, fullmove)

    companion object {
        fun start(): ChessState = fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")

        fun fromFen(fen: String): ChessState {
            val parts = fen.trim().split(Regex("\\s+"))
            val b = IntArray(64)
            val rows = parts.getOrNull(0)?.split("/") ?: emptyList()
            for (r in 0 until minOf(8, rows.size)) {
                var file = 0
                for (ch in rows[r]) {
                    if (ch.isDigit()) {
                        file += ch - '0'
                    } else {
                        if (file !in 0..7) break
                        val color = if (ch.isUpperCase()) WHITE else BLACK
                        val type = when (ch.lowercaseChar()) {
                            'p' -> PAWN
                            'n' -> KNIGHT
                            'b' -> BISHOP
                            'r' -> ROOK
                            'q' -> QUEEN
                            'k' -> KING
                            else -> 0
                        }
                        if (type != 0) b[(7 - r) * 8 + file] = pieceOf(color, type)
                        file++
                    }
                }
            }
            val side = if (parts.getOrNull(1) == "b") BLACK else WHITE
            var castle = 0
            val cstr = parts.getOrNull(2) ?: "-"
            if ('K' in cstr) castle = castle or CASTLE_WK
            if ('Q' in cstr) castle = castle or CASTLE_WQ
            if ('k' in cstr) castle = castle or CASTLE_BK
            if ('q' in cstr) castle = castle or CASTLE_BQ
            val epStr = parts.getOrNull(3) ?: "-"
            val ep = if (epStr == "-" || epStr.length < 2) -1 else parseSq(epStr)
            val hm = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fm = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return ChessState(b, side, castle, ep, hm, fm)
        }
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 7 downTo 0) {
            var empty = 0
            for (f in 0..7) {
                val p = board[r * 8 + f]
                if (p == 0) {
                    empty++
                } else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    val ch = when (typeOf(p)) {
                        PAWN -> 'p'; KNIGHT -> 'n'; BISHOP -> 'b'; ROOK -> 'r'; QUEEN -> 'q'; KING -> 'k'
                        else -> '?'
                    }
                    sb.append(if (colorOf(p) == WHITE) ch.uppercaseChar() else ch)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r > 0) sb.append('/')
        }
        sb.append(' ').append(if (side == WHITE) 'w' else 'b').append(' ')
        val c = StringBuilder()
        if (castling and CASTLE_WK != 0) c.append('K')
        if (castling and CASTLE_WQ != 0) c.append('Q')
        if (castling and CASTLE_BK != 0) c.append('k')
        if (castling and CASTLE_BQ != 0) c.append('q')
        sb.append(if (c.isEmpty()) "-" else c.toString()).append(' ')
        sb.append(if (ep in 0..63) sqName(ep) else "-").append(' ').append(halfmove).append(' ').append(fullmove)
        return sb.toString()
    }

    fun kingSquare(color: Int): Int {
        val target = pieceOf(color, KING)
        for (sq in 0..63) if (board[sq] == target) return sq
        return -1
    }

    fun isInCheck(color: Int): Boolean {
        val k = kingSquare(color)
        if (k < 0) return false
        return isAttacked(k, 1 - color)
    }

    fun isAttacked(sq: Int, by: Int): Boolean {
        val f = sq % 8
        val r = sq / 8
        // Pawns
        val pr = if (by == WHITE) r - 1 else r + 1
        if (pr in 0..7) {
            val pf1 = f - 1
            val pf2 = f + 1
            if (pf1 in 0..7 && board[pr * 8 + pf1] == pieceOf(by, PAWN)) return true
            if (pf2 in 0..7 && board[pr * 8 + pf2] == pieceOf(by, PAWN)) return true
        }
        // Knights
        val n = pieceOf(by, KNIGHT)
        var i = 0
        while (i < 16) {
            val nf = f + KNIGHT_DELTAS[i]
            val nr = r + KNIGHT_DELTAS[i + 1]
            if (nf in 0..7 && nr in 0..7 && board[nr * 8 + nf] == n) return true
            i += 2
        }
        // King
        val k = pieceOf(by, KING)
        i = 0
        while (i < 16) {
            val kf = f + KING_DELTAS[i]
            val kr = r + KING_DELTAS[i + 1]
            if (kf in 0..7 && kr in 0..7 && board[kr * 8 + kf] == k) return true
            i += 2
        }
        // Sliding pieces
        val bq = intArrayOf(pieceOf(by, BISHOP), pieceOf(by, QUEEN))
        val rq = intArrayOf(pieceOf(by, ROOK), pieceOf(by, QUEEN))
        i = 0
        while (i < 8) {
            val df = BISHOP_DIRS[i]
            val dr = BISHOP_DIRS[i + 1]
            var cf = f + df
            var cr = r + dr
            while (cf in 0..7 && cr in 0..7) {
                val p = board[cr * 8 + cf]
                if (p != 0) {
                    if (p == bq[0] || p == bq[1]) return true
                    break
                }
                cf += df; cr += dr
            }
            i += 2
        }
        i = 0
        while (i < 8) {
            val df = ROOK_DIRS[i]
            val dr = ROOK_DIRS[i + 1]
            var cf = f + df
            var cr = r + dr
            while (cf in 0..7 && cr in 0..7) {
                val p = board[cr * 8 + cf]
                if (p != 0) {
                    if (p == rq[0] || p == rq[1]) return true
                    break
                }
                cf += df; cr += dr
            }
            i += 2
        }
        return false
    }

    fun pseudoMoves(): List<Move> {
        val moves = ArrayList<Move>(48)
        val us = side
        val them = 1 - us
        for (sq in 0..63) {
            val p = board[sq]
            if (p == 0 || colorOf(p) != us) continue
            val f = sq % 8
            val r = sq / 8
            when (typeOf(p)) {
                PAWN -> {
                    val dir = if (us == WHITE) 8 else -8
                    val startRank = if (us == WHITE) 1 else 6
                    val promoRank = if (us == WHITE) 7 else 0
                    val one = sq + dir
                    if (one in 0..63 && board[one] == 0) {
                        if (one / 8 == promoRank) {
                            for (pr in intArrayOf(QUEEN, ROOK, BISHOP, KNIGHT)) moves.add(Move(sq, one, pr))
                        } else {
                            moves.add(Move(sq, one))
                            if (r == startRank) {
                                val two = sq + 2 * dir
                                if (two in 0..63 && board[two] == 0) moves.add(Move(sq, two, 0, FLAG_DOUBLE))
                            }
                        }
                    }
                    for (df in intArrayOf(-1, 1)) {
                        val nf = f + df
                        if (nf !in 0..7) continue
                        val t = (r + (if (us == WHITE) 1 else -1)) * 8 + nf
                        if (t !in 0..63) continue
                        val tp = board[t]
                        if (tp != 0 && colorOf(tp) == them) {
                            if (t / 8 == promoRank) {
                                for (pr in intArrayOf(QUEEN, ROOK, BISHOP, KNIGHT)) moves.add(Move(sq, t, pr))
                            } else {
                                moves.add(Move(sq, t))
                            }
                        } else if (t == ep && tp == 0) {
                            moves.add(Move(sq, t, 0, FLAG_EP))
                        }
                    }
                }
                KNIGHT -> {
                    var i = 0
                    while (i < 16) {
                        val nf = f + KNIGHT_DELTAS[i]
                        val nr = r + KNIGHT_DELTAS[i + 1]
                        if (nf in 0..7 && nr in 0..7) {
                            val t = nr * 8 + nf
                            val tp = board[t]
                            if (tp == 0 || colorOf(tp) == them) moves.add(Move(sq, t))
                        }
                        i += 2
                    }
                }
                KING -> {
                    var i = 0
                    while (i < 16) {
                        val nf = f + KING_DELTAS[i]
                        val nr = r + KING_DELTAS[i + 1]
                        if (nf in 0..7 && nr in 0..7) {
                            val t = nr * 8 + nf
                            val tp = board[t]
                            if (tp == 0 || colorOf(tp) == them) moves.add(Move(sq, t))
                        }
                        i += 2
                    }
                    // Castling (rights + empty squares; attack checks are enforced by legal filtering)
                    if (us == WHITE && sq == 4) {
                        if (castling and CASTLE_WK != 0 && board[5] == 0 && board[6] == 0 && board[7] == pieceOf(WHITE, ROOK)) {
                            if (!isAttacked(4, BLACK) && !isAttacked(5, BLACK) && !isAttacked(6, BLACK)) moves.add(Move(4, 6, 0, FLAG_CASTLE))
                        }
                        if (castling and CASTLE_WQ != 0 && board[3] == 0 && board[2] == 0 && board[1] == 0 && board[0] == pieceOf(WHITE, ROOK)) {
                            if (!isAttacked(4, BLACK) && !isAttacked(3, BLACK) && !isAttacked(2, BLACK)) moves.add(Move(4, 2, 0, FLAG_CASTLE))
                        }
                    } else if (us == BLACK && sq == 60) {
                        if (castling and CASTLE_BK != 0 && board[61] == 0 && board[62] == 0 && board[63] == pieceOf(BLACK, ROOK)) {
                            if (!isAttacked(60, WHITE) && !isAttacked(61, WHITE) && !isAttacked(62, WHITE)) moves.add(Move(60, 62, 0, FLAG_CASTLE))
                        }
                        if (castling and CASTLE_BQ != 0 && board[59] == 0 && board[58] == 0 && board[57] == 0 && board[56] == pieceOf(BLACK, ROOK)) {
                            if (!isAttacked(60, WHITE) && !isAttacked(59, WHITE) && !isAttacked(58, WHITE)) moves.add(Move(60, 58, 0, FLAG_CASTLE))
                        }
                    }
                }
                else -> {
                    val dirs: IntArray
                    if (typeOf(p) == BISHOP) dirs = BISHOP_DIRS
                    else if (typeOf(p) == ROOK) dirs = ROOK_DIRS
                    else dirs = intArrayOf(1, 1, 1, -1, -1, 1, -1, -1, 1, 0, -1, 0, 0, 1, 0, -1)
                    var i = 0
                    while (i < dirs.size) {
                        val df = dirs[i]
                        val dr = dirs[i + 1]
                        var cf = f + df
                        var cr = r + dr
                        while (cf in 0..7 && cr in 0..7) {
                            val t = cr * 8 + cf
                            val tp = board[t]
                            if (tp == 0) {
                                moves.add(Move(sq, t))
                            } else {
                                if (colorOf(tp) == them) moves.add(Move(sq, t))
                                break
                            }
                            cf += df; cr += dr
                        }
                        i += 2
                    }
                }
            }
        }
        return moves
    }

    fun legalMoves(): List<Move> {
        val pseudo = pseudoMoves()
        val out = ArrayList<Move>(pseudo.size)
        for (m in pseudo) {
            val next = apply(m)
            if (!next.isInCheck(side)) out.add(m)
        }
        return out
    }

    fun apply(move: Move): ChessState {
        val b = board.copyOf()
        val moving = b[move.from]
        if (moving == 0) return ChessState(b, side, castling, ep, halfmove, fullmove)
        val us = colorOf(moving)
        val type = typeOf(moving)
        val target = b[move.to]
        var newCastle = castling
        var newEp = -1
        var newHalf = halfmove + 1

        if (move.flag and FLAG_EP != 0) {
            val capSq = move.to - if (us == WHITE) 8 else -8
            if (capSq in 0..63) b[capSq] = 0
            newHalf = 0
        }
        if (target != 0) newHalf = 0

        b[move.to] = if (move.promo != 0) pieceOf(us, move.promo) else moving
        b[move.from] = 0

        if (type == PAWN) {
            newHalf = 0
            if (move.flag and FLAG_DOUBLE != 0) newEp = (move.from + move.to) / 2
        }
        if (type == KING) {
            newCastle = if (us == WHITE) newCastle and (CASTLE_BK or CASTLE_BQ) else newCastle and (CASTLE_WK or CASTLE_WQ)
            if (move.flag and FLAG_CASTLE != 0) {
                if (move.to > move.from) {
                    b[move.to - 1] = b[move.to + 1]
                    b[move.to + 1] = 0
                } else {
                    b[move.to + 1] = b[move.to - 2]
                    b[move.to - 2] = 0
                }
            }
        }
        // Rook moves / captures clear castling rights
        if (move.from == 0 || move.to == 0) newCastle = newCastle and CASTLE_WQ.inv()
        if (move.from == 7 || move.to == 7) newCastle = newCastle and CASTLE_WK.inv()
        if (move.from == 56 || move.to == 56) newCastle = newCastle and CASTLE_BQ.inv()
        if (move.from == 63 || move.to == 63) newCastle = newCastle and CASTLE_BK.inv()

        return ChessState(
            b,
            side = 1 - us,
            castling = newCastle,
            ep = newEp,
            halfmove = newHalf,
            fullmove = fullmove + if (us == BLACK) 1 else 0
        )
    }

    fun moveToSan(move: Move): String {
        val p = board[move.from]
        if (p == 0) return "?"
        val type = typeOf(p)
        val us = colorOf(p)
        val sb = StringBuilder()
        if (move.flag and FLAG_CASTLE != 0) {
            sb.append(if (move.to % 8 == 6) "O-O" else "O-O-O")
        } else if (type == PAWN) {
            if (move.from % 8 != move.to % 8) {
                sb.append('a' + move.from % 8).append('x')
            }
            sb.append(sqName(move.to))
            if (move.promo != 0) sb.append('=').append(pieceLetter(move.promo))
        } else {
            sb.append(pieceLetter(type))
            val others = legalMoves().filter {
                it.to == move.to && it.from != move.from && typeOf(board[it.from]) == type &&
                    colorOf(board[it.from]) == us
            }
            if (others.isNotEmpty()) {
                val sameFile = others.any { it.from % 8 == move.from % 8 }
                val sameRank = others.any { it.from / 8 == move.from / 8 }
                when {
                    !sameFile -> sb.append('a' + move.from % 8)
                    !sameRank -> sb.append(move.from / 8 + 1)
                    else -> sb.append(sqName(move.from))
                }
            }
            if (board[move.to] != 0) sb.append('x')
            sb.append(sqName(move.to))
        }
        val next = apply(move)
        if (next.isInCheck(next.side)) {
            sb.append(if (next.legalMoves().isEmpty()) '#' else '+')
        }
        return sb.toString()
    }

    fun parseSan(raw: String): Move? {
        var s = raw.trim()
        if (s.isEmpty()) return null
        s = s.replace("0-0-0", "O-O-O").replace("0-0", "O-O")
        s = s.replace("+", "").replace("#", "").replace("!", "").replace("?", "").replace(" ", "")
        // Strip result suffixes accidentally captured.
        if (s.endsWith("1-0")) s = s.removeSuffix("1-0")
        if (s.endsWith("0-1")) s = s.removeSuffix("0-1")
        if (s.endsWith("1/2-1/2")) s = s.removeSuffix("1/2-1/2")
        val moves = legalMoves()
        // exact SAN match first
        for (m in moves) {
            val san = moveToSan(m).replace("+", "").replace("#", "")
            if (san == s) return m
        }
        // tolerate promotion without '='
        val alt = s.replace("=", "")
        for (m in moves) {
            val san = moveToSan(m).replace("+", "").replace("#", "").replace("=", "")
            if (san == alt) return m
        }
        // tolerate missing disambiguation: match by destination/piece/promo
        return null
    }

    fun isInsufficientMaterial(): Boolean {
        var minors = 0
        for (sq in 0..63) {
            val p = board[sq]
            when (typeOf(p)) {
                PAWN, ROOK, QUEEN -> return false
                KNIGHT, BISHOP -> minors++
            }
        }
        return minors <= 1
    }

    /** Result if game over, else null. */
    fun resultIfOver(): String? {
        val legal = legalMoves()
        if (legal.isEmpty()) return if (isInCheck(side)) (if (side == WHITE) "0-1" else "1-0") else "1/2-1/2"
        if (isInsufficientMaterial()) return "1/2-1/2"
        if (halfmove >= 100) return "1/2-1/2"
        return null
    }
}

fun replaySan(movesSan: List<String>): Pair<ChessState, List<Move>> {
    var st = ChessState.start()
    val played = ArrayList<Move>(movesSan.size)
    for (san in movesSan) {
        val m = st.parseSan(san) ?: break
        played.add(m)
        st = st.apply(m)
    }
    return st to played
}
