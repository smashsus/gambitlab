package com.smashsus.gambitlab.core

data class OpeningLine(
    val eco: String,
    val name: String,
    val moves: List<String>,
    val isTrap: Boolean = false
)

class OpeningNode {
    val children = LinkedHashMap<String, OpeningNode>()
    var name: String? = null
    var eco: String = ""
    var isTrap: Boolean = false
}

/** Built-in opening book, opening explorer trie and a small collection of traps. */
object OpeningBook {

    private fun line(eco: String, name: String, vararg moves: String) =
        OpeningLine(eco, name, moves.toList())

    private fun trap(eco: String, name: String, vararg moves: String) =
        OpeningLine(eco, name, moves.toList(), isTrap = true)

    val lines: List<OpeningLine> = listOf(
        // 1.e4 e5
        line("C20", "King's Pawn Opening", "e4", "e5"),
        line("C23", "Bishop's Opening", "e4", "e5", "Bc4"),
        line("C25", "Vienna Game", "e4", "e5", "Nc3"),
        line("C25", "Vienna Game", "e4", "e5", "Nc3", "Nf6"),
        line("C30", "King's Gambit", "e4", "e5", "f4"),
        line("C33", "King's Gambit Accepted", "e4", "e5", "f4", "exf4"),
        line("C41", "Philidor Defense", "e4", "e5", "Nf3", "d6"),
        line("C42", "Petrov Defense", "e4", "e5", "Nf3", "Nf6"),
        line("C42", "Petrov Defense, Classical", "e4", "e5", "Nf3", "Nf6", "Nxe5"),
        line("C44", "King's Pawn Game", "e4", "e5", "Nf3", "Nc6"),
        line("C45", "Scotch Game", "e4", "e5", "Nf3", "Nc6", "d4"),
        line("C45", "Scotch Game", "e4", "e5", "Nf3", "Nc6", "d4", "exd4"),
        line("C50", "Italian Game", "e4", "e5", "Nf3", "Nc6", "Bc4"),
        line("C50", "Giuoco Piano", "e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5"),
        line("C50", "Giuoco Pianissimo", "e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "c3", "Nf6", "d3"),
        line("C55", "Two Knights Defense", "e4", "e5", "Nf3", "Nc6", "Bc4", "Nf6"),
        line("C60", "Ruy Lopez", "e4", "e5", "Nf3", "Nc6", "Bb5"),
        line("C65", "Ruy Lopez, Berlin Defense", "e4", "e5", "Nf3", "Nc6", "Bb5", "Nf6"),
        line("C70", "Ruy Lopez, Morphy Defense", "e4", "e5", "Nf3", "Nc6", "Bb5", "a6"),
        line("C78", "Ruy Lopez, Closed", "e4", "e5", "Nf3", "Nc6", "Bb5", "a6", "Ba4", "Nf6", "O-O", "Be7"),
        line("C20", "Wayward Queen Attack", "e4", "e5", "Qh5"),
        // 1.e4 others
        line("B20", "Sicilian Defense", "e4", "c5"),
        line("B22", "Sicilian Defense, Alapin", "e4", "c5", "c3"),
        line("B23", "Sicilian Defense, Closed", "e4", "c5", "Nc3"),
        line("B27", "Sicilian Defense", "e4", "c5", "Nf3"),
        line("B30", "Sicilian Defense, Old Sicilian", "e4", "c5", "Nf3", "Nc6"),
        line("B31", "Sicilian Defense, Rossolimo", "e4", "c5", "Nf3", "Nc6", "Bb5"),
        line("B40", "Sicilian Defense", "e4", "c5", "Nf3", "e6"),
        line("B41", "Sicilian Defense, Kan", "e4", "c5", "Nf3", "e6", "d4", "cxd4", "Nxd4", "a6"),
        line("B44", "Sicilian Defense, Taimanov", "e4", "c5", "Nf3", "e6", "d4", "cxd4", "Nxd4", "Nc6"),
        line("B50", "Sicilian Defense, Classical", "e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4"),
        line("B54", "Sicilian Defense, Dragon", "e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "g6"),
        line("B70", "Sicilian Defense, Dragon", "e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "g6", "Be3", "Bg7"),
        line("B90", "Sicilian Defense, Najdorf", "e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6"),
        line("C00", "French Defense", "e4", "e6"),
        line("C00", "French Defense, Advance", "e4", "e6", "d4", "d5", "e5"),
        line("C01", "French Defense, Exchange", "e4", "e6", "d4", "d5", "exd5"),
        line("C02", "French Defense, Advance", "e4", "e6", "d4", "d5", "e5", "c5"),
        line("C10", "French Defense, Main Line", "e4", "e6", "d4", "d5", "Nc3"),
        line("C11", "French Defense, Classical", "e4", "e6", "d4", "d5", "Nc3", "Nf6"),
        line("B10", "Caro-Kann Defense", "e4", "c6"),
        line("B12", "Caro-Kann Defense, Advance", "e4", "c6", "d4", "d5", "e5"),
        line("B13", "Caro-Kann Defense, Exchange", "e4", "c6", "d4", "d5", "exd5"),
        line("B15", "Caro-Kann Defense, Main Line", "e4", "c6", "d4", "d5", "Nc3"),
        line("B07", "Pirc Defense", "e4", "d6"),
        line("B07", "Pirc Defense, Classical", "e4", "d6", "d4", "Nf6", "Nc3", "g6"),
        line("B01", "Scandinavian Defense", "e4", "d5"),
        line("B01", "Scandinavian Defense", "e4", "d5", "exd5", "Qxd5"),
        line("B02", "Alekhine Defense", "e4", "Nf6"),
        line("B06", "Modern Defense", "e4", "g6"),
        line("B06", "Modern Defense", "e4", "g6", "d4", "Bg7"),
        // 1.d4
        line("D00", "Queen's Pawn Opening", "d4", "d5"),
        line("D00", "Queen's Pawn Opening", "d4", "Nf6"),
        line("D00", "London System", "d4", "d5", "Nf3", "Nf6", "Bf4"),
        line("D00", "Trompowsky Attack", "d4", "Nf6", "Bg5"),
        line("D06", "Queen's Gambit", "d4", "d5", "c4"),
        line("D10", "Slav Defense", "d4", "d5", "c4", "c6"),
        line("D10", "Slav Defense, Main Line", "d4", "d5", "c4", "c6", "Nf3", "Nf6"),
        line("D20", "Queen's Gambit Accepted", "d4", "d5", "c4", "dxc4"),
        line("D30", "Queen's Gambit Declined", "d4", "d5", "c4", "e6"),
        line("D35", "Queen's Gambit Declined, Exchange", "d4", "d5", "c4", "e6", "cxd5"),
        line("D37", "Queen's Gambit Declined, Main Line", "d4", "d5", "c4", "e6", "Nc3", "Nf6"),
        line("D37", "Queen's Gambit Declined", "d4", "d5", "c4", "e6", "Nf3", "Nf6"),
        line("A80", "Dutch Defense", "d4", "f5"),
        line("A43", "Old Benoni Defense", "d4", "c5"),
        line("A56", "Benoni Defense", "d4", "Nf6", "c4", "c5"),
        line("E20", "Nimzo-Indian Defense", "d4", "Nf6", "c4", "e6", "Nc3", "Bb4"),
        line("E12", "Queen's Indian Defense", "d4", "Nf6", "c4", "e6", "Nf3", "b6"),
        line("E60", "King's Indian Defense", "d4", "Nf6", "c4", "g6"),
        line("E60", "King's Indian Defense", "d4", "Nf6", "c4", "g6", "Nc3", "Bg7"),
        line("E70", "King's Indian Defense, Main Line", "d4", "Nf6", "c4", "g6", "Nc3", "Bg7", "e4", "d6"),
        line("E90", "King's Indian Defense, Classical", "d4", "Nf6", "c4", "g6", "Nc3", "Bg7", "e4", "d6", "Nf3"),
        line("A40", "Englund Gambit", "d4", "e5"),
        // Flank openings
        line("A10", "English Opening", "c4"),
        line("A15", "English Opening", "c4", "Nf6"),
        line("A20", "English Opening, Reversed Sicilian", "c4", "e5"),
        line("A25", "English Opening, Sicilian Reversed", "c4", "e5", "Nc3"),
        line("A30", "English Opening, Symmetrical", "c4", "c5"),
        line("A04", "Reti Opening", "Nf3"),
        line("A09", "Reti Opening", "Nf3", "d5", "c4"),
        line("A01", "Nimzo-Larsen Attack", "b3"),
        line("A02", "Bird Opening", "f4"),
        // Traps
        trap("C41", "Blackburne Shilling Gambit", "e4", "e5", "Nf3", "Nc6", "Bc4", "Nd4", "Nxe5", "Qg5"),
        trap("C57", "Fried Liver Attack", "e4", "e5", "Nf3", "Nc6", "Bc4", "Nf6", "Ng5", "d5", "exd5", "Nxd5", "Nxf7"),
        trap("C20", "Scholar's Mate", "e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7"),
        trap("C41", "Legal's Mate", "e4", "e5", "Nf3", "d6", "Bc4", "Bg4", "Nc3", "g6", "Nxe5", "Bxd1", "Bxf7", "Ke7", "Nd5"),
        trap("C42", "Stafford Gambit", "e4", "e5", "Nf3", "Nf6", "Nxe5", "Nc6", "Nxc6", "dxc6"),
        trap("C50", "Fried Liver: Bishop Sacrifice Line", "e4", "e5", "Nf3", "Nc6", "Bc4", "Nf6", "Ng5", "Bc5", "Nxf7", "Bxf2", "Kxf2", "Nxe4"),
        trap("C30", "King's Gambit: Muzio Trap", "e4", "e5", "f4", "exf4", "Nf3", "g5", "Bc4", "g4", "O-O"),
        trap("C20", "Napoleon Attack", "e4", "e5", "Qh5", "Nc6", "Bc4", "Nf6", "Qxf7")
    )

    private fun norm(s: String): String =
        s.replace("+", "").replace("#", "").replace("!", "").replace("?", "").replace("0-0", "O-O")

    /** Longest book line that is a prefix of [moves]; traps are only matched on the full trap line. */
    fun findOpening(moves: List<String>): OpeningLine? {
        val played = moves.map { norm(it).replace("0-0-0", "O-O-O") }
        var best: OpeningLine? = null
        var bestLen = 0
        for (l in lines) {
            if (l.moves.size > played.size) continue
            var ok = true
            for (i in l.moves.indices) {
                if (norm(l.moves[i]) != played[i]) { ok = false; break }
            }
            if (!ok) continue
            if (l.isTrap && l.moves.size != played.size) continue
            if (l.moves.size > bestLen || (best == null && l.moves.isNotEmpty())) {
                best = l
                bestLen = l.moves.size
            }
        }
        return best
    }

    fun search(query: String): List<OpeningLine> {
        if (query.isBlank()) return lines.filter { !it.isTrap }
        val q = query.trim().lowercase()
        return lines.filter { !it.isTrap && (it.name.lowercase().contains(q) || it.eco.lowercase().contains(q) || it.moves.joinToString(" ").lowercase().contains(q)) }
    }

    val traps: List<OpeningLine> get() = lines.filter { it.isTrap }

    val trieRoot: OpeningNode by lazy {
        val root = OpeningNode()
        for (l in lines) {
            var node = root
            for (m in l.moves) {
                val key = norm(m)
                node = node.children.getOrPut(key) { OpeningNode() }
            }
            if (!l.isTrap || node.name == null) {
                node.name = l.name
                node.eco = l.eco
                node.isTrap = node.isTrap || l.isTrap
            }
        }
        root
    }
}
