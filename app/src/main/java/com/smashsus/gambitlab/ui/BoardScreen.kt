package com.smashsus.gambitlab.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
            val boardSize = minOf(maxWidth, (maxHeight - 286.dp).coerceAtLeast(260.dp))
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(38.dp).clickable { onGoTo("openings") }, Alignment.Center) {
                    Text(opening?.let { "${it.eco}: ${it.name}" } ?: "Analysis Board",
                        color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LazyRow(Modifier.fillMaxWidth().height(46.dp), state = list,
                    verticalAlignment = Alignment.CenterVertically, contentPadding = PaddingValues(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x5520150C))
                                .clickable { session.seek(0) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.FirstPage, "Starting position", tint = if (session.ply == 0) Blue else Cream, modifier = Modifier.size(20.dp))
                        }
                    }
                    itemsIndexed(moves) { i, san ->
                        val plyNo = i + 1
                        val active = plyNo == session.ply
                        val last = plyNo == moves.size
                        val paired = !active && plyNo > 0 && session.ply > 0 && (plyNo - 1) / 2 == (session.ply - 1) / 2
                        if (i % 2 == 0) {
                            Text("${i / 2 + 1}.", color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        val bg = when {
                            active -> ActionBlue
                            last -> LimeMove
                            paired -> Color(0x55335E28)
                            else -> Color(0x5520150C)
                        }
                        val fg = when {
                            active -> Color.White
                            last -> Color(0xFF12230C)
                            paired -> Color(0xFFBFE0AE)
                            else -> Color(0xFFCFE0C6)
                        }
                        Text(san, Modifier.clip(RoundedCornerShape(7.dp))
                            .background(bg)
                            .clickable { session.seek(plyNo) }.padding(horizontal = 11.dp, vertical = 6.dp),
                            color = fg, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Column(Modifier.width(boardSize)) {
                    SideLabel(top, position.side, material, result, highlight = true)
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
                    SideLabel(1 - top, position.side, material, result, highlight = false)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(26.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Color(0xFF483D41))
                            drawRect(Color(0xFFE7DFDE), size = Size(size.width * percent / 100, size.height))
                            for (i in 1..9) {
                                val x = size.width * i / 10
                                drawLine(ActionBlue, Offset(x, 0f), Offset(x, 5.dp.toPx()), if (i == 5) 3.dp.toPx() else 1.dp.toPx())
                            }
                        }
                        Text(
                            when {
                                engine != null -> "$score  (depth: ${engine.depth})"
                                result != null -> score
                                else -> "…"
                            },
                            color = ActionBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                            modifier = Modifier.background(Color(0xCC1A1D22), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(if (result == null) ActionBlue else PanelRaised)
                            .clickable(enabled = result == null) { session.running = !session.running },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (session.running) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (session.running) "Pause engine" else "Start engine",
                            tint = if (result == null) Color.White else muted, modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (engine != null && result == null) {
                        Text(score, color = Blue, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(when {
                        result != null -> if (check != null) "Checkmate" else "Draw"
                        !session.running -> "Engine paused"
                        else -> evaluation?.notation ?: "Analyzing…"
                    }, Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Medium, color = Cream,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                // Same action island as the reference: primary report pill, tonal archive pill, round settings.
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(
                        text = "Analyze game",
                        onClick = { onGoTo("analyze") },
                        icon = Icons.Default.Search,
                        modifier = Modifier.weight(1f)
                    )
                    TonalPill(
                        text = "Games archive",
                        onClick = { onGoTo("library") },
                        icon = Icons.Default.Folder,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(Color(0xCC232830))
                            .border(1.dp, Hairline, CircleShape).clickable { onGoTo("settings") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Settings, "Settings", tint = Cream, modifier = Modifier.size(21.dp))
                    }
                }
                if (state.queue.isNotEmpty() || state.progress.running) {
                    TextButton({ onGoTo("library") }) {
                        Text("Analysis queue · ${state.queue.size} remaining", color = Blue)
                    }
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
private fun SideLabel(side: Int, turn: Int, difference: Int, result: String?, highlight: Boolean) {
    val gain = if (side == WHITE) difference else -difference
    val nameColor = if (highlight) Blue else Cream
    val pieceGlyphs = if (gain > 0) {
        val v = gain
        buildString {
            val q = v / 9; if (q > 0) append("\u2655".repeat(q.coerceAtMost(3)))
            val r = (v % 9) / 5; if (r > 0) append("\u2656".repeat(r.coerceAtMost(3)))
            val b = ((v % 9) % 5) / 3; if (b > 0) append("\u2657".repeat(b.coerceAtMost(3)))
            val n = (((v % 9) % 5) % 3) / 2; if (n > 0) append("\u2658".repeat(n.coerceAtMost(3)))
            val p = (((v % 9) % 5) % 3) % 2; if (p > 0) append("\u2659".repeat(p))
        }
    } else ""
    Row(Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (side == WHITE) "White" else "Black", color = nameColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        if (gain > 0) {
            Spacer(Modifier.width(10.dp))
            Text(pieceGlyphs, color = if (gain > 0) Rose else Cream, fontSize = 16.sp)
            Spacer(Modifier.width(6.dp))
            Text("+$gain", color = Cream, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.weight(1f))
        if (side == turn && result == null) Text("To move", color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
