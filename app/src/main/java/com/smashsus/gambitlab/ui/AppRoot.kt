package com.smashsus.gambitlab.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.smashsus.gambitlab.data.AppGraph
import com.smashsus.gambitlab.data.AppState
import com.smashsus.gambitlab.work.AnalysisScheduler
import kotlinx.coroutines.launch

@Composable
fun GambitLabRoot(state: AppState) {
    val context = LocalContext.current
    val store = AppGraph.store
    val scope = rememberCoroutineScope()
    val light = state.settings.theme == "light"

    var screen by remember { mutableStateOf("board") }
    var openGameId by remember { mutableStateOf<String?>(null) }
    var importSignal by remember { mutableIntStateOf(0) }
    var trainTab by remember { mutableStateOf("puzzles") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // Ask for notification permission once so the background analysis "done" ping can show.
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            try { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) } catch (_: Exception) { }
        }
    }

    // If a queue exists after an app restart, make sure the worker is scheduled again.
    LaunchedEffect(Unit) {
        if (store.state.value.queue.isNotEmpty()) AnalysisScheduler.enqueue(context)
    }

    val enqueue: (List<String>) -> Unit = { ids ->
        if (ids.isNotEmpty()) {
            store.enqueueGames(ids)
            AnalysisScheduler.enqueue(context)
        }
    }

    val navigate: (String) -> Unit = { target ->
        when (target) {
            "analyze" -> {
                importSignal += 1
                screen = "library"
            }
            "library" -> screen = "library"
            "openings" -> {
                trainTab = "openings"
                screen = "train"
            }
            "puzzles" -> {
                trainTab = "puzzles"
                screen = "train"
            }
            "board", "play", "stats", "fourplayer", "settings", "about" -> screen = target
            else -> screen = "board"
        }
    }

    val drawerKey = when (screen) {
        "train" -> if (trainTab == "openings") "openings" else "puzzles"
        else -> screen
    }

    BackHandler(enabled = openGameId != null || screen != "board") {
        if (openGameId != null) openGameId = null else screen = "board"
    }

    // ----- Full-screen game report overlay -----
    val currentGame = openGameId
    if (currentGame != null) {
        Box(
            Modifier
                .fillMaxSize()
                .woodBackground(light)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            GameReportScreen(
                state = state,
                gameId = currentGame,
                onBack = { openGameId = null },
                onEnqueue = enqueue,
                onDelete = { id -> store.deleteGame(id) }
            )
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = screen == "board",
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(306.dp),
                drawerContainerColor = Color.Transparent,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                GambitDrawer(
                    current = drawerKey,
                    state = state,
                    onSelect = { key ->
                        scope.launch { drawerState.close() }
                        navigate(key)
                    }
                )
            }
        }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .woodBackground(light)
                .statusBarsPadding()
        ) {
            if (screen == "board") {
                BoardScreen(
                    state = state,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onGoTo = navigate,
                    onOpenSettings = { navigate("settings") },
                    light = light
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    val title = when (screen) {
                        "play" -> "Play Chess"
                        "library" -> "Games Archive"
                        "train" -> if (trainTab == "openings") "Openings" else "Puzzles"
                        "stats" -> "Statistics"
                        "fourplayer" -> "4-Player Quadra"
                        "settings" -> "Settings"
                        "about" -> "About"
                        else -> "GambitLab"
                    }
                    val subtitle = when (screen) {
                        "play" -> "Spar with free bots · 500 to 2300"
                        "library" -> "${state.games.size} game(s) · ${state.games.count { it.analyzed }} analyzed"
                        "train" -> if (trainTab == "openings") "Step through 90 lines and classic traps" else "Tactics training with streaks"
                        "stats" -> "Results, accuracy and openings"
                        "fourplayer" -> "Free-for-all on the 14×14 corner-cut board"
                        "settings" -> "Profile, engine, board and data"
                        "about" -> "Version, license and credits"
                        else -> null
                    }
                    ChessisTopBar(
                        title = title,
                        subtitle = subtitle,
                        onBack = { screen = "board" }
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        when (screen) {
                            "play" -> PlayScreen(state = state)
                            "library" -> LibraryScreen(
                                state = state,
                                openImportSignal = importSignal,
                                onOpenGame = { id -> openGameId = id },
                                onEnqueue = enqueue,
                                onImportSignalHandled = { importSignal = 0 }
                            )
                            "train" -> TrainScreen(state = state, initialTab = trainTab)
                            "stats" -> StatsScreen(
                                state = state,
                                onOpenGame = { id -> openGameId = id },
                                onOpenSettings = { navigate("settings") }
                            )
                            "fourplayer" -> FourPlayerScreen()
                            "settings" -> SettingsScreen(state = state)
                            "about" -> AboutScreen()
                        }
                    }
                }
            }
        }
    }
}
