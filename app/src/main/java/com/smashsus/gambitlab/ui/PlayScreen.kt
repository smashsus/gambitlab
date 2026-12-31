package com.smashsus.gambitlab.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.BISHOP
import com.smashsus.gambitlab.core.BLACK
import com.smashsus.gambitlab.core.BotRoster
import com.smashsus.gambitlab.core.ChessState
import com.smashsus.gambitlab.core.Engine
import com.smashsus.gambitlab.core.KNIGHT
import com.smashsus.gambitlab.core.Move
import com.smashsus.gambitlab.core.QUEEN
import com.smashsus.gambitlab.core.ROOK
import com.smashsus.gambitlab.core.WHITE
import com.smashsus.gambitlab.core.colorOf
import com.smashsus.gambitlab.data.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PlayScreen(state: AppState) {
    val engine = remember { Engine() }
    val palette = paletteFor(state.settings.boardTheme)

    var selectedBotId by remember { mutableStateOf("luna") }
    var setupColor by remember { mutableStateOf(WHITE) }
    var gameStarted by remember { mutableStateOf(false) }
    var playerColor by remember { mutableStateOf(WHITE) }
    var bot by remember { mutableStateOf(BotRoster.byId("luna")) }
    var positions by remember { mutableStateOf(listOf(ChessState.start())) }
    var movesSan by remember { mutableStateOf(listOf<String>()) }
    var moveObjs by remember { mutableStateOf(listOf<Move>()) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var thinking by remember { mutableStateOf(false) }
    var blindfold by remember { mutableStateOf(state.settings.blindfold) }
    var resultText by remember { mutableStateOf<String?>(null) }
    var promotionPending by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val current = positions.last()
    val humanTurn = current.side == playerColor

    fun makeMove(mv: Move) {
        val st = positions.last()
        val san = st.moveToSan(mv)
        positions = positions + st.apply(mv)
        movesSan = movesSan + san
        moveObjs = moveObjs + mv
        selected = null
    }

    // Bot reply / game-over detection
    LaunchedEffect(positions.size, gameStarted) {
        if (!gameStarted) return@LaunchedEffect
        val st = positions.last()
        val over = st.resultIfOver()
        if (over != null) {
            resultText = when (over) {
                "1/2-1/2" -> "Draw"
                "1-0" -> if (playerColor == WHITE) "You win!" else "${bot.name} wins"
                else -> if (playerColor == BLACK) "You win!" else "${bot.name} wins"
            }
            return@LaunchedEffect
        }
        if (st.side != playerColor) {
            selected = null
            thinking = true
            val chosen = withContext(Dispatchers.Default) { BotRoster.pickMove(st, bot, engine) }
            if (positions.last() == st) {
                val mv = chosen.move
                positions = positions + st.apply(mv)
                movesSan = movesSan + st.moveToSan(mv)
                moveObjs = moveObjs + mv
            }
            thinking = false
        }
    }

    fun onTap(sq: Int) {
        if (!gameStarted || thinking || resultText != null) return
        val st = positions.last()
        if (st.side != playerColor) return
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

    fun undo() {
        if (!gameStarted || thinking) return
        // Remove the last full move pair (bot + player), or a lone bot move if the player is Black.
        val remove = when {
            movesSan.size >= 2 -> 2
            movesSan.size == 1 && playerColor == BLACK -> 1
            else -> 0
        }
        if (remove > 0) {
            positions = positions.dropLast(remove)
            movesSan = movesSan.dropLast(remove)
            moveObjs = moveObjs.dropLast(remove)
            resultText = null
            selected = null
            promotionPending = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        if (!gameStarted) {
            // ---------------- Setup ----------------
            Spacer(Modifier.height(4.dp))
            SectionTitle("Choose your opponent")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BotRoster.bots.forEach { b ->
                    val isSelected = b.id == selectedBotId
                    Card(
                        modifier = Modifier
                            .width(138.dp)
                            .clickable { selectedBotId = b.id },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Blue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) Blue else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(b.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Pill("${b.rating}", Color(b.accent))
                            Spacer(Modifier.height(8.dp))
                            Text(b.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(b.style, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
            val sel = BotRoster.byId(selectedBotId)
            Spacer(Modifier.height(10.dp))
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${sel.name} · ${sel.title}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(2.dp))
                        Text(sel.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(10.dp))
                    Pill("${sel.rating} ELO", Blue)
                }
            }
            Spacer(Modifier.height(16.dp))
            SectionTitle("Play as")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("White", setupColor == WHITE, { setupColor = WHITE })
                ChoiceChip("Black", setupColor == BLACK, { setupColor = BLACK })
            }
            Spacer(Modifier.height(16.dp))
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Blindfold mode", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Hide all pieces and play from memory. You can toggle it mid-game too.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = blindfold, onCheckedChange = { blindfold = it })
                }
            }
            Spacer(Modifier.height(18.dp))
            PillButton(
                text = "Start game",
                onClick = {
                    selectedBotId = sel.id
                    bot = sel
                    playerColor = setupColor
                    positions = listOf(ChessState.start())
                    movesSan = emptyList()
                    moveObjs = emptyList()
                    selected = null
                    resultText = null
                    thinking = false
                    gameStarted = true
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(28.dp))
        } else {
            // ---------------- Game ----------------
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${bot.name} · ${bot.rating}", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(1.dp))
                    Text(
                        when {
                            resultText != null -> resultText ?: ""
                            thinking -> "${bot.name} is thinking…"
                            current.isInCheck(current.side) -> if (humanTurn) "You are in check!" else "Check!"
                            humanTurn -> "Your move (${if (playerColor == WHITE) "White" else "Black"})"
                            else -> "${bot.name} to move"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (resultText != null) Blue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (blindfold) {
                    Pill("Blindfold", InaccuracyYellow)
                    Spacer(Modifier.width(6.dp))
                }
                Pill(if (humanTurn) "YOU" else bot.name.uppercase(), if (humanTurn) Blue else Color(bot.accent))
            }
            Spacer(Modifier.height(10.dp))
            val legalTargets = remember(selected, positions.size) {
                val selSq = selected
                if (selSq == null) emptySet()
                else positions.last().legalMoves().filter { it.from == selSq }.map { it.to }.toSet()
            }
            val checkSq = if (current.isInCheck(current.side)) current.kingSquare(current.side) else null
            StandardBoard(
                state = current,
                modifier = Modifier.fillMaxWidth(),
                selected = selected,
                legalTargets = legalTargets,
                lastMove = moveObjs.lastOrNull(),
                checkSquare = checkSq,
                flipped = playerColor == BLACK,
                blindfold = blindfold,
                palette = palette,
                onSquareTap = { onTap(it) }
            )
            Spacer(Modifier.height(12.dp))

            if (resultText != null) {
                AccentCard(accent = Blue) {
                    Text(resultText ?: "", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            text = "Rematch",
                            onClick = {
                                positions = listOf(ChessState.start())
                                movesSan = emptyList()
                                moveObjs = emptyList()
                                selected = null
                                resultText = null
                                thinking = false
                            }
                        )
                        TonalPill(text = "Change opponent", onClick = { gameStarted = false })
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TonalPill(
                        text = "Undo",
                        onClick = { undo() },
                        enabled = !thinking && movesSan.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                    TonalPill(
                        text = if (blindfold) "Show pieces" else "Blindfold",
                        onClick = { blindfold = !blindfold },
                        modifier = Modifier.weight(1f)
                    )
                    TonalPill(
                        text = "Resign",
                        onClick = { resultText = "You resigned" },
                        enabled = !thinking && resultText == null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            if (movesSan.isNotEmpty()) {
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Moves", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(
                            "New game",
                            style = MaterialTheme.typography.labelLarge,
                            color = Blue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { gameStarted = false }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val text = buildString {
                        movesSan.forEachIndexed { i, san ->
                            if (i % 2 == 0) append("${i / 2 + 1}. ")
                            append(san).append(' ')
                        }
                    }
                    Text(text.trim(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    // Promotion picker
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
                            val st = positions.last()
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
}
