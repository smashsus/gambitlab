package com.smashsus.gambitlab.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.data.AppGraph
import com.smashsus.gambitlab.data.AppState

private val SETTINGS_PANEL = Color(0xE81B1F26)

@Composable
fun SettingsScreen(state: AppState) {
    val store = AppGraph.store
    val s = state.settings
    var confirmClearGames by remember { mutableStateOf(false) }
    var confirmResetPuzzles by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf("profile") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(50),
            placeholder = { Text("Search settings", color = CreamDim, style = MaterialTheme.typography.titleMedium) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CreamDim) },
            textStyle = MaterialTheme.typography.titleMedium.copy(color = Cream),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color(0xF21B1F26),
                unfocusedContainerColor = Color(0xF21B1F26),
                cursorColor = Blue
            )
        )
        Spacer(Modifier.height(12.dp))

        val sections = buildList {
            add(SettingSection("profile", "Player profile", "Username, games and stats", Icons.Default.Person, Color(0xFF4F9AE8), listOf("username", "profile", "chess.com", "name")) {
                Text("Your username", style = MaterialTheme.typography.titleSmall, color = Cream)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Used to work out which games in your library are yours. Leave empty to count White as you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = s.username,
                    onValueChange = { v -> store.updateSettings { it.copy(username = v.trim()) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Chess.com / PGN username") },
                    placeholder = { Text("e.g. hikaru") }
                )
            })
            add(SettingSection("board", "Board & pieces", "Themes, palette, blindfold", Icons.Default.Palette, Color(0xFF4FBF9F), listOf("board", "theme", "dark", "light", "palette", "pieces", "blindfold")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark theme", style = MaterialTheme.typography.titleSmall, color = Cream)
                        Text("Wood and charcoal panels, or light parchment", style = MaterialTheme.typography.bodySmall, color = CreamDim)
                    }
                    Switch(
                        checked = s.theme != "light",
                        onCheckedChange = { dark -> store.updateSettings { it.copy(theme = if (dark) "dark" else "light") } }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("Board palette", style = MaterialTheme.typography.titleSmall, color = Cream)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BoardPalettes.forEachIndexed { idx, pal ->
                        val selected = s.boardTheme == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { store.updateSettings { it.copy(boardTheme = idx) } }
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                Box(Modifier.weight(1f).fillMaxSize().background(pal.light))
                                Box(Modifier.weight(1f).fillMaxSize().background(pal.dark))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                pal.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Blue else CreamDim,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Blindfold by default", style = MaterialTheme.typography.titleSmall, color = Cream)
                        Text("Start bot games with pieces hidden", style = MaterialTheme.typography.bodySmall, color = CreamDim)
                    }
                    Switch(
                        checked = s.blindfold,
                        onCheckedChange = { v -> store.updateSettings { it.copy(blindfold = v) } }
                    )
                }
            })
            add(SettingSection("engine", "Engine & reports", "Search strength, report depth", Icons.Default.Memory, Color(0xFFB48CF2), listOf("engine", "analysis", "depth", "time", "report", "strength", "fast", "balanced", "deep", "maximum")) {
                Text("Search strength per position", style = MaterialTheme.typography.titleSmall, color = Cream)
                Spacer(Modifier.height(2.dp))
                Text(
                    "How long the built-in engine thinks about each move during deep game analysis. Deeper = more accurate reports and slower queue.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
                Spacer(Modifier.height(10.dp))
                val presets = listOf(
                    Triple("Fast", 120L, "depth ~4"),
                    Triple("Balanced", 350L, "depth 6"),
                    Triple("Deep", 700L, "depth 7"),
                    Triple("Maximum", 1200L, "depth 7+")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    presets.forEach { (name, ms, _) ->
                        val selected = s.analysisMs == ms
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Color(0xFF2C4E78) else Color(0xFF262B33))
                                .clickable { store.updateSettings { it.copy(analysisMs = ms) } }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(name, style = MaterialTheme.typography.labelLarge, color = if (selected) Blue else Cream)
                            Text("${ms} ms", style = MaterialTheme.typography.labelSmall, color = CreamDim)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Current: ${s.analysisMs} ms per position · engine depth ${AnalysisEngine.depthForTime(s.analysisMs)}. Applies to games analyzed from now on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
            })
            add(SettingSection("queue", "Background analysis", "Auto-analyze imports, queue", Icons.Default.CloudDownload, Color(0xFF4F9AE8), listOf("auto", "import", "queue", "background", "workmanager")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-analyze imports", style = MaterialTheme.typography.titleSmall, color = Cream)
                        Text("Newly imported games join the background queue automatically", style = MaterialTheme.typography.bodySmall, color = CreamDim)
                    }
                    Switch(
                        checked = s.autoAnalyzeOnImport,
                        onCheckedChange = { v -> store.updateSettings { it.copy(autoAnalyzeOnImport = v) } }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Queue: ${state.queue.size} waiting · ${state.reports.size} report(s) stored. Background analysis runs through Android WorkManager, so it continues while GambitLab is in the background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
            })
            add(SettingSection("data", "Data on this device", "Clear games, reset puzzles", Icons.Default.Storage, Color(0xFFE0736E), listOf("data", "clear", "delete", "reset", "puzzles", "storage")) {
                Text(
                    "Everything — games, reports, settings and puzzle progress — lives in GambitLab's private app storage. Nothing is uploaded anywhere.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmClearGames = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Text("Clear all games", color = Rose)
                    }
                    OutlinedButton(onClick = { confirmResetPuzzles = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Text("Reset puzzles")
                    }
                }
            })
            add(SettingSection("about", "About GambitLab", "Version, license and credits", Icons.Default.Info, Color(0xFF8E99A6), listOf("about", "version", "license", "credits", "gpl")) {
                Text("GambitLab 1.3.0", style = MaterialTheme.typography.titleMedium, color = Cream)
                Spacer(Modifier.height(4.dp))
                Text(
                    "A free, open-source chess improvement lab: background analysis queue, deep game reports, Chess.com import, bots, puzzles, openings and traps, a 4-player variant, and explicit statistics. No ads, no accounts, no paywalls — every feature is unlocked for everyone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Engine: pure-Kotlin alpha-beta search written for GambitLab. License: GNU GPL-3.0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamDim
                )
            })
        }

        val q = query.trim().lowercase()
        val visible = if (q.isEmpty()) sections else sections.filter { sec ->
            sec.title.lowercase().contains(q) || sec.subtitle.lowercase().contains(q) || sec.keywords.any { it.contains(q) }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SETTINGS_PANEL)
                .padding(vertical = 4.dp)
        ) {
            if (visible.isEmpty()) {
                Text("No settings match \"$query\"", color = CreamDim, modifier = Modifier.padding(18.dp))
            }
            visible.forEachIndexed { idx, sec ->
                val open = q.isNotEmpty() || expanded == sec.id
                SettingsRow(
                    section = sec,
                    open = open,
                    onClick = { if (q.isEmpty()) expanded = if (expanded == sec.id) "" else sec.id }
                )
                if (open) {
                    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                        sec.content()
                    }
                }
                if (idx < visible.lastIndex) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Color(0x1AFFFFFF))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }

    if (confirmClearGames) {
        AlertDialog(
            onDismissRequest = { confirmClearGames = false },
            containerColor = PanelRaised,
            title = { Text("Clear all games?") },
            text = { Text("This deletes all ${state.games.size} imported game(s) and their analysis reports from this device. It cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearGames = false
                    store.clearGames()
                }) { Text("Delete everything", color = Rose) }
            },
            dismissButton = { TextButton(onClick = { confirmClearGames = false }) { Text("Cancel") } }
        )
    }
    if (confirmResetPuzzles) {
        AlertDialog(
            onDismissRequest = { confirmResetPuzzles = false },
            containerColor = PanelRaised,
            title = { Text("Reset puzzle progress?") },
            text = { Text("Solved puzzles, streaks and attempt counts go back to zero.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmResetPuzzles = false
                    store.resetPuzzles()
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmResetPuzzles = false }) { Text("Cancel") } }
        )
    }
}

private data class SettingSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val keywords: List<String>,
    val content: @Composable () -> Unit
)

@Composable
private fun SettingsRow(section: SettingSection, open: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(section.tint.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(section.icon, contentDescription = null, tint = section.tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(section.title, style = MaterialTheme.typography.titleMedium, color = Cream, fontWeight = FontWeight.Bold)
            Text(section.subtitle, style = MaterialTheme.typography.bodySmall, color = CreamDim)
        }
        Icon(
            Icons.Default.ExpandMore,
            contentDescription = if (open) "Collapse" else "Expand",
            tint = CreamDim,
            modifier = Modifier.size(24.dp).rotate(if (open) 180f else 0f)
        )
    }
}
