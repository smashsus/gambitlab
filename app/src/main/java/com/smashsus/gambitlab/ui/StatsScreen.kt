package com.smashsus.gambitlab.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.RatingPoint
import com.smashsus.gambitlab.core.StatsCalculator
import com.smashsus.gambitlab.core.StatsSummary
import com.smashsus.gambitlab.data.AppState
import kotlin.math.max
import kotlin.math.min

@Composable
fun StatsScreen(
    state: AppState,
    onOpenGame: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val username = state.settings.username
    val stats = remember(state.games, state.reports, username) {
        StatsCalculator.compute(state.games, state.reports, username)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Statistics", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (username.isBlank()) {
                            "No username set — counting White as you. Set yours in Settings."
                        } else {
                            "Showing games where \"$username\" played (${stats.includedGames} of ${stats.totalGames})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenSettings) { Text("Change") }
            }
        }

        if (stats.includedGames == 0 && stats.totalGames == 0) {
            item {
                InfoCard {
                    Text("Nothing to crunch yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Import your games from the Library tab — Chess.com username or pasted PGN. Statistics appear here as soon as games are stored.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@LazyColumn
        }

        // Overview
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Games counted", "${stats.includedGames}", Modifier.weight(1f), caption = "of ${stats.totalGames} imported")
                    StatTile("Score", "${"%.1f".format(stats.scorePct)}%", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary, caption = "wins count 1, draws ½")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Wins", "${stats.wins}", Modifier.weight(1f), accent = Mint, caption = "${"%.0f".format(stats.winPct)}% of games")
                    StatTile("Draws", "${stats.draws}", Modifier.weight(1f), accent = Sky, caption = "${"%.0f".format(stats.drawPct)}% of games")
                    StatTile("Losses", "${stats.losses}", Modifier.weight(1f), accent = Rose, caption = "${"%.0f".format(stats.lossPct)}% of games")
                }
            }
        }

        // WDL bar
        item {
            InfoCard {
                Text("Win / draw / loss", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                WdlBar(stats.wins, stats.draws, stats.losses)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot(Mint, "Wins ${stats.wins}")
                    LegendDot(Sky, "Draws ${stats.draws}")
                    LegendDot(Rose, "Losses ${stats.losses}")
                }
            }
        }

        // By color
        item {
            SectionTitle("By color")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ColorCard("As White", stats.asWhite, Modifier.weight(1f))
                ColorCard("As Black", stats.asBlack, Modifier.weight(1f))
            }
        }

        // Time classes
        if (stats.byTimeClass.isNotEmpty()) {
            item {
                InfoCard {
                    Text("By time control", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    stats.byTimeClass.forEach { tc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tc.label.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.width(84.dp)
                            )
                            LabeledBar(
                                label = "${tc.games} games · ${tc.wins}W ${tc.draws}D ${tc.losses}L",
                                fraction = tc.scorePct / 100.0,
                                color = when {
                                    tc.scorePct >= 55 -> Mint
                                    tc.scorePct >= 45 -> Sky
                                    else -> Rose
                                },
                                modifier = Modifier.weight(1f),
                                trailing = "${"%.0f".format(tc.scorePct)}%"
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        "Bar length = score percentage (win = 1, draw = ½).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Openings
        if (stats.byOpening.isNotEmpty()) {
            item {
                InfoCard {
                    Text("By opening", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    stats.byOpening.take(8).forEach { op ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    op.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${op.games} game(s) · ${op.wins}W ${op.draws}D ${op.losses}L",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Pill(
                                "${"%.0f".format(op.scorePct)}%",
                                when {
                                    op.scorePct >= 55 -> MaterialTheme.colorScheme.primary
                                    op.scorePct >= 45 -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
            }
        }

        // Analysis aggregates
        item {
            InfoCard {
                Text("Accuracy & analysis", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                if (stats.analyzedGames == 0) {
                    Text(
                        "No analyzed games yet. Queue games for background analysis in the Library tab and accuracy numbers will show up here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Your avg accuracy",
                            value = "${stats.avgAccuracy.toInt()}%",
                            modifier = Modifier.weight(1f),
                            accent = MaterialTheme.colorScheme.primary,
                            caption = "${stats.analyzedGames} analyzed"
                        )
                        StatTile(
                            label = "Avg ACPL",
                            value = "${stats.avgAcpl}",
                            modifier = Modifier.weight(1f),
                            accent = MaterialTheme.colorScheme.secondary,
                            caption = "centipawns / move"
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Blunders",
                            value = "${stats.totalBlunders}",
                            modifier = Modifier.weight(1f),
                            accent = Rose,
                            caption = "%.1f / game".format(stats.totalBlunders.toDouble() / stats.analyzedGames)
                        )
                        StatTile(
                            label = "Mistakes",
                            value = "${stats.totalMistakes}",
                            modifier = Modifier.weight(1f),
                            accent = Coral,
                            caption = "%.1f / game".format(stats.totalMistakes.toDouble() / stats.analyzedGames)
                        )
                        StatTile(
                            label = "Inaccuracies",
                            value = "${stats.totalInaccuracies}",
                            modifier = Modifier.weight(1f),
                            accent = Amber,
                            caption = "%.1f / game".format(stats.totalInaccuracies.toDouble() / stats.analyzedGames)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Game averages — White ${"%.1f".format(stats.avgWhiteAccuracy)}% · Black ${"%.1f".format(stats.avgBlackAccuracy)}% (both sides of analyzed games).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Best & worst game
                    val bestId = stats.bestGameId
                    val worstId = stats.worstGameId
                    if (bestId != null || worstId != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Best game", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    state.game(bestId ?: "")?.let { "${it.white} vs ${it.black}" } ?: "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${"%.1f".format(stats.bestAccuracy)}% accuracy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (bestId != null) TextButton(onClick = { onOpenGame(bestId) }) { Text("Open") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Toughest game", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    state.game(worstId ?: "")?.let { "${it.white} vs ${it.black}" } ?: "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${"%.1f".format(stats.worstAccuracy)}% accuracy",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (worstId != null) TextButton(onClick = { onOpenGame(worstId) }) { Text("Open") }
                        }
                    }
                }
            }
        }

        // Rating history
        if (stats.ratingHistory.size >= 2) {
            item {
                InfoCard {
                    Text("Rating history", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    val pts = stats.ratingHistory
                    val minR = pts.minOf { it.rating }
                    val maxR = pts.maxOf { it.rating }
                    Text(
                        "Low ${minR} · High ${maxR} · Latest ${pts.last().rating} (${pts.last().timeClass})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    RatingChart(pts, Modifier.fillMaxWidth().height(110.dp))
                }
            }
        }

        // Recent form
        if (stats.recent.isNotEmpty()) {
            item {
                InfoCard {
                    Text("Recent form", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        stats.recent.take(12).forEach { g ->
                            val c = StatsCalculator.userColor(g, username)
                            val s = StatsCalculator.scoreFor(g, c)
                            val color = when {
                                s > 0.75 -> Mint
                                s > 0.25 -> Sky
                                s >= 0 -> Rose
                                else -> MaterialTheme.colorScheme.outline
                            }
                            val letter = when {
                                s > 0.75 -> "W"
                                s > 0.25 -> "D"
                                s >= 0 -> "L"
                                else -> "–"
                            }
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.20f))
                                    .clickable { onOpenGame(g.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    letter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Newest on the left · last ${min(12, stats.recent.size)} games · tap to open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    stats.recent.take(6).forEach { g ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenGame(g.id) }
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${g.white} vs ${g.black}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${g.result} · ${g.opening}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Pill(g.timeClass.replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }
    }
}

private val StatsSummary.winPct: Double get() = if (includedGames == 0) 0.0 else wins * 100.0 / includedGames
private val StatsSummary.drawPct: Double get() = if (includedGames == 0) 0.0 else draws * 100.0 / includedGames
private val StatsSummary.lossPct: Double get() = if (includedGames == 0) 0.0 else losses * 100.0 / includedGames

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ColorCard(title: String, c: com.smashsus.gambitlab.core.ColorStats, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text("${"%.1f".format(c.scorePct)}%", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            Text("${c.games} games", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${c.wins}W ${c.draws}D ${c.losses}L", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (c.avgOpponentElo > 0) {
                Text("Avg opponent ${c.avgOpponentElo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (c.games > 0) {
                Spacer(Modifier.height(8.dp))
                WdlBar(c.wins, c.draws, c.losses)
            }
        }
    }
}

@Composable
private fun RatingChart(points: List<RatingPoint>, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val dots = MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || points.size < 2) return@Canvas
        val minR = points.minOf { it.rating }
        val maxR = points.maxOf { it.rating }
        val span = max(1, maxR - minR)
        val pad = 10f
        drawLine(grid, Offset(0f, h - pad), Offset(w, h - pad), strokeWidth = 1.5f)
        drawLine(grid, Offset(0f, pad), Offset(w, pad), strokeWidth = 1.5f)
        val path = Path()
        val coords = ArrayList<Offset>(points.size)
        for (i in points.indices) {
            val x = if (points.size == 1) w / 2f else i * w / (points.size - 1)
            val norm = (points[i].rating - minR).toFloat() / span
            val y = h - pad - norm * (h - 2 * pad)
            coords.add(Offset(x, y))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, line, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
        coords.forEach { drawCircle(dots, radius = 3.2f, center = it) }
    }
}
