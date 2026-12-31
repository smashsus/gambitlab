package com.smashsus.gambitlab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.core.BISHOP
import com.smashsus.gambitlab.core.BLACK
import com.smashsus.gambitlab.core.ChessState
import com.smashsus.gambitlab.core.Engine
import com.smashsus.gambitlab.core.KNIGHT
import com.smashsus.gambitlab.core.Move
import com.smashsus.gambitlab.core.OpeningBook
import com.smashsus.gambitlab.core.QUEEN
import com.smashsus.gambitlab.core.ROOK
import com.smashsus.gambitlab.core.WHITE
import com.smashsus.gambitlab.core.colorOf
import com.smashsus.gambitlab.data.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max

private fun pvToSan(start: ChessState, pv: List<Move>, maxPlies: Int = 10): List<String> {
    var st = start
    val out = ArrayList<String>()
    for (m in pv.take(maxPlies)) {
        val legal = st.legalMoves()
        if (legal.isEmpty()) break
        val mv = legal.firstOrNull { it.from == m.from && it.to == m.to && it.promo == m.promo } ?: break
        out.add(st.moveToSan(mv))
        st = st.apply(mv)
    }
    return out
}

/**
 * The home screen: a full Chessis-style analysis board. Opening name on top, scrollable
 * move strip, board with player bars, score bar and a live engine line, plus the bottom
 * action bar (menu · flip · prev · next · more).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardScreen(
    state: AppState,
    onOpenDrawer: () -> Unit,
    onGoTo: (String) -> Unit,
    onOpenSettings: () -> Unit,
    light: Boolean
) {
    val palette = paletteFor(state.settings.boardTheme)

    var positions by remember { mutableStateOf(listOf(ChessState.start())) }
    var movesSan by remember { mutableStateOf(listOf<String>()) }
    var moves by remember { mutableStateOf(listOf<Move>()) }
    var viewPly by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var flipped by remember { mutableStateOf(false) }
    var engineOn by remember { mutableStateOf(true) }
    var blindfold by remember { mutableStateOf(state.settings.blindfold) }
    var engineResult by remember { mutableStateOf<Engine.Result?>(null) }
    var pvSan by remember { mutableStateOf(listOf<String>()) }
    var engineMs by remember { mutableStateOf(0L) }
    var thinking by remember { mutableStateOf(false) }
    var promotionPending by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showMore by remember { mutableStateOf(false) }

    val liveIndex = positions.lastIndex
    val liveState = positions.last()
    val viewState = positions[viewPly.coerceIn(0, liveIndex)]
    val atLive = viewPly == liveIndex

    val listState = rememberLazyListState()
    LaunchedEffect(movesSan.size, viewPly) {
        if (movesSan.isNotEmpty()) listState.animateScrollToItem((viewPly - 1).coerceIn(0, movesSan.lastIndex))
    }

    // ----- Live engine analysis of the current position -----
    val liveFen = liveState.toFen()
    LaunchedEffect(liveFen, engineOn, state.settings.analysisMs) {
        engineResult = null
        pvSan = emptyList()
        if (!engineOn || liveState.legalMoves().isEmpty()) {
            thinking = false
            return@LaunchedEffect
        }
        thinking = true
        val start = liveState
        val timeMs = state.settings.analysisMs.coerceIn(180L, 900L)
        val depth = AnalysisEngine.depthForTime(state.settings.analysisMs).coerceIn(3, 6)
        val outcome = withContext(Dispatchers.Default) {
            val e = Engine()
            val t0 = System.currentTimeMillis()
            val r = e.search(start, Engine.Limits(maxDepth = depth, timeMs = timeMs))
            val dt = System.currentTimeMillis() - t0
            val pv = if (r.bestMove != null && (r.pv.isEmpty() || r.pv[0] != r.bestMove)) listOf(r.bestMove) else r.pv
            Triple(r, pvToSan(start, pv, 10), dt)
        }
        engineResult = outcome.first
        pvSan = outcome.second
        engineMs = outcome.third
        thinking = false
    }

    fun makeMove(mv: Move) {
        val st = positions.last()
        val san = st.moveToSan(mv)
        positions = positions + st.apply(mv)
        movesSan = movesSan + san
        moves = moves + mv
        viewPly = positions.lastIndex
        selected = null
    }

    fun resetBoard() {
        positions = listOf(ChessState.start())
        movesSan = emptyList()
        moves = emptyList()
        viewPly = 0
        selected = null
        promotionPending = null
    }

    fun onSquareTap(sq: Int) {
        if (!atLive) {
            // Tapping the board while browsing history snaps back to the live position.
            viewPly = liveIndex
            selected = null
            return
        }
        val st = liveState
        if (st.resultIfOver() != null) return
        val sel = selected
        if (sel == null) {
            val p = st.board[sq]
            if (p != 0 && colorOf(p) == st.side) selected = sq
            return
        }
        if (sel == sq) {
            selected = null
            return
        }
        val candidates = st.legalMoves().filter { it.from == sel && it.to == sq }
        when {
            candidates.isEmpty() -> {
                val p = st.board[sq]
                selected = if (p != 0 && colorOf(p) == st.side) sq else null
            }
            candidates.size > 1 -> promotionPending = sel to sq
            else -> makeMove(candidates[0])
        }
    }

    // ----- Derived display values -----
    val played = movesSan.take(viewPly)
    val opening = remember(played) { OpeningBook.findOpening(played) }
    val openingLabel = when {
        opening != null -> "${opening.name} · ${opening.eco}"
        viewPly == 0 -> "Analysis Board"
        else -> "Unknown opening"
    }
    val legalTargets = remember(selected, positions.size, viewPly) {
        val sel = selected
        if (sel == null || !atLive) emptySet() else liveState.legalMoves().filter { it.from == sel }.map { it.to }.toSet()
    }
    val checkSq = if (viewState.isInCheck(viewState.side)) viewState.kingSquare(viewState.side) else null
    val result = liveState.resultIfOver()

    val topSide = if (!flipped) BLACK else WHITE
    val bottomSide = if (!flipped) WHITE else BLACK
    val bottomState = if (atLive) liveState else viewState

    val res = engineResult
    val whiteCp = if (res == null) 0 else if (liveState.side == WHITE) res.scoreCp else -res.scoreCp
    val whiteMate = if (res == null || res.mateIn == 0) 0 else if (liveState.side == WHITE) res.mateIn else -res.mateIn
    val whiteWinPct = when {
        res == null -> 50.0
        whiteMate > 0 -> 100.0
        whiteMate < 0 -> 0.0
        else -> AnalysisEngine.winPercent(whiteCp)
    }
    val evalText = when {
        res == null -> "—"
        whiteMate > 0 -> "M${(whiteMate + 1) / 2}"
        whiteMate < 0 -> "-M${(-whiteMate + 1) / 2}"
        else -> String.format(Locale.US, "%+.2f", whiteCp / 100.0)
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // ----- Opening line + quick toggles -----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    openingLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = Blue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onGoTo("openings") }
                )
                if (state.progress.running) {
                    Pill("Analyzing ${state.progress.done}/${state.progress.total}", Blue, Modifier.padding(end = 4.dp))
                }
                IconButton(onClick = { blindfold = !blindfold }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (blindfold) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (blindfold) "Show pieces" else "Blindfold mode",
                        tint = if (blindfold) Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // ----- Moves strip -----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (viewPly == 0) BlueDeep else Color.Transparent)
                        .clickable { viewPly = 0 }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        "Start",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (viewPly == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (movesSan.isEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Play a move on the board to start analyzing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } else {
                    LazyRow(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(movesSan) { i, san ->
                            val current = viewPly == i + 1
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewPly = i + 1 }
                                    .padding(horizontal = 3.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (i % 2 == 0) {
                                    Text(
                                        "${i / 2 + 1}.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 3.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (current) BlueDeep else Color.Transparent)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        san,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (current) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ----- Opponent bar -----
            PlayerStrip(
                side = topSide,
                sub = when {
                    result == "1-0" -> "White wins"
                    result == "0-1" -> "Black wins"
                    result == "1/2-1/2" -> "Draw"
                    !atLive -> "Viewing move ${viewPly} of ${movesSan.size}"
                    else -> if (liveState.side == topSide) "To move" else "Waiting"
                },
                active = result == null && atLive && liveState.side == topSide,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // ----- Board -----
            StandardBoard(
                state = viewState,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 8.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                selected = if (atLive) selected else null,
                legalTargets = legalTargets,
                lastMove = if (viewPly > 0) moves.getOrNull(viewPly - 1) else null,
                checkSquare = checkSq,
                flipped = flipped,
                blindfold = blindfold,
                palette = palette,
                onSquareTap = { onSquareTap(it) }
            )

            // ----- Player bar -----
            PlayerStrip(
                side = bottomSide,
                sub = when {
                    atLive && !blindfold -> "Pieces shown"
                    atLive && blindfold -> "Blindfold on"
                    else -> "Tap the board to return to the live position"
                },
                active = result == null && atLive && bottomState.side == bottomSide,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // ----- Engine panel -----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                ScoreBar(whiteWinPct, evalText)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable { engineOn = !engineOn },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (engineOn) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (engineOn) "Pause engine" else "Start engine",
                            tint = Blue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        val line = when {
                            !engineOn -> "Engine paused — tap ▶ to analyze this position"
                            result != null -> "Game over — ${resultLabel(result)}"
                            res == null || thinking -> "Engine thinking…"
                            pvSan.isEmpty() -> "No line available"
                            else -> pvSan.joinToString(" ")
                        }
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (res != null && engineOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            when {
                                !engineOn -> "Depth ${AnalysisEngine.depthForTime(state.settings.analysisMs)} · ${state.settings.analysisMs} ms"
                                res == null -> "Searching ${AnalysisEngine.depthForTime(state.settings.analysisMs)} plies"
                                else -> "Depth ${res.depth} · ${res.nodes} nodes · ${engineMs} ms · ${res.bestMove?.let { liveState.moveToSan(it) } ?: "—"}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // ----- Bottom action bar -----
        BoardBottomBar(
            onMenu = onOpenDrawer,
            onFlip = { flipped = !flipped },
            onPrev = { if (viewPly > 0) { viewPly -= 1; selected = null } },
            onNext = { if (viewPly < liveIndex) { viewPly += 1; selected = null } },
            onMore = { showMore = true },
            prevEnabled = viewPly > 0,
            nextEnabled = viewPly < liveIndex,
            light = light
        )
    }

    // ----- Promotion picker -----
    val pending = promotionPending
    if (pending != null) {
        val prompts = listOf(QUEEN to "Queen", ROOK to "Rook", BISHOP to "Bishop", KNIGHT to "Knight")
        AlertDialog(
            onDismissRequest = { promotionPending = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Promote pawn") },
            text = {
                Column {
                    prompts.forEach { (type, label) ->
                        TextButton(onClick = {
                            val st = liveState
                            val mv = st.legalMoves().firstOrNull { it.from == pending.first && it.to == pending.second && it.promo == type }
                            promotionPending = null
                            if (mv != null) makeMove(mv)
                        }) { Text(label) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { promotionPending = null }) { Text("Cancel") }
            }
        )
    }

    // ----- More options sheet -----
    if (showMore) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMore = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(Modifier.padding(bottom = 22.dp)) {
                SheetRow(Icons.Default.CloudDownload, "Import games", "Chess.com, Lichess or pasted PGN") {
                    showMore = false
                    onGoTo("analyze")
                }
                SheetRow(Icons.Default.Folder, "Games archive", "Browse games and deep reports") {
                    showMore = false
                    onGoTo("library")
                }
                SheetRow(Icons.Default.MenuBook, "Openings", "90 lines and traps to explore") {
                    showMore = false
                    onGoTo("openings")
                }
                SheetRow(Icons.Default.Extension, "Puzzles", "Tactics training with streaks") {
                    showMore = false
                    onGoTo("puzzles")
                }
                SheetRow(Icons.Default.BarChart, "Statistics", "Results, accuracy and openings") {
                    showMore = false
                    onGoTo("stats")
                }
                SheetRow(Icons.Default.Widgets, "4-Player Quadra", "Free-for-all on the 14×14 board") {
                    showMore = false
                    onGoTo("fourplayer")
                }
                SheetRow(
                    if (blindfold) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    if (blindfold) "Show pieces" else "Blindfold mode",
                    "Hide pieces and analyze from memory"
                ) {
                    blindfold = !blindfold
                    showMore = false
                }
                SheetRow(Icons.Default.Refresh, "Reset board", "Clear all moves and start fresh") {
                    resetBoard()
                    showMore = false
                }
                SheetRow(Icons.Default.Settings, "Settings", "Profile, engine, board and data") {
                    showMore = false
                    onGoTo("settings")
                }
            }
        }
    }
}

private fun resultLabel(result: String): String = when (result) {
    "1-0" -> "White wins"
    "0-1" -> "Black wins"
    "1/2-1/2" -> "Draw"
    else -> result
}

@Composable
private fun PlayerStrip(
    side: Int,
    sub: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val name = if (side == WHITE) "White" else "Black"
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (side == WHITE) Color(0xFFF1EDE7) else Color(0xFF2A2A2E))
                .border(1.dp, Hairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "K",
                style = MaterialTheme.typography.labelSmall,
                color = if (side == WHITE) Color(0xFF1B1815) else Cream
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (active) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Blue))
            Spacer(Modifier.width(5.dp))
            Text("to move", style = MaterialTheme.typography.labelSmall, color = Blue)
        }
    }
}

@Composable
private fun ScoreBar(whitePct: Double, evalText: String) {
    val frac = (whitePct / 100.0).coerceIn(0.0, 1.0).toFloat()
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "WHITE ${whitePct.toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${100 - whitePct.toInt()}% BLACK",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PanelInk)
                    .border(1.dp, Hairline, RoundedCornerShape(6.dp))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val fw = max(6f, size.width * frac)
                    drawRect(Blue, size = Size(fw, size.height))
                    for (q in listOf(0.25f, 0.5f, 0.75f)) {
                        drawLine(
                            Cream.copy(alpha = if (q == 0.5f) 0.55f else 0.25f),
                            Offset(size.width * q, 0f),
                            Offset(size.width * q, size.height),
                            strokeWidth = if (q == 0.5f) 2f else 1.2f
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                evalText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BlueBright,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 52.dp)
            )
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
