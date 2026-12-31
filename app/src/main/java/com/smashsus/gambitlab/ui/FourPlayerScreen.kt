package com.smashsus.gambitlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.random.Random

private fun pickFpBotMove(state: FourPlayerState): FpMove? {
    val forward = fpForward(state.turn)
    val values = intArrayOf(0, 100, 320, 330, 500, 900, 20000)
    return state.legalMoves().maxByOrNull { m ->
        val r = fpRow(m.to)
        val c = fpCol(m.to)
        var score = Random.nextInt(30) + values[fpTypeOf(state.board[m.to])] * 10
        score += (7 - abs(r - 6.5) - abs(c - 6.5)).toInt() * 2
        if (fpTypeOf(state.board[m.from]) == PAWN) {
            if ((if (forward[0] != 0) r else c) == fpPromotionLine(state.turn)) score += 7000
            score += 6 * (forward[0] * (r - fpRow(m.from)) + forward[1] * (c - fpCol(m.from)))
        }
        score
    }
}

internal class QuadraMatch {
    val positions = mutableStateListOf(FourPlayerState.initial())
    val current get() = positions.last()

    fun play(move: FpMove) { positions.add(current.applyMove(move).resolve()) }

    fun undo(cpu: Boolean) {
        while (positions.size > 1) {
            positions.removeAt(positions.lastIndex)
            if (!cpu || current.turn == FP_RED) break
        }
    }

    companion object {
        // Save only played moves; replay restores the same CPU choices after rotation.
        val saver = Saver<QuadraMatch, IntArray>(
            save = { match -> match.positions.drop(1).map {
                val move = requireNotNull(it.lastMove)
                move.from * FP_SQUARES + move.to
            }.toIntArray() },
            restore = { moves -> QuadraMatch().apply {
                moves.forEach { play(FpMove(it / FP_SQUARES, it % FP_SQUARES)) }
            } }
        )
    }
}

@Composable
fun FourPlayerScreen() {
    var match by rememberSaveable(stateSaver = QuadraMatch.saver) { mutableStateOf(QuadraMatch()) }
    var cpu by rememberSaveable { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    val game = match.current
    val over = game.winner >= 0
    val thinking = cpu && !over && game.turn != FP_RED
    var selected by remember(game) { mutableStateOf<Int?>(null) }
    val options = remember(game, selected) { selected?.let(game::legalMovesFrom).orEmpty() }
    val accent = FP_UI[if (over) game.winner else game.turn]

    LaunchedEffect(game, thinking, dialog) {
        if (thinking && dialog.isEmpty()) {
            delay(450)
            val move = withContext(Dispatchers.Default) { pickFpBotMove(game) }
            if (move != null && match.current === game) match.play(move)
        }
    }

    val board: @Composable (Modifier) -> Unit = { modifier ->
        FourPlayerBoard(game, cpu, modifier, selected, options.map { it.to }.toSet()) { square ->
            if (!over && !thinking) {
                val move = options.firstOrNull { it.to == square }
                if (move != null) match.play(move)
                else selected = square.takeIf { it != selected && fpColorOf(game.board[it]) == game.turn }
            }
        }
    }
    val status: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(accent, CircleShape))
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                val player = FP_COLOR_NAMES[game.turn]
                Text(when {
                    over -> "${FP_COLOR_NAMES[game.winner]} wins!"
                    game.isInCheck(game.turn) -> "$player in check"
                    thinking -> "$player is thinking…"
                    cpu -> "Your move · Red"
                    else -> "$player to move"
                }, style = MaterialTheme.typography.titleLarge)
                Text(game.note.ifBlank { "${game.activeColors().size} players left  ·  ${game.moveCount} moves" },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton({ dialog = "rules" }) { Icon(Icons.Default.Info, "Quadra rules") }
        }
    }
    val controls: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
            val strip = rememberLazyListState()
            LaunchedEffect(game.moveCount) {
                if (game.moveCount > 0) strip.scrollToItem(game.moveCount - 1)
            }
            val history = match.positions.toList()
            LazyRow(Modifier.fillMaxWidth().height(46.dp), state = strip,
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (game.moveCount == 0) item {
                    Text("Red  →  Blue  →  Yellow  →  Green", style = MaterialTheme.typography.bodyMedium)
                }
                itemsIndexed(history.drop(1)) { index, after ->
                    val before = history[index]
                    val notation = remember(after) { before.notation(requireNotNull(after.lastMove)) }
                    Pill("${index + 1}. $notation", FP_UI[before.turn])
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (cpu) "Vs CPUs · You play Red" else "Pass & play", Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall)
                TextButton({ dialog = "mode" }) { Text("Change") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TonalPill("Undo", { match.undo(cpu) }, Modifier.weight(1f), game.moveCount > 0, Icons.Default.Undo)
                PillButton("New game", { dialog = "restart" }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight && maxWidth >= 520.dp
        if (landscape) {
            val side = minOf(maxHeight, maxWidth - 218.dp)
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                board(Modifier.size(side))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { status(); controls() }
            }
        } else {
            val side = minOf(maxWidth, (maxHeight - 220.dp).coerceAtLeast(minOf(maxWidth, 330.dp)))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                status()
                board(Modifier.size(side))
                controls()
            }
        }
    }
    if (dialog.isNotEmpty()) {
        val rules = dialog == "rules"
        val mode = dialog == "mode"
        AlertDialog(onDismissRequest = { dialog = "" }, title = { Text(when {
            rules -> "How to play Quadra"
            mode -> if (cpu) "Switch to pass & play?" else "Play against CPUs?"
            else -> "Start a new game?"
        }) }, text = {
            Text(when {
                rules -> "Red starts at the top. Turns go clockwise: Red, Blue, Yellow, Green. Tap a piece and then a highlighted square.\n\nPawns move toward the opposite side and promote to queens on their eighth rank. No castling or en passant.\n\nLosing a king or having no legal move eliminates that army. The last player standing wins."
                mode && !cpu -> "Start a new game as Red against three computer opponents."
                mode -> "Start a new game with four people sharing this device."
                else -> "This clears the current board and move history."
            })
        }, confirmButton = {
            TextButton({
                if (!rules) {
                    if (mode) cpu = !cpu
                    match = QuadraMatch()
                }
                dialog = ""
            }) { Text(if (rules) "Close" else "Start game") }
        }, dismissButton = { if (!rules) TextButton({ dialog = "" }) { Text("Cancel") } })
    }
}
