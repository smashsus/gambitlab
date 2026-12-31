package com.smashsus.gambitlab.core

/** Built-in tactics trainer: every puzzle is validated in unit tests. */
object PuzzleBank {
    val puzzles: List<Puzzle> = listOf(
        Puzzle(
            id = "p01", title = "Back-rank finish", theme = "Back rank mate", rating = 800,
            fen = "6k1/5ppp/8/8/8/8/8/R6K w - - 0 1", solutionSan = listOf("Ra8#"),
            explanation = "The rook slides to the empty eighth rank. The king's own pawns lock the escape squares."
        ),
        Puzzle(
            id = "p02", title = "Queen guards the box", theme = "Mate in 1", rating = 850,
            fen = "6k1/8/5K2/8/8/8/8/6Q1 w - - 0 1", solutionSan = listOf("Qg7#"),
            explanation = "The queen steps next to the king, protected by your own king."
        ),
        Puzzle(
            id = "p03", title = "Smothered mate", theme = "Smothered mate", rating = 1000,
            fen = "6rk/6pp/8/6N1/8/8/8/6K1 w - - 0 1", solutionSan = listOf("Nf7#"),
            explanation = "A knight check cannot be blocked. The rook and pawns trap their own king."
        ),
        Puzzle(
            id = "p04", title = "Scholar's finish", theme = "Weak f7", rating = 700,
            fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
            solutionSan = listOf("Qxf7#"),
            explanation = "The bishop on c4 supports the queen on f7. Black's king cannot take."
        ),
        Puzzle(
            id = "p05", title = "Promotion with check", theme = "Promotion", rating = 800,
            fen = "7k/5P1p/8/8/8/8/8/6K1 w - - 0 1", solutionSan = listOf("f8=Q#"),
            explanation = "Promote on f8. The new queen covers g8 and g7 while the king covers g7."
        ),
        Puzzle(
            id = "p06", title = "Royal fork", theme = "Knight fork", rating = 900,
            fen = "r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1", solutionSan = listOf("Nc7+"),
            explanation = "Nc7+ attacks the king on e8 and the rook on a8 at the same time."
        ),
        Puzzle(
            id = "p07", title = "Rook takes the back rank", theme = "Back rank mate", rating = 900,
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", solutionSan = listOf("Rd8#"),
            explanation = "Rd8 delivers mate on the eighth rank; black's pawns cannot come back to defend."
        ),
        Puzzle(
            id = "p08", title = "Queen to the corner", theme = "Mate in 1", rating = 800,
            fen = "6k1/5ppp/8/8/8/8/5PPP/Q5K1 w - - 0 1", solutionSan = listOf("Qa8#"),
            explanation = "Qa8 hits the king along the eighth rank and no defensive piece can interpose."
        ),
        Puzzle(
            id = "p09", title = "Arabian mate", theme = "Knight and rook", rating = 1100,
            fen = "7k/8/5N2/8/8/8/8/6KR w - - 0 1", solutionSan = listOf("Rh7#"),
            explanation = "The rook lands on h7 protected by the knight on f6; g8 is covered by the knight."
        ),
        Puzzle(
            id = "p10", title = "Exchange on the eighth", theme = "Back rank mate", rating = 950,
            fen = "3r2k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", solutionSan = listOf("Rxd8#"),
            explanation = "Trading rooks on d8 removes the last defender of the back rank and mates."
        )
    )

    fun byId(id: String): Puzzle? = puzzles.firstOrNull { it.id == id }
}
