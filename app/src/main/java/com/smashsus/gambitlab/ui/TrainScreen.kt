package com.smashsus.gambitlab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.ChessState
import com.smashsus.gambitlab.core.Move
import com.smashsus.gambitlab.core.OpeningBook
import com.smashsus.gambitlab.core.OpeningLine
import com.smashsus.gambitlab.core.Puzzle
import com.smashsus.gambitlab.core.PuzzleBank
import com.smashsus.gambitlab.core.colorOf
import com.smashsus.gambitlab.data.AppGraph
import com.smashsus.gambitlab.data.AppState

@Composable
fun TrainScreen(state: AppState) {
    var tab by remember { mutableStateOf("puzzles") }
    var activePuzzle by remember { mutableStateOf<Puzzle?>(null) }
    var activeLine by remember { mutableStateOf<OpeningLine?>(null) }
    var query by remember { mutableStateOf("") }

    val puzzle = activePuzzle
    if (puzzle != null) {
        PuzzleSolver(puzzle = puzzle, onBack = { activePuzzle = null })
        return
    }
    val line = activeLine
    if (line != null) {
        OpeningDetail(line = line, onBack = { activeLine = null })
        return
    }

    val palette = paletteFor(state.settings.boardTheme)
    val puzzles = PuzzleBank.puzzles
    val progress = state.puzzles

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Train", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Tactics, openings and traps — all free",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Puzzles", tab == "puzzles", { tab = "puzzles" })
                    ChoiceChip("Openings", tab == "openings", { tab = "openings" })
                    ChoiceChip("Traps", tab == "traps", { tab = "traps" }, accent = Amber)
                }
            }
        }

        when (tab) {
            "puzzles" -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Solved", "${progress.solved.size}/${puzzles.size}", Modifier.weight(1f), caption = "unique puzzles")
                        StatTile("Streak", "${progress.currentStreak}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary, caption = "best ${progress.bestStreak}")
                        StatTile("Attempts", "${progress.attempted}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.tertiary, caption = "${progress.solvedCount} solved")
                    }
                }
                items(puzzles, key = { it.id }) { p ->
                    val solved = p.id in progress.solved
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activePuzzle = p },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${p.theme} · ${p.rating} rated · ${p.solutionSan.size} move(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (solved) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Solved", tint = MaterialTheme.colorScheme.primary)
                            } else {
                                Pill("${p.rating}", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }
            "openings" -> {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search 80+ opening lines…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                val results = remember(query) { OpeningBook.search(query) }
                if (results.isEmpty()) {
                    item {
                        InfoCard {
                            Text("No openings matched \"$query\".", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                items(results, key = { it.eco + it.name + it.moves.joinToString() }) { o ->
                    OpeningRow(o) { activeLine = o }
                }
            }
            else -> {
                item {
                    InfoCard {
                        Text("Opening traps", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "These lines win material fast against careless opponents. Step through each trap to see the idea, and never fall for the same trick twice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(OpeningBook.traps, key = { "trap" + it.eco + it.name + it.moves.joinToString() }) { t ->
                    OpeningRow(t, accent = Amber) { activeLine = t }
                }
            }
        }
    }
}

@Composable
private fun OpeningRow(line: OpeningLine, accent: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(line.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Pill(line.eco, accent)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                line.moves.chunked(2).joinToString(" ") { it.joinToString(" ") } + if (line.isTrap) "  ⚠ trap" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun OpeningDetail(line: OpeningLine, onBack: () -> Unit) {
    val states = remember(line) {
        val list = ArrayList<ChessState>()
        var st = ChessState.start()
        list.add(st)
        for (san in line.moves) {
            val mv: Move? = st.parseSan(san)
            if (mv == null) break
            st = st.apply(mv)
            list.add(st)
        }
        list
    }
    var ply by remember(line) { mutableStateOf(0) }
    val safe = ply.coerceIn(0, states.lastIndex)
    val cur = states[safe]
    val checkSq = if (cur.isInCheck(cur.side)) cur.kingSquare(cur.side) else null
    val state = AppGraph.store.state.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text(line.name, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                Text(
                    "${line.eco} · ${if (line.isTrap) "Trap line" else "Opening line"} · ${line.moves.size} plies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        StandardBoard(
            state = cur,
            modifier = Modifier.fillMaxWidth(),
            checkSquare = checkSq,
            palette = paletteFor(state.settings.boardTheme)
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = { ply = 0 }, enabled = safe > 0) { Text("⏮") }
            IconButton(onClick = { ply = (safe - 1).coerceAtLeast(0) }, enabled = safe > 0) { Text("◀", style = MaterialTheme.typography.titleLarge) }
            Text("Ply $safe / ${states.lastIndex}", style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = { ply = (safe + 1).coerceAtMost(states.lastIndex) }, enabled = safe < states.lastIndex) { Text("▶", style = MaterialTheme.typography.titleMedium) }
            TextButton(onClick = { ply = states.lastIndex }, enabled = safe < states.lastIndex) { Text("⏭") }
        }
        InfoCard {
            Text("Moves", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                line.moves.forEachIndexed { i, san ->
                    val plyNo = i + 1
                    val label = if (i % 2 == 0) "${i / 2 + 1}. $san" else "$san"
                    ChoiceChip(
                        text = label,
                        selected = safe == plyNo,
                        onClick = { ply = plyNo }
                    )
                }
            }
            if (line.isTrap) {
                Spacer(Modifier.height(10.dp))
                Row {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Amber, modifier = Modifier.width(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Trap: the tempting continuation lets the opponent win material or mate. Step through the moves to see where it goes wrong.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onBack) { Text("Back to all openings") }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun PuzzleSolver(puzzle: Puzzle, onBack: () -> Unit) {
    val store = AppGraph.store
    val state = store.state.value
    val palette = paletteFor(state.settings.boardTheme)

    var startState by remember(puzzle.id) { mutableStateOf(ChessState.fromFen(puzzle.fen)) }
    var positions by remember(puzzle.id) { mutableStateOf(listOf(startState)) }
    var moveObjs by remember(puzzle.id) { mutableStateOf(listOf<Move>()) }
    var selected by remember(puzzle.id) { mutableStateOf<Int?>(null) }
    var step by remember(puzzle.id) { mutableStateOf(0) } // index into solutionSan of the expected move
    var status by remember(puzzle.id) { mutableStateOf("") }
    var solved by remember(puzzle.id) { mutableStateOf(false) }
    var revealed by remember(puzzle.id) { mutableStateOf(false) }
    var failedOnce by remember(puzzle.id) { mutableStateOf(false) }

    val current = positions.last()
    val userTurn = step % 2 == 0 && !solved && !revealed && status != "wrong"

    fun reset() {
        startState = ChessState.fromFen(puzzle.fen)
        positions = listOf(startState)
        moveObjs = emptyList()
        selected = null
        step = 0
        status = ""
        solved = false
        revealed = false
        failedOnce = false
    }

    fun advanceAutomated() {
        // After the user's move, play the opponent's reply from the solution if present.
        var s = step
        var pos = positions
        var objs = moveObjs
        var safety = 0
        var failed = false
        while (s < puzzle.solutionSan.size && s % 2 == 1) {
            if (safety++ > 12) break
            val reply = puzzle.solutionSan[s]
            val mv = pos.last().parseSan(reply)
            if (mv == null) { failed = true; break }
            pos = pos + pos.last().apply(mv)
            objs = objs + mv
            s++
            if (s >= puzzle.solutionSan.size) break
        }
        step = s
        positions = pos
        moveObjs = objs
        if (failed) {
            status = "Could not replay the solution from here."
            return
        }
        if (s >= puzzle.solutionSan.size) {
            solved = true
            status = "Solved!"
            store.recordPuzzle(puzzle.id, true)
        }
    }

    fun onTap(sq: Int) {
        if (!userTurn) return
        val st = positions.last()
        val sel = selected
        if (sel == null) {
            val p = st.board[sq]
            if (p != 0 && colorOf(p) == st.side) selected = sq
            return
        }
        if (sel == sq) { selected = null; return }
        val candidates = st.legalMoves().filter { it.from == sel && it.to == sq }
        if (candidates.isEmpty()) {
            val p = st.board[sq]
            selected = if (p != 0 && colorOf(p) == st.side) sq else null
            return
        }
        // In this trainer, user always promotes to queen when multiple options exist.
        val mv = candidates.firstOrNull { it.promo == 5 || it.promo == 0 } ?: candidates[0]
        val san = st.moveToSan(mv)
        val expected = puzzle.solutionSan.getOrNull(step)
        selected = null
        if (expected != null && san == expected) {
            positions = positions + st.apply(mv)
            moveObjs = moveObjs + mv
            step++
            status = ""
            advanceAutomated()
            if (step >= puzzle.solutionSan.size && !solved) {
                solved = true
                status = "Solved!"
                store.recordPuzzle(puzzle.id, true)
            }
        } else {
            failedOnce = true
            status = "wrong"
            // Brief wrong feedback; let user retry or reveal.
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text(puzzle.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${puzzle.theme} · ${puzzle.rating} rated · ${if (puzzle.sideToMove == 0) "White" else "Black"} to move",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        val legalTargets = remember(selected, positions.size) {
            val sel = selected
            if (sel == null) emptySet() else positions.last().legalMoves().filter { it.from == sel }.map { it.to }.toSet()
        }
        val checkSq = if (current.isInCheck(current.side)) current.kingSquare(current.side) else null
        StandardBoard(
            state = current,
            modifier = Modifier.fillMaxWidth(),
            selected = selected,
            legalTargets = legalTargets,
            lastMove = moveObjs.lastOrNull(),
            checkSquare = checkSq,
            palette = palette,
            onSquareTap = { onTap(it) }
        )
        Spacer(Modifier.height(10.dp))

        if (solved) {
            AccentCard(accent = MaterialTheme.colorScheme.primary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Solved in ${puzzle.solutionSan.size} move(s)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(6.dp))
                Text(puzzle.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (status == "wrong") {
            AccentCard(accent = MaterialTheme.colorScheme.error) {
                Text("Not the move", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(4.dp))
                Text(
                    "That isn't the solution. Look again — or reveal the answer if you're stuck.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { status = ""; selected = null }) { Text("Try again") }
                    OutlinedButton(onClick = {
                        revealed = true
                        status = "revealed"
                        store.recordPuzzle(puzzle.id, false)
                    }) { Text("Show answer") }
                }
            }
        } else if (revealed) {
            InfoCard {
                Text("Solution", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    puzzle.solutionSan.chunked(2).mapIndexed { i, pair -> "${i + 1}. ${pair.joinToString(" ")}" }.joinToString("  "),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(puzzle.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                step == 0 -> "Find the best move for ${if (current.side == 0) "White" else "Black"}."
                                step % 2 == 0 -> "Good. Keep going — move ${step / 2 + 1}."
                                else -> "Opponent replies…"
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            "Move ${step + 1} of ${puzzle.solutionSan.size} · tap a piece, then its destination",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (failedOnce) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Hint: one wrong try already. Take your time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Amber
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        revealed = true
                        status = "revealed"
                        store.recordPuzzle(puzzle.id, false)
                    }) { Text("Show answer") }
                    OutlinedButton(onClick = { reset() }) { Text("Reset") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { reset() }, modifier = Modifier.weight(1f)) { Text("Restart puzzle") }
            Button(onClick = onBack, modifier = Modifier.weight(1f)) { Text("All puzzles") }
        }
        Spacer(Modifier.height(40.dp))
    }
}
