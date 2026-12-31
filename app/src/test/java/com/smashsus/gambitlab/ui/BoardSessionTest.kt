package com.smashsus.gambitlab.ui

import com.smashsus.gambitlab.core.sqName
import org.junit.Assert.assertEquals
import org.junit.Test

class BoardSessionTest {
    @Test fun quadraUndoReturnsControlToRedAfterCpuReplies() {
        val match = QuadraMatch()
        val start = match.current
        repeat(4) { match.play(match.current.legalMoves().first()) }
        match.undo(cpu = false)
        assertEquals(3, match.current.moveCount)
        match.undo(cpu = true)
        assertEquals(start, match.current)
    }

    @Test fun revisitingAnExistingMovePreservesTheLineUntilAnAlternativeIsPlayed() {
        val session = BoardSession()
        fun play(uci: String) = session.play(session.current.state.legalMoves().single {
            sqName(it.from) + sqName(it.to) == uci
        })
        play("e2e4")
        play("e7e5")
        play("g1f3")
        session.seek(0)
        play("e2e4")
        assertEquals(4, session.line.size)
        assertEquals(1, session.ply)
        play("c7c5")
        assertEquals(listOf("e4", "c5"), session.line.drop(1).map { it.san })
        assertEquals(2, session.ply)
        session.reset()
        assertEquals(0, session.ply)
        assertEquals(1, session.line.size)
    }
}
