package com.smashsus.gambitlab.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.smashsus.gambitlab.core.GameRecord
import com.smashsus.gambitlab.core.Pgn
import com.smashsus.gambitlab.data.AppGraph
import com.smashsus.gambitlab.data.AppState
import com.smashsus.gambitlab.data.ChessComClient
import com.smashsus.gambitlab.data.LichessClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(
    state: AppState,
    openImportSignal: Int,
    onOpenGame: (String) -> Unit,
    onEnqueue: (List<String>) -> Unit,
    onImportSignalHandled: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var timeFilter by remember { mutableStateOf("all") }
    var onlyUnanalyzed by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf(setOf<String>()) }
    var showImport by remember { mutableStateOf(false) }

    LaunchedEffect(openImportSignal) {
        if (openImportSignal > 0) {
            showImport = true
            onImportSignalHandled()
        }
    }

    val filtered = remember(state.games, state.reports, query, timeFilter, onlyUnanalyzed) {
        state.games.filter { g ->
            val matchesQuery = query.isBlank() ||
                g.white.contains(query, ignoreCase = true) ||
                g.black.contains(query, ignoreCase = true) ||
                g.opening.contains(query, ignoreCase = true) ||
                g.event.contains(query, ignoreCase = true) ||
                g.eco.contains(query, ignoreCase = true)
            val matchesTime = timeFilter == "all" || g.timeClass == timeFilter
            val matchesStatus = !onlyUnanalyzed || !g.analyzed
            matchesQuery && matchesTime && matchesStatus
        }.sortedByDescending { it.addedAt }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val queuedOrRunning = state.queue.size
                Column(Modifier.weight(1f)) {
                    Text(
                        "${state.games.size} game(s) · ${state.games.count { it.analyzed }} analyzed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        when {
                            state.progress.running -> "Background analysis running · ${state.progress.done}/${state.progress.total} done"
                            queuedOrRunning > 0 -> "$queuedOrRunning game(s) queued for deep analysis"
                            else -> "Import from Chess.com, Lichess or PGN — then analyze in the background"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.progress.running) Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                Spacer(Modifier.width(8.dp))
                PillButton(
                    text = "Import",
                    onClick = { showImport = true },
                    icon = Icons.Default.CloudDownload
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search players, opening, event…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("all", "bullet", "blitz", "rapid", "daily", "classic").forEach { tc ->
                    ChoiceChip(
                        text = if (tc == "all") "All" else tc.replaceFirstChar { it.uppercase() },
                        selected = timeFilter == tc,
                        onClick = { timeFilter = tc }
                    )
                }
                ChoiceChip(
                    text = "Unanalyzed only",
                    selected = onlyUnanalyzed,
                    onClick = { onlyUnanalyzed = !onlyUnanalyzed },
                    accent = MaterialTheme.colorScheme.secondary
                )
            }
        }

        // Selection / bulk actions
        if (filtered.isNotEmpty()) {
            item {
                val allSelected = filtered.all { it.id in selection }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(onClick = {
                        selection = if (allSelected) emptySet() else filtered.map { it.id }.toSet()
                    }) { Text(if (allSelected) "Clear selection" else "Select all shown") }
                    Spacer(Modifier.weight(1f))
                    if (selection.isNotEmpty()) {
                        TextButton(onClick = {
                            onEnqueue(selection.toList())
                            selection = emptySet()
                        }) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.width(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Analyze (${selection.size})")
                        }
                        TextButton(onClick = {
                            val toDelete = selection.toList()
                            selection = emptySet()
                            toDelete.forEach { AppGraph.store.deleteGame(it) }
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    } else if (filtered.any { !it.analyzed }) {
                        TextButton(onClick = { onEnqueue(filtered.filter { !it.analyzed }.map { it.id }) }) {
                            Text("Analyze all shown")
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                InfoCard {
                    Text(
                        if (state.games.isEmpty()) "No games yet" else "No games match your filters",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (state.games.isEmpty())
                            "Import your public Chess.com games by username, or paste PGN text. Imported games stay on this device."
                        else "Try a different search or clear the filters above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.games.isEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { showImport = true }) { Text("Import games") }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { g ->
            GameCard(
                game = g,
                reportAccuracies = state.report(g.id)?.let { it.whiteAccuracy to it.blackAccuracy },
                selected = g.id in selection,
                onToggleSelect = {
                    selection = if (g.id in selection) selection - g.id else selection + g.id
                },
                onOpen = { onOpenGame(g.id) },
                onAnalyze = { onEnqueue(listOf(g.id)) }
            )
        }
    }

    if (showImport) {
        ImportDialog(
            state = state,
            onDismiss = { showImport = false },
            onImported = { ids ->
                if (ids.isNotEmpty()) onEnqueue(ids)
            }
        )
    }
}

@Composable
private fun GameCard(
    game: GameRecord,
    reportAccuracies: Pair<Double, Double>?,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit,
    onAnalyze: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpen)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = "${game.white} vs ${game.black}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(game.result)
                        if (game.date.isNotBlank()) append(" · ").append(game.date)
                        append(" · ").append(game.opening)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(game.timeClass.replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.tertiary)
                    Pill("${game.moveCount} plies", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (reportAccuracies != null) {
                        Pill("W ${reportAccuracies.first.toInt()}% · B ${reportAccuracies.second.toInt()}%", MaterialTheme.colorScheme.primary)
                    } else if (game.source == "chess.com") {
                        Pill("chess.com", MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            if (reportAccuracies == null) {
                TextButton(onClick = onAnalyze) {
                    Text("Analyze", fontWeight = FontWeight.SemiBold)
                }
            } else {
                IconButton(onClick = onOpen) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Report ready", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ImportDialog(
    state: AppState,
    onDismiss: () -> Unit,
    onImported: (List<String>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val store = AppGraph.store
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val client = remember { ChessComClient() }
    val lichessClient = remember { LichessClient() }

    var tab by remember { mutableStateOf("chesscom") }
    var username by remember { mutableStateOf(state.settings.username) }
    var months by remember { mutableStateOf(6) }
    var maxLichess by remember { mutableStateOf(50) }
    var autoAnalyze by remember { mutableStateOf(state.settings.autoAnalyzeOnImport) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var pgnText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Import games", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (!busy) onDismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ChoiceChip("Chess.com", tab == "chesscom", { if (!busy) tab = "chesscom"; result = "" })
                    ChoiceChip("Lichess", tab == "lichess", { if (!busy) tab = "lichess"; result = "" }, accent = Amber)
                    ChoiceChip("Paste PGN", tab == "pgn", { if (!busy) tab = "pgn"; result = "" })
                }

                if (tab == "chesscom" || tab == "lichess") {
                    val isChessCom = tab == "chesscom"
                    Text(
                        if (isChessCom)
                            "Fetches public games from the Chess.com API for the given username. Newest months first."
                        else
                            "Fetches public standard games from the Lichess export API for the given username, newest first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            store.updateSettings { s -> s.copy(username = it.trim()) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !busy,
                        label = { Text(if (isChessCom) "Chess.com username" else "Lichess username") },
                        placeholder = { Text("e.g. hikaru") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (isChessCom) {
                        Text("Months back", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 3, 6, 12).forEach { m ->
                                ChoiceChip("$m", months == m, { if (!busy) months = m })
                            }
                        }
                    } else {
                        Text("Max games", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(20, 50, 100).forEach { m ->
                                ChoiceChip("$m", maxLichess == m, { if (!busy) maxLichess = m })
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Analyze after import", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Queue imported games for background deep analysis",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoAnalyze,
                            onCheckedChange = {
                                autoAnalyze = it
                                store.updateSettings { s -> s.copy(autoAnalyzeOnImport = it) }
                            },
                            enabled = !busy
                        )
                    }
                    Button(
                        onClick = {
                            val name = username.trim()
                            if (name.isBlank()) {
                                isError = true
                                result = "Enter a ${if (isChessCom) "Chess.com" else "Lichess"} username first."
                                return@Button
                            }
                            busy = true
                            isError = false
                            result = ""
                            status = if (isChessCom) "Contacting Chess.com…" else "Contacting Lichess…"
                            scope.launch {
                                try {
                                    val res = withContext(Dispatchers.IO) {
                                        val onProgress: (String) -> Unit = { msg -> mainHandler.post { status = msg } }
                                        if (isChessCom) client.importPlayerGames(name, months, 150, onProgress)
                                        else lichessClient.importPlayerGames(name, maxLichess, onProgress)
                                    }
                                    val added = store.addGames(res.records)
                                    val ids = res.records.map { it.id }
                                    store.updateSettings { s -> s.copy(username = name) }
                                    isError = added == 0 && res.records.isEmpty() && res.message.isNotBlank()
                                    result = buildString {
                                        append("Imported $added new game(s)")
                                        if (res.skipped > 0) append(" · skipped ${res.skipped} unsupported/Variant entries")
                                        if (res.message.isNotBlank()) append("\n").append(res.message)
                                        if (added == 0 && res.message.isBlank()) append("\nAll of those games are already in your library.")
                                        if (autoAnalyze && added > 0) append("\nQueued for background analysis.")
                                    }
                                    if (autoAnalyze && added > 0) onImported(ids)
                                } catch (e: Exception) {
                                    isError = true
                                    result = e.message ?: "Import failed"
                                } finally {
                                    busy = false
                                    status = ""
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (busy) "Importing…" else if (isChessCom) "Import from Chess.com" else "Import from Lichess")
                    }
                    if (status.isNotBlank()) {
                        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                } else {
                    Text(
                        "Paste one or more PGN games. Standard chess only; variants are skipped.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pgnText,
                        onValueChange = { pgnText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        enabled = !busy,
                        label = { Text("PGN text") },
                        placeholder = { Text("1. e4 e5 2. Nf3 Nc6 …") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Analyze after import", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Queue imported games for background deep analysis",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoAnalyze,
                            onCheckedChange = {
                                autoAnalyze = it
                                store.updateSettings { s -> s.copy(autoAnalyzeOnImport = it) }
                            },
                            enabled = !busy
                        )
                    }
                    Button(
                        onClick = {
                            if (pgnText.isBlank()) {
                                isError = true
                                result = "Paste some PGN text first."
                                return@Button
                            }
                            busy = true
                            isError = false
                            result = ""
                            scope.launch {
                                try {
                                    val text = pgnText
                                    val outcome = withContext(Dispatchers.Default) {
                                        val parsed = Pgn.parse(text)
                                        val records = parsed.mapNotNull { Pgn.toRecord(it, "pgn") }
                                        Triple(parsed.size, records, store.addGames(records))
                                    }
                                    val added = outcome.third
                                    isError = added == 0
                                    result = if (outcome.first == 0) {
                                        "No PGN games found in that text."
                                    } else {
                                        buildString {
                                            append("Imported $added of ${outcome.first} PGN game(s)")
                                            if (outcome.first > added) append(" · others were duplicates or unsupported variants")
                                            if (autoAnalyze && added > 0) append("\nQueued for background analysis.")
                                        }
                                    }
                                    if (autoAnalyze && added > 0) onImported(outcome.second.map { it.id })
                                } catch (e: Exception) {
                                    isError = true
                                    result = e.message ?: "Import failed"
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(if (busy) "Importing…" else "Import PGN") }
                }

                if (result.isNotBlank()) {
                    Text(
                        text = result,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { if (!busy) onDismiss() }, enabled = !busy) { Text("Close") }
                }
            }
        }
    }
}
