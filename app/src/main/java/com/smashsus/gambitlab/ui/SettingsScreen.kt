package com.smashsus.gambitlab.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smashsus.gambitlab.core.AnalysisEngine
import com.smashsus.gambitlab.data.AppGraph
import com.smashsus.gambitlab.data.AppState

@Composable
fun SettingsScreen(state: AppState, onBack: () -> Unit) {
    val store = AppGraph.store
    val s = state.settings
    var confirmClearGames by remember { mutableStateOf(false) }
    var confirmResetPuzzles by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(6.dp))

        // Profile
        SectionTitle("Player profile")
        Spacer(Modifier.height(8.dp))
        InfoCard {
            Text("Your username", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Used to work out which games in your library are yours. Leave empty to count White as you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = s.username,
                onValueChange = { v -> store.updateSettings { it.copy(username = v.trim()) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Chess.com / PGN username") },
                placeholder = { Text("e.g. hikaru") },
                shape = RoundedCornerShape(14.dp)
            )
        }
        Spacer(Modifier.height(16.dp))

        // Analysis
        SectionTitle("Analysis engine")
        Spacer(Modifier.height(8.dp))
        InfoCard {
            Text("Search strength per position", style = MaterialTheme.typography.titleSmall)
            Text(
                "How long the built-in engine thinks about each move during deep game analysis. Deeper = more accurate reports and slower queue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { store.updateSettings { it.copy(analysisMs = ms) } }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${ms} ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Current: ${s.analysisMs} ms per position · engine depth ${AnalysisEngine.depthForTime(s.analysisMs)}. Applies to games analyzed from now on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(16.dp))

        // Appearance
        SectionTitle("Appearance")
        Spacer(Modifier.height(8.dp))
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dark theme", style = MaterialTheme.typography.bodyLarge)
                    Text("Midnight palette or light paper palette", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = s.theme != "light",
                    onCheckedChange = { dark -> store.updateSettings { it.copy(theme = if (dark) "dark" else "light") } }
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("Board palette", style = MaterialTheme.typography.titleSmall)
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
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Blindfold by default", style = MaterialTheme.typography.bodyLarge)
                    Text("Start bot games with pieces hidden", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = s.blindfold,
                    onCheckedChange = { v -> store.updateSettings { it.copy(blindfold = v) } }
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // Import behaviour
        SectionTitle("Import & background analysis")
        Spacer(Modifier.height(8.dp))
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Auto-analyze imports", style = MaterialTheme.typography.bodyLarge)
                    Text("Newly imported games join the background queue automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(16.dp))

        // Data
        SectionTitle("Data on this device")
        Spacer(Modifier.height(8.dp))
        InfoCard {
            Text(
                "Everything — games, reports, settings and puzzle progress — lives in GambitLab's private app storage. Nothing is uploaded anywhere.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { confirmClearGames = true }, modifier = Modifier.weight(1f)) {
                    Text("Clear all games", color = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(onClick = { confirmResetPuzzles = true }, modifier = Modifier.weight(1f)) {
                    Text("Reset puzzles")
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // About
        SectionTitle("About")
        Spacer(Modifier.height(8.dp))
        InfoCard {
            Text("GambitLab 1.0.0", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "A free, open-source chess improvement lab: background analysis queue, deep game reports, Chess.com import, bots, puzzles, openings and traps, a 4-player variant, and explicit statistics. No ads, no accounts, no paywalls — every feature is unlocked for everyone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Engine: pure-Kotlin alpha-beta search written for GambitLab. License: GNU GPL-3.0.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(40.dp))
    }

    if (confirmClearGames) {
        AlertDialog(
            onDismissRequest = { confirmClearGames = false },
            title = { Text("Clear all games?") },
            text = { Text("This deletes all ${state.games.size} imported game(s) and their analysis reports from this device. It cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearGames = false
                    store.clearGames()
                }) { Text("Delete everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClearGames = false }) { Text("Cancel") } }
        )
    }
    if (confirmResetPuzzles) {
        AlertDialog(
            onDismissRequest = { confirmResetPuzzles = false },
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
