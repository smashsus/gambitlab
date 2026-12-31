package com.smashsus.gambitlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.core.AnalysisReport
import com.smashsus.gambitlab.core.MoveAnalysis
import com.smashsus.gambitlab.core.WHITE
import com.smashsus.gambitlab.data.AppState

@Composable
fun GameReportScreen(
    state: AppState,
    gameId: String,
    onBack: () -> Unit,
    onEnqueue: (List<String>) -> Unit,
    onDelete: (String) -> Unit
) {
    val game = state.game(gameId)
    if (game == null) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("Game not found", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }
    val report = state.report(gameId)
    val inQueue = gameId in state.queue
    val progress = state.progress
    val analyzingThis = progress.running && progress.currentGameId == gameId
    val (positions, moves) = remember(gameId, game.movesSan) { AnalysisEngine.statesFor(game) }
    var ply by remember(gameId, report != null) { mutableStateOf(if (report == null) moves.size else 0) }
    var confirmDelete by remember { mutableStateOf(false) }
    val safePly = ply.coerceIn(0, positions.lastIndex)
    val curState = positions[safePly]
    val checkSq = if (curState.isInCheck(curState.side)) curState.kingSquare(curState.side) else null
    val palette = paletteFor(state.settings.boardTheme)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Game report",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                    Text(
                        "${game.white} vs ${game.black}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete game", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    buildString {
                        append(game.result)
                        if (game.whiteElo > 0 || game.blackElo > 0) {
                            append("  ·  ${if (game.whiteElo > 0) game.whiteElo else "?"} vs ${if (game.blackElo > 0) game.blackElo else "?"}")
                        }
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    buildString {
                        append(game.opening)
                        if (game.eco.isNotBlank()) append(" (${game.eco})")
                        if (game.date.isNotBlank()) append(" · ").append(game.date)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(game.timeClass.replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.tertiary)
                    Pill(game.source, MaterialTheme.colorScheme.secondary)
                    Pill("${moves.size} plies", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (report != null) Pill("Analyzed", MaterialTheme.colorScheme.primary)
                    else if (analyzingThis) Pill("Analyzing…", MaterialTheme.colorScheme.primary)
                    else if (inQueue) Pill("Queued", MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            StandardBoard(
                state = curState,
                modifier = Modifier.fillMaxWidth(),
                lastMove = if (safePly > 0) moves.getOrNull(safePly - 1) else null,
                checkSquare = checkSq,
                palette = palette
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { ply = 0 }, enabled = safePly > 0) { Text("⏮") }
                IconButton(onClick = { ply = (safePly - 1).coerceAtLeast(0) }, enabled = safePly > 0) {
                    Text("◀", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    if (safePly == 0) "Start position"
                    else "Move ${(safePly + 1) / 2}${if (safePly % 2 == 1) "." else "... "} ${moves.getOrNull(safePly - 1) ?: ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = { ply = (safePly + 1).coerceAtMost(moves.size) }, enabled = safePly < moves.size) {
                    Text("▶", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = { ply = moves.size }, enabled = safePly < moves.size) { Text("⏭") }
            }
        }

        if (analyzingThis) {
            item {
                AccentCard(accent = MaterialTheme.colorScheme.primary) {
                    Text("Analyzing this game in the background", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    val frac = if (progress.currentTotalPlies > 0) progress.currentPly.toFloat() / progress.currentTotalPlies else 0f
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { frac.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Position ${progress.currentPly} of ${progress.currentTotalPlies}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (report == null) {
            item {
                InfoCard {
                    Text("No deep report yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Deep analysis grades every move, estimates accuracy for both sides, counts blunders, mistakes and inaccuracies, builds an evaluation graph and highlights the turning points.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Strength: ${state.settings.analysisMs} ms per position (depth ${AnalysisEngine.depthForTime(state.settings.analysisMs)}). Adjust it in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onEnqueue(listOf(gameId)) },
                        enabled = !inQueue,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (inQueue) "Already queued" else "Analyze in background")
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoCard(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AccuracyGauge(
                                value = report.whiteAccuracy,
                                label = "White",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(92.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("White", style = MaterialTheme.typography.titleSmall)
                                Text("ACPL ${report.whiteAcpl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${report.whiteCounts["blunder"] ?: 0} blunders", style = MaterialTheme.typography.bodySmall, color = Rose)
                            }
                        }
                    }
                    InfoCard(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AccuracyGauge(
                                value = report.blackAccuracy,
                                label = "Black",
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(92.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Black", style = MaterialTheme.typography.titleSmall)
                                Text("ACPL ${report.blackAcpl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${report.blackCounts["blunder"] ?: 0} blunders", style = MaterialTheme.typography.bodySmall, color = Rose)
                            }
                        }
                    }
                }
            }

            item {
                InfoCard {
                    Text("Evaluation graph", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    EvalGraph(
                        values = report.evalGraph,
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    val evalNow = report.evalGraph.getOrNull(safePly) ?: 0
                    Text(
                        buildString {
                            append("White's view · current: ")
                            if (evalNow >= 0) append("+") else append("−")
                            append(String.format("%.2f", kotlin.math.abs(evalNow) / 100.0))
                            append(" · positive bars = White better, red = Black better")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                InfoCard {
                    Text("Move quality", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    val labels = listOf("best", "excellent", "good", "inaccuracy", "mistake", "blunder")
                    Row(Modifier.fillMaxWidth()) {
                        Text("", modifier = Modifier.weight(1.2f))
                        Text("White", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Black", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    labels.forEach { label ->
                        Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                classificationLabel(label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = classificationColor(label, MaterialTheme.colorScheme),
                                modifier = Modifier.weight(1.2f)
                            )
                            Text(
                                "${report.whiteCounts[label] ?: 0}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${report.blackCounts[label] ?: 0}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                InfoCard {
                    Text("Accuracy by phase", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    val phases = listOf("Opening (1–10)", "Middlegame (11–30)", "Endgame (31+)")
                    for (i in 0..2) {
                        val w = report.whitePhaseAccuracy.getOrNull(i) ?: 0.0
                        val b = report.blackPhaseAccuracy.getOrNull(i) ?: 0.0
                        if (w <= 0.0 && b <= 0.0) continue
                        LabeledBar("White · $phases", w / 100.0, MaterialTheme.colorScheme.primary, Modifier.padding(top = 4.dp), "${w.toInt()}%")
                        LabeledBar("Black · $phases", b / 100.0, MaterialTheme.colorScheme.secondary, Modifier.padding(top = 4.dp), "${b.toInt()}%")
                        Spacer(Modifier.height(6.dp))
                    }
                    if ((report.whitePhaseAccuracy + report.blackPhaseAccuracy).all { it <= 0.0 }) {
                        Text("Too short to split into phases.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Key moments", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onEnqueue(listOf(gameId)) }, enabled = !inQueue) {
                            Text(if (inQueue) "Queued" else "Re-analyze")
                        }
                    }
                    val moments = AnalysisEngine.keyMoments(report, 4).filter { it.cpLoss > 20 }
                    if (moments.isEmpty()) {
                        Text("No major swings — a clean game.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    moments.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ply = m.ply }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(classificationColor(m.classification, MaterialTheme.colorScheme))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${if (m.color == WHITE) "White" else "Black"} · ${m.moveNumber}${if (m.color == WHITE) "." else "..."} ${m.san} — ${classificationLabel(m.classification)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    buildString {
                                        append("Lost ${"%.2f".format(m.cpLoss / 100.0)} pawns")
                                        if (m.bestMoveSan.isNotBlank()) append(" · best was ${m.bestMoveSan}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            MoveListCard(
                movesSan = game.movesSan,
                report = report,
                currentPly = safePly,
                onJump = { ply = it }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (report == null) {
                    OutlinedButton(
                        onClick = { onEnqueue(listOf(gameId)) },
                        enabled = !inQueue,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (inQueue) "Queued" else "Analyze") }
                } else {
                    OutlinedButton(
                        onClick = { onEnqueue(listOf(gameId)) },
                        enabled = !inQueue,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (inQueue) "Queued" else "Re-analyze") }
                }
                OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
                    Text("Delete game", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this game?") },
            text = { Text("The game and its analysis report will be removed from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(gameId)
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MoveListCard(
    movesSan: List<String>,
    report: AnalysisReport?,
    currentPly: Int,
    onJump: (Int) -> Unit
) {
    InfoCard {
        Text("Moves", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        if (movesSan.isEmpty()) {
            Text("No moves.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val byPly = report?.moves?.associateBy { it.ply }
            val pairs = movesSan.chunked(2)
            pairs.forEachIndexed { idx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${idx + 1}.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp)
                    )
                    for (offset in pair.indices) {
                        val ply = idx * 2 + offset + 1
                        val ma: MoveAnalysis? = byPly?.get(ply)
                        val selected = currentPly == ply
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onJump(ply) }
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (ma != null) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(classificationColor(ma.classification, MaterialTheme.colorScheme))
                                )
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(
                                pair[offset],
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1
                            )
                            if (ma != null && ma.cpLoss >= 50) {
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "−${"%.1f".format(ma.cpLoss / 100.0)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = classificationColor(ma.classification, MaterialTheme.colorScheme)
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
