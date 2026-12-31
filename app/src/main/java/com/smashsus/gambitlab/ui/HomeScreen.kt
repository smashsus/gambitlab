package com.smashsus.gambitlab.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.StatsCalculator
import com.smashsus.gambitlab.data.AppState

@Composable
fun HomeScreen(
    state: AppState,
    onOpenSettings: () -> Unit,
    onGoTo: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onEnqueue: (List<String>) -> Unit,
    onCancelQueue: () -> Unit
) {
    val stats = remember(state.games, state.reports, state.settings.username) {
        StatsCalculator.compute(state.games, state.reports, state.settings.username)
    }
    val unanalyzed = remember(state.games, state.reports) {
        state.games.filter { !it.analyzed }.map { it.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("GambitLab", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Free forever. Every feature unlocked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Dashboard tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Games",
                        value = "${stats.includedGames}",
                        modifier = Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.primary,
                        caption = if (stats.totalGames > stats.includedGames) "${stats.totalGames} imported" else "in your library"
                    )
                    StatTile(
                        label = "Score",
                        value = "${stats.scorePct.toInt()}%",
                        modifier = Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.secondary,
                        caption = "${stats.wins}W · ${stats.draws}D · ${stats.losses}L"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Analyzed",
                        value = "${stats.analyzedGames}",
                        modifier = Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.tertiary,
                        caption = if (unanalyzed.isNotEmpty()) "${unanalyzed.size} waiting" else "all caught up"
                    )
                    StatTile(
                        label = "Avg accuracy",
                        value = if (stats.analyzedGames == 0) "—" else "${stats.avgAccuracy.toInt()}%",
                        modifier = Modifier.weight(1f),
                        accent = Mint,
                        caption = if (stats.analyzedGames == 0) "analyze a game" else "across ${stats.analyzedGames} reports"
                    )
                }
                TextButton(onClick = { onGoTo("stats") }, modifier = Modifier.align(Alignment.Start)) {
                    Text("Open detailed statistics")
                    Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.height(18.dp))
                }
            }
        }

        // Analysis queue / background work card
        item {
            val q = state.queue
            val p = state.progress
            if (p.running || q.isNotEmpty() || unanalyzed.isNotEmpty()) {
                AccentCard(accent = MaterialTheme.colorScheme.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                p.running -> "Analyzing in background"
                                q.isNotEmpty() -> "Analysis queue"
                                else -> "Deep analysis ready"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Pill(
                            when {
                                p.running -> "${p.done}/${p.total} done"
                                q.isNotEmpty() -> "${q.size} queued"
                                else -> "${unanalyzed.size} waiting"
                            },
                            MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val fraction = if (p.running && p.currentTotalPlies > 0) {
                        ((p.done + p.currentPly.toFloat() / p.currentTotalPlies) / p.total.coerceAtLeast(1)).coerceIn(0f, 1f)
                    } else 0f
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            p.running -> "${p.message} — position ${p.currentPly} of ${p.currentTotalPlies}"
                            q.isNotEmpty() -> "${q.size} game(s) queued for deep analysis. Keep using the app or leave it in the background."
                            else -> "${unanalyzed.size} game(s) not analyzed yet. Queue them for a deep report — a notification fires when they're ready."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onEnqueue(if (unanalyzed.isNotEmpty()) unanalyzed else q) },
                            enabled = !p.running && (unanalyzed.isNotEmpty() || q.isNotEmpty())
                        ) {
                            Text(
                                when {
                                    p.running -> "Working…"
                                    unanalyzed.isNotEmpty() -> "Analyze ${unanalyzed.size} game(s)"
                                    else -> "Analyze queued"
                                }
                            )
                        }
                        TextButton(onClick = onCancelQueue, enabled = q.isNotEmpty() || p.running) {
                            Text("Clear queue")
                        }
                    }
                }
            }
        }

        // Quick actions
        item {
            SectionTitle("Quick actions")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction("Import games", "Chess.com, Lichess, PGN", Icons.Default.CloudDownload, Modifier.weight(1f)) { onGoTo("library_import") }
                    QuickAction("Play a bot", "8 free bots", Icons.Default.PlayArrow, Modifier.weight(1f)) { onGoTo("play") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction("4-Player Quadra", "14×14 free-for-all", Icons.Default.Layers, Modifier.weight(1f)) { onGoTo("play4p") }
                    QuickAction("Tactics puzzle", "10 built-in puzzles", Icons.Default.School, Modifier.weight(1f)) { onGoTo("train") }
                }
            }
        }

        // Feature notes
        item {
            SectionTitle("What's inside")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FeatureRow(
                    Icons.Default.Analytics,
                    "Background analysis, free",
                    "Queue any number of games. A WorkManager job keeps analyzing while you use other apps, then notifies you when reports are ready."
                )
                FeatureRow(
                    Icons.Default.EmojiEvents,
                    "Deep game reports",
                    "Per-move accuracy, centipawn loss, blunder / mistake / inaccuracy counts, phase grades, eval graph and key turning points."
                )
                FeatureRow(
                    Icons.Default.Layers,
                    "4-Player Quadra variant",
                    "Four armies on the 14×14 corner-cut board. Clockwise turns, automatic queen promotion, elimination on mate or stalemate."
                )
                FeatureRow(
                    Icons.Default.MenuBook,
                    "Opening explorer & traps",
                    "90 built-in opening lines you can step through move by move, opening search, and classic traps to learn."
                )
                FeatureRow(
                    Icons.Default.Info,
                    "Explicit statistics",
                    "Win/draw/loss by color, time class and opening; accuracy and ACPL; rating history; recent form and puzzle streak."
                )
                FeatureRow(
                    Icons.Default.Visibility,
                    "Blindfold & free bots",
                    "Eight sparring partners from 500 to 2300 rated. Toggle blindfold mode any time — no locked settings."
                )
            }
        }

        // Recent games
        if (state.games.isNotEmpty()) {
            item {
                SectionTitle("Recent games", trailing = {
                    TextButton(onClick = { onGoTo("library") }) { Text("See all") }
                })
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.games.sortedByDescending { it.addedAt }.take(4).forEach { g ->
                        val report = state.report(g.id)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenGame(g.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${g.white} vs ${g.black}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1
                                    )
                                    Text(
                                        "${g.result} · ${g.opening}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (report != null) {
                                    Pill("${report.whiteAccuracy.toInt()}–${report.blackAccuracy.toInt()}%", MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                } else {
                                    Pill(g.timeClass.replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.tertiary)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "100% free · open source · no ads · no tracking",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun QuickAction(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
