package com.smashsus.gambitlab.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smashsus.gambitlab.core.*
import com.smashsus.gambitlab.data.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

internal data class Position(val state: ChessState, val move: Move? = null, val san: String = "")

// Owned by the navigation root so visiting the archive or settings keeps the line.
internal class BoardSession {
    var line by mutableStateOf(listOf(Position(ChessState.start())))
        private set
    var ply by mutableIntStateOf(0)
        private set
    var flipped by mutableStateOf(false)
    var running by mutableStateOf(true)
    var selected by mutableStateOf<Int?>(null)
    val current get() = line[ply]

    fun seek(index: Int) {
        selected = null
        ply = index.coerceIn(line.indices)
    }

    fun play(move: Move) {
        if (line.getOrNull(ply + 1)?.move != move) {
            val state = current.state
            line = line.take(ply + 1) + Position(state.apply(move), move, state.moveToSan(move))
        }
        seek(ply + 1)
    }

    fun reset() {
        seek(0)
        line = line.take(1)
    }
}

private data class Evaluation(val result: Engine.Result, val notation: String)

private fun evaluate(position: ChessState, ms: Long): Evaluation {
    val result = Engine().search(position, Engine.Limits(AnalysisEngine.depthForTime(ms), ms))
    var cursor = position
    val notation = mutableListOf<String>()
    val moves = result.pv.ifEmpty { listOfNotNull(result.bestMove) }
    for (candidate in moves) {
        val move = cursor.legalMoves().firstOrNull {
            it.from == candidate.from && it.to == candidate.to && it.promo == candidate.promo
        } ?: break
        notation += cursor.moveToSan(move)
        cursor = cursor.apply(move)
    }
    return Evaluation(result, notation.joinToString("  "))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BoardScreen(
    session: BoardSession, state: AppState, onOpenDrawer: () -> Unit,
    onGoTo: (String) -> Unit, light: Boolean
) {
    val entry = session.current
    val position = entry.state
    val moves = remember(session.line) { session.line.drop(1).map { it.san } }
    val opening = remember(moves, session.ply) { OpeningBook.findOpening(moves.take(session.ply)) }
    val legal = remember(position) { position.legalMoves() }
    val result = remember(position) { position.resultIfOver() }
    val check = if (position.isInCheck(position.side)) position.kingSquare(position.side) else null
    var blind by remember(state.settings.blindfold) { mutableStateOf(state.settings.blindfold) }
    var menu by remember { mutableStateOf(false) }
    var promotions by remember(position) { mutableStateOf(emptyList<Move>()) }
    val list = rememberLazyListState()
    LaunchedEffect(session.ply, moves) { list.scrollToItem(session.ply) }

    val ms = state.settings.analysisMs
    var evaluation by remember(position, ms) { mutableStateOf<Evaluation?>(null) }
    LaunchedEffect(position, session.running, ms) {
        if (session.running && result == null && evaluation == null) {
            delay(100) // Skip intermediate positions while stepping through history.
            evaluation = withContext(Dispatchers.Default) { evaluate(position, ms) }
        }
    }
    val engine = evaluation?.result
    val sign = if (position.side == WHITE) 1 else -1
    val cp = (engine?.scoreCp ?: 0) * sign
    val mate = (engine?.mateIn ?: 0) * sign
    val percent = when {
        result == "1-0" || mate > 0 -> 100f
        result == "0-1" || mate < 0 -> 0f
        else -> AnalysisEngine.winPercent(cp).toFloat()
    }
    val score = when {
        result != null -> result
        engine == null -> "—"
        mate != 0 -> (if (mate < 0) "−" else "") + "M${(abs(mate) + 1) / 2}"
        else -> String.format(Locale.US, "%+.2f", cp / 100.0)
    }
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val top = if (session.flipped) WHITE else BLACK
    val material = remember(position) {
        val values = intArrayOf(0, 1, 3, 3, 5, 9, 0)
        position.board.sumOf { values[typeOf(it)] * (if (colorOf(it) == WHITE) 1 else -1) }
    }
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val boardSize = minOf(maxWidth, (maxHeight - 222.dp).coerceAtLeast(280.dp))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(36.dp).clickable { onGoTo("openings") }, Alignment.Center) {
                    Text(opening?.let { "${it.eco}  ·  ${it.name}" } ?: "Analysis Board",
                        color = accent, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LazyRow(Modifier.fillMaxWidth().height(40.dp), state = list,
                    verticalAlignment = Alignment.CenterVertically, contentPadding = PaddingValues(horizontal = 5.dp)) {
                    item {
                        IconButton({ session.seek(0) }) { Icon(Icons.Default.FirstPage, "Starting position", tint = muted) }
                    }
                    itemsIndexed(moves) { i, san ->
                        if (i % 2 == 0) Text("${i / 2 + 1}.", Modifier.padding(horizontal = 5.dp), color = muted)
                        val active = i + 1 == session.ply
                        Text(san, Modifier.clip(RoundedCornerShape(5.dp))
                            .background(if (active) accent else Color.Transparent)
                            .clickable { session.seek(i + 1) }.padding(horizontal = 9.dp, vertical = 5.dp),
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Column(Modifier.width(boardSize)) {
                    SideLabel(top, position.side, material, result)
                    StandardBoard(position, Modifier.fillMaxWidth(), session.selected,
                        legal.filter { it.from == session.selected }.map { it.to }.toSet(),
                        entry.move, check, session.flipped, blind, paletteFor(state.settings.boardTheme)) { sq ->
                        if (result == null) {
                            val options = legal.filter { it.from == session.selected && it.to == sq }
                            when (options.size) {
                                0 -> session.selected = sq.takeIf { it != session.selected && colorOf(position.board[it]) == position.side }
                                1 -> session.play(options.first())
                                else -> promotions = options
                            }
                        }
                    }
                    SideLabel(1 - top, position.side, material, result)
                }
                Row(Modifier.fillMaxWidth().padding(start = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Color(0xFF483D41))
                            drawRect(Color(0xFFE7DFDE), size = Size(size.width * percent / 100, size.height))
                            for (i in 1..9) {
                                val x = size.width * i / 10
                                drawLine(Blue, Offset(x, 0f), Offset(x, 5.dp.toPx()), if (i == 5) 3.dp.toPx() else 1.dp.toPx())
                            }
                        }
                        Text(score, Modifier.background(PanelInk, RoundedCornerShape(4.dp)).padding(horizontal = 5.dp),
                            color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    IconButton({ session.running = !session.running }, enabled = result == null) {
                        Icon(if (session.running) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                            if (session.running) "Pause engine" else "Start engine", Modifier.size(32.dp), tint = accent)
                    }
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 38.dp).padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(when {
                        result != null -> if (check != null) "Checkmate" else "Draw"
                        !session.running -> "Engine paused"
                        else -> evaluation?.notation ?: "Analyzing…"
                    }, Modifier.weight(1f), fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (engine != null) Text("Depth ${engine.depth}  ·  ${percent.toInt()}% White", color = muted, fontSize = 12.sp)
                }
                if (state.queue.isNotEmpty() || state.progress.running) {
                    TextButton({ onGoTo("library") }) { Text("Analysis queue · ${state.queue.size} remaining") }
                }
            }
        }
        BoardBottomBar(onOpenDrawer, { session.flipped = !session.flipped },
            { session.seek(session.ply - 1) }, { session.seek(session.ply + 1) }, { menu = true },
            session.ply > 0, session.ply < moves.size, light)
    }
    if (promotions.isNotEmpty()) {
        AlertDialog(onDismissRequest = { promotions = emptyList() }, title = { Text("Promote pawn") },
            text = { Column { promotions.forEach { move ->
                TextButton({ session.play(move) }) {
                    Text(when (move.promo) { QUEEN -> "Queen"; ROOK -> "Rook"; BISHOP -> "Bishop"; else -> "Knight" })
                }
            } } }, confirmButton = {})
    }
    if (menu) ModalBottomSheet(onDismissRequest = { menu = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            val actions = listOf(
                DrawerEntry("reset", "Reset board", "", Icons.Default.Refresh),
                DrawerEntry("blind", if (blind) "Show pieces" else "Blindfold mode", "", Icons.Default.Visibility),
                DrawerEntry("last", "Last move", "", Icons.Default.LastPage)
            ) + (DRAWER_TOOLS + DRAWER_APP).filter { it.key !in setOf("board", "about") }
            actions.chunked(3).forEach { group ->
                Row(Modifier.fillMaxWidth()) {
                    group.forEach { action ->
                        Column(Modifier.weight(1f).clickable {
                            menu = false
                            when (action.key) {
                                "reset" -> session.reset()
                                "blind" -> blind = !blind
                                "last" -> session.seek(moves.size)
                                else -> onGoTo(action.key)
                            }
                        }.padding(vertical = 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(action.icon, null, tint = accent)
                            Spacer(Modifier.height(6.dp))
                            Text(action.title, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideLabel(side: Int, turn: Int, difference: Int, result: String?) {
    val gain = if (side == WHITE) difference else -difference
    Row(Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (side == WHITE) "White" else "Black", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        if (gain > 0) Text("  +$gain", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        if (side == turn && result == null) Text("To move", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
    }
}
