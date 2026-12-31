package com.smashsus.gambitlab.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.core.AnalysisReport
import com.smashsus.gambitlab.core.MoveAnalysis
import com.smashsus.gambitlab.core.WHITE
import com.smashsus.gambitlab.data.AppState
import kotlin.math.roundToInt

private fun estimatedRating(accuracy: Double, acpl: Int): Int =
    (accuracy * 15.0 + (110 - acpl.coerceAtMost(110)) * 6.0).roundToInt().coerceIn(400, 2800)

private fun phaseTone(accuracy: Double): Color = when {
    accuracy >= 88.0 -> Color(0xFF4C7F43)
    accuracy >= 76.0 -> Color(0xFF6F7A33)
    accuracy >= 62.0 -> Color(0xFF8A6428)
    else -> Color(0xFF7B3438)
}

private val REPORT_PANEL = Color(0xE61B1F26)

@Composable
private fun ReportPanel(
    modifier: Modifier = Modifier,
    border: Color = BlueHairline,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = REPORT_PANEL),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Column(Modifier.padding(12.dp)) { content() }
    }
}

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
    val sanAt = { p: Int -> game.movesSan.getOrNull(p - 1) ?: "" }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ChessisTopBar(
                title = "Game Report",
                subtitle = "${game.white} vs ${game.black}",
                onBack = onBack
            ) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete game", tint = muted)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    buildString {
                        append(game.result)
                        if (game.whiteElo > 0 || game.blackElo > 0) {
                            append("  \u00B7  ${if (game.whiteElo > 0) game.whiteElo else "?"} vs ${if (game.blackElo > 0) game.blackElo else "?"}")
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Cream
                )
                Text(
                    buildString {
                        append(game.opening)
                        if (game.eco.isNotBlank()) append(" (${game.eco})")
                        if (game.date.isNotBlank()) append(" \u00B7 ").append(game.date)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportChip(game.timeClass.replaceFirstChar { it.uppercase() }, Color(0xFF2A4A73), Blue)
                    ReportChip(game.source, Color(0xFF3B2F18), Gold)
                    ReportChip("${moves.size} plies", Color(0xFF2B3037), Color(0xFFC9CED4))
                    if (report != null) ReportChip("Analyzed", Color(0xFF23456E), Blue)
                    else if (analyzingThis) ReportChip("Analyzing\u2026", Color(0xFF23456E), Blue)
                    else if (inQueue) ReportChip("Queued", Color(0xFF23456E), Blue)
                }
            }
        }

        item {
            StandardBoard(
                state = curState,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                lastMove = if (safePly > 0) moves.getOrNull(safePly - 1) else null,
                checkSquare = checkSq,
                palette = palette
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { ply = 0 }, enabled = safePly > 0) {
                    Icon(Icons.Default.SkipPrevious, "Start", tint = if (safePly > 0) Blue else muted.copy(alpha = 0.4f))
                }
                IconButton(onClick = { ply = (safePly - 1).coerceAtLeast(0) }, enabled = safePly > 0) {
                    Icon(Icons.Default.SkipPrevious, "Previous move", tint = if (safePly > 0) Cream else muted.copy(alpha = 0.4f))
                }
                Text(
                    if (safePly == 0) "Start position"
                    else "Move ${(safePly + 1) / 2}${if (safePly % 2 == 1) "." else "..."}  ${sanAt(safePly)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = Cream,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { ply = (safePly + 1).coerceAtMost(moves.size) }, enabled = safePly < moves.size) {
                    Icon(Icons.Default.SkipNext, "Next move", tint = if (safePly < moves.size) Cream else muted.copy(alpha = 0.4f))
                }
                IconButton(onClick = { ply = moves.size }, enabled = safePly < moves.size) {
                    Icon(Icons.Default.SkipNext, "End", tint = if (safePly < moves.size) Blue else muted.copy(alpha = 0.4f))
                }
            }
        }

        if (analyzingThis) {
            item {
                ReportPanel(border = BlueHairline) {
                    Text("Analyzing this game in the background", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    val frac = if (progress.currentTotalPlies > 0) progress.currentPly.toFloat() / progress.currentTotalPlies else 0f
                    LinearProgressIndicator(
                        progress = { frac.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Position ${progress.currentPly} of ${progress.currentTotalPlies}", style = MaterialTheme.typography.bodySmall, color = muted)
                }
            }
        }

        if (report == null) {
            item {
                ReportPanel(border = Hairline) {
                    Text("No deep report yet", style = MaterialTheme.typography.titleMedium, color = Cream)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Deep analysis grades every move, estimates accuracy for both sides, counts blunders, mistakes and inaccuracies, builds an evaluation graph and highlights the turning points.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = muted
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Strength: ${state.settings.analysisMs} ms per position (depth ${AnalysisEngine.depthForTime(state.settings.analysisMs)}). Adjust it in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted
                    )
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = if (inQueue) "Already queued" else "Analyze in background",
                        onClick = { onEnqueue(listOf(gameId)) },
                        enabled = !inQueue,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            item {
                ReportPanel {
                    val markers = remember(report) {
                        report.moves
                            .filter { it.classification in setOf("inaccuracy", "mistake", "blunder", "brilliant", "great") }
                            .map { it.ply to it.classification }
                    }
                    EvalGraph(
                        values = report.evalGraph,
                        modifier = Modifier.fillMaxWidth().height(168.dp),
                        markers = markers,
                        currentPly = safePly
                    )
                    Spacer(Modifier.height(10.dp))
                    // Phase headers.
                    val phaseNames = listOf("Opening", "Middlegame", "Endgame")
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                        phaseNames.forEachIndexed { i, name ->
                            if (i > 0) Box(Modifier.width(1.dp).height(18.dp).background(Hairline))
                            Text(
                                name,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleSmall,
                                color = Cream
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    PhaseRow("White", report.whitePhaseAccuracy)
                    Spacer(Modifier.height(10.dp))
                    PlayerSummary(
                        name = game.white,
                        accuracy = report.whiteAccuracy,
                        acpl = report.whiteAcpl,
                        blunders = report.whiteCounts["blunder"] ?: 0,
                        pillBg = Color(0xFF5A4A26),
                        pillFg = Color(0xFFF0D48A)
                    )
                    Spacer(Modifier.height(12.dp))
                    PhaseRow("Black", report.blackPhaseAccuracy)
                    Spacer(Modifier.height(10.dp))
                    PlayerSummary(
                        name = game.black,
                        accuracy = report.blackAccuracy,
                        acpl = report.blackAcpl,
                        blunders = report.blackCounts["blunder"] ?: 0,
                        pillBg = Color(0xFF5A2E33),
                        pillFg = Color(0xFFF0D48A)
                    )
                }
            }

            item {
                val openingText = remember(gameId, report) {
                    val name = report.openingName.ifBlank { game.opening }
                    if (game.eco.isNotBlank() && !name.startsWith(game.eco)) "${game.eco}: $name" else name.ifBlank { "Unknown opening" }
                }
                ReportPanel(border = Hairline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Opening: $openingText",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = Blue,
                            textAlign = TextAlign.Center
                        )
                        Text("\u203A", color = Blue, fontSize = 20.sp)
                    }
                }
            }

            item {
                ReportPanel(border = Hairline) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(game.white, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Cream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Moves", Modifier.width(72.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall, color = Cream)
                        Text(game.black, Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.titleSmall, color = Cream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val rows = listOf("book", "brilliant", "great", "best", "excellent", "good", "inaccuracy", "mistake", "blunder")
                    rows.forEach { label ->
                        val wc = report.whiteCounts[label] ?: 0
                        val bc = report.blackCounts[label] ?: 0
                        if (label in setOf("brilliant", "great") && wc == 0 && bc == 0) return@forEach
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("$wc", Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, color = Cream)
                            Row(Modifier.width(72.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                ClassificationBadge(label, 24.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(classificationLabel(label), style = MaterialTheme.typography.bodyMedium, color = Cream, maxLines = 1)
                            }
                            Text("$bc", Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, color = Cream)
                        }
                    }
                }
            }

            item {
                ReportPanel(border = Hairline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Key moments", style = MaterialTheme.typography.titleSmall, color = Cream, modifier = Modifier.weight(1f))
                        TonalPill(
                            text = if (inQueue) "Queued" else "Re-analyze",
                            onClick = { onEnqueue(listOf(gameId)) },
                            enabled = !inQueue
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    val moments = AnalysisEngine.keyMoments(report, 4).filter { it.cpLoss > 20 }
                    if (moments.isEmpty()) {
                        Text("No major swings \u2014 a clean game.", style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                    moments.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ply = m.ply }
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClassificationBadge(m.classification, 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${if (m.color == WHITE) "White" else "Black"} \u00B7 ${m.moveNumber}${if (m.color == WHITE) "." else "..."} ${m.san} \u2014 ${classificationLabel(m.classification)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Cream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    buildString {
                                        append("Lost ${"%.2f".format(m.cpLoss / 100.0)} pawns")
                                        if (m.bestMoveSan.isNotBlank()) append(" \u00B7 best was ${m.bestMoveSan}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            ReportPanel(border = Hairline) {
                MoveListCard(
                    movesSan = game.movesSan,
                    report = report,
                    currentPly = safePly,
                    onJump = { ply = it }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                TonalPill(
                    text = if (inQueue) "Queued" else if (report == null) "Analyze" else "Re-analyze",
                    onClick = { onEnqueue(listOf(gameId)) },
                    enabled = !inQueue,
                    modifier = Modifier.weight(1f)
                )
                TonalPill(
                    text = "Delete game",
                    onClick = { confirmDelete = true },
                    tint = Rose,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = PanelRaised,
            title = { Text("Delete this game?") },
            text = { Text("The game and its analysis report will be removed from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(gameId)
                    onBack()
                }) { Text("Delete", color = Rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReportChip(text: String, bg: Color, fg: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ClassificationBadge(label: String, size: androidx.compose.ui.unit.Dp) {
    val color = classificationColor(label, MaterialTheme.colorScheme)
    Box(
        Modifier.size(size).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            classificationBadge(label),
            color = if (label == "book" || label == "best") Color(0xFF17191C) else Color.White,
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun PhaseRow(label: String, phases: List<Double>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0..2) {
            val acc = phases.getOrNull(i) ?: 0.0
            val has = acc > 0.0
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (has) phaseTone(acc).copy(alpha = 0.9f) else Color(0x33FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (has) "${acc.roundToInt()}%" else "\u2014",
                    color = if (has) Color.White else CreamDim,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun PlayerSummary(
    name: String,
    accuracy: Double,
    acpl: Int,
    blunders: Int,
    pillBg: Color,
    pillFg: Color
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF2B3037)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, null, tint = Cream, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(name, style = MaterialTheme.typography.titleMedium, color = Cream, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.clip(RoundedCornerShape(7.dp)).background(pillBg).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("\u25CE", color = pillFg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Text("Accuracy: ${String.format("%.1f", accuracy)}%", color = pillFg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(Color(0xFF262B32)).padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text("ACPL: $acpl", color = Cream, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Row(
                Modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF262B32)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("\u2197", color = pillFg, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Text("Est. Rating: ${estimatedRating(accuracy, acpl)}", color = Cream, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        if (blunders > 0) {
            Text("$blunders blunder${if (blunders == 1) "" else "s"}", color = Rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MoveListCard(
    movesSan: List<String>,
    report: AnalysisReport?,
    currentPly: Int,
    onJump: (Int) -> Unit
) {
    Text("Moves", style = MaterialTheme.typography.titleSmall, color = Cream)
    Spacer(Modifier.height(6.dp))
    if (movesSan.isEmpty()) {
        Text("No moves.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val byPly = report?.moves?.associateBy { it.ply }
    val pairs = movesSan.chunked(2)
    pairs.forEachIndexed { idx, pair ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${idx + 1}.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(34.dp)
            )
            for (offset in pair.indices) {
                val plyNo = idx * 2 + offset + 1
                val ma: MoveAnalysis? = byPly?.get(plyNo)
                val selected = currentPly == plyNo
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Blue.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { onJump(plyNo) }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (ma != null) {
                        ClassificationBadge(ma.classification, 15.dp)
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(pair[offset], style = MaterialTheme.typography.bodyMedium, color = Cream, maxLines = 1)
                    if (ma != null && ma.cpLoss >= 50) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "\u2212${"%.1f".format(ma.cpLoss / 100.0)}",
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
