package com.smashsus.gambitlab

import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.core.ChessState
import com.smashsus.gambitlab.core.Engine
import com.smashsus.gambitlab.core.FP_BLUE
import com.smashsus.gambitlab.core.FP_RED
import com.smashsus.gambitlab.core.FP_SIZE
import com.smashsus.gambitlab.core.FP_SQUARES
import com.smashsus.gambitlab.core.FourPlayerState
import com.smashsus.gambitlab.core.FpMove
import com.smashsus.gambitlab.core.KING
import com.smashsus.gambitlab.core.OpeningBook
import com.smashsus.gambitlab.core.PAWN
import com.smashsus.gambitlab.core.Pgn
import com.smashsus.gambitlab.core.PuzzleBank
import com.smashsus.gambitlab.core.QUEEN
import com.smashsus.gambitlab.core.StatsCalculator
import com.smashsus.gambitlab.core.fpPieceOf
import com.smashsus.gambitlab.core.fpSq
import com.smashsus.gambitlab.core.fpTypeOf
import com.smashsus.gambitlab.core.fpCol
import com.smashsus.gambitlab.core.fpRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {

    private fun perft(st: ChessState, depth: Int): Long {
        if (depth == 0) return 1
        var nodes = 0L
        for (m in st.legalMoves()) nodes += perft(st.apply(m), depth - 1)
        return nodes
    }

    @Test
    fun perftStartPosition() {
        val st = ChessState.start()
        assertEquals(20L, perft(st, 1))
        assertEquals(400L, perft(st, 2))
        assertEquals(8902L, perft(st, 3))
        assertEquals(197281L, perft(st, 4))
    }

    @Test
    fun perftKiwipete() {
        val st = ChessState.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")
        assertEquals(48L, perft(st, 1))
        assertEquals(2039L, perft(st, 2))
        assertEquals(97862L, perft(st, 3))
    }

    @Test
    fun fenRoundTrip() {
        val fens = listOf(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1"
        )
        for (f in fens) assertEquals(f, ChessState.fromFen(f).toFen())
    }

    @Test
    fun everyOpeningLineIsLegal() {
        for (l in OpeningBook.lines) {
            var st = ChessState.start()
            for (san in l.moves) {
                val m = st.parseSan(san)
                assertNotNull("Illegal move $san in ${l.name}", m)
                st = st.apply(m!!)
            }
        }
        assertEquals(90, OpeningBook.lines.size)
        assertTrue(OpeningBook.traps.isNotEmpty())
        assertEquals(10, PuzzleBank.puzzles.size)
    }

    @Test
    fun everyPuzzleSolutionIsLegalAndMateClaimsHold() {
        for (p in PuzzleBank.puzzles) {
            val st = ChessState.fromFen(p.fen)
            val m = st.parseSan(p.solutionSan[0])
            assertNotNull("Puzzle ${p.id} first move illegal", m)
            assertEquals(p.solutionSan[0], st.moveToSan(m!!))
            val next = st.apply(m)
            if (p.solutionSan[0].endsWith("#")) {
                assertTrue("Puzzle ${p.id} is not mate", next.isInCheck(next.side) && next.legalMoves().isEmpty())
            }
        }
    }

    @Test
    fun engineFindsMateInOne() {
        val st = ChessState.fromFen(PuzzleBank.puzzles[0].fen)
        val r = Engine().search(st, Engine.Limits(maxDepth = 4, timeMs = 1500))
        assertEquals("Ra8#", r.bestMove?.let { st.moveToSan(it) })
        assertTrue(r.scoreCp > 90000)
    }

    @Test
    fun engineSearchIsRealistic() {
        val st = ChessState.start()
        val r = Engine().search(st, Engine.Limits(maxDepth = 4, timeMs = 1500))
        assertNotNull(r.bestMove)
        assertTrue("Depth should reach at least 3", r.depth >= 3)
        assertTrue("Node count should be far above the old bogus 244", r.nodes > 500)
        assertTrue(r.scoreCp in -100..100)
    }

    private val samplePgn = """
        [Event "Test"]
        [White "Alice"]
        [Black "Bob"]
        [Result "1-0"]
        [TimeControl "300+3"]
        [ECO "C50"]

        1. e4 e5 2. Nf3 Nc6 3. Bc4 Bc5 (3... Nf6 4. Ng5) 4. c3 Nf6 {comment} 5. d4 exd4 6. cxd4 Bb4+ 7. Nc3 Nxe4 8. O-O Bxc3 9. d5 1-0

        [Event "Second"]
        [White "Carl"]
        [Black "Dan"]
        [Result "0-1"]

        1. d4 d5 2. c4 e6 0-1
    """.trimIndent()

    @Test
    fun pgnParsesMultipleGamesAndBuildsRecords() {
        val games = Pgn.parse(samplePgn)
        assertEquals(2, games.size)
        assertTrue(Pgn.isValid(games[0]))
        assertTrue(Pgn.isValid(games[1]))
        val rec = Pgn.toRecord(games[0], "pgn")
        assertNotNull(rec)
        assertEquals("blitz", rec!!.timeClass)
        assertEquals("Alice", rec.white)
        assertEquals(17, rec.movesSan.size)

        val back = Pgn.parse(Pgn.recordToPgn(rec))
        assertEquals(1, back.size)
        assertEquals(rec.movesSan, back[0].movesSan)
        assertEquals(rec.white, back[0].white)
    }

    @Test
    fun analysisProducesConsistentReport() {
        val rec = Pgn.toRecord(Pgn.parse(samplePgn)[0], "pgn")!!
        val report = AnalysisEngine.analyzeGame(rec, AnalysisEngine.Settings(moveTimeMs = 40, maxDepth = 3))
        assertEquals(rec.movesSan.size, report.moves.size)
        assertEquals(rec.movesSan.size + 1, report.evalGraph.size)
        assertTrue(report.whiteAccuracy in 0.0..100.0)
        assertTrue(report.blackAccuracy in 0.0..100.0)
        val valid = setOf("best", "excellent", "good", "inaccuracy", "mistake", "blunder")
        for (m in report.moves) assertTrue("bad class ${m.classification}", m.classification in valid)
        val total = report.whiteCounts.values.sum() + report.blackCounts.values.sum()
        assertEquals(rec.movesSan.size, total)
        // The "best move" is always labelled best.
        for (m in report.moves) {
            if (m.san == m.bestMoveSan) assertEquals("best", m.classification)
        }
    }

    @Test
    fun statsRespectUsernameAndScore() {
        val games = Pgn.parse(samplePgn).mapNotNull { Pgn.toRecord(it, "pgn") }
        val forAlice = StatsCalculator.compute(games, emptyMap(), "Alice")
        assertEquals(2, forAlice.totalGames)
        assertEquals(1, forAlice.includedGames)
        assertEquals(1, forAlice.wins)
        assertEquals(100.0, forAlice.scorePct, 0.001)
        assertEquals(1, forAlice.asWhite.games)

        val forBob = StatsCalculator.compute(games, emptyMap(), "Bob")
        assertEquals(1, forBob.includedGames)
        assertEquals(1, forBob.losses)
        assertEquals(0.0, forBob.scorePct, 0.001)
    }

    @Test
    fun fourPlayerInitialPositionAndElimination() {
        val start = FourPlayerState.initial()
        assertEquals(4, start.activeColors().size)
        assertEquals(20, start.legalMoves().size)
        assertTrue(start.isActive(FP_RED))

        // A board where Blue has no pieces at all: resolving should eliminate Blue.
        val board = IntArray(FP_SQUARES)
        board[fpSq(5, 5)] = fpPieceOf(FP_RED, KING)
        board[fpSq(8, 8)] = fpPieceOf(2, KING)
        board[fpSq(11, 2)] = fpPieceOf(3, KING)
        val waitingBlue = FourPlayerState(board, FP_BLUE, 0, 0, null, -1, "")
        val resolved = waitingBlue.resolve()
        assertTrue("Blue should be eliminated", !resolved.isActive(FP_BLUE))
        assertEquals("Elimination note expected", true, resolved.note.contains("Blue"))
        assertTrue(resolved.winner < 0)
        assertTrue(resolved.turn != FP_BLUE)
    }

    @Test
    fun fourPlayerPawnPromotesToQueen() {
        // Red pawn one step from its promotion line (row 7) with a clear square ahead.
        val board = IntArray(FP_SQUARES)
        board[fpSq(6, 5)] = fpPieceOf(FP_RED, PAWN)
        board[fpSq(5, 5)] = fpPieceOf(FP_RED, KING)
        board[fpSq(13, 3)] = fpPieceOf(FP_BLUE, KING)
        board[fpSq(13, 10)] = fpPieceOf(2, KING)
        board[fpSq(3, 0)] = fpPieceOf(3, KING)
        val st = FourPlayerState(board, FP_RED, 0, 0, null, -1, "")
        val push = st.legalMoves().firstOrNull { it.from == fpSq(6, 5) && it.to == fpSq(7, 5) }
        assertNotNull("Pawn push should be legal", push)
        val after = st.applyMove(push!!)
        val promoted = after.board[fpSq(7, 5)]
        assertEquals("Promoted piece should be a Red queen", QUEEN, fpTypeOf(promoted))
        assertEquals("Row should stay on the promotion line", 7, fpRow(fpSq(7, 5)))
        assertEquals(5, fpCol(fpSq(7, 5)))
        val move = FpMove(fpSq(6, 5), fpSq(7, 5))
        assertTrue(st.notation(move).endsWith("=Q"))
    }
}
