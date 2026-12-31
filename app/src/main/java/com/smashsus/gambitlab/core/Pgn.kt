package com.smashsus.gambitlab.core

import java.security.MessageDigest

/** PGN parsing, game validation and conversion to stored records. */
object Pgn {

    private val HEADER_REGEX = Regex("""^\[(\w+)\s+"(.*)"\]\s*$""")

    fun parse(text: String): List<PgnGame> {
        val games = ArrayList<PgnGame>()
        val src = text.replace("\r\n", "\n").replace('\r', '\n')
        var i = 0
        val n = src.length
        while (i < n) {
            // skip whitespace and stray BOM
            while (i < n && (src[i].isWhitespace() || src[i] == '\uFEFF')) i++
            if (i >= n) break
            val headers = LinkedHashMap<String, String>()
            // Header section
            while (i < n) {
                var j = i
                while (j < n && src[j].isWhitespace()) j++
                if (j >= n || src[j] != '[') { i = j; break }
                val lineEnd = src.indexOf('\n', j).let { if (it < 0) n else it }
                val line = src.substring(j, lineEnd).trim()
                val m = HEADER_REGEX.matchEntire(line)
                if (m == null) {
                    // Not a header line; move on to movetext.
                    i = j
                    break
                }
                headers[m.groupValues[1]] = m.groupValues[2]
                i = lineEnd + 1
            }
            if (i > n) i = n
            // Movetext section
            val tokens = ArrayList<String>()
            var result = "*"
            var endOfGame = false
            while (i < n && !endOfGame) {
                val c = src[i]
                when {
                    c == '{' -> {
                        val close = src.indexOf('}', i + 1)
                        i = if (close < 0) n else close + 1
                    }
                    c == ';' -> {
                        val nl = src.indexOf('\n', i + 1)
                        i = if (nl < 0) n else nl + 1
                    }
                    c == '(' -> {
                        var depth = 1
                        i++
                        while (i < n && depth > 0) {
                            when (src[i]) {
                                '(' -> depth++
                                ')' -> depth--
                                '{' -> {
                                    val close = src.indexOf('}', i + 1)
                                    i = if (close < 0) n else close
                                }
                            }
                            i++
                        }
                    }
                    c == '$' -> {
                        i++
                        while (i < n && src[i].isDigit()) i++
                    }
                    c.isWhitespace() -> i++
                    c == '[' && (i == 0 || src[i - 1] == '\n') -> {
                        // A new game's header block starts here.
                        endOfGame = true
                    }
                    c.isDigit() -> {
                        // Move number ("12." / "12...") or a result token.
                        if (src.startsWith("1-0", i)) { result = "1-0"; endOfGame = true; i += 3 }
                        else if (src.startsWith("0-1", i)) { result = "0-1"; endOfGame = true; i += 3 }
                        else if (src.startsWith("1/2-1/2", i)) { result = "1/2-1/2"; endOfGame = true; i += 7 }
                        else if (src[i] == '0' && src.startsWith("*", i + 1)) { result = "*"; endOfGame = true; i += 2 }
                        else {
                            // Skip digits and dots.
                            while (i < n && (src[i].isDigit() || src[i] == '.')) i++
                        }
                    }
                    c == '*' -> { result = "*"; endOfGame = true; i++ }
                    c.isLetter() -> {
                        // Read a SAN-looking token.
                        val start = i
                        while (i < n && isSanChar(src[i])) i++
                        val tok = src.substring(start, i)
                        val clean = tok.trimEnd('!', '?')
                        if (clean.equals("e.p", true) || clean.equals("ep", true)) {
                            // ignore en passant markers
                        } else if (clean.isNotEmpty()) {
                            tokens.add(clean)
                        }
                    }
                    else -> i++
                }
            }
            if (headers.isNotEmpty() || tokens.isNotEmpty()) {
                val fen = headers["FEN"]
                games.add(PgnGame(headers, tokens, result, fen))
            }
        }
        return games
    }

    private fun isSanChar(c: Char): Boolean {
        return c.isLetterOrDigit() || c == '=' || c == '+' || c == '#' || c == '-' || c == '!' || c == '?' ||
            c == '/' || c == 'x' || c == 'O' || c == '@' || c == '_' || c == '.'
    }

    /** Validate that all SAN moves replay legally from the starting position. */
    fun isValid(g: PgnGame): Boolean {
        val variant = g.variant.lowercase()
        if (variant.isNotEmpty() && variant != "standard" && variant != "chess" && variant != "fromposition") {
            // Only standard-like positions replay with standard rules.
            if (g.startFen == null) return false
        }
        val st = if (g.startFen != null) ChessState.fromFen(g.startFen) else ChessState.start()
        return replay(g, st).second
    }

    /** Returns final state and whether every SAN token was legal. */
    private fun replay(g: PgnGame, start: ChessState): Pair<ChessState, Boolean> {
        var st = start
        var ok = true
        for (san in g.movesSan) {
            val m = st.parseSan(san)
            if (m == null) { ok = false; break }
            st = st.apply(m)
        }
        return st to ok
    }

    fun timeClassFor(timeControl: String, url: String = ""): String {
        if (url.contains("/daily/") || timeControl == "-" || timeControl.startsWith("1/")) return "daily"
        val base = timeControl.substringBefore('+').toIntOrNull() ?: return "classic"
        return when {
            base in 1..179 -> "bullet"
            base in 180..599 -> "blitz"
            base in 600..1799 -> "rapid"
            else -> "classic"
        }
    }

    fun idFor(g: PgnGame): String {
        val key = listOf(g.white, g.black, g.date, g.movesSan.joinToString(" ")).joinToString("|")
        val md = MessageDigest.getInstance("MD5").digest(key.toByteArray())
        return md.joinToString("") { "%02x".format(it) }.substring(0, 16)
    }

    fun toRecord(g: PgnGame, source: String, url: String = "", now: Long = System.currentTimeMillis()): GameRecord? {
        if (g.movesSan.isEmpty()) return null
        if (!isValid(g)) return null
        val opening = OpeningBook.findOpening(g.movesSan)
        val tc = g.timeControl
        return GameRecord(
            id = idFor(g),
            source = source,
            url = url,
            white = g.white,
            black = g.black,
            whiteElo = g.whiteElo,
            blackElo = g.blackElo,
            result = g.result,
            date = g.date,
            timeControl = tc,
            timeClass = timeClassFor(tc, url),
            eco = g.eco.ifBlank { opening?.eco ?: "" },
            opening = opening?.name ?: g.headers["Opening"] ?: "Unknown opening",
            event = g.event,
            movesSan = g.movesSan,
            startFen = g.startFen,
            rawPgn = toPgn(g),
            addedAt = now,
            analyzed = false
        )
    }

    fun toPgn(g: PgnGame): String {
        val sb = StringBuilder()
        for ((k, v) in g.headers) sb.append("[$k \"$v\"]\n")
        if (g.headers.isNotEmpty()) sb.append('\n')
        sb.append(g.movesSan.joinToString(" ")).append(' ').append(g.result).append('\n')
        return sb.toString()
    }

    fun recordToPgn(r: GameRecord): String {
        if (r.rawPgn.isNotBlank()) return r.rawPgn
        val sb = StringBuilder()
        sb.append("[Event \"").append(r.event).append("\"]\n")
        sb.append("[Site \"").append(r.source).append("\"]\n")
        sb.append("[Date \"").append(r.date.replace('-', '.')).append("\"]\n")
        sb.append("[White \"").append(r.white).append("\"]\n")
        sb.append("[Black \"").append(r.black).append("\"]\n")
        sb.append("[Result \"").append(r.result).append("\"]\n")
        if (r.whiteElo > 0) sb.append("[WhiteElo \"").append(r.whiteElo).append("\"]\n")
        if (r.blackElo > 0) sb.append("[BlackElo \"").append(r.blackElo).append("\"]\n")
        if (r.timeControl.isNotBlank()) sb.append("[TimeControl \"").append(r.timeControl).append("\"]\n")
        if (r.eco.isNotBlank()) sb.append("[ECO \"").append(r.eco).append("\"]\n")
        if (r.startFen != null) {
            sb.append("[SetUp \"1\"]\n[FEN \"").append(r.startFen).append("\"]\n")
        }
        sb.append('\n')
        var moveNo = 1
        var whiteStarts = true
        if (r.startFen != null) {
            val st = ChessState.fromFen(r.startFen)
            whiteStarts = st.side == WHITE
            moveNo = st.fullmove.coerceAtLeast(1)
            if (!whiteStarts) sb.append("$moveNo... ")
        }
        for (i in r.movesSan.indices) {
            if ((i % 2 == 0) == whiteStarts) sb.append(moveNo).append(". ")
            sb.append(r.movesSan[i]).append(' ')
            if ((i % 2 == 0) != whiteStarts) moveNo++
        }
        sb.append(r.result).append('\n')
        return sb.toString()
    }
}
