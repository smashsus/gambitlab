package com.smashsus.gambitlab.core

/** A parsed PGN game. */
data class PgnGame(
    val headers: Map<String, String>,
    val movesSan: List<String>,
    val result: String,
    val startFen: String? = null
) {
    val white: String get() = headers["White"] ?: "White"
    val black: String get() = headers["Black"] ?: "Black"
    val whiteElo: Int get() = headers["WhiteElo"]?.toIntOrNull() ?: 0
    val blackElo: Int get() = headers["BlackElo"]?.toIntOrNull() ?: 0
    val date: String get() = (headers["UTCDate"] ?: headers["Date"] ?: "").replace('.', '-')
    val timeControl: String get() = headers["TimeControl"] ?: ""
    val eco: String get() = headers["ECO"] ?: ""
    val event: String get() = headers["Event"] ?: ""
    val termination: String get() = headers["Termination"] ?: ""
    val variant: String get() = headers["Variant"] ?: "Standard"
}

/**
 * A stored game. [movesSan] is the canonical move list; [rawPgn] keeps the original text for export.
 */
data class GameRecord(
    val id: String,
    val source: String,          // "chess.com" | "pgn"
    val url: String = "",
    val white: String,
    val black: String,
    val whiteElo: Int = 0,
    val blackElo: Int = 0,
    val result: String,          // "1-0" | "0-1" | "1/2-1/2" | "*"
    val date: String = "",
    val timeControl: String = "",
    val timeClass: String = "rapid",
    val eco: String = "",
    val opening: String = "",
    val event: String = "",
    val movesSan: List<String> = emptyList(),
    val startFen: String? = null,
    val rawPgn: String = "",
    val addedAt: Long = 0L,
    val analyzed: Boolean = false
) {
    val moveCount: Int get() = movesSan.size
}

/** One move's verdict inside a game report. */
data class MoveAnalysis(
    val ply: Int,
    val moveNumber: Int,
    val san: String,
    val color: Int,
    val classification: String,  // best | excellent | good | inaccuracy | mistake | blunder
    val cpLoss: Int,
    val evalBefore: Int,         // white POV centipawns (before the move)
    val evalAfter: Int,          // white POV centipawns (after the move)
    val bestMoveSan: String = "",
    val accuracy: Double = 100.0,
    val isMate: Boolean = false
)

/** Full-game analysis result. */
data class AnalysisReport(
    val gameId: String,
    val depth: Int = 0,
    val moveTimeMs: Long = 0,
    val whiteAccuracy: Double = 0.0,
    val blackAccuracy: Double = 0.0,
    val whiteAcpl: Int = 0,
    val blackAcpl: Int = 0,
    val whiteCounts: Map<String, Int> = emptyMap(),
    val blackCounts: Map<String, Int> = emptyMap(),
    val moves: List<MoveAnalysis> = emptyList(),
    val evalGraph: List<Int> = emptyList(), // white POV cp after each ply, index 0 = start
    val whitePhaseAccuracy: List<Double> = emptyList(), // opening, middlegame, endgame
    val blackPhaseAccuracy: List<Double> = emptyList(),
    val openingName: String = "",
    val createdAt: Long = 0L,
    val summary: String = ""
) {
    val totalBlunders: Int get() = (whiteCounts["blunder"] ?: 0) + (blackCounts["blunder"] ?: 0)
    val totalMistakes: Int get() = (whiteCounts["mistake"] ?: 0) + (blackCounts["mistake"] ?: 0)
    val totalInaccuracies: Int get() = (whiteCounts["inaccuracy"] ?: 0) + (blackCounts["inaccuracy"] ?: 0)
}

/** Progress of the background analysis queue. */
data class QueueState(
    val running: Boolean = false,
    val total: Int = 0,
    val done: Int = 0,
    val currentGameId: String? = null,
    val currentPly: Int = 0,
    val currentTotalPlies: Int = 0,
    val message: String = ""
)

data class Puzzle(
    val id: String,
    val title: String,
    val theme: String,
    val fen: String,
    val solutionSan: List<String>,
    val sideToMove: Int = WHITE,
    val rating: Int = 1200,
    val explanation: String = ""
)

data class PuzzleProgress(
    val solved: Set<String> = emptySet(),
    val attempted: Int = 0,
    val solvedCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
)
