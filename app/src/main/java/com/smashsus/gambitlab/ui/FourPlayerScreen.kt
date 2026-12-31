package com.smashsus.gambitlab.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.FP_BLUE
import com.smashsus.gambitlab.core.FP_COLOR_NAMES
import com.smashsus.gambitlab.core.FP_GREEN
import com.smashsus.gambitlab.core.FP_RED
import com.smashsus.gambitlab.core.FP_YELLOW
import com.smashsus.gambitlab.core.FourPlayerState
import com.smashsus.gambitlab.core.FpMove
import com.smashsus.gambitlab.core.KING
import com.smashsus.gambitlab.core.PAWN
import com.smashsus.gambitlab.core.QUEEN
import com.smashsus.gambitlab.core.ROOK
import com.smashsus.gambitlab.core.KNIGHT
import com.smashsus.gambitlab.core.BISHOP
import com.smashsus.gambitlab.core.fpColorOf
import com.smashsus.gambitlab.core.fpTypeOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random

private val FP_UI = listOf(
    Color(0xFFF06A6A), Color(0xFF6A9BF0), Color(0xFFF0C24F), Color(0xFF4FC97A)
)

private fun fpPieceValue(type: Int): Int = when (type) {
    PAWN -> 100
    KNIGHT -> 320
    BISHOP -> 330
    ROOK -> 500
    QUEEN -> 900
    KING -> 20000
    else -> 0
}

/** Greedy 1-ply bot: prefers captures and promotes, otherwise nudges pieces toward the centre. */
private fun pickFpBotMove(state: FourPlayerState, color: Int, rng: Random): FpMove? {
    val moves = state.legalMoves()
    if (moves.isEmpty()) return null
    val forward = com.smashsus.gambitlab.core.fpForward(color)
    val promoLine = com.smashsus.gambitlab.core.fpPromotionLine(color)
    var best: FpMove? = null
    var bestScore = Int.MIN_VALUE
    for (m in moves) {
        var score = rng.nextInt(0, 30)
        val victim = state.board[m.to]
        if (victim != 0 && fpColorOf(victim) != color) {
            score += fpPieceValue(fpTypeOf(victim)) * 10
            if (fpTypeOf(victim) == KING) score += 100000
        }
        val mover = state.board[m.from]
        if (mover != 0) {
            val tr = m.to / 14
            val tc = m.to % 14
            score += (7 - kotlin.math.abs(tr - 6.5) - kotlin.math.abs(tc - 6.5)).toInt() * 2
            if (fpTypeOf(mover) == PAWN) {
                val onLine = if (forward[0] != 0) tr == promoLine else tc == promoLine
                if (onLine) score += 7000
                score += forward[0] * (tr - m.from / 14) * 6 + forward[1] * (tc - m.from % 14) * 6
            }
        }
        if (score > bestScore) {
            bestScore = score
            best = m
        }
    }
    return best
}

@Composable
fun FourPlayerScreen() {
    var game by remember { mutableStateOf(FourPlayerState.initial()) }
    var history by remember { mutableStateOf(listOf<FourPlayerState>()) }
    var log by remember { mutableStateOf(listOf<String>()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var vsBots by remember { mutableStateOf(false) }
    var aiThinking by remember { mutableStateOf(false) }

    val current = game
    val over = current.winner >= 0
    val humanTurn = !vsBots || current.turn == FP_RED

    fun play(mv: FpMove) {
        val st = game
        val notation = st.notation(mv)
        val next = st.applyMove(mv).resolve()
        history = history + st
        log = log + "${FP_COLOR_NAMES[st.turn].take(1)}: $notation"
        game = next
        selected = null
    }

    // Bot turns
    LaunchedEffect(current.moveCount, current.turn, vsBots, over) {
        if (!vsBots || over || current.turn == FP_RED) return@LaunchedEffect
        selected = null
        aiThinking = true
        delay(350)
        val chosen = withContext(Dispatchers.Default) {
            pickFpBotMove(game, game.turn, Random)
        }
        if (chosen != null && game.moveCount == current.moveCount) {
            play(chosen)
        }
        aiThinking = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        // Turn banner
        AccentCard(accent = if (over) MaterialTheme.colorScheme.secondary else FP_UI[current.turn]) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            over -> "${FP_COLOR_NAMES[current.winner.coerceIn(0, 3)]} wins!"
                            over.not() && current.note.isNotBlank() -> current.note
                            else -> "${FP_COLOR_NAMES[current.turn]} to move"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = if (over) MaterialTheme.colorScheme.secondary else FP_UI[current.turn]
                    )
                    Text(
                        when {
                            over -> "Last player standing · ${current.moveCount} moves played"
                            aiThinking -> "${FP_COLOR_NAMES[current.turn]} (CPU) is thinking…"
                            current.isInCheck(current.turn) -> "${FP_COLOR_NAMES[current.turn]} is in check!"
                            vsBots -> "You are Red. CPU controls Blue, Yellow and Green."
                            else -> "Pass the device to ${FP_COLOR_NAMES[current.turn]} · move ${current.moveCount + 1}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Pill("${current.moveCount} plies", MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            // Player status chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0..3) {
                    val active = current.isActive(c)
                    val checking = active && current.isInCheck(c)
                    val label = buildString {
                        append(FP_COLOR_NAMES[c].take(1))
                        if (!active) append(" ✕")
                        if (c == current.turn && !over) append(" ●")
                    }
                    ChoiceChip(
                        text = label,
                        selected = c == current.turn && !over,
                        onClick = {},
                        accent = FP_UI[c]
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        val selectedColor = selected?.let { sq -> current.board[sq].takeIf { it != 0 }?.let { fpColorOf(it) } }
        val legalTargets = remember(selected, current) {
            val sel = selected
            if (sel == null || selectedColor != current.turn) emptySet()
            else current.legalMoves().filter { it.from == sel }.map { it.to }.toSet()
        }
        FourPlayerBoard(
            state = current,
            modifier = Modifier.fillMaxWidth(),
            selected = selected,
            legalTargets = legalTargets,
            onSquareTap = { sq ->
                if (over || aiThinking || !humanTurn) return@FourPlayerBoard
                val st = game
                val sel = selected
                if (sel == null) {
                    val p = st.board[sq]
                    if (p != 0 && fpColorOf(p) == st.turn) selected = sq
                } else if (sel == sq) {
                    selected = null
                } else {
                    val mv = st.legalMoves().firstOrNull { it.from == sel && it.to == sq }
                    if (mv != null) {
                        play(mv)
                    } else {
                        val p = st.board[sq]
                        selected = if (p != 0 && fpColorOf(p) == st.turn) sq else null
                    }
                }
            }
        )
        Spacer(Modifier.height(10.dp))

        // Controls
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    if (history.isNotEmpty()) {
                        game = history.last()
                        history = history.dropLast(1)
                        log = log.dropLast(1)
                        selected = null
                    }
                },
                enabled = history.isNotEmpty() && !aiThinking,
                modifier = Modifier.weight(1f)
            ) { Text("Undo") }
            OutlinedButton(
                onClick = {
                    game = FourPlayerState.initial()
                    history = emptyList()
                    log = emptyList()
                    selected = null
                    aiThinking = false
                },
                enabled = !aiThinking,
                modifier = Modifier.weight(1f)
            ) { Text("New game") }
        }
        Spacer(Modifier.height(10.dp))

        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Play against CPUs", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Red is yours; Blue, Yellow and Green are greedy bots. Undo steps back one move.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = vsBots,
                    onCheckedChange = {
                        vsBots = it
                        game = FourPlayerState.initial()
                        history = emptyList()
                        log = emptyList()
                        selected = null
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (log.isNotEmpty()) {
            InfoCard {
                Text("Move history", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    log.chunked(4).joinToString("\n") { it.joinToString("   ") },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        InfoCard {
            Text("How Quadra works", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            val notes = listOf(
                "14×14 board with the four 3×3 corners removed — 160 playable squares.",
                "Red (top) → Blue (right) → Yellow (bottom) → Green (left) move clockwise.",
                "Each army starts with a standard 16-piece set. No castling, no en passant.",
                "Pawns advance clockwise, capture diagonally forward, may double-step from their start line and auto-promote to a queen on their 8th rank.",
                "If a player has no legal move when their turn arrives (checkmate or stalemate), they are eliminated and their pieces leave the board.",
                "The last player standing wins. Kings can be captured — protect yours."
            )
            notes.forEach { n ->
                Row(Modifier.padding(vertical = 2.dp)) {
                    Text("•", color = FP_UI[0], style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(6.dp))
                    Text(n, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(110.dp))
    }
}
